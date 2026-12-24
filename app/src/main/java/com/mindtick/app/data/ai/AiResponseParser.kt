package com.mindtick.app.data.ai

import com.mindtick.app.data.model.ReminderDraft
import com.mindtick.app.data.model.ReminderPriority
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Serializable
data class AiReminderPayload(
    val summary: String? = null,
    val reminders: List<AiReminderItem> = emptyList()
)

@Serializable
data class AiReminderItem(
    val title: String = "",
    val notes: String = "",
    val dueIso: String? = null,
    val dueLabel: String? = null,
    val priority: String? = null
)

object AiResponseParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parse(
        rawModelText: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<List<ReminderDraft>, String?> {
        val cleaned = extractJsonObject(rawModelText)
            ?: throw IllegalArgumentException("AI response did not contain valid JSON.")

        val payload = json.decodeFromString(AiReminderPayload.serializer(), cleaned)
        val seen = mutableSetOf<String>()

        val drafts = payload.reminders.mapNotNull { item ->
            val title = item.title
                .replace(Regex("^[-*•\\d.)\\s]+"), "")
                .trim()
            if (title.length < 2) return@mapNotNull null

            val normalizedKey = title.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
            if (!seen.add(normalizedKey)) return@mapNotNull null

            val dueMillis = parseIsoToEpochMillis(item.dueIso, zoneId)
            val dueLabel = item.dueLabel?.trim()?.takeIf { it.isNotEmpty() && it.lowercase() != "null" }

            ReminderDraft(
                title = title.replaceFirstChar { it.uppercase() },
                notes = item.notes.trim(),
                dueAtMillis = dueMillis,
                dueLabel = dueLabel,
                priority = ReminderPriority.fromString(item.priority),
                isSelected = true,
                showInWidget = true
            )
        }

        val summary = payload.summary?.trim()?.takeIf { it.isNotEmpty() && it.lowercase() != "null" }
        return drafts to summary
    }

    internal fun extractJsonObject(raw: String): String? {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start == -1 || end <= start) return null
        return trimmed.substring(start, end + 1)
    }

    internal fun parseIsoToEpochMillis(rawIso: String?, zoneId: ZoneId): Long? {
        val iso = rawIso?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            ?: return null

        return runCatching {
            OffsetDateTime.parse(iso).toInstant().toEpochMilli()
        }.recoverCatching {
            LocalDateTime.parse(iso, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                .atZone(zoneId).toInstant().toEpochMilli()
        }.recoverCatching {
            val cleaned = iso.replace(" ", "T")
            LocalDateTime.parse(cleaned, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                .atZone(zoneId).toInstant().toEpochMilli()
        }.recoverCatching {
            LocalDate.parse(iso, DateTimeFormatter.ISO_LOCAL_DATE)
                .atTime(LocalTime.of(23, 59))
                .atZone(zoneId).toInstant().toEpochMilli()
        }.getOrNull()
    }
}
