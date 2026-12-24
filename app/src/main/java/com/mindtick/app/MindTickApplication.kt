package com.mindtick.app

import android.app.Application
import com.mindtick.app.data.ai.ReminderExtractionCoordinator
import com.mindtick.app.data.local.MindTickDatabase
import com.mindtick.app.data.local.ReminderEntity
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.data.prefs.SettingsRepository
import com.mindtick.app.data.repository.ReminderRepository
import com.mindtick.app.widget.WidgetSyncHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class AppContainer(application: Application) {
    private val sharedHttpClient = com.mindtick.app.data.ai.GeminiReminderService.defaultHttpClient()
    val database: MindTickDatabase = MindTickDatabase.getInstance(application)
    val settingsRepository: SettingsRepository = SettingsRepository(application)
    val extractionCoordinator: ReminderExtractionCoordinator = ReminderExtractionCoordinator(
        settingsRepository = settingsRepository,
        geminiService = com.mindtick.app.data.ai.GeminiReminderService(sharedHttpClient),
        openAiService = com.mindtick.app.data.ai.OpenAiReminderService(sharedHttpClient)
    )
    val reminderRepository: ReminderRepository = ReminderRepository(application, database)
}

class MindTickApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        seedInitialRemindersIfNeeded()
    }

    private fun seedInitialRemindersIfNeeded() {
        appScope.launch {
            if (container.settingsRepository.hasSeededSampleReminders()) return@launch
            val dao = container.database.reminderDao()
            if (dao.getAllSnapshot().isEmpty()) {
                val now = System.currentTimeMillis()
                val zone = ZoneId.systemDefault()
                val today = LocalDate.now(zone)
                val todayDueMillis = today.atTime(LocalTime.of(23, 59)).atZone(zone).toInstant().toEpochMilli()
                val tomorrowDueMillis = today.plusDays(1).atTime(LocalTime.of(23, 59)).atZone(zone).toInstant().toEpochMilli()

                val seedReminders = listOf(
                    ReminderEntity(
                        title = "Complete OS assignment",
                        priority = ReminderPriority.HIGH,
                        isCompleted = true,
                        showInWidget = true,
                        sortOrder = 0,
                        createdAtMillis = now,
                        updatedAtMillis = now,
                        completedAtMillis = now
                    ),
                    ReminderEntity(
                        title = "Prepare Java viva",
                        priority = ReminderPriority.MEDIUM,
                        isCompleted = true,
                        showInWidget = true,
                        sortOrder = 1,
                        createdAtMillis = now,
                        updatedAtMillis = now,
                        completedAtMillis = now
                    ),
                    ReminderEntity(
                        title = "Submit project report",
                        priority = ReminderPriority.HIGH,
                        isCompleted = true,
                        showInWidget = true,
                        sortOrder = 2,
                        createdAtMillis = now,
                        updatedAtMillis = now,
                        completedAtMillis = now
                    ),
                    ReminderEntity(
                        title = "Revise Digital Logic",
                        dueAtMillis = todayDueMillis,
                        dueLabel = "Today",
                        priority = ReminderPriority.HIGH,
                        isCompleted = false,
                        showInWidget = true,
                        sortOrder = 3,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    ),
                    ReminderEntity(
                        title = "Study DSA Module 3",
                        dueAtMillis = tomorrowDueMillis,
                        dueLabel = "Tomorrow",
                        priority = ReminderPriority.MEDIUM,
                        isCompleted = false,
                        showInWidget = true,
                        sortOrder = 4,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                dao.insertAll(seedReminders)
                WidgetSyncHelper.syncAllWidgets(this@MindTickApplication)
            }
            container.settingsRepository.markSampleRemindersSeeded()
        }
    }
}
