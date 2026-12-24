package com.mindtick.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mindtick.app.R
import com.mindtick.app.ui.components.FloatingPillBottomBar
import com.mindtick.app.ui.components.ReminderEditorInitial
import com.mindtick.app.ui.components.ReminderEditorSheet
import com.mindtick.app.ui.screens.CaptureScreen
import com.mindtick.app.ui.screens.RemindersScreen
import com.mindtick.app.ui.screens.SettingsScreen
import com.mindtick.app.ui.state.MindTickTab
import com.mindtick.app.ui.state.MindTickViewModel
import com.mindtick.app.ui.state.UiMessage

@Composable
fun MindTickApp(viewModel: MindTickViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val captureState by viewModel.captureState.collectAsStateWithLifecycle()
    val allReminders by viewModel.allReminders.collectAsStateWithLifecycle()
    val recentNotes by viewModel.recentNotes.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isWidgetPinned by viewModel.isWidgetPinned.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showNewReminderSheet by remember { mutableStateOf(false) }

    val pendingCount = allReminders.count { !it.isCompleted }

    LaunchedEffect(Unit) {
        viewModel.uiMessages.collect { msg ->
            when (msg) {
                is UiMessage.Info -> {
                    snackbarHostState.showSnackbar(msg.text, duration = SnackbarDuration.Short)
                }
                is UiMessage.DeletedReminder -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Deleted \"${msg.reminder.title.take(28)}\"",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreDeletedReminder(msg.reminder)
                    }
                }
                is UiMessage.SavedToWidget -> {
                    val noun = if (msg.count == 1) "reminder" else "reminders"
                    val result = snackbarHostState.showSnackbar(
                        message = "Saved ${msg.count} $noun",
                        actionLabel = if (msg.showPinHint) "Add Widget" else "View",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        if (msg.showPinHint) {
                            viewModel.requestPinWidget()
                        } else {
                            viewModel.selectTab(MindTickTab.REMINDERS)
                        }
                    }
                }
            }
        }
    }

    val topPadding = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(durationMillis = 190),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding),
                label = "tab_crossfade"
            ) { tab ->
                when (tab) {
                    MindTickTab.CAPTURE -> CaptureScreen(
                        state = captureState,
                        settings = settings,
                        savedReminders = allReminders,
                        recentNotes = recentNotes,
                        onInputChange = { text, isPaste -> viewModel.onInputTextChanged(text, isPaste) },
                        onLoadSample = viewModel::loadSampleNote,
                        onClearInput = viewModel::clearInput,
                        onAnalyzeClick = viewModel::analyzeCurrentText,
                        onToggleDraftSelected = viewModel::toggleDraftSelected,
                        onAddDraft = viewModel::addDraft,
                        onUpdateDraft = viewModel::updateDraft,
                        onDeleteDraft = viewModel::deleteDraft,
                        onMoveDraft = viewModel::moveDraft,
                        onSaveToWidget = viewModel::saveDraftsToWidget,
                        onOpenRemindersTab = { viewModel.selectTab(MindTickTab.REMINDERS) },
                        onOpenSettingsTab = { viewModel.selectTab(MindTickTab.SETTINGS) }
                    )

                    MindTickTab.REMINDERS -> RemindersScreen(
                        allReminders = allReminders,
                        settings = settings,
                        selectedFilter = selectedFilter,
                        isWidgetPinned = isWidgetPinned,
                        onFilterSelected = viewModel::selectFilter,
                        onToggleCompleted = viewModel::toggleReminderCompleted,
                        onToggleInWidget = viewModel::toggleReminderInWidget,
                        onUpdateReminder = viewModel::updateSavedReminder,
                        onDeleteReminder = viewModel::deleteSavedReminder,
                        onClearCompleted = viewModel::clearCompletedReminders,
                        onMoveReminder = viewModel::moveSavedReminder,
                        onPinWidget = { viewModel.requestPinWidget() },
                        onOpenCapture = { viewModel.selectTab(MindTickTab.CAPTURE) }
                    )

                    MindTickTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        geminiKeyHint = viewModel.getGeminiKeyMaskedHint(),
                        openAiKeyHint = viewModel.getOpenAiKeyMaskedHint(),
                        isWidgetPinned = isWidgetPinned,
                        onSelectProvider = viewModel::setAiProvider,
                        onSaveGeminiKey = viewModel::saveGeminiKey,
                        onSaveOpenAiKey = viewModel::saveOpenAiKey,
                        onSaveGeminiModel = viewModel::setGeminiModel,
                        onSaveOpenAiModel = viewModel::setOpenAiModel,
                        onSaveOpenAiBaseUrl = viewModel::setOpenAiBaseUrl,
                        onToggleAutoAnalyze = viewModel::setAutoAnalyze,
                        onSelectThemeMode = viewModel::setThemeMode,
                        onToggleDynamicColor = viewModel::setDynamicColor,
                        onSelectAccentColor = viewModel::setAccentColor,
                        onToggleNotifications = viewModel::setNotificationsEnabled,
                        onToggleShowCompletedWidget = viewModel::setShowCompletedInWidget,
                        onToggleShowDueDatesWidget = viewModel::setShowDueDatesInWidget,
                        onPinWidget = { viewModel.requestPinWidget() },
                        onForceSyncWidget = viewModel::forceSyncWidget,
                        onClearCompleted = viewModel::clearCompletedReminders
                    )
                }
            }

            // Snackbar floated cleanly above the pill bar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 92.dp, start = 16.dp, end = 16.dp)
            )

            // Compact FAB docked above the floating pill nav bar on Reminders screen
            if (selectedTab == MindTickTab.REMINDERS) {
                FloatingActionButton(
                    onClick = { showNewReminderSheet = true },
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 20.dp, bottom = 92.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mt_add),
                        contentDescription = "New reminder",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Floating Pill Bottom Navigation Bar
            FloatingPillBottomBar(
                selectedTab = selectedTab,
                pendingCount = pendingCount,
                onTabSelected = viewModel::selectTab,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            )
        }
    }

    if (showNewReminderSheet) {
        ReminderEditorSheet(
            initial = ReminderEditorInitial(sheetTitle = "New Reminder"),
            onDismiss = { showNewReminderSheet = false },
            onSave = { title, notes, dueAt, dueLabel, priority, showInWidget ->
                viewModel.addSavedReminder(
                    title = title,
                    notes = notes,
                    dueAtMillis = dueAt,
                    dueLabel = dueLabel,
                    priority = priority,
                    showInWidget = showInWidget
                )
                showNewReminderSheet = false
            }
        )
    }
}
