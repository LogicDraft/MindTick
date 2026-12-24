package com.mindtick.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mindtick.app.BuildConfig
import com.mindtick.app.data.model.AiProvider
import com.mindtick.app.data.model.AppSettings
import com.mindtick.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "mindtick_settings")

class SettingsRepository(private val context: Context) {
    private val keyStore = SecureKeyStore(context)
    private val keyVersion = MutableStateFlow(0)

    val settingsFlow: Flow<AppSettings> = combine(
        context.settingsDataStore.data,
        keyVersion
    ) { prefs, _ ->
        val geminiKey = getGeminiApiKey()
        val openAiKey = getOpenAiApiKey()
        AppSettings(
            aiProvider = AiProvider.fromName(prefs[Keys.AI_PROVIDER]),
            geminiModel = prefs[Keys.GEMINI_MODEL]?.takeIf { it.isNotBlank() } ?: AiProvider.GEMINI.defaultModel,
            openAiModel = prefs[Keys.OPENAI_MODEL]?.takeIf { it.isNotBlank() } ?: AiProvider.OPENAI.defaultModel,
            openAiBaseUrl = prefs[Keys.OPENAI_BASE_URL]?.takeIf { it.isNotBlank() } ?: AiProvider.OPENAI.defaultBaseUrl,
            autoAnalyze = prefs[Keys.AUTO_ANALYZE] ?: true,
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            accentColor = com.mindtick.app.data.model.AccentColor.fromName(prefs[Keys.ACCENT_COLOR]),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            showCompletedInWidget = prefs[Keys.SHOW_COMPLETED_IN_WIDGET] ?: true,
            showDueDatesInWidget = prefs[Keys.SHOW_DUE_DATES_IN_WIDGET] ?: true,
            hasGeminiKey = geminiKey.isNotBlank(),
            hasOpenAiKey = openAiKey.isNotBlank()
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    fun getGeminiApiKey(): String =
        keyStore.getApiKey(SecureKeyStore.SLOT_GEMINI).ifBlank { BuildConfig.DEFAULT_GEMINI_API_KEY }

    fun getOpenAiApiKey(): String =
        keyStore.getApiKey(SecureKeyStore.SLOT_OPENAI).ifBlank { BuildConfig.DEFAULT_OPENAI_API_KEY }

    fun saveGeminiApiKey(key: String) {
        keyStore.saveApiKey(SecureKeyStore.SLOT_GEMINI, key)
        keyVersion.value += 1
    }

    fun saveOpenAiApiKey(key: String) {
        keyStore.saveApiKey(SecureKeyStore.SLOT_OPENAI, key)
        keyVersion.value += 1
    }

    suspend fun setAiProvider(provider: AiProvider) {
        context.settingsDataStore.edit { it[Keys.AI_PROVIDER] = provider.name }
    }

    suspend fun setGeminiModel(model: String) {
        context.settingsDataStore.edit {
            it[Keys.GEMINI_MODEL] = model.trim().ifBlank { AiProvider.GEMINI.defaultModel }
        }
    }

    suspend fun setOpenAiModel(model: String) {
        context.settingsDataStore.edit {
            it[Keys.OPENAI_MODEL] = model.trim().ifBlank { AiProvider.OPENAI.defaultModel }
        }
    }

    suspend fun setOpenAiBaseUrl(baseUrl: String) {
        context.settingsDataStore.edit {
            it[Keys.OPENAI_BASE_URL] = baseUrl.trim().trimEnd('/').ifBlank { AiProvider.OPENAI.defaultBaseUrl }
        }
    }

    suspend fun setAutoAnalyze(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_ANALYZE] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAccentColor(accent: com.mindtick.app.data.model.AccentColor) {
        context.settingsDataStore.edit { it[Keys.ACCENT_COLOR] = accent.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setShowCompletedInWidget(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_COMPLETED_IN_WIDGET] = show }
    }

    suspend fun setShowDueDatesInWidget(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_DUE_DATES_IN_WIDGET] = show }
    }

    suspend fun hasSeededSampleReminders(): Boolean =
        context.settingsDataStore.data.first()[Keys.HAS_SEEDED_SAMPLES] ?: false

    suspend fun markSampleRemindersSeeded() {
        context.settingsDataStore.edit { it[Keys.HAS_SEEDED_SAMPLES] = true }
    }

    private object Keys {
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val OPENAI_MODEL = stringPreferencesKey("openai_model")
        val OPENAI_BASE_URL = stringPreferencesKey("openai_base_url")
        val AUTO_ANALYZE = booleanPreferencesKey("auto_analyze")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SHOW_COMPLETED_IN_WIDGET = booleanPreferencesKey("show_completed_in_widget")
        val SHOW_DUE_DATES_IN_WIDGET = booleanPreferencesKey("show_due_dates_in_widget")
        val HAS_SEEDED_SAMPLES = booleanPreferencesKey("has_seeded_samples")
    }
}
