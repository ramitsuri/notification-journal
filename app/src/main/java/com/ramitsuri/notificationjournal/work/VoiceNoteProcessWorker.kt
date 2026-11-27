package com.ramitsuri.notificationjournal.work

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import co.touchlab.kermit.Logger
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.audio.AudioSource
import com.google.mlkit.genai.speechrecognition.SpeechRecognition
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerOptions
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerRequest
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerResponse
import com.ramitsuri.notificationjournal.R
import com.ramitsuri.notificationjournal.ai.extractor.IntentExtractorFactory
import com.ramitsuri.notificationjournal.core.data.VoiceNoteDao
import com.ramitsuri.notificationjournal.core.deeplink.homeDeepLink
import com.ramitsuri.notificationjournal.core.model.voice.VoiceNote
import com.ramitsuri.notificationjournal.core.model.voice.VoiceNoteStatus
import com.ramitsuri.notificationjournal.core.repository.VoiceNoteRepository
import com.ramitsuri.notificationjournal.core.utils.Constants
import com.ramitsuri.notificationjournal.core.utils.NotificationChannelType
import com.ramitsuri.notificationjournal.core.utils.NotificationHandler
import com.ramitsuri.notificationjournal.core.utils.NotificationInfo
import com.ramitsuri.notificationjournal.core.utils.PrefManager
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collect
import java.io.File
import java.util.Locale

private const val TAG = "VoiceNoteWorker"
private const val NOTIFICATION_ID = 401
private const val MIN_AUDIO_BYTES = 10_000L

class VoiceNoteProcessWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val voiceNoteDao: VoiceNoteDao,
        private val voiceNoteRepository: VoiceNoteRepository,
        private val notificationHandler: NotificationHandler,
        private val prefManager: PrefManager,
    ) : CoroutineWorker(context, params) {
        @AssistedFactory
        interface Factory {
            fun create(
                context: Context,
                params: WorkerParameters,
            ): VoiceNoteProcessWorker
        }

        override suspend fun doWork(): Result {
            val attemptedIds = mutableSetOf<String>()
            while (!isStopped) {
                currentCoroutineContext().ensureActive()
                val pendingNotes = voiceNoteDao.getPendingNotes().filter { it.id !in attemptedIds }
                if (pendingNotes.isEmpty()) {
                    break
                }

                for (note in pendingNotes) {
                    currentCoroutineContext().ensureActive()
                    if (isStopped) {
                        return Result.success()
                    }
                    attemptedIds.add(note.id)
                    processNote(note)
                }
            }

            return Result.success()
        }

        private suspend fun processNote(note: VoiceNote) {
            val file = File(note.filePath)

            if (!file.exists() || file.length() < MIN_AUDIO_BYTES) {
                Logger.withTag(TAG).e { "Audio file missing or too small for note ${note.id}: length=${file.length()}" }
                voiceNoteDao.updateStatus(note.id, VoiceNoteStatus.FAILED, "Audio file is empty or missing")
                postFailureNotification()
                return
            }

            val rawTranscribedText =
                try {
                    transcribeFile(file)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Logger.withTag(TAG).e(e) { "Transcription failed for note ${note.id}" }
                    null
                }

            if (rawTranscribedText.isNullOrBlank()) {
                Logger.withTag(TAG).e { "Transcription returned empty text for note ${note.id}" }
                voiceNoteDao.updateStatus(note.id, VoiceNoteStatus.FAILED, "No speech recognized in audio")
                postFailureNotification()
                return
            }

            val transcribedText = rawTranscribedText.trim().removeSuffix(".")

            val extractor =
                IntentExtractorFactory.createAddEntryExtractor(
                    context = applicationContext,
                    prefManager = prefManager,
                )
            val intent =
                try {
                    val result = extractor.extractIntent(transcribedText)
                    result?.intent
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Logger.withTag(Constants.TAG_AI_FALLBACK).w(e) {
                        "Intent extraction failed with unhandled exception for: \"$transcribedText\""
                    }
                    Logger.withTag(TAG).w(e) { "Intent extraction failed; using raw transcription" }
                    null
                } finally {
                    extractor.release()
                }

            val entryText = intent?.entryText?.ifBlank { transcribedText } ?: transcribedText

            val entryTime =
                com.ramitsuri.notificationjournal.core.utils.resolveEntryTime(
                    targetDateStr = intent?.targetDate,
                    targetTimeStr = intent?.targetTime,
                    fallback = note.recordedAt,
                )

            try {
                val committed =
                    voiceNoteRepository.commitProcessedNote(
                        voiceNoteId = note.id,
                        text = entryText,
                        time = entryTime,
                    )
                file.delete()
                if (committed) {
                    Logger.withTag(TAG).i { "Successfully processed and saved voice note ${note.id}" }
                } else {
                    Logger.withTag(TAG).i { "Voice note ${note.id} was already committed; skipped duplicate insert" }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Logger.withTag(TAG).e(e) { "Failed inserting journal entry for note ${note.id}" }
                voiceNoteDao.updateStatus(note.id, VoiceNoteStatus.FAILED, "Failed to save journal entry: ${e.message}")
                postFailureNotification()
            }
        }

        private suspend fun transcribeFile(file: File): String? {
            val options =
                SpeechRecognizerOptions
                    .builder()
                    .apply {
                        preferredMode = SpeechRecognizerOptions.Mode.MODE_BASIC
                        locale = Locale.getDefault()
                    }.build()

            val recognizer = SpeechRecognition.getClient(options)
            var audioSource: AudioSource? = null
            return try {
                val status =
                    try {
                        recognizer.checkStatus()
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.withTag(TAG).e(e) { "checkStatus failed in worker" }
                        FeatureStatus.UNAVAILABLE
                    }

                if (status == FeatureStatus.DOWNLOADABLE) {
                    try {
                        recognizer.download().collect()
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.withTag(TAG).e(e) { "Model download failed in worker" }
                        return null
                    }
                } else if (status != FeatureStatus.AVAILABLE) {
                    Logger.withTag(TAG).e { "ML Kit Speech not available: status=$status" }
                    return null
                }

                audioSource =
                    try {
                        AudioSource.fromFile(file)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.withTag(TAG).e(e) { "Failed to create AudioSource from file" }
                        return null
                    }

                val request =
                    SpeechRecognizerRequest
                        .builder()
                        .apply {
                            this.audioSource = audioSource
                        }.build()

                var recognizedText = ""
                var errorEncountered: String? = null

                try {
                    recognizer.startRecognition(request).collect { response ->
                        when (response) {
                            is SpeechRecognizerResponse.PartialTextResponse -> {
                                if (response.text.isNotBlank()) {
                                    recognizedText = response.text
                                }
                            }

                            is SpeechRecognizerResponse.FinalTextResponse -> {
                                if (response.text.isNotBlank()) {
                                    recognizedText = response.text
                                }
                            }

                            is SpeechRecognizerResponse.ErrorResponse -> {
                                errorEncountered = response.e.message ?: "Recognition error"
                                Logger.withTag(TAG).e { "Recognition error response: $errorEncountered" }
                            }

                            else -> {}
                        }
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Logger.withTag(TAG).e(e) { "startRecognition failed in worker" }
                }

                recognizedText.ifBlank { null }
            } finally {
                try {
                    audioSource?.close()
                } catch (_: Exception) {
                }
                try {
                    recognizer.close()
                } catch (_: Exception) {
                }
            }
        }

        private fun postFailureNotification() {
            val notificationInfo =
                NotificationInfo(
                    channel = NotificationChannelType.MAIN,
                    title = applicationContext.getString(R.string.voice_note_failed_notification_title),
                    body = applicationContext.getString(R.string.voice_note_failed_notification_text),
                    iconResId = R.drawable.ic_notification,
                    isVisibilityPublic = true,
                    cancelOnTouch = true,
                    isForegroundServiceImmediate = false,
                    isOngoing = false,
                    clickDeepLinkUri = homeDeepLink,
                    actions = emptyList(),
                    actionExtras = emptyMap(),
                )
            notificationHandler.showNotification(notificationInfo)
        }

        override suspend fun getForegroundInfo(): ForegroundInfo {
            val notification =
                NotificationCompat
                    .Builder(
                        applicationContext,
                        NotificationChannelType.MAIN.id,
                    ).apply {
                        setSmallIcon(R.drawable.ic_notification)
                        setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        setContentTitle(
                            applicationContext.getString(R.string.voice_note_worker_notification_title),
                        )
                    }.build()
            return ForegroundInfo(NOTIFICATION_ID, notification)
        }

        companion object {
            const val WORK_TAG = "TAG-VoiceNoteProcessWorker"
            private const val UNIQUE_WORK_NAME = "VoiceNoteProcessWorker"

            fun enqueue(context: Context) {
                val request: OneTimeWorkRequest =
                    OneTimeWorkRequestBuilder<VoiceNoteProcessWorker>()
                        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                        .addTag(WORK_TAG)
                        .build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    request,
                )
            }
        }
    }
