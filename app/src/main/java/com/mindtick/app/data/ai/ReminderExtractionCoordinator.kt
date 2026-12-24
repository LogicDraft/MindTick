package com.mindtick.app.data.ai

import com.mindtick.app.data.model.AiProvider
import com.mindtick.app.data.model.ExtractionResult
import com.mindtick.app.data.prefs.SettingsRepository

class ReminderExtractionCoordinator(
    private val settingsRepository: SettingsRepository,
    private val geminiService: GeminiReminderService = GeminiReminderService(),
    private val openAiService: OpenAiReminderService = OpenAiReminderService()
) {
    suspend fun analyze(text: String): ExtractionResult {
        val settings = settingsRepository.getSnapshot()
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return OnDeviceReminderExtractor.extract("")
        }

        return when (settings.aiProvider) {
            AiProvider.GEMINI -> {
                val apiKey = settingsRepository.getGeminiApiKey()
                if (apiKey.isBlank()) {
                    OnDeviceReminderExtractor.extract(
                        rawText = trimmed,
                        warningMessage = "No Gemini API key set — used smart on-device parser. Add a key in Settings for cloud AI."
                    )
                } else {
                    runCatching {
                        geminiService.extractReminders(
                            text = trimmed,
                            apiKey = apiKey,
                            model = settings.geminiModel
                        )
                    }.getOrElse { error ->
                        OnDeviceReminderExtractor.extract(
                            rawText = trimmed,
                            warningMessage = "Gemini unavailable (${error.message?.take(80) ?: "network error"}). Fell back to on-device parser."
                        )
                    }
                }
            }

            AiProvider.OPENAI -> {
                val apiKey = settingsRepository.getOpenAiApiKey()
                if (apiKey.isBlank()) {
                    OnDeviceReminderExtractor.extract(
                        rawText = trimmed,
                        warningMessage = "No OpenAI API key set — used smart on-device parser. Add a key in Settings for cloud AI."
                    )
                } else {
                    runCatching {
                        openAiService.extractReminders(
                            text = trimmed,
                            apiKey = apiKey,
                            model = settings.openAiModel,
                            baseUrl = settings.openAiBaseUrl
                        )
                    }.getOrElse { error ->
                        OnDeviceReminderExtractor.extract(
                            rawText = trimmed,
                            warningMessage = "OpenAI API unavailable (${error.message?.take(80) ?: "network error"}). Fell back to on-device parser."
                        )
                    }
                }
            }

            AiProvider.ON_DEVICE -> OnDeviceReminderExtractor.extract(trimmed)
        }
    }
}
