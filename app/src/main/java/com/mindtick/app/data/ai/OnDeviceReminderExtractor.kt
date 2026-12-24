package com.mindtick.app.data.ai

import com.mindtick.app.data.model.ExtractionEngine
import com.mindtick.app.data.model.ExtractionResult
import com.mindtick.app.data.model.ReminderDraft
import com.mindtick.app.data.model.ReminderPriority
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/**
 * Smart deterministic semantic extractor used when no cloud AI API key is configured
 * or when the user chooses offline mode. It strips conversational chatter, splits compound
 * actions while keeping shared deadlines, resolves relative dates/times without inventing
 * them, and infers priority from explicit urgency cues.
 */
object OnDeviceReminderExtractor {
    private val greetingOrSignOffPatterns = listOf(
        Regex("^(hi|hey|hello|dear|good morning|good afternoon|good evening|hope you('re| are)|how are you|quick update|just checking|thanks|thank you|best regards|regards|cheers|sincerely|talk soon|sent from my)\\b.*", RegexOption.IGNORE_CASE),
        Regex("^(?:(?:lol|haha|ok|okay|sure|got it|sounds good|sounds great|awesome|great|cool|np|no problem|yup|yep|yes|yeah|alright|noted)[!.,\\s]+)+(?:(?:lol|haha|ok|okay|sure|got it|sounds good|sounds great|awesome|great|cool|np|no problem|yup|yep|yes|yeah|alright|noted)[!.,\\s]*)?$", RegexOption.IGNORE_CASE),
        Regex("^(lol|haha|ok|okay|sure|got it|sounds good|sounds great|awesome|great|cool|np|no problem|yup|yep|yes|yeah|alright|noted)[!.,\\s]*$", RegexOption.IGNORE_CASE)
    )

    private val chatPrefixRegex = Regex("^\\[?\\d{1,2}[/:]\\d{2}(?:[/:]\\d{2,4})?(?:\\s*[ap]m)?\\]?\\s*(?:-\\s*)?(?:[A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?:\\s+)?", RegexOption.IGNORE_CASE)
    private val speakerPrefixRegex = Regex("^[A-Z][a-zA-Z]{1,18}:\\s+")
    private val bulletPrefixRegex = Regex("^\\s*(?:[-*•▪◦‣☐☑✓✔]|\\d+[.)]|\\([a-z0-9]\\))\\s+")

    private val actionLeadVerbs = setOf(
        "buy", "get", "pick", "pickup", "grab", "order", "purchase", "return", "drop",
        "call", "phone", "text", "message", "email", "mail", "reply", "respond", "ping",
        "send", "share", "forward", "submit", "upload", "publish", "post", "deploy",
        "book", "schedule", "reserve", "plan", "arrange", "organize", "set", "move",
        "pay", "renew", "cancel", "refund", "transfer", "deposit", "invoice", "file",
        "finish", "complete", "prepare", "prep", "draft", "write", "edit", "review",
        "check", "verify", "confirm", "update", "fix", "debug", "repair", "clean",
        "wash", "cook", "pack", "bring", "take", "deliver", "collect", "sign", "print",
        "scan", "backup", "install", "download", "remind", "ask", "tell", "follow",
        "meet", "attend", "join", "visit", "go", "walk", "feed", "water", "takeout",
        "study", "read", "practice", "research", "compare", "create", "build", "make",
        "start", "stop", "close", "open", "add", "remove", "delete", "replace", "charge",
        "refill", "change", "reset", "enable", "disable", "register", "apply", "finalize"
    )

    private val leadInStripPatterns = listOf(
        Regex("^(?:also|plus|oh|and|btw|by the way|fyi|ps|p\\.s\\.)[,:\\s]+", RegexOption.IGNORE_CASE),
        Regex("^(?:please|pls|kindly|can you|could you|would you|don'?t forget to|do not forget to|remember to|make sure to|make sure you|be sure to|need to|we need to|i need to|you need to|we should|i should|you should|i have to|we have to|you have to|must|got to|gotta|let'?s|remind me to|todo:?|action item:?|task:?|note:?)\\s+", RegexOption.IGNORE_CASE)
    )

    private val highPriorityRegex = Regex(
        "\\b(urgent|urgently|asap|critical|immediately|emergency|overdue|right now|important|must|crucial|high priority|p1|hard deadline|don'?t forget|do not forget|before noon|today)\\b",
        RegexOption.IGNORE_CASE
    )
    private val lowPriorityRegex = Regex(
        "\\b(maybe|someday|eventually|when free|whenever|if possible|optional|low priority|p3|later|no rush|nice to have|consider|idea)\\b",
        RegexOption.IGNORE_CASE
    )

    private val trailingNoiseRegex = Regex("\\s+(?:if you can|when you get a chance|please|pls|thanks|thank you|thx)[.!,]*$", RegexOption.IGNORE_CASE)

    fun extract(
        rawText: String,
        zoneId: ZoneId = ZoneId.systemDefault(),
        now: ZonedDateTime = ZonedDateTime.now(zoneId),
        warningMessage: String? = null
    ): ExtractionResult {
        val normalized = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()

        if (normalized.isBlank()) {
            return ExtractionResult(
                drafts = emptyList(),
                engine = ExtractionEngine.ON_DEVICE,
                warningMessage = warningMessage
            )
        }

        val lines = normalized.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val candidateClauses = mutableListOf<String>()
        val hadExplicitBullets = lines.count { bulletPrefixRegex.containsMatchIn(it) } >= 2
        val cleanedLines = mutableListOf<String>()

        for (rawLine in lines) {
            var line = rawLine.replace(chatPrefixRegex, "").trim()
            if (speakerPrefixRegex.containsMatchIn(line) && !line.startsWith("TODO:", true) && !line.startsWith("Note:", true)) {
                line = line.replace(speakerPrefixRegex, "").trim()
            }
            if (line.isBlank()) continue
            cleanedLines.add(line)
            if (greetingOrSignOffPatterns.any { it.matches(line) }) continue

            val strippedBullet = line.replace(bulletPrefixRegex, "").trim()
            if (hadExplicitBullets && bulletPrefixRegex.containsMatchIn(rawLine)) {
                candidateClauses.addAll(splitCompoundActions(strippedBullet))
            } else {
                val sentences = splitSentences(strippedBullet)
                for (sentence in sentences) {
                    if (greetingOrSignOffPatterns.any { it.matches(sentence) }) continue
                    candidateClauses.addAll(splitCompoundActions(sentence))
                }
            }
        }

        val drafts = mutableListOf<ReminderDraft>()
        val seenKeys = mutableSetOf<String>()

        for (clause in candidateClauses) {
            val trimmed = clause.trim().trimEnd('.', ';', ',', '!')
            if (trimmed.length < 3) continue
            if (isNonActionableChatter(trimmed)) continue

            val localDue = extractDueInfo(trimmed, now)
            val priority = detectPriority(trimmed, localDue?.first, now)
            val cleanTitle = cleanTaskTitle(trimmed, localDue?.rawMatch)
            if (cleanTitle.length < 3) continue

            val key = cleanTitle.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
            if (!seenKeys.add(key)) continue

            drafts.add(
                ReminderDraft(
                    title = cleanTitle,
                    notes = "",
                    dueAtMillis = localDue?.first,
                    dueLabel = localDue?.label,
                    priority = priority,
                    isSelected = true,
                    showInWidget = true
                )
            )
        }

        // If user entered a single very short direct phrase (e.g. "Passport renewal"), keep it as a single item
        val allChatter = cleanedLines.isEmpty() || cleanedLines.all { line ->
            greetingOrSignOffPatterns.any { it.matches(line) }
        }
        if (drafts.isEmpty() && !allChatter && cleanedLines.size == 1 && normalized.length in 3..100) {
            val single = cleanedLines.first()
            val due = extractDueInfo(single, now)
            val title = cleanTaskTitle(single, due?.rawMatch)
            if (title.length >= 3) {
                drafts.add(
                    ReminderDraft(
                        title = title,
                        dueAtMillis = due?.first,
                        dueLabel = due?.label,
                        priority = detectPriority(single, due?.first, now)
                    )
                )
            }
        }

        val summary = if (drafts.isNotEmpty()) {
            "Extracted ${drafts.size} actionable ${if (drafts.size == 1) "reminder" else "reminders"}"
        } else {
            null
        }

        return ExtractionResult(
            drafts = drafts,
            engine = ExtractionEngine.ON_DEVICE,
            summary = summary,
            warningMessage = warningMessage
        )
    }

    private fun splitSentences(text: String): List<String> {
        return text.split(Regex("(?<=[.!?])\\s+|;\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    private fun splitCompoundActions(sentence: String): List<String> {
        val sharedDue = extractTrailingDeadline(sentence)
        val body = if (sharedDue != null) sentence.removeSuffix(sharedDue).trim().trimEnd(',', ';') else sentence

        val parts = body.split(Regex(",\\s+(?:and\\s+|then\\s+)?|\\s+and\\s+(?:also\\s+|then\\s+)?|\\s+then\\s+|\\s+also\\s+", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (parts.size <= 1) return listOf(sentence)

        // Only split when at least two parts look like independent actions (start with verbs or imperative cues)
        val actionLikeCount = parts.count { startsWithActionOrCue(it) }
        if (actionLikeCount < 2) {
            return listOf(sentence)
        }

        return parts.map { part ->
            if (sharedDue != null && extractDueInfo(part, ZonedDateTime.now()) == null) {
                "$part $sharedDue"
            } else {
                part
            }
        }
    }

    private fun startsWithActionOrCue(text: String): Boolean {
        val cleaned = stripLeadIns(text).lowercase()
        val firstWord = cleaned.split(Regex("\\s+")).firstOrNull()?.replace(Regex("[^a-z]"), "") ?: return false
        return firstWord in actionLeadVerbs
    }

    private fun clauseHasActionVerb(text: String): Boolean {
        val words = text.lowercase().split(Regex("\\s+")).map { it.replace(Regex("[^a-z]"), "") }
        return words.any { it in actionLeadVerbs }
    }

    private fun isSingleTopicDate(text: String): Boolean {
        val dateMentions = Regex("\\b(today|tomorrow|tonight|monday|tuesday|wednesday|thursday|friday|saturday|sunday|jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)\\b", RegexOption.IGNORE_CASE)
            .findAll(text)
            .count()
        return dateMentions == 1
    }

    private fun extractTrailingDeadline(sentence: String): String? {
        val regex = Regex(
            "(?:\\b(?:by|before|on|until|at|this|next)\\s+)?(?:today|tomorrow|tonight|eod|end of day|(?:next\\s+|this\\s+)?(?:monday|tuesday|wednesday|thursday|friday|saturday|sunday)|\\d{1,2}:\\d{2}\\s*(?:am|pm)?|\\d{1,2}\\s*(?:am|pm))(?:\\s+(?:at|by)\\s+\\d{1,2}(?::\\d{2})?\\s*(?:am|pm)?)?\\s*[.!]?$",
            RegexOption.IGNORE_CASE
        )
        val match = regex.find(sentence) ?: return null
        val start = match.range.first
        return if (start > 8) match.value.trim().trimEnd('.', '!') else null
    }

    private fun stripLeadIns(raw: String): String {
        var result = raw.trim()
        var changed: Boolean
        var guard = 0
        do {
            changed = false
            for (pattern in leadInStripPatterns) {
                val updated = result.replace(pattern, "").trim()
                if (updated != result && updated.isNotBlank()) {
                    result = updated
                    changed = true
                }
            }
            guard++
        } while (changed && guard < 5)
        return result
    }

    private fun isNonActionableChatter(text: String): Boolean {
        val lower = text.lowercase()
        if (lower.startsWith("fyi ") && !clauseHasActionVerb(text)) return true
        if (lower.endsWith("?") && !Regex("^(can you|could you|would you|will you)\\b").containsMatchIn(lower)) {
            return true
        }
        val words = lower.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size >= 4 &&
            !clauseHasActionVerb(text) &&
            !Regex("\\b(need to|must|should|remember|don'?t forget|todo|deadline|due|appointment|meeting|flight|bill|rent|exam|submission)\\b").containsMatchIn(lower)
        ) {
            // Pure descriptive sentence without action cue
            return true
        }
        return false
    }

    private fun cleanTaskTitle(raw: String, rawDateMatch: String?): String {
        var title = stripLeadIns(raw)
        title = title.replace(trailingNoiseRegex, "").trim()
        if (!rawDateMatch.isNullOrBlank()) {
            // Trim redundant trailing date phrases like "by tomorrow at 5pm" to keep points crisp
            val esc = Regex.escape(rawDateMatch.trim())
            val trailingDate = Regex("(?:\\s+(?:by|on|before|due|until|for|at))?\\s*$esc\\s*$", RegexOption.IGNORE_CASE)
            val withoutDate = title.replace(trailingDate, "").trim().trimEnd(',', '-', ':')
            if (withoutDate.split(Regex("\\s+")).size >= 2) {
                title = withoutDate
            }
        }
        title = title.replace(Regex("\\s+"), " ").trim().trimEnd('.', ',', ';', ':')
        return title.replaceFirstChar { it.uppercase() }
    }

    private fun detectPriority(text: String, dueAtMillis: Long?, now: ZonedDateTime): ReminderPriority {
        if (highPriorityRegex.containsMatchIn(text)) return ReminderPriority.HIGH
        if (lowPriorityRegex.containsMatchIn(text)) return ReminderPriority.LOW
        if (dueAtMillis != null) {
            val dueDate = java.time.Instant.ofEpochMilli(dueAtMillis).atZone(now.zone).toLocalDate()
            if (!dueDate.isAfter(now.toLocalDate())) return ReminderPriority.HIGH
            if (!dueDate.isAfter(now.toLocalDate().plusDays(2))) return ReminderPriority.MEDIUM
        }
        return ReminderPriority.MEDIUM
    }

    private data class DueInfo(val first: Long, val label: String, val rawMatch: String)

    private fun extractDueInfo(text: String, now: ZonedDateTime): DueInfo? {
        val lower = text.lowercase()
        val timeInfo = extractTime(lower)
        var targetDate: LocalDate? = null
        var rawDateSpan: String? = null
        var explicitTime = timeInfo?.first

        // Check relative day expressions
        val tomorrowMatch = Regex("\\btomorrow\\b", RegexOption.IGNORE_CASE).find(text)
        val todayMatch = Regex("\\b(today|eod|end of day|this evening|tonight)\\b", RegexOption.IGNORE_CASE).find(text)
        val inHoursMatch = Regex("\\bin\\s+(\\d{1,2})\\s*(?:hours?|hrs?)\\b", RegexOption.IGNORE_CASE).find(text)
        val inDaysMatch = Regex("\\bin\\s+(\\d{1,2})\\s*days?\\b", RegexOption.IGNORE_CASE).find(text)
        val weekdayMatch = Regex("\\b(next\\s+|this\\s+)?(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b", RegexOption.IGNORE_CASE).find(text)
        val monthDayMatch = Regex(
            "\\b(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\\s+(\\d{1,2})(?:st|nd|rd|th)?(?:,?\\s*(\\d{4}))?\\b",
            RegexOption.IGNORE_CASE
        ).find(text)
        val numericDateMatch = Regex("\\b(\\d{1,2})/(\\d{1,2})(?:/(\\d{2,4}))?\\b").find(text)

        when {
            inHoursMatch != null -> {
                val hours = inHoursMatch.groupValues[1].toLongOrNull() ?: return null
                val target = now.plusHours(hours)
                val label = "Today, ${target.toLocalTime().format(DateTimeFormatter.ofPattern("h:mm a"))}"
                return DueInfo(target.toInstant().toEpochMilli(), label, inHoursMatch.value)
            }
            inDaysMatch != null -> {
                val days = inDaysMatch.groupValues[1].toLongOrNull() ?: return null
                targetDate = now.toLocalDate().plusDays(days)
                rawDateSpan = inDaysMatch.value
            }
            tomorrowMatch != null -> {
                targetDate = now.toLocalDate().plusDays(1)
                rawDateSpan = tomorrowMatch.value
            }
            todayMatch != null -> {
                targetDate = now.toLocalDate()
                rawDateSpan = todayMatch.value
                if (explicitTime == null) {
                    explicitTime = when {
                        todayMatch.value.contains("tonight", true) -> LocalTime.of(20, 0)
                        todayMatch.value.contains("evening", true) -> LocalTime.of(18, 0)
                        todayMatch.value.contains("eod", true) || todayMatch.value.contains("end of day", true) -> LocalTime.of(17, 0)
                        else -> null
                    }
                }
            }
            weekdayMatch != null -> {
                val qualifier = weekdayMatch.groupValues[1].trim().lowercase()
                val day = parseDayOfWeek(weekdayMatch.groupValues[2])
                if (day != null) {
                    val base = now.toLocalDate()
                    targetDate = if (qualifier == "next") {
                        base.with(TemporalAdjusters.next(day))
                    } else {
                        val candidate = base.with(TemporalAdjusters.nextOrSame(day))
                        if (candidate == base && qualifier.isEmpty()) base.plusWeeks(1) else candidate
                    }
                    rawDateSpan = weekdayMatch.value
                }
            }
            monthDayMatch != null -> {
                val month = parseMonth(monthDayMatch.groupValues[1])
                val day = monthDayMatch.groupValues[2].toIntOrNull()
                val explicitYear = monthDayMatch.groupValues[3].toIntOrNull()
                if (month != null && day != null && day in 1..31) {
                    val year = explicitYear ?: now.year
                    targetDate = runCatching { LocalDate.of(year, month, day) }.getOrNull()?.let {
                        if (explicitYear == null && it.isBefore(now.toLocalDate())) it.plusYears(1) else it
                    }
                    rawDateSpan = monthDayMatch.value
                }
            }
            numericDateMatch != null -> {
                val p1 = numericDateMatch.groupValues[1].toIntOrNull() ?: return null
                val p2 = numericDateMatch.groupValues[2].toIntOrNull() ?: return null
                val p3 = numericDateMatch.groupValues[3].toIntOrNull()
                val year = when {
                    p3 == null -> now.year
                    p3 < 100 -> 2000 + p3
                    else -> p3
                }
                // Disambiguate DD/MM vs MM/DD gracefully
                val (day, month) = if (p1 > 12 && p2 in 1..12) p1 to p2 else p2 to p1
                targetDate = runCatching { LocalDate.of(year, month, day) }.getOrNull()
                rawDateSpan = numericDateMatch.value
            }
            timeInfo != null -> {
                val candidate = now.toLocalDate().atTime(timeInfo.first).atZone(now.zone)
                targetDate = if (candidate.isBefore(now)) now.toLocalDate().plusDays(1) else now.toLocalDate()
                rawDateSpan = timeInfo.second
            }
        }

        val finalDate = targetDate ?: return null
        val finalTime = explicitTime ?: LocalTime.of(23, 59)
        val epochMillis = finalDate.atTime(finalTime).atZone(now.zone).toInstant().toEpochMilli()

        val dayLabel = when (finalDate) {
            now.toLocalDate() -> "Today"
            now.toLocalDate().plusDays(1) -> "Tomorrow"
            else -> finalDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        }
        val label = if (explicitTime != null) {
            "$dayLabel, ${explicitTime.format(DateTimeFormatter.ofPattern("h:mm a"))}"
        } else {
            dayLabel
        }

        val combinedRaw = buildString {
            append(rawDateSpan.orEmpty())
            if (timeInfo != null && rawDateSpan != timeInfo.second) {
                if (isNotEmpty()) append(" ")
                append(timeInfo.second)
            }
        }.trim()

        return DueInfo(epochMillis, label, combinedRaw.ifBlank { label })
    }

    private fun extractTime(lower: String): Pair<LocalTime, String>? {
        Regex("\\b(by|at|before)?\\s*(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)\\b", RegexOption.IGNORE_CASE)
            .find(lower)?.let { match ->
                var hour = match.groupValues[2].toIntOrNull() ?: return@let
                val minute = match.groupValues[3].toIntOrNull() ?: 0
                val amPm = match.groupValues[4].lowercase()
                if (hour !in 1..12 || minute !in 0..59) return@let
                if (amPm == "pm" && hour != 12) hour += 12
                if (amPm == "am" && hour == 12) hour = 0
                return LocalTime.of(hour, minute) to match.value.trim()
            }

        Regex("\\b(?:at|by|before)\\s+([01]?\\d|2[0-3]):([0-5]\\d)\\b", RegexOption.IGNORE_CASE)
            .find(lower)?.let { match ->
                val hour = match.groupValues[1].toIntOrNull() ?: return@let
                val minute = match.groupValues[2].toIntOrNull() ?: return@let
                return LocalTime.of(hour, minute) to match.value.trim()
            }

        if (Regex("\\bnoon\\b").containsMatchIn(lower)) {
            return LocalTime.of(12, 0) to "noon"
        }
        return null
    }

    private fun parseDayOfWeek(raw: String): DayOfWeek? = when (raw.lowercase()) {
        "monday" -> DayOfWeek.MONDAY
        "tuesday" -> DayOfWeek.TUESDAY
        "wednesday" -> DayOfWeek.WEDNESDAY
        "thursday" -> DayOfWeek.THURSDAY
        "friday" -> DayOfWeek.FRIDAY
        "saturday" -> DayOfWeek.SATURDAY
        "sunday" -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun parseMonth(raw: String): Month? = when (raw.lowercase().take(3)) {
        "jan" -> Month.JANUARY
        "feb" -> Month.FEBRUARY
        "mar" -> Month.MARCH
        "apr" -> Month.APRIL
        "may" -> Month.MAY
        "jun" -> Month.JUNE
        "jul" -> Month.JULY
        "aug" -> Month.AUGUST
        "sep" -> Month.SEPTEMBER
        "oct" -> Month.OCTOBER
        "nov" -> Month.NOVEMBER
        "dec" -> Month.DECEMBER
        else -> null
    }
}
