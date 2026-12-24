package com.mindtick.app

import com.mindtick.app.data.ai.AiPromptBuilder
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AiPromptBuilderTest {
    @Test
    fun includesCurrentDateTimezoneAndAntiHallucinationRules() {
        val now = ZonedDateTime.of(2026, 12, 24, 14, 30, 0, 0, ZoneId.of("Asia/Kolkata"))
        val prompt = AiPromptBuilder.buildSystemPrompt(now)

        assertTrue(prompt.contains("2026-12-24"))
        assertTrue(prompt.contains("Asia/Kolkata"))
        assertTrue(prompt.contains("14:30"))
        assertTrue(prompt.contains("Never invent"))
        assertTrue(prompt.contains("HIGH|MEDIUM|LOW"))
    }
}
