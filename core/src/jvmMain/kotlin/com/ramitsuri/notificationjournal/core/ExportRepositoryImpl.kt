package com.ramitsuri.notificationjournal.core

import co.touchlab.kermit.Logger
import com.ramitsuri.notificationjournal.core.repository.ExportRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardCopyOption

class ExportRepositoryImpl(
    private val ioDispatcher: CoroutineDispatcher,
) : ExportRepository {
    private val mutex = Mutex()

    override suspend fun export(
        baseDir: String,
        forDate: LocalDate,
        content: String,
    ) {
        if (baseDir.isBlank()) {
            Logger.withTag(TAG).w { "Export base directory is blank" }
            return
        }
        val year = forDate.year.toString()
        val month = forDate.monthNumber.toString().padStart(2, '0')
        val day = forDate.dayOfMonth.toString().padStart(2, '0')
        withContext(ioDispatcher) {
            try {
                val file = Paths.get(baseDir, year, month, "$day.md")
                Files.createDirectories(file.parent)
                Files.writeString(file, content)
                Logger.withTag(TAG).i { "Exported entries for $forDate to $file" }
            } catch (e: Exception) {
                Logger.withTag(TAG).e(e) { "Failed to export entries for $forDate" }
                throw e
            }
        }
    }

    override suspend fun exportReferenceNotes(
        baseDir: String,
        content: String,
    ) {
        if (baseDir.isBlank()) {
            Logger.withTag(TAG).w { "Export base directory is blank" }
            return
        }
        mutex.withLock {
            withContext(ioDispatcher) {
                try {
                    val file = Paths.get(baseDir, "reference-notes.md")
                    val parent = file.parent ?: Paths.get(baseDir)
                    Files.createDirectories(parent)
                    val tempFile = Files.createTempFile(parent, "reference-notes-", ".tmp")
                    try {
                        Files.writeString(tempFile, content, StandardCharsets.UTF_8)
                        try {
                            Files.move(
                                tempFile,
                                file,
                                StandardCopyOption.ATOMIC_MOVE,
                                StandardCopyOption.REPLACE_EXISTING,
                            )
                        } catch (_: AtomicMoveNotSupportedException) {
                            Files.move(tempFile, file, StandardCopyOption.REPLACE_EXISTING)
                        }
                        Logger.withTag(TAG).i { "Exported reference notes to $file" }
                    } finally {
                        Files.deleteIfExists(tempFile)
                    }
                } catch (e: Exception) {
                    Logger.withTag(TAG).e(e) { "Failed to export reference notes" }
                    throw e
                }
            }
        }
    }

    companion object {
        private const val TAG = "ExportRepository"
    }
}
