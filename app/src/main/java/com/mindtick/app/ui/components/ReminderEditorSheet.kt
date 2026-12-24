package com.mindtick.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.ui.theme.LocalSemanticColors
import com.mindtick.app.util.DateFormatter
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

data class ReminderEditorInitial(
    val sheetTitle: String,
    val title: String = "",
    val notes: String = "",
    val dueAtMillis: Long? = null,
    val dueLabel: String? = null,
    val priority: ReminderPriority = ReminderPriority.MEDIUM,
    val showInWidget: Boolean = true
)

@Composable
fun ReminderEditorSheet(
    initial: ReminderEditorInitial,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        dueAtMillis: Long?,
        dueLabel: String?,
        priority: ReminderPriority,
        showInWidget: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initial) { mutableStateOf(initial.title) }
    var notes by remember(initial) { mutableStateOf(initial.notes) }
    var priority by remember(initial) { mutableStateOf(initial.priority) }
    var showInWidget by remember(initial) { mutableStateOf(initial.showInWidget) }
    var dueAtMillis by remember(initial) { mutableStateOf(initial.dueAtMillis) }
    var dueLabel by remember(initial) { mutableStateOf(initial.dueLabel) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pendingDateUtcMillis by remember { mutableStateOf<Long?>(null) }

    val formattedDue = DateFormatter.formatDueBadge(dueAtMillis, dueLabel)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = initial.sheetTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Reminder") },
                placeholder = { Text("e.g., Call the dentist") },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Add extra details or context") },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Priority chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReminderPriority.entries.forEach { option ->
                        val selected = priority == option
                        val color = LocalSemanticColors.current.priorityColor(option)
                        FilterChip(
                            selected = selected,
                            onClick = { priority = option },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.18f),
                                selectedLabelColor = color
                            ),
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            // Due Date & Time controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(formattedDue ?: "Set due date & time")
                }

                if (dueAtMillis != null || !dueLabel.isNullOrBlank()) {
                    IconButton(onClick = {
                        dueAtMillis = null
                        dueLabel = null
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear due date"
                        )
                    }
                }
            }

            // Home Screen Widget toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Show on home screen widget",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Syncs immediately with your launcher checklist",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showInWidget,
                    onCheckedChange = { showInWidget = it }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(
                            title.trim(),
                            notes.trim(),
                            dueAtMillis,
                            DateFormatter.formatDueBadge(dueAtMillis, dueLabel),
                            priority,
                            showInWidget
                        )
                    },
                    enabled = title.trim().isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save")
                }
            }
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = dueAtMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selectedDate = dateState.selectedDateMillis
                    showDatePicker = false
                    if (selectedDate != null) {
                        pendingDateUtcMillis = selectedDate
                        dueAtMillis = DateFormatter.combineDateAndTime(selectedDate, null, null)
                        dueLabel = DateFormatter.formatDueBadge(dueAtMillis, null)
                        showTimePicker = true
                    }
                }) {
                    Text("Pick time")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    val selectedDate = dateState.selectedDateMillis
                    if (selectedDate != null) {
                        dueAtMillis = DateFormatter.combineDateAndTime(selectedDate, null, null)
                        dueLabel = DateFormatter.formatDueBadge(dueAtMillis, null)
                    }
                    showDatePicker = false
                }) {
                    Text("Date only")
                }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val existingTime = dueAtMillis?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime()
        } ?: LocalTime.of(9, 0)
        val timeState = rememberTimePickerState(
            initialHour = if (existingTime.hour == 23 && existingTime.minute == 59) 9 else existingTime.hour,
            initialMinute = if (existingTime.hour == 23 && existingTime.minute == 59) 0 else existingTime.minute
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            icon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
            title = { Text("Select time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val baseDate = pendingDateUtcMillis ?: System.currentTimeMillis()
                    dueAtMillis = DateFormatter.combineDateAndTime(
                        dateMillisUtc = baseDate,
                        hour = timeState.hour,
                        minute = timeState.minute
                    )
                    dueLabel = DateFormatter.formatDueBadge(dueAtMillis, null)
                    showTimePicker = false
                }) {
                    Text("Set time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Skip time")
                }
            }
        )
    }
}
