package com.mindtick.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.mindtick.app.MainActivity
import com.mindtick.app.R
import com.mindtick.app.data.local.MindTickDatabase
import com.mindtick.app.data.local.ReminderEntity
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.data.prefs.SettingsRepository
import com.mindtick.app.util.DateFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MindTickWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SMALL_BOX, MEDIUM_BOX, LARGE_BOX)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val (reminders, showCompleted, showDueDates) = withContext(Dispatchers.IO) {
            val dao = MindTickDatabase.getInstance(appContext).reminderDao()
            val settings = SettingsRepository(appContext).getSnapshot()
            Triple(
                dao.getWidgetRemindersSnapshot(),
                settings.showCompletedInWidget,
                settings.showDueDatesInWidget
            )
        }

        provideContent {
            // Read sync timestamp so Glance always tracks state invalidations
            val prefs = currentState<Preferences>()
            @Suppress("UNUSED_VARIABLE")
            val syncVersion = prefs[WidgetSyncHelper.SYNC_TIMESTAMP_KEY] ?: 0L

            GlanceTheme {
                MindTickWidgetContent(
                    context = appContext,
                    allReminders = reminders,
                    showCompleted = showCompleted,
                    showDueDates = showDueDates
                )
            }
        }
    }

    @Composable
    private fun MindTickWidgetContent(
        context: Context,
        allReminders: List<ReminderEntity>,
        showCompleted: Boolean,
        showDueDates: Boolean
    ) {
        val size = LocalSize.current
        val isCompact = size.width < 220.dp || size.height < 145.dp
        val isTall = size.height >= 250.dp

        val totalCount = allReminders.size
        val completedCount = allReminders.count { it.isCompleted }
        val pendingCount = totalCount - completedCount
        val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()

        val visibleReminders = if (showCompleted) {
            allReminders
        } else {
            allReminders.filter { !it.isCompleted }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_REMINDERS)
        }
        val captureIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_CAPTURE)
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(24.dp)
                .padding(if (isCompact) 12.dp else 14.dp)
        ) {
            // Header row
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(openAppIntent)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_sparkle),
                        contentDescription = null,
                        modifier = GlanceModifier.size(18.dp),
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary)
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Column {
                        Text(
                            text = "MindTick",
                            maxLines = 1,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = if (isCompact) 14.sp else 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (isTall && totalCount > 0) {
                            Text(
                                text = if (pendingCount == 0) "All tasks done!" else "$pendingCount pending",
                                maxLines = 1,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }

                if (totalCount > 0) {
                    Box(
                        modifier = GlanceModifier
                            .background(GlanceTheme.colors.primaryContainer)
                            .cornerRadius(10.dp)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCompact) "$completedCount/$totalCount" else "$completedCount/$totalCount done",
                            maxLines = 1,
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimaryContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                }

                if (!isCompact) {
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .cornerRadius(14.dp)
                            .clickable(actionRunCallback<RefreshWidgetAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_refresh),
                            contentDescription = "Refresh reminders",
                            modifier = GlanceModifier.size(17.dp),
                            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(4.dp))
                }

                Box(
                    modifier = GlanceModifier
                        .size(28.dp)
                        .background(GlanceTheme.colors.primary)
                        .cornerRadius(14.dp)
                        .clickable(actionStartActivity(captureIntent)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_add),
                        contentDescription = "Add new reminders",
                        modifier = GlanceModifier.size(18.dp),
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary)
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Completion Progress Bar
            LinearProgressIndicator(
                progress = progress,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .cornerRadius(3.dp),
                color = GlanceTheme.colors.primary,
                backgroundColor = GlanceTheme.colors.surfaceVariant
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Body: Checklist or Empty State
            if (visibleReminders.isEmpty()) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .clickable(actionStartActivity(captureIntent)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_check_filled),
                        contentDescription = null,
                        modifier = GlanceModifier.size(28.dp),
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary)
                    )
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Text(
                        text = if (totalCount > 0) "All tasks completed!" else "No reminders yet",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    if (!isCompact) {
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = "Tap + to paste notes & extract tasks",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                ) {
                    items(
                        items = visibleReminders,
                        itemId = { it.id }
                    ) { reminder ->
                        WidgetReminderRow(
                            reminder = reminder,
                            showDueDates = showDueDates && !isCompact
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun WidgetReminderRow(
        reminder: ReminderEntity,
        showDueDates: Boolean
    ) {
        val isCompleted = reminder.isCompleted
        val dueText = if (showDueDates) {
            DateFormatter.formatDueBadge(reminder.dueAtMillis, reminder.dueLabel)
        } else {
            null
        }
        val priorityDotRes = when (reminder.priority) {
            ReminderPriority.HIGH -> R.drawable.dot_priority_high
            ReminderPriority.MEDIUM -> R.drawable.dot_priority_medium
            ReminderPriority.LOW -> R.drawable.dot_priority_low
        }

        Column(modifier = GlanceModifier.fillMaxWidth()) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(
                        if (isCompleted) GlanceTheme.colors.surface
                        else GlanceTheme.colors.surfaceVariant
                    )
                    .cornerRadius(14.dp)
                    .clickable(
                        actionRunCallback<ToggleReminderAction>(
                            actionParametersOf(WidgetActionKeys.REMINDER_ID to reminder.id)
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(
                        if (isCompleted) R.drawable.ic_widget_check_filled
                        else R.drawable.ic_widget_check_empty
                    ),
                    contentDescription = if (isCompleted) "Mark not completed" else "Mark completed",
                    modifier = GlanceModifier.size(20.dp),
                    colorFilter = ColorFilter.tint(
                        if (isCompleted) GlanceTheme.colors.primary
                        else GlanceTheme.colors.outline
                    )
                )

                Spacer(modifier = GlanceModifier.width(9.dp))

                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = reminder.title,
                        maxLines = 2,
                        style = TextStyle(
                            color = if (isCompleted) {
                                GlanceTheme.colors.onSurfaceVariant
                            } else {
                                GlanceTheme.colors.onSurface
                            },
                            fontSize = 13.sp,
                            fontWeight = if (isCompleted) FontWeight.Normal else FontWeight.Medium,
                            textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )
                    )
                    if (!dueText.isNullOrBlank() && !isCompleted) {
                        Spacer(modifier = GlanceModifier.height(1.dp))
                        val isOverdue = DateFormatter.isOverdue(reminder.dueAtMillis, false)
                        Text(
                            text = dueText,
                            maxLines = 1,
                            style = TextStyle(
                                color = if (isOverdue) {
                                    ColorProvider(R.color.widget_high_priority)
                                } else {
                                    GlanceTheme.colors.onSurfaceVariant
                                },
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                if (!isCompleted) {
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Image(
                        provider = ImageProvider(priorityDotRes),
                        contentDescription = reminder.priority.label,
                        modifier = GlanceModifier.size(8.dp)
                    )
                }
            }
            Spacer(modifier = GlanceModifier.height(5.dp))
        }
    }

    companion object {
        private val SMALL_BOX = DpSize(180.dp, 120.dp)
        private val MEDIUM_BOX = DpSize(260.dp, 180.dp)
        private val LARGE_BOX = DpSize(320.dp, 280.dp)
    }
}
