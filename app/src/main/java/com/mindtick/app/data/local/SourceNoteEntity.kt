package com.mindtick.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "source_notes")
data class SourceNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val rawText: String,
    val engineUsed: String,
    val extractedCount: Int,
    val createdAtMillis: Long = System.currentTimeMillis()
)
