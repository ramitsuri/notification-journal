package com.ramitsuri.notificationjournal.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ReferenceNoteGroup(
    val topic: String,
    val notes: List<ReferenceNote>,
) {
    companion object {
        fun groupAndSort(notes: List<ReferenceNote>): List<ReferenceNoteGroup> {
            val noteComparator = compareBy<ReferenceNote> { it.createdAt }.thenBy { it.id }
            val topicComparator = compareBy<String> { it.lowercase() }.thenBy { it }

            return notes
                .groupBy { it.topic }
                .map { (topic, topicNotes) ->
                    ReferenceNoteGroup(
                        topic = topic,
                        notes = topicNotes.sortedWith(noteComparator),
                    )
                }
                .sortedWith { g1, g2 -> topicComparator.compare(g1.topic, g2.topic) }
        }
    }
}
