package com.mindtick.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import com.mindtick.app.data.local.MindTickDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WidgetActionKeys {
    val REMINDER_ID = ActionParameters.Key<Long>("reminder_id")
}

class ToggleReminderAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appContext = context.applicationContext
        val reminderId = parameters[WidgetActionKeys.REMINDER_ID] ?: return
        val toggled = withContext(Dispatchers.IO) {
            val dao = MindTickDatabase.getInstance(appContext).reminderDao()
            val existing = dao.getById(reminderId) ?: return@withContext false
            val newCompleted = !existing.isCompleted
            val now = System.currentTimeMillis()
            dao.setCompleted(
                id = reminderId,
                completed = newCompleted,
                completedAt = if (newCompleted) now else null,
                updatedAt = now
            ) > 0
        }

        if (toggled) {
            val now = System.currentTimeMillis()
            runCatching {
                updateAppWidgetState(appContext, glanceId) { prefs ->
                    prefs[WidgetSyncHelper.SYNC_TIMESTAMP_KEY] = now
                }
            }
            WidgetSyncHelper.syncAllWidgets(appContext)
        }
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WidgetSyncHelper.syncAllWidgets(context.applicationContext)
    }
}
