package com.ramitsuri.notificationjournal.core.model.sync

import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import com.ramitsuri.notificationjournal.core.utils.testJson
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class PayloadSerializationTest {

    @Test
    fun testReferenceNotesPayloadSerializationRoundTrip() {
        val now = Instant.parse("2025-01-01T12:00:00Z")
        val note = ReferenceNote(
            id = Uuid.random().toString(),
            topic = "Gift ideas",
            text = "Book for Alice",
            createdAt = now,
            updatedAt = now,
            deleted = false,
            uploaded = true,
        )
        val sender = Sender(id = "device-1", name = "Pixel 8")
        val payload: Payload = Entity.ReferenceNotes(
            data = listOf(note),
            sender = sender,
        )

        val jsonString = testJson.encodeToString(Payload.serializer(), payload)
        assertTrue(jsonString.contains("reference_notes"))

        val deserialized = testJson.decodeFromString(Payload.serializer(), jsonString)
        assertEquals(payload, deserialized)
    }

    @Test
    fun testReferenceNotesAttachSender() {
        val now = Instant.parse("2025-01-01T12:00:00Z")
        val note = ReferenceNote(
            id = Uuid.random().toString(),
            topic = "Playbook",
            text = "Step 1: Pause",
            createdAt = now,
            updatedAt = now,
            deleted = false,
            uploaded = false,
        )
        val initialPayload = Entity.ReferenceNotes(data = listOf(note))
        val newSender = Sender(id = "desktop-1", name = "MacBook Pro")

        val attachedPayload = initialPayload.attachSender(newSender) as Entity.ReferenceNotes
        assertEquals(newSender, attachedPayload.sender)
        assertEquals(initialPayload.data, attachedPayload.data)
    }
}
