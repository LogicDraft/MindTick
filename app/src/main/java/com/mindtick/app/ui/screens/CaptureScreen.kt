package com.mindtick.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindtick.app.R
import com.mindtick.app.data.local.ReminderEntity
import com.mindtick.app.data.local.SourceNoteEntity
import com.mindtick.app.data.model.AiProvider
import com.mindtick.app.data.model.AppSettings
import com.mindtick.app.data.model.ExtractionEngine
import com.mindtick.app.data.model.ReminderDraft
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.ui.components.AiAnalyzingCard
import com.mindtick.app.ui.components.ReminderEditorInitial
import com.mindtick.app.ui.components.ReminderEditorSheet
import com.mindtick.app.ui.components.ReminderItemCard
import com.mindtick.app.ui.state.CaptureUiState

private data class SampleNote(val label: String, val text: String)

private val SAMPLE_NOTES = listOf(
    SampleNote(
        "Work sync",
        "Hey team, quick update before tomorrow! Urgent: please finalize the Q4 slide deck and send it to Sarah by 3:00 PM today. Also book the conference room for Friday morning review, and remember to update the budget sheet next Monday."
    ),
    SampleNote(
        "Errands",
        "Pick up milk, eggs, and coffee beans on the way home tonight. Don't forget to pay the electricity bill tomorrow, call the plumber about the kitchen sink, and maybe check out running shoes when free."
    ),
    SampleNote(
        "Travel prep",
        "Flight leaves Dec 29 at 8:30 AM! Must complete online check-in tomorrow evening, pack passport and charger, water the plants before leaving, and schedule an airport cab."
    )
)

@Composable
fun CaptureScreen(
    state: CaptureUiState,
    settings: AppSettings,
    savedReminders: List<ReminderEntity>,
    recentNotes: List<SourceNoteEntity>,
    onInputChange: (String, Boolean) -> Unit,
    onLoadSample: (String) -> Unit,
    onClearInput: () -> Unit,
    onAnalyzeClick: () -> Unit,
    onToggleDraftSelected: (String) -> Unit,
    onAddDraft: (String, String, Long?, String?, ReminderPriority, Boolean) -> Unit,
    onUpdateDraft: (ReminderDraft) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onMoveDraft: (Int, Int) -> Unit,
    onSaveToWidget: () -> Unit,
    onOpenRemindersTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var editingDraft by remember { mutableStateOf<ReminderDraft?>(null) }
    var showAddDraftSheet by remember { mutableStateOf(false) }
    var reorderMode by remember { mutableStateOf(false) }
    var inputFocused by remember { mutableStateOf(false) }

    val pendingCount = savedReminders.count { !it.isCompleted }
    val selectedDraftCount = state.drafts.count { it.isSelected }

    val activeEngineLabel = when {
        settings.aiProvider == AiProvider.GEMINI && settings.hasGeminiKey -> "Gemini AI"
        settings.aiProvider == AiProvider.OPENAI && settings.hasOpenAiKey -> "OpenAI"
        else -> "On-device"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal, welcoming header
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_mt_check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "MindTick",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Turn your thoughts into actionable reminders.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (pendingCount > 0) {
                    Surface(
                        onClick = onOpenRemindersTab,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Text(
                            text = "$pendingCount pending",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Single clean hero input surface (Google Keep / Things 3 simplicity)
        item(key = "input") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
                shadowElevation = if (inputFocused) 2.dp else 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .border(
                            width = if (inputFocused) 1.2.dp else 0.75.dp,
                            color = if (inputFocused) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            },
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 4.dp)
                    ) {
                        if (state.inputText.isEmpty()) {
                            Text(
                                text = "Paste a message, email, note, or type anything…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            )
                        }
                        BasicTextField(
                            value = state.inputText,
                            onValueChange = { onInputChange(it, false) },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            minLines = 5,
                            maxLines = 11,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { inputFocused = it.isFocused }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Compact action bar inside the input surface
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                if (pasted.isNotEmpty()) {
                                    onInputChange(pasted, true)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_mt_paste),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paste", style = MaterialTheme.typography.labelLarge)
                        }

                        if (state.inputText.isNotEmpty()) {
                            IconButton(
                                onClick = onClearInput,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_mt_close),
                                    contentDescription = "Clear text",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Button(
                            onClick = onAnalyzeClick,
                            enabled = state.inputText.isNotBlank() && !state.isAnalyzing,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            if (state.isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text("Analyzing", style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_mt_sparkle),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Extract", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Quiet inline status caption
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (settings.autoAnalyze) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                    Text(
                        text = "${if (settings.autoAnalyze) "Auto-analyze" else "Manual"} · $activeEngineLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (activeEngineLabel == "On-device") {
                    Text(
                        text = "Configure AI",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onOpenSettingsTab)
                    )
                }
            }
        }

        // Subtle example chips when input is empty
        if (state.inputText.isBlank() && state.drafts.isEmpty()) {
            item(key = "examples") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Try:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SAMPLE_NOTES.forEach { sample ->
                        Surface(
                            onClick = { onLoadSample(sample.text) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = sample.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Subtle inline processing state
        item(key = "loading") {
            AnimatedVisibility(
                visible = state.isAnalyzing,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                AiAnalyzingCard(providerLabel = activeEngineLabel)
            }
        }

        // Transparent fallback banner
        if (!state.warningMessage.isNullOrBlank() && !state.isAnalyzing) {
            item(key = "warning") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_mt_info),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = state.warningMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onOpenSettingsTab) {
                            Text("Settings")
                        }
                    }
                }
            }
        }

        // Error state
        if (!state.errorMessage.isNullOrBlank() && !state.isAnalyzing) {
            item(key = "error") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { showAddDraftSheet = true }) {
                            Text("Add manually", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
        }

        // Generated reminders clean grouped list
        if (state.drafts.isNotEmpty() && !state.isAnalyzing) {
            item(key = "drafts_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Preview (${state.drafts.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val engineNote = when (state.lastEngine) {
                                ExtractionEngine.GEMINI -> "Extracted by Gemini AI"
                                ExtractionEngine.OPENAI -> "Extracted by OpenAI"
                                ExtractionEngine.ON_DEVICE -> "Extracted on-device"
                                null -> "Tap any item to edit before saving"
                            }
                            Text(
                                text = state.summary?.takeIf { it.isNotBlank() } ?: engineNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row {
                            if (state.drafts.size > 1) {
                                IconButton(
                                    onClick = { reorderMode = !reorderMode },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_mt_swap),
                                        contentDescription = "Reorder",
                                        tint = if (reorderMode) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showAddDraftSheet = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_mt_add),
                                    contentDescription = "Add item",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.border(
                                width = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(16.dp)
                            )
                        ) {
                            state.drafts.forEachIndexed { index, draft ->
                                ReminderItemCard(
                                    title = draft.title,
                                    notes = draft.notes,
                                    dueAtMillis = draft.dueAtMillis,
                                    dueLabel = draft.dueLabel,
                                    priority = draft.priority,
                                    isChecked = draft.isSelected,
                                    strikeThroughWhenChecked = false,
                                    showInWidget = draft.showInWidget,
                                    onToggleCheck = { onToggleDraftSelected(draft.id) },
                                    onEdit = { editingDraft = draft },
                                    onDelete = { onDeleteDraft(draft.id) },
                                    showReorderControls = reorderMode,
                                    canMoveUp = index > 0,
                                    canMoveDown = index < state.drafts.lastIndex,
                                    onMoveUp = { onMoveDraft(index, index - 1) },
                                    onMoveDown = { onMoveDraft(index, index + 1) }
                                )
                                if (index < state.drafts.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 52.dp),
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onSaveToWidget,
                        enabled = selectedDraftCount > 0 && !state.isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = "Save $selectedDraftCount ${if (selectedDraftCount == 1) "Reminder" else "Reminders"}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Compact Recent Notes list (no giant cards!)
        if (recentNotes.isNotEmpty() && state.drafts.isEmpty() && !state.isAnalyzing) {
            item(key = "recent_header") {
                Text(
                    text = "RECENT NOTES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }

            item(key = "recent_list") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    Column(
                        modifier = Modifier.border(
                            width = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp)
                        )
                    ) {
                        val visibleNotes = recentNotes.take(4)
                        visibleNotes.forEachIndexed { index, note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onLoadSample(note.rawText) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_mt_history),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.rawText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${note.extractedCount} items · ${note.engineUsed}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    painter = painterResource(R.drawable.ic_mt_chevron_right),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (index < visibleNotes.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 44.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingDraft != null) {
        val current = editingDraft!!
        ReminderEditorSheet(
            initial = ReminderEditorInitial(
                sheetTitle = "Edit Reminder",
                title = current.title,
                notes = current.notes,
                dueAtMillis = current.dueAtMillis,
                dueLabel = current.dueLabel,
                priority = current.priority,
                showInWidget = current.showInWidget
            ),
            onDismiss = { editingDraft = null },
            onSave = { title, notes, dueAt, dueLabel, priority, showInWidget ->
                onUpdateDraft(
                    current.copy(
                        title = title,
                        notes = notes,
                        dueAtMillis = dueAt,
                        dueLabel = dueLabel,
                        priority = priority,
                        showInWidget = showInWidget
                    )
                )
                editingDraft = null
            }
        )
    }

    if (showAddDraftSheet) {
        ReminderEditorSheet(
            initial = ReminderEditorInitial(sheetTitle = "Add Reminder"),
            onDismiss = { showAddDraftSheet = false },
            onSave = { title, notes, dueAt, dueLabel, priority, showInWidget ->
                onAddDraft(title, notes, dueAt, dueLabel, priority, showInWidget)
                showAddDraftSheet = false
            }
        )
    }
}
