package com.mindtick.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
                        message = "Saved ${msg.count} $noun & synced widget",
                        actionLabel = if (msg.showPinHint) "Pin Widget" else "View",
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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == MindTickTab.REMINDERS) {
                ExtendedFloatingActionButton(
                    onClick = { showNewReminderSheet = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("New reminder") },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                MindTickTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {
                            val icon = when (tab) {
                                MindTickTab.CAPTURE -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
                                MindTickTab.REMINDERS -> if (selected) Icons.Rounded.Checklist else Icons.Outlined.Checklist
                                MindTickTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                            }
                            if (tab == MindTickTab.REMINDERS && pendingCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text(if (pendingCount > 99) "99+" else "$pendingCount")
                                        }
                                    }
                                ) {
                                    Icon(icon, contentDescription = tab.label)
                                }
                            } else {
                                Icon(icon, contentDescription = tab.label)
                            }
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(durationMillis = 220),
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
                        onToggleShowCompletedWidget = viewModel::setShowCompletedInWidget,
                        onToggleShowDueDatesWidget = viewModel::setShowDueDatesInWidget,
                        onPinWidget = { viewModel.requestPinWidget() },
                        onForceSyncWidget = viewModel::forceSyncWidget,
                        onClearCompleted = viewModel::clearCompletedReminders
                    )
                }
            }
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
