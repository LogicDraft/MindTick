package com.mindtick.app.data.model

import java.util.UUID

data class ReminderDraft(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val dueAtMillis: Long? = null,
    val dueLabel: String? = null,
    val priority: ReminderPriority = ReminderPriority.MEDIUM,
    val isSelected: Boolean = true,
    val showInWidget: Boolean = true
)
