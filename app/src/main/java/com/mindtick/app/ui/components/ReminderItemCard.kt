package com.mindtick.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindtick.app.R
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.ui.theme.LocalSemanticColors
import com.mindtick.app.util.DateFormatter

@Composable
fun ReminderItemCard(
    title: String,
    notes: String,
    dueAtMillis: Long?,
    dueLabel: String?,
    priority: ReminderPriority,
    isChecked: Boolean,
    showInWidget: Boolean,
    onToggleCheck: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleWidget: (() -> Unit)? = null,
    showReorderControls: Boolean = false,
    strikeThroughWhenChecked: Boolean = true,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val semanticColors = LocalSemanticColors.current
    val dueBadge = DateFormatter.formatDueBadge(dueAtMillis, dueLabel)
    val isOverdue = DateFormatter.isOverdue(dueAtMillis, isChecked && strikeThroughWhenChecked)
    val isVisuallyMuted = if (strikeThroughWhenChecked) isChecked else !isChecked

    var menuExpanded by remember { mutableStateOf(false) }

    val checkBg by animateColorAsState(
        targetValue = when {
            isChecked && strikeThroughWhenChecked -> semanticColors.success
            isChecked -> MaterialTheme.colorScheme.primary
            else -> Color.Transparent
        },
        label = "check_bg"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (isChecked) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "check_scale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (isVisuallyMuted) 0.54f else 1f,
        label = "content_alpha"
    )

    val outlineColor = when {
        isChecked && strikeThroughWhenChecked -> semanticColors.success
        isChecked -> MaterialTheme.colorScheme.primary
        priority == ReminderPriority.HIGH -> semanticColors.highPriority
        priority == ReminderPriority.LOW -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Clean circular checkbox (Todoist / Things 3 style)
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(26.dp)
                .clip(CircleShape)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleCheck()
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .scale(checkScale)
                    .clip(CircleShape)
                    .background(checkBg)
                    .border(
                        width = if (isChecked) 0.dp else 1.7.dp,
                        color = outlineColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isChecked) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mt_check),
                        contentDescription = "Checked",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .alpha(contentAlpha)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textDecoration = if (isChecked && strikeThroughWhenChecked) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val showMeta = !dueBadge.isNullOrBlank() || priority == ReminderPriority.HIGH || priority == ReminderPriority.LOW || (showInWidget && onToggleWidget != null && !strikeThroughWhenChecked)
            if (showMeta) {
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!dueBadge.isNullOrBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_mt_schedule),
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (isOverdue) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = dueBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverdue) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }

                    if (priority == ReminderPriority.HIGH || priority == ReminderPriority.LOW) {
                        PriorityBadge(priority = priority, compact = true)
                    }
                }
            }
        }

        // Right controls: reorder arrows OR subtle pin dot + intuitive overflow menu
        if (showReorderControls) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMoveUp?.invoke()
                    },
                    enabled = canMoveUp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mt_arrow_up),
                        contentDescription = "Move up",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMoveDown?.invoke()
                    },
                    enabled = canMoveDown,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mt_arrow_down),
                        contentDescription = "Move down",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onToggleWidget != null && showInWidget) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mt_pin),
                        contentDescription = "Pinned to widget",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .size(14.dp)
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_mt_more_vert),
                            contentDescription = "More actions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_mt_edit),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        if (onToggleWidget != null) {
                            DropdownMenuItem(
                                text = { Text(if (showInWidget) "Remove from widget" else "Pin to widget") },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(
                                            if (showInWidget) R.drawable.ic_mt_pin_outline else R.drawable.ic_mt_pin
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleWidget()
                                }
                            )
                        }
                        if (canMoveUp && onMoveUp != null) {
                            DropdownMenuItem(
                                text = { Text("Move up") },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_mt_arrow_up),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onMoveUp()
                                }
                            )
                        }
                        if (canMoveDown && onMoveDown != null) {
                            DropdownMenuItem(
                                text = { Text("Move down") },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_mt_arrow_down),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onMoveDown()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_mt_delete),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}
