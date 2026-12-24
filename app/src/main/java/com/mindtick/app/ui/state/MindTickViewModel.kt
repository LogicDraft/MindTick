package com.mindtick.app.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mindtick.app.data.ai.ReminderExtractionCoordinator
import com.mindtick.app.data.local.ReminderEntity
import com.mindtick.app.data.local.SourceNoteEntity
import com.mindtick.app.data.model.AiProvider
import com.mindtick.app.data.model.AppSettings
import com.mindtick.app.data.model.ExtractionEngine
import com.mindtick.app.data.model.ReminderDraft
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.data.model.ThemeMode
import com.mindtick.app.data.prefs.SettingsRepository
import com.mindtick.app.data.repository.ReminderRepository
import com.mindtick.app.widget.WidgetSyncHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MindTickTab(val label: String) {
    CAPTURE("Capture"),
    REMINDERS("Reminders"),
    SETTINGS("Settings")
}

enum class ReminderFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    COMPLETED("Completed"),
    HIGH("High Priority"),
    WIDGET("On Widget")
}

data class CaptureUiState(
    val inputText: String = "",
    val isAnalyzing: Boolean = false,
    val drafts: List<ReminderDraft> = emptyList(),
    val lastEngine: ExtractionEngine? = null,
    val summary: String? = null,
    val warningMessage: String? = null,
    val errorMessage: String? = null,
    val hasAnalyzedOnce: Boolean = false,
    val isSaving: Boolean = false
)

sealed interface UiMessage {
    data class Info(val text: String) : UiMessage
    data class DeletedReminder(val reminder: ReminderEntity) : UiMessage
    data class SavedToWidget(val count: Int, val showPinHint: Boolean) : UiMessage
}

class MindTickViewModel(
    application: Application,
    private val reminderRepository: ReminderRepository,
    private val settingsRepository: SettingsRepository,
    private val extractionCoordinator: ReminderExtractionCoordinator
) : AndroidViewModel(application) {

    private val _selectedTab = MutableStateFlow(MindTickTab.CAPTURE)
    val selectedTab: StateFlow<MindTickTab> = _selectedTab.asStateFlow()

    private val _selectedFilter = MutableStateFlow(ReminderFilter.ALL)
    val selectedFilter: StateFlow<ReminderFilter> = _selectedFilter.asStateFlow()

    private val _captureState = MutableStateFlow(CaptureUiState())
    val captureState: StateFlow<CaptureUiState> = _captureState.asStateFlow()

    private val _isWidgetPinned = MutableStateFlow(WidgetSyncHelper.isWidgetPinned(application))
    val isWidgetPinned: StateFlow<Boolean> = _isWidgetPinned.asStateFlow()

    private val _uiMessages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val uiMessages: SharedFlow<UiMessage> = _uiMessages.asSharedFlow()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    val allReminders: StateFlow<List<ReminderEntity>> = reminderRepository.observeAllReminders().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val recentNotes: StateFlow<List<SourceNoteEntity>> = reminderRepository.observeRecentNotes().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private var autoAnalyzeJob: Job? = null
    private var lastAnalyzedText: String = ""

    fun refreshWidgetPinnedState() {
        _isWidgetPinned.value = WidgetSyncHelper.isWidgetPinned(getApplication())
    }

    fun selectTab(tab: MindTickTab) {
        _selectedTab.value = tab
        if (tab == MindTickTab.REMINDERS || tab == MindTickTab.SETTINGS) {
            refreshWidgetPinnedState()
        }
    }

    fun selectFilter(filter: ReminderFilter) {
        _selectedFilter.value = filter
    }

    fun onInputTextChanged(
        newText: String,
        isPasteAction: Boolean = false,
        triggerImmediateAnalysis: Boolean = false
    ) {
        _captureState.update {
            it.copy(
                inputText = newText,
                errorMessage = null
            )
        }

        autoAnalyzeJob?.cancel()

        val trimmed = newText.trim()
        if (trimmed.isEmpty()) {
            lastAnalyzedText = ""
            _captureState.update {
                it.copy(
                    isAnalyzing = false,
                    drafts = emptyList(),
                    summary = null,
                    warningMessage = null,
                    errorMessage = null,
                    hasAnalyzedOnce = false
                )
            }
            return
        }

        if (triggerImmediateAnalysis) {
            autoAnalyzeJob = viewModelScope.launch {
                delay(180)
                analyzeCurrentText()
            }
            return
        }

        val currentSettings = settings.value
        val minLength = if (isPasteAction) 8 else 16
        if (currentSettings.autoAnalyze && trimmed.length >= minLength && trimmed != lastAnalyzedText) {
            autoAnalyzeJob = viewModelScope.launch {
                delay(if (isPasteAction) 300L else 1300L)
                analyzeCurrentText()
            }
        }
    }

    fun loadSampleNote(sampleText: String) {
        onInputTextChanged(sampleText, triggerImmediateAnalysis = true)
    }

    fun clearInput() {
        autoAnalyzeJob?.cancel()
        lastAnalyzedText = ""
        _captureState.value = CaptureUiState()
    }

    fun analyzeCurrentText() {
        val raw = _captureState.value.inputText.trim()
        if (raw.isEmpty()) {
            _captureState.update {
                it.copy(errorMessage = "Paste or type a note first so MindTick can extract reminders.")
            }
            return
        }

        autoAnalyzeJob?.cancel()
        lastAnalyzedText = raw
        _captureState.update {
            it.copy(
                isAnalyzing = true,
                errorMessage = null,
                warningMessage = null
            )
        }

        viewModelScope.launch {
            runCatching {
                extractionCoordinator.analyze(raw)
            }.onSuccess { result ->
                _captureState.update {
                    it.copy(
                        isAnalyzing = false,
                        drafts = result.drafts,
                        lastEngine = result.engine,
                        summary = result.summary,
                        warningMessage = result.warningMessage,
                        hasAnalyzedOnce = true,
                        errorMessage = if (result.drafts.isEmpty()) {
                            "No actionable reminders found. Try adding clearer tasks or add one manually."
                        } else {
                            null
                        }
                    )
                }
            }.onFailure { error ->
                _captureState.update {
                    it.copy(
                        isAnalyzing = false,
                        hasAnalyzedOnce = true,
                        errorMessage = error.message ?: "Could not analyze the text. Please try again."
                    )
                }
            }
        }
    }

    fun toggleDraftSelected(id: String) {
        _captureState.update { state ->
            state.copy(
                drafts = state.drafts.map { draft ->
                    if (draft.id == id) draft.copy(isSelected = !draft.isSelected) else draft
                }
            )
        }
    }

    fun addDraft(
        title: String,
        notes: String,
        dueAtMillis: Long?,
        dueLabel: String?,
        priority: ReminderPriority,
        showInWidget: Boolean
    ) {
        if (title.isBlank()) return
        val newDraft = ReminderDraft(
            title = title.trim(),
            notes = notes.trim(),
            dueAtMillis = dueAtMillis,
            dueLabel = dueLabel,
            priority = priority,
            isSelected = true,
            showInWidget = showInWidget
        )
        _captureState.update {
            it.copy(
                drafts = it.drafts + newDraft,
                hasAnalyzedOnce = true,
                errorMessage = null
            )
        }
    }

    fun updateDraft(updated: ReminderDraft) {
        _captureState.update { state ->
            state.copy(drafts = state.drafts.map { if (it.id == updated.id) updated else it })
        }
    }

    fun deleteDraft(id: String) {
        _captureState.update { state ->
            state.copy(drafts = state.drafts.filterNot { it.id == id })
        }
    }

    fun moveDraft(fromIndex: Int, toIndex: Int) {
        _captureState.update { state ->
            val list = state.drafts.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
                return@update state
            }
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            state.copy(drafts = list)
        }
    }

    fun saveDraftsToWidget() {
        val state = _captureState.value
        val selected = state.drafts.filter { it.isSelected && it.title.isNotBlank() }
        if (selected.isEmpty() || state.isSaving) {
            _uiMessages.tryEmit(UiMessage.Info("Select at least one reminder to save."))
            return
        }

        _captureState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            runCatching {
                reminderRepository.saveDrafts(
                    drafts = selected,
                    sourceText = state.inputText.takeIf { it.isNotBlank() },
                    engineUsed = state.lastEngine?.displayName
                )
            }.onSuccess { ids ->
                lastAnalyzedText = ""
                _captureState.value = CaptureUiState()
                refreshWidgetPinnedState()
                _uiMessages.tryEmit(
                    UiMessage.SavedToWidget(
                        count = ids.size,
                        showPinHint = !WidgetSyncHelper.isWidgetPinned(getApplication())
                    )
                )
            }.onFailure { err ->
                _captureState.update { it.copy(isSaving = false) }
                _uiMessages.tryEmit(UiMessage.Info(err.message ?: "Failed to save reminders."))
            }
        }
    }

    // Saved Reminder Operations (synced live to Room + Glance Widget)

    fun toggleReminderCompleted(id: Long) {
        viewModelScope.launch {
            reminderRepository.toggleCompleted(id)
        }
    }

    fun toggleReminderInWidget(id: Long, showInWidget: Boolean) {
        viewModelScope.launch {
            reminderRepository.setShowInWidget(id, showInWidget)
            _uiMessages.tryEmit(
                UiMessage.Info(if (showInWidget) "Pinned to home widget" else "Hidden from home widget")
            )
        }
    }

    fun addSavedReminder(
        title: String,
        notes: String,
        dueAtMillis: Long?,
        dueLabel: String?,
        priority: ReminderPriority,
        showInWidget: Boolean
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            reminderRepository.addReminder(
                title = title,
                notes = notes,
                dueAtMillis = dueAtMillis,
                dueLabel = dueLabel,
                priority = priority,
                showInWidget = showInWidget
            )
            _uiMessages.tryEmit(UiMessage.Info("Reminder added & synced"))
        }
    }

    fun updateSavedReminder(entity: ReminderEntity) {
        viewModelScope.launch {
            reminderRepository.updateReminder(entity)
            _uiMessages.tryEmit(UiMessage.Info("Reminder updated"))
        }
    }

    fun deleteSavedReminder(entity: ReminderEntity) {
        viewModelScope.launch {
            reminderRepository.deleteReminder(entity.id)
            _uiMessages.tryEmit(UiMessage.DeletedReminder(entity))
        }
    }

    fun restoreDeletedReminder(entity: ReminderEntity) {
        viewModelScope.launch {
            reminderRepository.restoreReminder(entity)
        }
    }

    fun clearCompletedReminders() {
        viewModelScope.launch {
            val removed = reminderRepository.deleteCompleted()
            if (removed > 0) {
                _uiMessages.tryEmit(UiMessage.Info("Cleared $removed completed reminder${if (removed == 1) "" else "s"}"))
            } else {
                _uiMessages.tryEmit(UiMessage.Info("No completed reminders to clear"))
            }
        }
    }

    fun reorderSavedReminders(orderedIds: List<Long>) {
        viewModelScope.launch {
            reminderRepository.reorder(orderedIds)
        }
    }

    fun moveSavedReminder(currentList: List<ReminderEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in currentList.indices || toIndex !in currentList.indices || fromIndex == toIndex) return
        val mutable = currentList.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)

        // Merge back with any items not currently visible in filtered list
        val all = allReminders.value
        val visibleIdSet = mutable.map { it.id }.toSet()
        val reorderedVisible = mutable.map { it.id }
        val hiddenIds = all.filter { it.id !in visibleIdSet }.map { it.id }
        reorderSavedReminders(reorderedVisible + hiddenIds)
    }

    fun requestPinWidget(): Boolean {
        val supported = WidgetSyncHelper.requestPinWidget(getApplication())
        if (!supported) {
            _uiMessages.tryEmit(
                UiMessage.Info("Long-press your home screen → Widgets → MindTick Checklist")
            )
        }
        return supported
    }

    fun forceSyncWidget() {
        viewModelScope.launch {
            WidgetSyncHelper.syncAllWidgets(getApplication())
            refreshWidgetPinnedState()
            _uiMessages.tryEmit(UiMessage.Info("Home screen widget synced"))
        }
    }

    // Settings mutations

    fun setAiProvider(provider: AiProvider) {
        viewModelScope.launch { settingsRepository.setAiProvider(provider) }
    }

    fun saveGeminiKey(key: String) {
        settingsRepository.saveGeminiApiKey(key)
        _uiMessages.tryEmit(
            UiMessage.Info(if (key.isBlank()) "Gemini API key removed" else "Gemini API key saved securely")
        )
    }

    fun saveOpenAiKey(key: String) {
        settingsRepository.saveOpenAiApiKey(key)
        _uiMessages.tryEmit(
            UiMessage.Info(if (key.isBlank()) "OpenAI API key removed" else "OpenAI API key saved securely")
        )
    }

    fun setGeminiModel(model: String) {
        viewModelScope.launch { settingsRepository.setGeminiModel(model) }
    }

    fun setOpenAiModel(model: String) {
        viewModelScope.launch { settingsRepository.setOpenAiModel(model) }
    }

    fun setOpenAiBaseUrl(baseUrl: String) {
        viewModelScope.launch { settingsRepository.setOpenAiBaseUrl(baseUrl) }
    }

    fun setAutoAnalyze(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoAnalyze(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }

    fun setAccentColor(accent: com.mindtick.app.data.model.AccentColor) {
        viewModelScope.launch { settingsRepository.setAccentColor(accent) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }
    }

    fun setShowCompletedInWidget(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowCompletedInWidget(show)
            WidgetSyncHelper.syncAllWidgets(getApplication())
        }
    }

    fun setShowDueDatesInWidget(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowDueDatesInWidget(show)
            WidgetSyncHelper.syncAllWidgets(getApplication())
        }
    }

    fun getGeminiKeyMaskedHint(): String {
        val key = settingsRepository.getGeminiApiKey()
        return if (key.length > 8) "••••${key.takeLast(4)}" else if (key.isNotBlank()) "Saved" else ""
    }

    fun getOpenAiKeyMaskedHint(): String {
        val key = settingsRepository.getOpenAiApiKey()
        return if (key.length > 8) "••••${key.takeLast(4)}" else if (key.isNotBlank()) "Saved" else ""
    }

    companion object {
        fun factory(
            application: Application,
            reminderRepository: ReminderRepository,
            settingsRepository: SettingsRepository,
            extractionCoordinator: ReminderExtractionCoordinator
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MindTickViewModel(
                    application = application,
                    reminderRepository = reminderRepository,
                    settingsRepository = settingsRepository,
                    extractionCoordinator = extractionCoordinator
                ) as T
            }
        }
    }
}
