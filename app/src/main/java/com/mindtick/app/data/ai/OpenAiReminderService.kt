package com.mindtick.app.data.ai

import com.mindtick.app.data.model.ExtractionEngine
import com.mindtick.app.data.model.ExtractionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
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

class OpenAiReminderService(
    private val client: OkHttpClient = GeminiReminderService.defaultHttpClient()
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun extractReminders(
        text: String,
        apiKey: String,
        model: String,
        baseUrl: String,
        zoneId: ZoneId = ZoneId.systemDefault(),
        now: ZonedDateTime = ZonedDateTime.now(zoneId)
    ): ExtractionResult = withContext(Dispatchers.IO) {
        val systemPrompt = AiPromptBuilder.buildSystemPrompt(now)
        val userPrompt = AiPromptBuilder.buildUserPrompt(text)

        val payload = buildJsonObject {
            put("model", model.trim())
            put("temperature", 0.1)
            putJsonObject("response_format") {
                put("type", "json_object")
            }
            putJsonArray("messages") {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                })
            }
        }

        val cleanBase = baseUrl.trim().trimEnd('/')
        val endpoint = if (cleanBase.endsWith("/chat/completions")) {
            cleanBase
        } else {
            "$cleanBase/chat/completions"
        }

        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer ${apiKey.trim()}")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = extractErrorMessage(bodyString) ?: "HTTP ${response.code}"
                throw IOException("AI API error: $message")
            }

            val root = json.parseToJsonElement(bodyString).jsonObject
            val content = root["choices"]
                ?.jsonArray
                ?.firstOrNull()
                ?.jsonObject
                ?.get("message")
                ?.jsonObject
                ?.get("content")
                ?.jsonPrimitive
                ?.contentOrNull
                ?.takeIf { it.isNotBlank() }
                ?: throw IOException("AI endpoint returned an empty message.")

            val (drafts, summary) = AiResponseParser.parse(content, zoneId)
            ExtractionResult(
                drafts = drafts,
                engine = ExtractionEngine.OPENAI,
                summary = summary
            )
        }
    }

    private fun extractErrorMessage(body: String): String? {
        return runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            (root["error"] as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
