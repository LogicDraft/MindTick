package com.mindtick.app.data.model

enum class ReminderPriority(val label: String, val sortRank: Int) {
    HIGH("High", 0),
    MEDIUM("Medium", 1),
    LOW("Low", 2);

    companion object {
        fun fromString(raw: String?): ReminderPriority {
            return when (raw?.trim()?.uppercase()) {
                "HIGH", "URGENT", "CRITICAL", "P1" -> HIGH
                "LOW", "MINOR", "LATER", "P3" -> LOW
                else -> MEDIUM
            }
        }
    }
}
