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

        fun formatForExport(notes: List<ReferenceNote>): String {
            val activeNotes = notes.filter { !it.deleted }
            val groups = groupAndSort(activeNotes)
            val builder = StringBuilder("# Reference Notes\n")
            if (groups.isEmpty()) {
                return builder.toString()
            }
            for (group in groups) {
                builder.append("## ").append(group.topic).append("\n")
                for (note in group.notes) {
                    val normalizedText = note.text
                        .replace("\r\n", "\n")
                        .replace("\r", "\n")
                    val lines = normalizedText.split("\n")
                    lines.forEachIndexed { index, line ->
                        if (index == 0) {
                            builder.append("- ").append(line).append("\n")
                        } else {
                            if (line.isEmpty()) {
                                builder.append("\n")
                            } else {
                                builder.append("  ").append(line).append("\n")
                            }
                        }
                    }
                }
            }
            return builder.toString()
        }
    }
}
