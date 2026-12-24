package com.mindtick.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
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
import com.mindtick.app.data.model.AppSettings
import com.mindtick.app.data.prefs.SettingsRepository
import com.mindtick.app.util.DateFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MindTickWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, MEDIUM_SIZE, LARGE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val db = MindTickDatabase.getInstance(appContext)
        val settingsRepo = SettingsRepository(appContext)

        val initialSnapshot = withContext(Dispatchers.IO) {
            WidgetSnapshot(
                reminders = db.reminderDao().getWidgetRemindersSnapshot(),
                settings = settingsRepo.getSnapshot()
            )
        }

        provideContent {
            // Re-run a single lightweight one-shot Room query whenever syncVersion changes
            // (triggered by checkbox tap or app edit). Leaves ZERO lingering background
            // observers running between interactions for minimal battery usage.
            val prefs = currentState<Preferences>()
            val syncVersion = prefs[WidgetSyncHelper.SYNC_TIMESTAMP_KEY] ?: 0L

            val snapshot by produceState(initialValue = initialSnapshot, key1 = syncVersion) {
                if (syncVersion != 0L) {
                    value = withContext(Dispatchers.IO) {
                        WidgetSnapshot(
                            reminders = db.reminderDao().getWidgetRemindersSnapshot(),
                            settings = settingsRepo.getSnapshot()
                        )
                    }
                }
            }

            val totalCount = snapshot.reminders.size
            val completedCount = snapshot.reminders.count { it.isCompleted }
            val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()

            val uiMode = appContext.resources.configuration.uiMode
            val ringBitmap = remember(progress, uiMode, syncVersion) {
                WidgetBitmapRenderer.renderCircularProgressRing(appContext, progress)
            }
            val barBitmap = remember(progress, uiMode, syncVersion) {
                WidgetBitmapRenderer.renderGradientProgressBar(appContext, progress)
            }

            GlassRemindersWidgetContent(
                context = appContext,
                allReminders = snapshot.reminders,
                showCompleted = snapshot.settings.showCompletedInWidget,
                showDueDates = snapshot.settings.showDueDatesInWidget,
                totalCount = totalCount,
                completedCount = completedCount,
                ringBitmap = ringBitmap,
                barBitmap = barBitmap
            )
        }
    }

    private data class WidgetSnapshot(
        val reminders: List<ReminderEntity>,
        val settings: AppSettings
    )

    @Composable
    private fun GlassRemindersWidgetContent(
        context: Context,
        allReminders: List<ReminderEntity>,
        showCompleted: Boolean,
        showDueDates: Boolean,
        totalCount: Int,
        completedCount: Int,
        ringBitmap: Bitmap,
        barBitmap: Bitmap
    ) {
        val size = LocalSize.current
        val isCompactHeight = size.height < 185.dp
        val isCompactWidth = size.width < 250.dp
        val isLarge = size.height >= 340.dp

        val visibleReminders = if (showCompleted) {
            allReminders
        } else {
            allReminders.filter { !it.isCompleted }
        }

        val openRemindersIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_REMINDERS)
        }
        val captureIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_CAPTURE)
        }

        val padH = if (isCompactWidth) 14.dp else 18.dp
        val padV = if (isCompactHeight) 12.dp else 16.dp

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(30.dp)
                .background(ImageProvider(R.drawable.widget_glass_bg))
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV)
            ) {
                // Header: Rounded-square icon + Title/Subtitle + Frosted counter pill w/ circular ring
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .clickable(actionStartActivity(openRemindersIntent)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(if (isCompactHeight) 36.dp else 42.dp)
                                .background(ImageProvider(R.drawable.widget_app_icon_bg)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_app_check),
                                contentDescription = null,
                                modifier = GlanceModifier.size(if (isCompactHeight) 20.dp else 24.dp)
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(if (isCompactWidth) 10.dp else 12.dp))

                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = "My Reminders",
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(R.color.widget_header_title),
                                    fontSize = if (isCompactWidth) 15.sp else 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            if (!isCompactHeight) {
                                Spacer(modifier = GlanceModifier.height(1.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Stay on track",
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = ColorProvider(R.color.widget_header_subtitle),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal
                                        )
                                    )
                                    Spacer(modifier = GlanceModifier.width(4.dp))
                                    Image(
                                        provider = ImageProvider(R.drawable.ic_widget_sparkle_gold),
                                        contentDescription = null,
                                        modifier = GlanceModifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = GlanceModifier.width(8.dp))

                    // Right-side frosted completion pill: "3 / 5  (ring)"
                    Row(
                        modifier = GlanceModifier
                            .background(ImageProvider(R.drawable.widget_counter_pill_bg))
                            .clickable(actionRunCallback<RefreshWidgetAction>())
                            .padding(
                                start = if (isCompactWidth) 9.dp else 12.dp,
                                end = 6.dp,
                                top = 5.dp,
                                bottom = 5.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$completedCount / $totalCount",
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(R.color.widget_counter_text),
                                fontSize = if (isCompactWidth) 12.sp else 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.width(7.dp))
                        Image(
                            provider = ImageProvider(ringBitmap),
                            contentDescription = "$completedCount of $totalCount completed",
                            modifier = GlanceModifier.size(if (isCompactWidth) 20.dp else 23.dp)
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(if (isCompactHeight) 10.dp else 13.dp))

                // Soft green gradient horizontal progress bar
                Image(
                    provider = ImageProvider(barBitmap),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .cornerRadius(3.dp)
                )

                Spacer(modifier = GlanceModifier.height(if (isCompactHeight) 6.dp else 8.dp))

                // Vertical Checklist Body
                if (visibleReminders.isEmpty()) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                            .clickable(actionStartActivity(captureIntent)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.widget_circle_checked),
                            contentDescription = null,
                            modifier = GlanceModifier.size(28.dp)
                        )
                        Spacer(modifier = GlanceModifier.height(6.dp))
                        Text(
                            text = if (totalCount > 0) "All reminders completed!" else "No reminders yet",
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(R.color.widget_text_pending),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = "Tap below to add or extract tasks",
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(R.color.widget_text_completed),
                                fontSize = 12.sp
                            )
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                    ) {
                        itemsIndexed(
                            items = visibleReminders,
                            itemId = { _, item -> item.id }
                        ) { index, reminder ->
                            GlassReminderRow(
                                reminder = reminder,
                                showDivider = index < visibleReminders.lastIndex,
                                showDueDate = showDueDates && !isCompactWidth,
                                rowVerticalPad = if (isLarge) 10.dp else if (isCompactHeight) 6.dp else 8.dp
                            )
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(if (isCompactHeight) 8.dp else 12.dp))

                // Bottom frosted pill action button: "View All Reminders  →"
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(if (isCompactHeight) 38.dp else 44.dp)
                        .background(ImageProvider(R.drawable.widget_bottom_btn_bg))
                        .clickable(actionStartActivity(openRemindersIntent)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "View All Reminders",
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(R.color.widget_bottom_btn_text),
                            fontSize = if (isCompactHeight) 13.sp else 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_arrow_right),
                        contentDescription = null,
                        modifier = GlanceModifier.size(16.dp)
                    )
                }
            }
        }
    }

    @Composable
    private fun GlassReminderRow(
        reminder: ReminderEntity,
        showDivider: Boolean,
        showDueDate: Boolean,
        rowVerticalPad: androidx.compose.ui.unit.Dp
    ) {
        val isCompleted = reminder.isCompleted
        val deadline = if (showDueDate && !isCompleted) {
            formatWidgetDeadline(reminder.dueAtMillis, reminder.dueLabel)
        } else {
            null
        }

        val toggleAction = actionRunCallback<ToggleReminderAction>(
            actionParametersOf(WidgetActionKeys.REMINDER_ID to reminder.id)
        )

        Column(modifier = GlanceModifier.fillMaxWidth()) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(toggleAction)
                    .padding(vertical = rowVerticalPad, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier.size(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(
                            if (isCompleted) R.drawable.widget_circle_checked
                            else R.drawable.widget_circle_unchecked
                        ),
                        contentDescription = if (isCompleted) "Mark pending" else "Mark completed",
                        modifier = GlanceModifier.size(23.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                Text(
                    text = reminder.title,
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(
                        color = ColorProvider(
                            if (isCompleted) R.color.widget_text_completed
                            else R.color.widget_text_pending
                        ),
                        fontSize = 14.sp,
                        fontWeight = if (isCompleted) FontWeight.Normal else FontWeight.Medium,
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    )
                )

                if (deadline != null) {
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    when (deadline.kind) {
                        DeadlineKind.TODAY -> {
                            Box(
                                modifier = GlanceModifier
                                    .background(ImageProvider(R.drawable.widget_today_pill_bg))
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = deadline.label,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = ColorProvider(R.color.widget_today_pill_text),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                        DeadlineKind.OVERDUE -> {
                            Box(
                                modifier = GlanceModifier
                                    .background(ImageProvider(R.drawable.widget_overdue_pill_bg))
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = deadline.label,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = ColorProvider(R.color.widget_overdue_pill_text),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                        DeadlineKind.UPCOMING -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    provider = ImageProvider(R.drawable.ic_widget_clock),
                                    contentDescription = null,
                                    modifier = GlanceModifier.size(13.dp)
                                )
                                Spacer(modifier = GlanceModifier.width(4.dp))
                                Text(
                                    text = deadline.label,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = ColorProvider(R.color.widget_date_text),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (showDivider) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ColorProvider(R.color.widget_divider))
                ) {}
            }
        }
    }

    private enum class DeadlineKind { TODAY, OVERDUE, UPCOMING }
    private data class WidgetDeadline(val label: String, val kind: DeadlineKind)

    private fun formatWidgetDeadline(dueAtMillis: Long?, dueLabel: String?): WidgetDeadline? {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        if (dueAtMillis != null) {
            val date = Instant.ofEpochMilli(dueAtMillis).atZone(zone).toLocalDate()
            return when {
                date == today -> WidgetDeadline("Today", DeadlineKind.TODAY)
                date == today.plusDays(1) -> WidgetDeadline("Tomorrow", DeadlineKind.UPCOMING)
                date.isBefore(today) -> WidgetDeadline("Overdue", DeadlineKind.OVERDUE)
                else -> WidgetDeadline(
                    date.format(DateTimeFormatter.ofPattern("MMM d")),
                    DeadlineKind.UPCOMING
                )
            }
        }

        val clean = dueLabel?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return when {
            clean.equals("Today", ignoreCase = true) || clean.startsWith("Today,", ignoreCase = true) ->
                WidgetDeadline("Today", DeadlineKind.TODAY)
            DateFormatter.isOverdue(dueAtMillis, false) ->
                WidgetDeadline(clean, DeadlineKind.OVERDUE)
            else -> WidgetDeadline(clean, DeadlineKind.UPCOMING)
        }
    }

    companion object {
        private val COMPACT_SIZE = DpSize(200.dp, 150.dp)
        private val MEDIUM_SIZE = DpSize(300.dp, 260.dp)
        private val LARGE_SIZE = DpSize(340.dp, 360.dp)
    }
}
