package com.mindtick.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindtick.app.data.local.ReminderEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun WidgetPreviewCard(
    widgetReminders: List<ReminderEntity>,
    showCompleted: Boolean,
    isPinned: Boolean,
    onPinWidget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val total = widgetReminders.size
    val completed = widgetReminders.count { it.isCompleted }
    val progress = if (total == 0) 0f else completed.toFloat() / total.toFloat()
    val previewItems = (if (showCompleted) widgetReminders else widgetReminders.filter { !it.isCompleted })
        .take(5)

    val glassBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xE62E2840),
                Color(0xD9453E5B),
                Color(0xD47D7496)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFF0EBFA),
                Color(0xFFE3DAF5),
                Color(0xFFD8CEE9)
            )
        )
    }
    val headerTitleColor = if (isDark) Color.White else Color(0xFF1C1826)
    val headerSubColor = if (isDark) Color(0xFFDDD7EB) else Color(0xFF58506B)
    val pendingTextColor = if (isDark) Color(0xFFFBF9FF) else Color(0xFF1E1A2A)
    val completedTextColor = if (isDark) Color(0xFFC4BDD3) else Color(0xFF6E677D)
    val dividerColor = if (isDark) Color(0x2BFFFFFF) else Color(0x1F241F31)
    val glassStroke = if (isDark) Color(0x66FFFFFF) else Color(0xB8FFFFFF)
    val bottomBtnBg = if (isDark) Color(0xE6DED6EE) else Color(0xF2FFFFFF)
    val dateColor = if (isDark) Color(0xFFF0EBF9) else Color(0xFF332D42)
    val trackColor = if (isDark) Color(0x4A1B1626) else Color(0x29231F2E)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Home Screen Widget Preview",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                FilledTonalButton(
                    onClick = onPinWidget,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (isPinned) "Add another" else "Add to Home",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Frosted lavender glass widget preview matching MindTickWidget 1:1
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(glassBrush)
                    .border(1.dp, glassStroke, RoundedCornerShape(30.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFFC1B3EC), Color(0xFF9E8FD4))
                                )
                            )
                            .border(0.75.dp, Color(0x59FFFFFF), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF231E2E),
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My Reminders",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = headerTitleColor,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Stay on track",
                                fontSize = 12.sp,
                                color = headerSubColor
                            )
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFFFD86B),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    // Counter pill + circular progress ring
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isDark) Color(0xD4DDD7EA) else Color(0xD9FFFFFF))
                            .border(0.75.dp, Color(0x73FFFFFF), RoundedCornerShape(20.dp))
                            .padding(start = 11.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "$completed / $total",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D182A)
                        )
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val strokeWidth = 3.dp.toPx()
                            val inset = strokeWidth / 2f
                            drawArc(
                                color = Color(0x36231F2E),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            if (progress > 0f) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(Color(0xFF62EAA3), Color(0xFF186D4F), Color(0xFF62EAA3))
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = progress * 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Soft green gradient horizontal progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(trackColor)
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF70F3AA), Color(0xFF44DE92))
                                    )
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (previewItems.isEmpty()) {
                    Text(
                        text = "No reminders pinned yet. Add tasks to see them here.",
                        fontSize = 13.sp,
                        color = headerSubColor,
                        modifier = Modifier.padding(vertical = 14.dp)
                    )
                } else {
                    val today = LocalDate.now(ZoneId.systemDefault())
                    previewItems.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (item.isCompleted) {
                                            Brush.linearGradient(
                                                listOf(Color(0xFF30BA72), Color(0xFF229C5F))
                                            )
                                        } else {
                                            Brush.linearGradient(
                                                listOf(Color(0x14FFFFFF), Color(0x14FFFFFF))
                                            )
                                        }
                                    )
                                    .border(
                                        width = if (item.isCompleted) 1.2.dp else 1.7.dp,
                                        color = if (item.isCompleted) Color(0xFF73EFA9) else {
                                            if (isDark) Color(0xFFDED9EC) else Color(0xFF7A718E)
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.isCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = item.title,
                                fontSize = 13.5.sp,
                                color = if (item.isCompleted) completedTextColor else pendingTextColor,
                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            if (!item.isCompleted) {
                                val badge = item.dueAtMillis?.let { millis ->
                                    val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                                    when {
                                        date == today -> "Today" to true
                                        date == today.plusDays(1) -> "Tomorrow" to false
                                        date.isBefore(today) -> "Overdue" to true
                                        else -> date.format(DateTimeFormatter.ofPattern("MMM d")) to false
                                    }
                                } ?: item.dueLabel?.takeIf { it.isNotBlank() }?.let {
                                    it to it.equals("Today", ignoreCase = true)
                                }

                                if (badge != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (badge.second) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (badge.first == "Overdue") Color(0xFFFFB3C1)
                                                    else Color(0xFFC8B8F4)
                                                )
                                                .padding(horizontal = 9.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = badge.first,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF1B1628)
                                            )
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = dateColor,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = badge.first,
                                                fontSize = 11.sp,
                                                color = dateColor
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (index < previewItems.lastIndex) {
                            HorizontalDivider(thickness = 0.75.dp, color = dividerColor)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom wide rounded action pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(bottomBtnBg)
                        .border(0.75.dp, Color(0x80FFFFFF), RoundedCornerShape(20.dp)),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "View All Reminders",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C1728)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF1C1728),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
