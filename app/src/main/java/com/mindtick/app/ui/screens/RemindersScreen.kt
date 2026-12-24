package com.mindtick.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindtick.app.data.local.ReminderEntity
import com.mindtick.app.data.model.AppSettings
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.ui.components.EmptyStateView
import com.mindtick.app.ui.components.ProgressSummaryCard
import com.mindtick.app.ui.components.ReminderEditorInitial
import com.mindtick.app.ui.components.ReminderEditorSheet
import com.mindtick.app.ui.components.ReminderItemCard
import com.mindtick.app.ui.components.WidgetPreviewCard
import com.mindtick.app.ui.state.ReminderFilter

@Composable
fun RemindersScreen(
    allReminders: List<ReminderEntity>,
    settings: AppSettings,
    selectedFilter: ReminderFilter,
    isWidgetPinned: Boolean,
    onFilterSelected: (ReminderFilter) -> Unit,
    onToggleCompleted: (Long) -> Unit,
    onToggleInWidget: (Long, Boolean) -> Unit,
    onUpdateReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onClearCompleted: () -> Unit,
    onMoveReminder: (List<ReminderEntity>, Int, Int) -> Unit,
    onPinWidget: () -> Unit,
    onOpenCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var reorderMode by remember { mutableStateOf(false) }

    val totalCount = allReminders.size
    val completedCount = allReminders.count { it.isCompleted }
    val widgetReminders = allReminders.filter { it.showInWidget }
        .sortedWith(compareBy<ReminderEntity> { it.isCompleted }.thenBy { it.sortOrder })

    val filtered = remember(allReminders, selectedFilter) {
        val base = when (selectedFilter) {
            ReminderFilter.ALL -> allReminders
            ReminderFilter.PENDING -> allReminders.filter { !it.isCompleted }
            ReminderFilter.COMPLETED -> allReminders.filter { it.isCompleted }
            ReminderFilter.HIGH -> allReminders.filter { it.priority == ReminderPriority.HIGH && !it.isCompleted }
            ReminderFilter.WIDGET -> allReminders.filter { it.showInWidget }
        }
        // Keep completed reminders gently grouped below pending unless in explicit reorder mode
        if (selectedFilter == ReminderFilter.ALL) {
            base.sortedWith(compareBy<ReminderEntity> { it.isCompleted }.thenBy { it.sortOrder })
        } else {
            base
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "title_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Reminders",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row {
                    if (allReminders.size > 1) {
                        IconButton(onClick = { reorderMode = !reorderMode }) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Reorder reminders",
                                tint = if (reorderMode) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (completedCount > 0) {
                        IconButton(onClick = onClearCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear completed",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item(key = "progress_summary") {
            ProgressSummaryCard(
                completedCount = completedCount,
                totalCount = totalCount,
                isWidgetPinned = isWidgetPinned
            )
        }

        item(key = "filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        ReminderFilter.ALL -> allReminders.size
                        ReminderFilter.PENDING -> allReminders.count { !it.isCompleted }
                        ReminderFilter.COMPLETED -> completedCount
                        ReminderFilter.HIGH -> allReminders.count { it.priority == ReminderPriority.HIGH && !it.isCompleted }
                        ReminderFilter.WIDGET -> widgetReminders.size
                    }
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterSelected(filter) },
                        label = {
                            Text(if (count > 0 && filter != ReminderFilter.ALL) "${filter.label} ($count)" else filter.label)
                        },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                EmptyStateView(
                    icon = if (selectedFilter == ReminderFilter.COMPLETED) Icons.Rounded.CheckCircleOutline
                    else Icons.Rounded.AutoAwesome,
                    title = when (selectedFilter) {
                        ReminderFilter.PENDING -> "Nothing pending!"
                        ReminderFilter.COMPLETED -> "No completed items yet"
                        ReminderFilter.HIGH -> "No high-priority tasks"
                        ReminderFilter.WIDGET -> "Widget checklist is empty"
                        ReminderFilter.ALL -> "Your checklist is empty"
                    },
                    subtitle = if (allReminders.isEmpty()) {
                        "Paste any message, note, or paragraph in Capture to generate your first smart checklist."
                    } else {
                        "Try another filter or tap + to add a new reminder."
                    },
                    actionLabel = if (allReminders.isEmpty()) "Go to Capture" else null,
                    onAction = if (allReminders.isEmpty()) onOpenCapture else null
                )
            }
        } else {
            itemsIndexed(
                items = filtered,
                key = { _, item -> item.id }
            ) { index, item ->
                ReminderItemCard(
                    title = item.title,
                    notes = item.notes,
                    dueAtMillis = item.dueAtMillis,
                    dueLabel = item.dueLabel,
                    priority = item.priority,
                    isChecked = item.isCompleted,
                    showInWidget = item.showInWidget,
                    onToggleCheck = { onToggleCompleted(item.id) },
                    onToggleWidget = { onToggleInWidget(item.id, !item.showInWidget) },
                    onEdit = { editingReminder = item },
                    onDelete = { onDeleteReminder(item) },
                    showReorderControls = reorderMode,
                    canMoveUp = index > 0,
                    canMoveDown = index < filtered.lastIndex,
                    onMoveUp = { onMoveReminder(filtered, index, index - 1) },
                    onMoveDown = { onMoveReminder(filtered, index, index + 1) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        item(key = "spacer_widget") {
            Spacer(modifier = Modifier.size(4.dp))
        }

        item(key = "widget_preview") {
            WidgetPreviewCard(
                widgetReminders = widgetReminders,
                showCompleted = settings.showCompletedInWidget,
                isPinned = isWidgetPinned,
                onPinWidget = onPinWidget
            )
        }
    }

    if (editingReminder != null) {
        val current = editingReminder!!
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
            onDismiss = { editingReminder = null },
            onSave = { title, notes, dueAt, dueLabel, priority, showInWidget ->
                onUpdateReminder(
                    current.copy(
                        title = title,
                        notes = notes,
                        dueAtMillis = dueAt,
                        dueLabel = dueLabel,
                        priority = priority,
                        showInWidget = showInWidget
                    )
                )
                editingReminder = null
            }
        )
    }
}
