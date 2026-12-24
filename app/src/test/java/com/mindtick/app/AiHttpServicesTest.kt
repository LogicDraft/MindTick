package com.mindtick.app

import com.mindtick.app.data.ai.GeminiReminderService
import com.mindtick.app.data.ai.OpenAiReminderService
import com.mindtick.app.data.model.ExtractionEngine
import com.mindtick.app.data.model.ReminderPriority
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.ZoneId
import java.time.ZonedDateTime

class AiHttpServicesTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun geminiServiceSendsStructuredRequestAndParsesResponse() = runTest {
        val modelJson = """{"summary":"1 urgent task","reminders":[{"title":"Submit report","notes":"Email finance","dueIso":"2026-12-25","dueLabel":"Tomorrow","priority":"HIGH"}]}"""
        val responseBody = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "text": ${kotlinx.serialization.json.JsonPrimitive(modelJson)} }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setBody(responseBody))

        val service = GeminiReminderService(
            client = OkHttpClient(),
            baseUrl = server.url("/").toString().trimEnd('/')
        )
        val result = service.extractReminders(
            text = "Submit report to finance tomorrow urgently",
            apiKey = "test-gemini-key",
            model = "gemini-2.5-flash",
            zoneId = ZoneId.of("UTC"),
            now = ZonedDateTime.of(2026, 12, 24, 9, 0, 0, 0, ZoneId.of("UTC"))
        )

        val recorded = server.takeRequest()
        assertEquals("/v1beta/models/gemini-2.5-flash:generateContent", recorded.path)
        assertEquals("test-gemini-key", recorded.getHeader("x-goog-api-key"))
        assertTrue(recorded.body.readUtf8().contains("application/json"))

        assertEquals(ExtractionEngine.GEMINI, result.engine)
        assertEquals(1, result.drafts.size)
        assertEquals("Submit report", result.drafts[0].title)
        assertEquals(ReminderPriority.HIGH, result.drafts[0].priority)
    }

    @Test
    fun openAiServiceSendsBearerTokenAndParsesResponse() = runTest {
        val modelJson = """{"summary":"1 task","reminders":[{"title":"Call dentist","notes":"","dueIso":null,"dueLabel":null,"priority":"MEDIUM"}]}"""
        val responseBody = """
            {
              "choices": [
                {
                  "message": {
                    "content": ${kotlinx.serialization.json.JsonPrimitive(modelJson)}
                  }
                }
              ]
            }
        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setBody(responseBody))

        val service = OpenAiReminderService(OkHttpClient())
        val result = service.extractReminders(
            text = "Need to call dentist",
            apiKey = "sk-test-123",
            model = "gpt-4o-mini",
            baseUrl = server.url("/v1").toString().trimEnd('/'),
            zoneId = ZoneId.of("UTC")
        )

        val recorded = server.takeRequest()
        assertEquals("/v1/chat/completions", recorded.path)
        assertEquals("Bearer sk-test-123", recorded.getHeader("Authorization"))
        assertEquals(ExtractionEngine.OPENAI, result.engine)
        assertEquals("Call dentist", result.drafts[0].title)
    }

    @Test(expected = IOException::class)
    fun geminiServiceSurfacesApiErrors() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"error":{"message":"API key invalid"}}""")
        )
        val service = GeminiReminderService(
            client = OkHttpClient(),
            baseUrl = server.url("/").toString().trimEnd('/')
        )
        service.extractReminders("Call Bob", "bad-key", "gemini-2.5-flash")
    }
}
