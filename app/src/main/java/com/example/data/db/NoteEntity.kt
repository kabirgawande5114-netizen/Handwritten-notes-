package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val summary: String? = null,
    val ocrTranscription: String? = null,
    val canvasDataJson: String,
    val thumbnailBase64: String? = null,
    val paperStyle: String = "RULED",
    val colorTag: Long = 0xFF4F46E5,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
