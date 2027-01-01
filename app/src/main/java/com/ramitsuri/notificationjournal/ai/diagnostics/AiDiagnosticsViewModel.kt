package com.ramitsuri.notificationjournal.ai.diagnostics

import android.app.Application
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Feature
import com.google.mlkit.genai.prompt.GenerateContentRequest
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.speechrecognition.SpeechRecognition
import com.google.mlkit.genai.speechrecognition.SpeechRecognizer
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerOptions
import com.ramitsuri.notificationjournal.ai.extractor.CustomModelDownloadState
import com.ramitsuri.notificationjournal.ai.extractor.CustomModelDownloader
import com.ramitsuri.notificationjournal.ai.extractor.SupportedCustomModel
import com.ramitsuri.notificationjournal.ai.model.AddEntryIntent
import com.ramitsuri.notificationjournal.ai.prompt.JournalPrompts
import com.ramitsuri.notificationjournal.ai.voice.SpeechEngine
import com.ramitsuri.notificationjournal.core.log.DatabaseLogWriter
import com.ramitsuri.notificationjournal.core.log.LogData
import com.ramitsuri.notificationjournal.core.utils.Constants
import com.ramitsuri.notificationjournal.core.utils.PrefManager
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AiModelInfo(
    val modelName: String = "",
    val statusCode: Int = -1,
    val statusText: String = "Checking...",
    val tokenLimit: Int = 0,
    val structuredOutputSupported: Boolean = false,
    val systemPromptSupported: Boolean = false,
    val thinkingModeSupported: Boolean = false,
    val prefixCachingSupported: Boolean = false,
    val functionCallingSupported: Boolean = false,
    val rawFeatures: List<Int> = emptyList(),
)

data class CustomModelInfo(
    val isPresent: Boolean = false,
    val fileName: String? = null,
    val filePath: String? = null,
    val fileSizeFormatted: String? = null,
)

data class StorageEntryInfo(
    val relativePath: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val canRead: Boolean,
)

data class StorageDirectoryInfo(
    val label: String,
    val path: String?,
    val exists: Boolean = false,
    val canRead: Boolean = false,
    val totalBytes: Long = 0L,
    val totalFileCount: Int = 0,
    val entries: List<StorageEntryInfo> = emptyList(),
    val truncatedCount: Int = 0,
    val error: String? = null,
)

private data class RefreshResult(
    val modelInfo: AiModelInfo,
    val speechStatus: Int,
    val currentEngine: SpeechEngine,
    val customModelInfo: CustomModelInfo,
    val storageDirectories: List<StorageDirectoryInfo>,
)

data class DiagnosticsUiState(
    val modelInfo: AiModelInfo = AiModelInfo(),
    val customModelInfo: CustomModelInfo = CustomModelInfo(),
    val isRefreshing: Boolean = false,
    val testInput: String = "add a new entry that I slept well",
    val isTesting: Boolean = false,
    val isListeningToSpeech: Boolean = false,
    val autoRunExtractionAfterSpeech: Boolean = true,
    val rawModelResponse: String? = null,
    val parsedIntent: AddEntryIntent? = null,
    val engineUsed: String? = null,
    val executionLog: List<String> = emptyList(),
    val isDownloading: Boolean = false,
    val downloadStatus: String? = null,
    val selectedSpeechEngine: SpeechEngine = SpeechEngine.PLATFORM,
    val mlKitSpeechStatus: Int = -1,
    val isDownloadingSpeech: Boolean = false,
    val speechDownloadStatus: String? = null,
    val customModelDownloadState: CustomModelDownloadState = CustomModelDownloadState.Idle,
    val supportedCustomModel: SupportedCustomModel = SupportedCustomModel.QWEN_2_5_1_5B,
    val customPromptRules: String = "",
    val customRulesSavedMessage: Boolean = false,
    val fallbackLogs: List<LogData> = emptyList(),
    val storageDirectories: List<StorageDirectoryInfo> = emptyList(),
)

class AiDiagnosticsViewModel
    @Inject
    constructor(
        private val application: Application,
        private val customModelDownloader: CustomModelDownloader,
        private val prefManager: PrefManager,
        private val logWriter: DatabaseLogWriter,
        private val generativeModel: GenerativeModel = Generation.getClient(),
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(DiagnosticsUiState())
        val uiState = _uiState.asStateFlow()

        private var speechRecognizer: SpeechRecognizer? = null

        private fun getSpeechRecognizer(): SpeechRecognizer? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                return null
            }
            speechRecognizer?.let { return it }
            return try {
                val options =
                    SpeechRecognizerOptions
                        .builder()
                        .apply {
                            preferredMode = SpeechRecognizerOptions.Mode.MODE_BASIC
                            locale = java.util.Locale.getDefault()
                        }.build()
                SpeechRecognition.getClient(options).also {
                    speechRecognizer = it
                }
            } catch (e: Exception) {
                Logger.e("AiDiagnostics", e) { "Failed to create SpeechRecognizer" }
                null
            }
        }

        init {
            refreshModelInfo()
            viewModelScope.launch {
                prefManager.getCustomPromptRulesFlow().collect { rules ->
                    _uiState.update { it.copy(customPromptRules = rules) }
                }
            }
            viewModelScope.launch {
                logWriter.logs.collect { logs ->
                    val fallbackLogs =
                        logs
                            .filter { it.tag == Constants.TAG_AI_FALLBACK }
                            .sortedByDescending { it.time }
                    _uiState.update { it.copy(fallbackLogs = fallbackLogs) }
                }
            }
        }

        fun clearFallbackLogs() {
            logWriter.clear()
        }

        fun onTestInputChange(input: String) {
            _uiState.update { it.copy(testInput = input) }
        }

        fun onCustomPromptRulesChange(rules: String) {
            _uiState.update { it.copy(customPromptRules = rules, customRulesSavedMessage = false) }
        }

        fun saveCustomPromptRules() {
            val rules = _uiState.value.customPromptRules
            viewModelScope.launch {
                prefManager.setCustomPromptRules(rules)
                _uiState.update { it.copy(customRulesSavedMessage = true) }
            }
        }

        fun onSpeechEngineSelected(engine: SpeechEngine) {
            viewModelScope.launch {
                prefManager.setSpeechEngine(engine.id)
                _uiState.update { it.copy(selectedSpeechEngine = engine) }
            }
        }

        fun refreshModelInfo() {
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true) }
                val (modelInfo, speechStatus, currentEngine, customModelInfo, storageDirectories) =
                    withContext(Dispatchers.IO) {
                        val status =
                            try {
                                generativeModel.checkStatus()
                            } catch (_: Exception) {
                                -1
                            }

                        val statusText =
                            when (status) {
                                FeatureStatus.AVAILABLE -> "AVAILABLE (Ready for inference)"
                                FeatureStatus.DOWNLOADABLE -> "DOWNLOADABLE (Model weights needed)"
                                FeatureStatus.DOWNLOADING -> "DOWNLOADING..."
                                FeatureStatus.UNAVAILABLE -> "UNAVAILABLE"
                                else -> "UNKNOWN / ERROR"
                            }

                        val name =
                            try {
                                generativeModel.getBaseModelName()
                            } catch (e: Exception) {
                                "Unknown (AICore)"
                            }

                        val tokenLimit =
                            try {
                                generativeModel.getTokenLimit()
                            } catch (e: Exception) {
                                0
                            }

                        val features =
                            try {
                                generativeModel.getAvailableFeatures()
                            } catch (e: Exception) {
                                emptyList()
                            }

                        val modelInfo =
                            AiModelInfo(
                                modelName = name,
                                statusCode = status,
                                statusText = statusText,
                                tokenLimit = tokenLimit,
                                structuredOutputSupported = features.contains(Feature.STRUCTURED_OUTPUT),
                                systemPromptSupported = features.contains(Feature.SYSTEM_PROMPT),
                                thinkingModeSupported = features.contains(Feature.THINKING_MODE),
                                prefixCachingSupported = features.contains(Feature.PREFIX_CACHING),
                                functionCallingSupported = features.contains(Feature.FUNCTION_CALLING),
                                rawFeatures = features,
                            )

                        val speechStat =
                            try {
                                val stat = getSpeechRecognizer()?.checkStatus() ?: -1
                                Logger.d("AiDiagnostics") { "SpeechRecognizer checkStatus returned: $stat" }
                                stat
                            } catch (e: Exception) {
                                Logger.e("AiDiagnostics", e) { "SpeechRecognizer checkStatus threw exception" }
                                -1
                            }

                        val savedEngineId = prefManager.getSpeechEngineFlow().first()
                        val activeEngine = SpeechEngine.fromId(savedEngineId)

                        val customModel = customModelDownloader.getModelFile()
                        val customInfo =
                            if (customModel != null && customModel.exists()) {
                                val sizeMb = customModel.length() / (1024 * 1024)
                                CustomModelInfo(
                                    isPresent = true,
                                    fileName = customModel.name,
                                    filePath = customModel.absolutePath,
                                    fileSizeFormatted = "$sizeMb MB",
                                )
                            } else {
                                CustomModelInfo()
                            }

                        val storageDirectories = inspectStorageDirectories()

                        RefreshResult(modelInfo, speechStat, activeEngine, customInfo, storageDirectories)
                    }

                _uiState.update {
                    it.copy(
                        modelInfo = modelInfo,
                        customModelInfo = customModelInfo,
                        mlKitSpeechStatus = speechStatus,
                        selectedSpeechEngine = currentEngine,
                        storageDirectories = storageDirectories,
                        isRefreshing = false,
                    )
                }
            }
        }

        fun triggerModelDownload() {
            viewModelScope.launch {
                _uiState.update { it.copy(isDownloading = true, downloadStatus = "Initiating download...") }
                try {
                    generativeModel.download().collect { status ->
                        _uiState.update { it.copy(downloadStatus = status.toString()) }
                    }
                    refreshModelInfo()
                } catch (e: Exception) {
                    _uiState.update { it.copy(downloadStatus = "Download error: ${e.message}") }
                } finally {
                    _uiState.update { it.copy(isDownloading = false) }
                }
            }
        }

        fun triggerSpeechModelDownload() {
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        isDownloadingSpeech = true,
                        speechDownloadStatus = "Initiating speech model download...",
                    )
                }
                try {
                    val recognizer = getSpeechRecognizer()
                    if (recognizer == null) {
                        _uiState.update {
                            it.copy(speechDownloadStatus = "ML Kit GenAI Speech is not available on this device")
                        }
                        return@launch
                    }
                    recognizer.download().collect { status ->
                        _uiState.update { it.copy(speechDownloadStatus = status.toString()) }
                    }
                    refreshModelInfo()
                } catch (e: Exception) {
                    _uiState.update { it.copy(speechDownloadStatus = "Download error: ${e.message}") }
                } finally {
                    _uiState.update { it.copy(isDownloadingSpeech = false) }
                }
            }
        }

        fun startCustomModelDownload(model: SupportedCustomModel = _uiState.value.supportedCustomModel) {
            viewModelScope.launch {
                val downloadId = customModelDownloader.startDownload(model)
                customModelDownloader.pollDownloadProgress(downloadId).collect { state ->
                    _uiState.update { it.copy(customModelDownloadState = state) }
                    if (state is CustomModelDownloadState.Completed) {
                        refreshModelInfo()
                    }
                }
            }
        }

        fun cancelCustomModelDownload() {
            customModelDownloader.cancelDownload()
            _uiState.update { it.copy(customModelDownloadState = CustomModelDownloadState.Idle) }
        }

        fun deleteCustomModel() {
            customModelDownloader.deleteModel()
            _uiState.update { it.copy(customModelDownloadState = CustomModelDownloadState.Idle) }
            refreshModelInfo()
        }

        fun onSpeechListeningStarted() {
            _uiState.update {
                it.copy(
                    isListeningToSpeech = true,
                    testInput = "",
                    executionLog = listOf("Listening on mic (${it.selectedSpeechEngine.displayName})..."),
                )
            }
        }

        fun onSpeechListeningStopped() {
            _uiState.update { it.copy(isListeningToSpeech = false) }
        }

        fun onSpeechError(errorMessage: String) {
            _uiState.update {
                it.copy(
                    isListeningToSpeech = false,
                    executionLog = it.executionLog + "Speech recognition error: $errorMessage",
                )
            }
        }

        fun onSpeechFinalResult(
            text: String,
            engineName: String,
            durationMs: Long,
        ) {
            val cleanedText = text.trim().removeSuffix(".")
            val autoRun = _uiState.value.autoRunExtractionAfterSpeech
            _uiState.update {
                it.copy(
                    isListeningToSpeech = false,
                    testInput = cleanedText,
                    executionLog = it.executionLog + "Transcribed in ${durationMs}ms via $engineName: \"$cleanedText\"",
                )
            }
            if (autoRun && cleanedText.isNotBlank()) {
                runLiveTest(inputOverride = cleanedText)
            }
        }

        fun toggleAutoRunExtraction(enabled: Boolean) {
            _uiState.update { it.copy(autoRunExtractionAfterSpeech = enabled) }
        }

        fun runLiveTest(inputOverride: String? = null) {
            val input = inputOverride ?: _uiState.value.testInput
            if (input.isBlank()) return

            viewModelScope.launch {
                val existingLogs = if (inputOverride != null) _uiState.value.executionLog else emptyList()
                _uiState.update {
                    it.copy(
                        testInput = input,
                        isTesting = true,
                        rawModelResponse = null,
                        parsedIntent = null,
                        engineUsed = null,
                        executionLog = existingLogs,
                    )
                }

                val logs = existingLogs.toMutableList()
                var rawText: String? = null

                withContext(Dispatchers.IO) {
                    val nluStartTime = System.currentTimeMillis()

                    // Step 1: Check status
                    val status =
                        try {
                            generativeModel.checkStatus()
                        } catch (e: Exception) {
                            logs.add("checkStatus() threw: ${e.message}")
                            FeatureStatus.UNAVAILABLE
                        }
                    logs.add("Status: $status")

                    if (status == FeatureStatus.AVAILABLE) {
                        val customRules = _uiState.value.customPromptRules
                        logs.add("Attempting Gemini Nano text generation...")
                        try {
                            val prompt = JournalPrompts.getAddEntryPrompt(input, customRules = customRules)
                            val request =
                                GenerateContentRequest
                                    .Builder(TextPart(prompt))
                                    .apply {
                                        maxOutputTokens = 1024
                                        temperature = 0.0f
                                    }.build()
                            val textResponse = generativeModel.generateContent(request)
                            rawText = textResponse.candidates.firstOrNull()?.text ?: "(Empty response from Nano)"
                            logs.add("Raw text generated (${rawText.length} chars).")
                        } catch (e: Exception) {
                            rawText = "Failed to generate text: ${e.message}"
                            logs.add("Raw text generation error: ${e.message}")
                        }
                    } else {
                        logs.add("Gemini Nano is NOT AVAILABLE. Skipping direct inference.")
                    }

                    // Step 2: Run through the active AddEntryIntentExtractor pipeline
                    logs.add("Creating active AddEntryIntentExtractor...")
                    val extractor = customModelDownloader.createExtractor(prefManager = prefManager)
                    logs.add("Active extractor: ${extractor::class.simpleName}")
                    val extractionResult =
                        try {
                            extractor.extractIntent(input)
                        } catch (e: Exception) {
                            logs.add("Extractor threw: ${e.message}")
                            null
                        } finally {
                            extractor.release()
                        }

                    val nluDuration = System.currentTimeMillis() - nluStartTime
                    logs.add("NLU intent extraction finished in ${nluDuration}ms.")

                    _uiState.update {
                        it.copy(
                            isTesting = false,
                            rawModelResponse = rawText,
                            parsedIntent = extractionResult?.intent,
                            engineUsed = extractionResult?.engine ?: "None (failed)",
                            executionLog = logs,
                        )
                    }
                }
            }
        }

        private fun inspectStorageDirectories(): List<StorageDirectoryInfo> =
            listOf(
                scanDirectory("Internal Cache (cacheDir)", application.cacheDir),
                scanDirectory("External Cache (externalCacheDir)", application.externalCacheDir),
                scanDirectory("External Files (getExternalFilesDir)", application.getExternalFilesDir(null)),
                scanDirectory("Internal Files (filesDir)", application.filesDir),
            )

        private fun scanDirectory(
            label: String,
            dir: File?,
            maxEntries: Int = 50,
            maxDepth: Int = 6,
        ): StorageDirectoryInfo {
            if (dir == null) {
                return StorageDirectoryInfo(label = label, path = null, error = "Directory returned null")
            }
            return try {
                val exists = dir.exists()
                val canRead = dir.canRead()
                if (!exists || !canRead) {
                    return StorageDirectoryInfo(
                        label = label,
                        path = dir.absolutePath,
                        exists = exists,
                        canRead = canRead,
                    )
                }

                val collected = mutableListOf<StorageEntryInfo>()
                var totalBytes = 0L
                var totalCount = 0

                fun walk(
                    current: File,
                    depth: Int,
                ) {
                    if (depth > maxDepth) return
                    val children = current.listFiles() ?: return
                    for (child in children) {
                        if (child.isDirectory) {
                            walk(child, depth + 1)
                        } else {
                            val size = child.length()
                            totalBytes += size
                            totalCount++
                            val rel = child.relativeTo(dir).path
                            collected.add(
                                StorageEntryInfo(
                                    relativePath = rel,
                                    sizeBytes = size,
                                    lastModifiedMs = child.lastModified(),
                                    canRead = child.canRead(),
                                ),
                            )
                        }
                    }
                }

                walk(dir, 0)
                val sorted = collected.sortedByDescending { it.sizeBytes }
                val displayed = sorted.take(maxEntries)
                StorageDirectoryInfo(
                    label = label,
                    path = dir.absolutePath,
                    exists = true,
                    canRead = true,
                    totalBytes = totalBytes,
                    totalFileCount = totalCount,
                    entries = displayed,
                    truncatedCount = (sorted.size - displayed.size).coerceAtLeast(0),
                )
            } catch (e: Exception) {
                StorageDirectoryInfo(
                    label = label,
                    path = dir.absolutePath,
                    error = e.message ?: e::class.simpleName,
                )
            }
        }

        fun buildStorageReport(): String {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            return buildString {
                for (dir in _uiState.value.storageDirectories) {
                    appendLine("=== ${dir.label} ===")
                    appendLine("Path: ${dir.path ?: "null"}")
                    if (dir.error != null) {
                        appendLine("Error: ${dir.error}")
                    } else if (!dir.exists || !dir.canRead) {
                        appendLine("exists=${dir.exists}, canRead=${dir.canRead}")
                    } else {
                        appendLine(
                            "Total: ${formatBytes(dir.totalBytes)} (${dir.totalFileCount} files)",
                        )
                        for (entry in dir.entries) {
                            val modified =
                                if (entry.lastModifiedMs > 0) {
                                    dateFormat.format(Date(entry.lastModifiedMs))
                                } else {
                                    "unknown"
                                }
                            val readableFlag = if (entry.canRead) "" else " [unreadable]"
                            appendLine(
                                "  ${formatBytes(entry.sizeBytes)} | $modified | ${entry.relativePath}$readableFlag",
                            )
                        }
                        if (dir.truncatedCount > 0) {
                            appendLine("  ... +${dir.truncatedCount} more files")
                        }
                    }
                    appendLine()
                }
            }.trimEnd()
        }

        override fun onCleared() {
            generativeModel.close()
            try {
                speechRecognizer?.close()
            } catch (_: Exception) {
            }
        }
    }
