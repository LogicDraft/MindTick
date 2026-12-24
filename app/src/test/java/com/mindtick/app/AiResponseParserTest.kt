package com.mindtick.app

import com.mindtick.app.data.ai.AiResponseParser
import com.mindtick.app.data.model.ReminderPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class AiResponseParserTest {
    private val zone = ZoneId.of("UTC")

    @Test
    fun parsesFencedJsonAndNormalizesFields() {
        val raw = """
            ```json
            {
              "summary": "Three errands extracted",
              "reminders": [
                {
                  "title": "- Send Q4 deck to Sarah",
                  "notes": "Include updated revenue chart",
                  "dueIso": "2026-12-24T17:00",
                  "dueLabel": "Today, 5:00 PM",
                  "priority": "URGENT"
                },
                {
                  "title": "Send Q4 deck to Sarah",
                  "notes": "Duplicate",
                  "dueIso": null,
                  "dueLabel": null,
                  "priority": "LOW"
                },
                {
                  "title": "buy coffee beans",
                  "notes": "",
                  "dueIso": "2026-12-26",
                  "dueLabel": "Sat, Dec 26",
                  "priority": "low"
                }
              ]
            }
            ```
        """.trimIndent()

        val (drafts, summary) = AiResponseParser.parse(raw, zone)

        assertEquals("Three errands extracted", summary)
        assertEquals(2, drafts.size)
        assertEquals("Send Q4 deck to Sarah", drafts[0].title)
        assertEquals(ReminderPriority.HIGH, drafts[0].priority)
        assertNotNull(drafts[0].dueAtMillis)
        assertEquals("Today, 5:00 PM", drafts[0].dueLabel)

        assertEquals("Buy coffee beans", drafts[1].title)
        assertEquals(ReminderPriority.LOW, drafts[1].priority)
        assertNotNull(drafts[1].dueAtMillis)
    }

    @Test
    fun handlesNullDueDateSafely() {
        val raw = """{"summary": null, "reminders": [{"title": "Clean desk", "dueIso": null, "dueLabel": null, "priority": "MEDIUM"}]}"""
        val (drafts, summary) = AiResponseParser.parse(raw, zone)

        assertNull(summary)
        assertEquals(1, drafts.size)
        assertNull(drafts[0].dueAtMillis)
        assertNull(drafts[0].dueLabel)
    }

    @Test(expected = IllegalArgumentException::class)
    fun throwsOnNonJsonResponse() {
        AiResponseParser.parse("Sorry, I cannot help with that.", zone)
    }

    @Test
    fun stripsLeadingBulletCharacters() {
        val raw = """{"reminders": [{"title": "• 1. Pay internet bill", "priority": "HIGH"}]}"""
        val (drafts, _) = AiResponseParser.parse(raw, zone)
        assertTrue(drafts.first().title.startsWith("Pay"))
    }
}
