package com.mindtick.app

import com.mindtick.app.data.ai.OnDeviceReminderExtractor
import com.mindtick.app.data.model.ExtractionEngine
import com.mindtick.app.data.model.ReminderPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class OnDeviceReminderExtractorTest {
    private val zone = ZoneId.of("UTC")
    private val fixedNow = ZonedDateTime.of(2026, 12, 24, 10, 0, 0, 0, zone)

    @Test
    fun extractsActionItemsAndStripsGreetingsFromWorkMessage() {
        val input = """
            Hey team, hope you're doing well!
            Urgent: please finalize the Q4 slide deck and send it to Sarah by 3:00 PM today.
            Also book the conference room for Friday review, and maybe organize the shared drive when free.
            Thanks everyone!
        """.trimIndent()

        val result = OnDeviceReminderExtractor.extract(input, zone, fixedNow)

        assertEquals(ExtractionEngine.ON_DEVICE, result.engine)
        assertTrue("Expected at least 3 tasks, got: ${result.drafts}", result.drafts.size >= 3)
        assertTrue(result.drafts.none { it.title.contains("hope you're", ignoreCase = true) })
        assertTrue(result.drafts.none { it.title.contains("Thanks", ignoreCase = true) })

        val deckTask = result.drafts.firstOrNull { it.title.contains("slide deck", ignoreCase = true) }
        assertNotNull(deckTask)
        assertEquals(ReminderPriority.HIGH, deckTask!!.priority)

        val driveTask = result.drafts.firstOrNull { it.title.contains("shared drive", ignoreCase = true) }
        assertNotNull(driveTask)
        assertEquals(ReminderPriority.LOW, driveTask!!.priority)
    }

    @Test
    fun parsesWhatsAppChatFormatAndDeduplicates() {
        val input = """
            [10:12 AM] Alex: Buy milk tomorrow
            [10:13 AM] Alex: Remember to buy milk tomorrow
            [10:14 AM] Alex: Call the plumber today
            [10:15 AM] Alex: ok sounds good!
        """.trimIndent()

        val result = OnDeviceReminderExtractor.extract(input, zone, fixedNow)

        assertEquals(2, result.drafts.size)
        assertTrue(result.drafts.any { it.title.contains("milk", ignoreCase = true) })
        assertTrue(result.drafts.any { it.title.contains("plumber", ignoreCase = true) })
    }

    @Test
    fun resolvesRelativeDeadlinesWithoutInventingMissingDates() {
        val input = """
            - Submit tax form by Dec 29 at 8:30 AM
            - Water the balcony plants
        """.trimIndent()

        val result = OnDeviceReminderExtractor.extract(input, zone, fixedNow)

        assertEquals(2, result.drafts.size)
        val tax = result.drafts.first { it.title.contains("tax", ignoreCase = true) }
        assertNotNull(tax.dueAtMillis)
        assertTrue(tax.dueLabel?.contains("Dec 29") == true)

        val plants = result.drafts.first { it.title.contains("plants", ignoreCase = true) }
        assertNull("Should not invent a deadline when none is mentioned", plants.dueAtMillis)
    }

    @Test
    fun returnsEmptyForBlankOrPureGreeting() {
        assertTrue(OnDeviceReminderExtractor.extract("   ", zone, fixedNow).drafts.isEmpty())
        assertTrue(OnDeviceReminderExtractor.extract("Hello!\nThanks!", zone, fixedNow).drafts.isEmpty())
    }
}
