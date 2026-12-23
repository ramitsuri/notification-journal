package com.ramitsuri.notificationjournal.core.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
@Entity(tableName = "reference_notes")
data class ReferenceNote(
    @PrimaryKey
    @ColumnInfo(name = "id")
    @SerialName("id")
    val id: String,

    @ColumnInfo(name = "topic")
    @SerialName("topic")
    val topic: String,

    @ColumnInfo(name = "text")
    @SerialName("text")
    val text: String,

    @ColumnInfo(name = "created_at")
    @SerialName("created_at")
    val createdAt: Instant,

    @ColumnInfo(name = "updated_at")
    @SerialName("updated_at")
    val updatedAt: Instant,

    @ColumnInfo(name = "deleted", defaultValue = "0")
    @SerialName("deleted")
    val deleted: Boolean = false,

    @ColumnInfo(name = "uploaded", defaultValue = "0")
    @SerialName("uploaded")
    val uploaded: Boolean = false,
)
