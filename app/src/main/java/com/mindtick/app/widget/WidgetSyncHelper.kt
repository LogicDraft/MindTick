package com.mindtick.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import com.mindtick.app.MainActivity

object WidgetSyncHelper {
    val SYNC_TIMESTAMP_KEY = longPreferencesKey("mindtick_sync_timestamp")

    suspend fun syncAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val manager = GlanceAppWidgetManager(appContext)
        val glanceIds = runCatching {
            manager.getGlanceIds(MindTickWidget::class.java)
        }.getOrDefault(emptyList())

        val now = System.currentTimeMillis()
        glanceIds.forEach { glanceId ->
            updateWidgetStateAndRefresh(appContext, glanceId, now)
        }

        // Fallback refresh in case a session was created mid-sync
        runCatching {
            MindTickWidget().updateAll(appContext)
        }
    }

    suspend fun updateWidgetStateAndRefresh(
        context: Context,
        glanceId: GlanceId,
        timestamp: Long = System.currentTimeMillis()
    ) {
        runCatching {
            updateAppWidgetState(context.applicationContext, glanceId) { prefs ->
                prefs[SYNC_TIMESTAMP_KEY] = timestamp
            }
        }
        runCatching {
            MindTickWidget().update(context.applicationContext, glanceId)
        }
    }

    fun isWidgetPinned(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, MindTickWidgetReceiver::class.java)
        return manager.getAppWidgetIds(provider).isNotEmpty()
    }

    fun canRequestPinWidget(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return manager.isRequestPinAppWidgetSupported
    }

    fun requestPinWidget(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, MindTickWidgetReceiver::class.java)
        val callbackIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_REMINDERS)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            callbackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return manager.requestPinAppWidget(provider, null, pendingIntent)
    }
}
