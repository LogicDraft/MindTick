package com.mindtick.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindtick.app.data.local.ReminderEntity
import com.mindtick.app.data.local.SourceNoteEntity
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
        "Hey team, quick update before tomorrow! Urgent: please finalize the Q4 slide deck and send it to Sarah by 3:00 PM today. Also book the conference room for Friday morning review, and remember to update the budget sheet next Monday. Thanks everyone!"
    ),
    SampleNote(
        "Errands",
        "Can you pick up milk, eggs, and coffee beans on the way home tonight? Don't forget to pay the electricity bill tomorrow, call the plumber about the kitchen sink, and maybe check out running shoes when free."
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

    val widgetReminders = savedReminders.filter { it.showInWidget }
    val widgetCompleted = widgetReminders.count { it.isCompleted }
    val selectedDraftCount = state.drafts.count { it.isSelected }

    val activeEngineLabel = when {
        settings.aiProvider == com.mindtick.app.data.model.AiProvider.GEMINI && settings.hasGeminiKey ->
            "Gemini AI"
        settings.aiProvider == com.mindtick.app.data.model.AiProvider.OPENAI && settings.hasOpenAiKey ->
            "OpenAI"
        else -> "Smart On-Device Parser"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Text(
                            text = "MindTick",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Paste anything. Turn messy notes into clear reminders.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (widgetReminders.isNotEmpty()) {
                    AssistChip(
                        onClick = onOpenRemindersTab,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        label = {
                            Text(
                                "$widgetCompleted/${widgetReminders.size}",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }

        // Large Input Card
        item(key = "input_card") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    OutlinedTextField(
                        value = state.inputText,
                        onValueChange = { onInputChange(it, false) },
                        placeholder = {
                            Text(
                                "Paste a WhatsApp message, email, meeting notes, or thoughts…\n\nMindTick automatically extracts point-wise tasks, deadlines & priorities.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                            )
                        },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Action pills row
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
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paste", style = MaterialTheme.typography.labelLarge)
                        }

                        if (state.inputText.isNotEmpty()) {
                            IconButton(
                                onClick = onClearInput,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear text",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Button(
                            onClick = onAnalyzeClick,
                            enabled = state.inputText.isNotBlank() && !state.isAnalyzing,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            if (state.isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyzing")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Extract")
                            }
                        }
                    }

                    // Subtle engine status indicator
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (settings.autoAnalyze) "Auto-analyze ON • $activeEngineLabel"
                            else "Manual mode • $activeEngineLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (activeEngineLabel == "Smart On-Device Parser") {
                            Text(
                                text = "Add AI key",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable(onClick = onOpenSettingsTab)
                            )
                        }
                    }
                }
            }
        }

        // Quick try sample chips when input is empty
        if (state.inputText.isBlank() && state.drafts.isEmpty()) {
            item(key = "samples") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Try an example",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SAMPLE_NOTES.forEach { sample ->
                            SuggestionChip(
                                onClick = { onLoadSample(sample.text) },
                                label = { Text(sample.label) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }
            }
        }

        // Loading state
        item(key = "loading") {
            AnimatedVisibility(
                visible = state.isAnalyzing,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                AiAnalyzingCard(providerLabel = activeEngineLabel)
            }
        }

        // Warning banner (transparent fallback notification)
        if (!state.warningMessage.isNullOrBlank() && !state.isAnalyzing) {
            item(key = "warning") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.warningMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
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
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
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

        // Generated Editable Checklist Section
        if (state.drafts.isNotEmpty() && !state.isAnalyzing) {
            item(key = "drafts_header") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Generated Reminders (${state.drafts.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val engineText = when (state.lastEngine) {
                                ExtractionEngine.GEMINI -> "Extracted by Gemini AI"
                                ExtractionEngine.OPENAI -> "Extracted by OpenAI"
                                ExtractionEngine.ON_DEVICE -> "Extracted by Smart On-Device Parser"
                                null -> "Review & edit before saving"
                            }
                            Text(
                                text = state.summary?.takeIf { it.isNotBlank() } ?: engineText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(onClick = { reorderMode = !reorderMode }) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Reorder reminders",
                                    tint = if (reorderMode) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { showAddDraftSheet = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add reminder item",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            itemsIndexed(
                items = state.drafts,
                key = { _, item -> item.id }
            ) { index, draft ->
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
                    onMoveDown = { onMoveDraft(index, index + 1) },
                    modifier = Modifier.animateItem()
                )
            }

            item(key = "save_cta") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSaveToWidget,
                        enabled = selectedDraftCount > 0 && !state.isSaving,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Save $selectedDraftCount to Home Widget & List",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showAddDraftSheet = true },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add another reminder")
                    }
                }
            }
        }

        // Recent Notes History
        if (recentNotes.isNotEmpty() && state.drafts.isEmpty() && !state.isAnalyzing) {
            item(key = "history_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Recent notes",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            itemsIndexed(
                items = recentNotes.take(4),
                key = { _, note -> "note_${note.id}" }
            ) { _, note ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onLoadSample(note.rawText) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = note.rawText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${note.extractedCount} reminders • ${note.engineUsed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
            initial = ReminderEditorInitial(sheetTitle = "Add Draft Reminder"),
            onDismiss = { showAddDraftSheet = false },
            onSave = { title, notes, dueAt, dueLabel, priority, showInWidget ->
                onAddDraft(title, notes, dueAt, dueLabel, priority, showInWidget)
                showAddDraftSheet = false
            }
        )
    }
}
