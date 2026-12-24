package com.mindtick.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatter {
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val dayFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    private val dateYearFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

    fun formatDueBadge(
        dueAtMillis: Long?,
        dueLabel: String?,
        zoneId: ZoneId = ZoneId.systemDefault(),
        now: LocalDateTime = LocalDateTime.now(zoneId)
    ): String? {
        if (dueAtMillis == null) {
            return dueLabel?.takeIf { it.isNotBlank() }
        }
        val dateTime = Instant.ofEpochMilli(dueAtMillis).atZone(zoneId).toLocalDateTime()
        val date = dateTime.toLocalDate()
        val today = now.toLocalDate()
        val hasTime = !(dateTime.hour == 23 && dateTime.minute == 59) &&
            !(dateTime.hour == 0 && dateTime.minute == 0)

        val datePart = when (date) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            today.minusDays(1) -> "Yesterday"
            else -> if (date.year == today.year) date.format(dayFormatter) else date.format(dateYearFormatter)
        }
        return if (hasTime) "$datePart, ${dateTime.format(timeFormatter)}" else datePart
    }

    fun isOverdue(
        dueAtMillis: Long?,
        isCompleted: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (isCompleted || dueAtMillis == null) return false
        return dueAtMillis < nowMillis
    }

    fun isDueToday(
        dueAtMillis: Long?,
        zoneId: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zoneId)
    ): Boolean {
        if (dueAtMillis == null) return false
        return Instant.ofEpochMilli(dueAtMillis).atZone(zoneId).toLocalDate() == today
    }

    fun toLocalDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()

    fun combineDateAndTime(
        dateMillisUtc: Long,
        hour: Int?,
        minute: Int?,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val localDate = Instant.ofEpochMilli(dateMillisUtc).atZone(ZoneId.of("UTC")).toLocalDate()
        val localTime = if (hour != null && minute != null) {
            java.time.LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        } else {
            java.time.LocalTime.of(23, 59)
        }
        return localDate.atTime(localTime).atZone(zoneId).toInstant().toEpochMilli()
    }
}
