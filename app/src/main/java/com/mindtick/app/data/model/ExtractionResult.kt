package com.mindtick.app.data.model

enum class ExtractionEngine(val displayName: String) {
    GEMINI("Gemini AI"),
    OPENAI("OpenAI"),
    ON_DEVICE("Smart On-Device Parser")
}

data class ExtractionResult(
    val drafts: List<ReminderDraft>,
    val engine: ExtractionEngine,
    val summary: String? = null,
    val warningMessage: String? = null
)
