package com.mindtick.app.data.model

enum class AiProvider(val displayName: String, val defaultModel: String, val defaultBaseUrl: String) {
    GEMINI(
        displayName = "Google Gemini",
        defaultModel = "gemini-2.5-flash",
        defaultBaseUrl = "https://generativelanguage.googleapis.com"
    ),
    OPENAI(
        displayName = "OpenAI / Compatible",
        defaultModel = "gpt-4o-mini",
        defaultBaseUrl = "https://api.openai.com/v1"
    ),
    ON_DEVICE(
        displayName = "On-Device Parser",
        defaultModel = "local-semantic-v1",
        defaultBaseUrl = ""
    );

    companion object {
        fun fromName(raw: String?): AiProvider =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GEMINI
    }
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

data class AppSettings(
    val aiProvider: AiProvider = AiProvider.GEMINI,
    val geminiModel: String = AiProvider.GEMINI.defaultModel,
    val openAiModel: String = AiProvider.OPENAI.defaultModel,
    val openAiBaseUrl: String = AiProvider.OPENAI.defaultBaseUrl,
    val autoAnalyze: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val showCompletedInWidget: Boolean = true,
    val showDueDatesInWidget: Boolean = true,
    val hasGeminiKey: Boolean = false,
    val hasOpenAiKey: Boolean = false
)
