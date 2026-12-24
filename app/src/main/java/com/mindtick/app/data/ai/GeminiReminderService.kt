package com.mindtick.app.data.ai

import com.mindtick.app.data.model.ExtractionEngine
import com.mindtick.app.data.model.ExtractionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class GeminiReminderService(
    private val client: OkHttpClient = defaultHttpClient(),
    private val baseUrl: String = "https://generativelanguage.googleapis.com"
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun extractReminders(
        text: String,
        apiKey: String,
        model: String,
        zoneId: ZoneId = ZoneId.systemDefault(),
        now: ZonedDateTime = ZonedDateTime.now(zoneId)
    ): ExtractionResult = withContext(Dispatchers.IO) {
        val systemPrompt = AiPromptBuilder.buildSystemPrompt(now)
        val userPrompt = AiPromptBuilder.buildUserPrompt(text)

        val requestPayload = buildJsonObject {
            putJsonObject("systemInstruction") {
                putJsonArray("parts") {
                    add(buildJsonObject { put("text", systemPrompt) })
                }
            }
            putJsonArray("contents") {
                add(buildJsonObject {
                    put("role", "user")
                    putJsonArray("parts") {
                        add(buildJsonObject { put("text", userPrompt) })
                    }
                })
            }
            putJsonObject("generationConfig") {
                put("temperature", 0.1)
                put("responseMimeType", "application/json")
            }
        }

        val endpoint = "${baseUrl.trimEnd('/')}/v1beta/models/${model.trim()}:generateContent"
        val request = Request.Builder()
            .url(endpoint)
            .addHeader("x-goog-api-key", apiKey.trim())
            .addHeader("Content-Type", "application/json")
            .post(requestPayload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = extractErrorMessage(bodyString) ?: "HTTP ${response.code}"
                throw IOException("Gemini API error: $message")
            }

            val root = json.parseToJsonElement(bodyString).jsonObject
            val candidateText = root["candidates"]
                ?.jsonArray
                ?.firstOrNull()
                ?.jsonObject
                ?.get("content")
                ?.jsonObject
                ?.get("parts")
                ?.jsonArray
                ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                ?.joinToString("\n")
                ?.takeIf { it.isNotBlank() }
                ?: throw IOException("Gemini returned an empty response.")

            val (drafts, summary) = AiResponseParser.parse(candidateText, zoneId)
            ExtractionResult(
                drafts = drafts,
                engine = ExtractionEngine.GEMINI,
                summary = summary
            )
        }
    }

    private fun extractErrorMessage(body: String): String? {
        return runCatching {
            val element: JsonObject = json.parseToJsonElement(body).jsonObject
            val errObj = element["error"] as? JsonObject
            errObj?.get("message")?.jsonPrimitive?.contentOrNull
                ?: (element["error"] as? JsonArray)?.firstOrNull()?.toString()
        }.getOrNull()
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectionPool(okhttp3.ConnectionPool(2, 30, TimeUnit.SECONDS))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }
}
