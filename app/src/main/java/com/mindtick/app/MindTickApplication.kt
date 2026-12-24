package com.mindtick.app

import android.app.Application
import com.mindtick.app.data.ai.ReminderExtractionCoordinator
import com.mindtick.app.data.local.MindTickDatabase
import com.mindtick.app.data.prefs.SettingsRepository
import com.mindtick.app.data.repository.ReminderRepository

class AppContainer(application: Application) {
    val database: MindTickDatabase = MindTickDatabase.getInstance(application)
    val settingsRepository: SettingsRepository = SettingsRepository(application)
    val extractionCoordinator: ReminderExtractionCoordinator = ReminderExtractionCoordinator(settingsRepository)
    val reminderRepository: ReminderRepository = ReminderRepository(application, database)
}

class MindTickApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
