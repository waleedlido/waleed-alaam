package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val filePath: String,
    val durationSeconds: Long,
    val timestamp: Long,
    val sizeBytes: Long,
    val isFavorite: Boolean = false,
    val type: String, // "VOICE" or "CALL"
    val contactName: String? = null,
    val language: String? = "ar",
    val transcription: String? = null,
    val audioQuality: String = "Standard", // "Low", "Standard", "High"
    val folderTag: String? = null // "عام", "اجتماع", "مكالمة", "محاضرة", "هام"
)
