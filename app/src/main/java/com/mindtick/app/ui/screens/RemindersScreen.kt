package com.mindtick.app.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.mindtick.app.R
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
    var confirmClearCompleted by remember { mutableStateOf(false) }

    val totalCount = allReminders.size
    val completedCount = allReminders.count { it.isCompleted }
    val widgetReminders = remember(allReminders) {
        allReminders.filter { it.showInWidget }.sortedBy { it.sortOrder }
    }

    val filtered = remember(allReminders, selectedFilter) {
        val base = when (selectedFilter) {
            ReminderFilter.ALL -> allReminders
            ReminderFilter.PENDING -> allReminders.filter { !it.isCompleted }
            ReminderFilter.COMPLETED -> allReminders.filter { it.isCompleted }
            ReminderFilter.HIGH -> allReminders.filter { it.priority == ReminderPriority.HIGH && !it.isCompleted }
            ReminderFilter.WIDGET -> allReminders.filter { it.showInWidget }
        }
        if (selectedFilter == ReminderFilter.ALL) {
            base.sortedWith(compareBy<ReminderEntity> { it.isCompleted }.thenBy { it.sortOrder })
        } else {
            base.sortedBy { it.sortOrder }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Reminders",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row {
                        if (allReminders.size > 1) {
                            IconButton(
                                onClick = { reorderMode = !reorderMode },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_mt_swap),
                                    contentDescription = "Reorder reminders",
                                    tint = if (reorderMode) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (completedCount > 0) {
                            IconButton(
                                onClick = { confirmClearCompleted = true },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_mt_clear_all),
                                    contentDescription = "Clear completed",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                ProgressSummaryCard(
                    completedCount = completedCount,
                    totalCount = totalCount,
                    isWidgetPinned = isWidgetPinned
                )
            }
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
                            Text(
                                text = if (count > 0 && filter != ReminderFilter.ALL) {
                                    "${filter.label} · $count"
                                } else {
                                    filter.label
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                EmptyStateView(
                    iconRes = if (selectedFilter == ReminderFilter.COMPLETED) R.drawable.ic_mt_check
                    else R.drawable.ic_mt_checklist_outline,
                    title = when (selectedFilter) {
                        ReminderFilter.PENDING -> "All caught up"
                        ReminderFilter.COMPLETED -> "No completed reminders yet"
                        ReminderFilter.HIGH -> "No high-priority tasks"
                        ReminderFilter.WIDGET -> "Nothing pinned to widget"
                        ReminderFilter.ALL -> "No reminders yet"
                    },
                    subtitle = if (allReminders.isEmpty()) {
                        "Paste any note in Capture to generate your first checklist."
                    } else {
                        "Try another filter or tap + to create a reminder."
                    },
                    actionLabel = if (allReminders.isEmpty()) "Go to Capture" else null,
                    onAction = if (allReminders.isEmpty()) onOpenCapture else null
                )
            }
        } else {
            item(key = "task_group") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    Column(
                        modifier = Modifier.border(
                            width = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp)
                        )
                    ) {
                        filtered.forEachIndexed { index, item ->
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
                                onMoveDown = { onMoveReminder(filtered, index, index + 1) }
                            )
                            if (index < filtered.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 52.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "widget_spacer") {
            Spacer(modifier = Modifier.height(6.dp))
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

    if (confirmClearCompleted) {
        AlertDialog(
            onDismissRequest = { confirmClearCompleted = false },
            title = { Text("Clear completed reminders?") },
            text = { Text("Remove $completedCount completed ${if (completedCount == 1) "item" else "items"} from your list and home screen widget.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearCompleted = false
                    onClearCompleted()
                }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearCompleted = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
