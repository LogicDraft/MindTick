package com.mindtick.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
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
        val reminderId = parameters[WidgetActionKeys.REMINDER_ID] ?: return
        withContext(Dispatchers.IO) {
            val dao = MindTickDatabase.getInstance(context.applicationContext).reminderDao()
            val existing = dao.getById(reminderId) ?: return@withContext
            val newCompleted = !existing.isCompleted
            val now = System.currentTimeMillis()
            dao.setCompleted(
                id = reminderId,
                completed = newCompleted,
                completedAt = if (newCompleted) now else null,
                updatedAt = now
            )
        }
        WidgetSyncHelper.syncAllWidgets(context.applicationContext)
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
