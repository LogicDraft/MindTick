package com.mindtick.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mindtick.app.data.model.ReminderPriority

@Entity(
    tableName = "reminders",
    indices = [
        Index(value = ["isCompleted", "sortOrder"]),
        Index(value = ["showInWidget"]),
        Index(value = ["sourceNoteId"])
    ]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val dueAtMillis: Long? = null,
    val dueLabel: String? = null,
    val priority: ReminderPriority = ReminderPriority.MEDIUM,
    val isCompleted: Boolean = false,
    val showInWidget: Boolean = true,
    val sortOrder: Int = 0,
    val sourceNoteId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null
)
