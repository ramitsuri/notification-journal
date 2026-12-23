package com.ramitsuri.notificationjournal.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class ReferenceNoteGroupTest {

    @Test
    fun `formatForExport returns header only for empty notes list`() {
        val result = ReferenceNoteGroup.formatForExport(emptyList())
        assertEquals("# Reference Notes\n", result)
    }

    @Test
    fun `formatForExport excludes deleted notes`() {
        val notes = listOf(
            ReferenceNote(
                id = "1",
                topic = "Topic A",
                text = "Text 1",
                createdAt = Instant.parse("2025-01-01T10:00:00Z"),
                updatedAt = Instant.parse("2025-01-01T10:00:00Z"),
                deleted = true,
                uploaded = true,
            ),
        )
        val result = ReferenceNoteGroup.formatForExport(notes)
        assertEquals("# Reference Notes\n", result)
    }

    @Test
    fun `formatForExport formats topics and notes according to markdown rules`() {
        val notes = listOf(
            ReferenceNote(
                id = "2",
                topic = "Gift ideas",
                text = "Espresso tamper",
                createdAt = Instant.parse("2025-01-01T10:00:00Z"),
                updatedAt = Instant.parse("2025-01-01T10:00:00Z"),
                deleted = false,
                uploaded = true,
            ),
            ReferenceNote(
                id = "1",
                topic = "Fight playbook",
                text = "Pause for 10 minutes\r\nDon't text while heated\r\n\r\nFocus on listening",
                createdAt = Instant.parse("2025-01-01T09:00:00Z"),
                updatedAt = Instant.parse("2025-01-01T09:00:00Z"),
                deleted = false,
                uploaded = true,
            ),
        )

        val expected = """
            # Reference Notes
            ## Fight playbook
            - Pause for 10 minutes
              Don't text while heated

              Focus on listening
            ## Gift ideas
            - Espresso tamper

        """.trimIndent()

        val result = ReferenceNoteGroup.formatForExport(notes)
        assertEquals(expected, result)
    }
}
