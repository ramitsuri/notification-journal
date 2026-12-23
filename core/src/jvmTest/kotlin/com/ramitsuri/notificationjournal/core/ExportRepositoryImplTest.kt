package com.ramitsuri.notificationjournal.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path

class ExportRepositoryImplTest {

    private lateinit var tempDir: Path
    private lateinit var exportRepository: ExportRepositoryImpl

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("export_repo_test")
        exportRepository = ExportRepositoryImpl(ioDispatcher = Dispatchers.IO)
    }

    @After
    fun tearDown() {
        tempDir.toFile().deleteRecursively()
    }

    @Test
    fun `exportReferenceNotes creates parent directories and writes reference-notes md UTF-8 file`() = runTest {
        val targetSubDir = tempDir.resolve("sub/dir")
        val content = "# Reference Notes\n## Topic\n- Item 1\n"

        exportRepository.exportReferenceNotes(targetSubDir.toString(), content)

        val targetFile = targetSubDir.resolve("reference-notes.md")
        assertTrue(Files.exists(targetFile))
        val readContent = Files.readString(targetFile)
        assertEquals(content, readContent)
    }

    @Test
    fun `exportReferenceNotes overwrites existing file cleanly`() = runTest {
        val content1 = "# Reference Notes\n## Topic 1\n- Item 1\n"
        exportRepository.exportReferenceNotes(tempDir.toString(), content1)

        val targetFile = tempDir.resolve("reference-notes.md")
        assertEquals(content1, Files.readString(targetFile))

        val content2 = "# Reference Notes\n## Topic 2\n- Item 2\n"
        exportRepository.exportReferenceNotes(tempDir.toString(), content2)

        assertEquals(content2, Files.readString(targetFile))
    }

    @Test
    fun `exportReferenceNotes skips blank baseDir without throwing`() = runTest {
        exportRepository.exportReferenceNotes("   ", "# Reference Notes\n")
        exportRepository.exportReferenceNotes("", "# Reference Notes\n")

        val targetFile = tempDir.resolve("reference-notes.md")
        assertFalse(Files.exists(targetFile))
    }
}
