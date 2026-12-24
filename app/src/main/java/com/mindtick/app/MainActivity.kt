package com.mindtick.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mindtick.app.ui.MindTickApp
import com.mindtick.app.ui.state.MindTickTab
import com.mindtick.app.ui.state.MindTickViewModel
import com.mindtick.app.ui.theme.MindTickTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MindTickViewModel by viewModels {
        val container = (application as MindTickApplication).container
        MindTickViewModel.factory(
            application = application,
            reminderRepository = container.reminderRepository,
            settingsRepository = container.settingsRepository,
            extractionCoordinator = container.extractionCoordinator
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            MindTickTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                accentColor = settings.accentColor
            ) {
                MindTickApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        // Handle shared plain text from other Android apps
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
            if (!sharedText.isNullOrBlank()) {
                viewModel.selectTab(MindTickTab.CAPTURE)
                viewModel.onInputTextChanged(sharedText, triggerImmediateAnalysis = true)
                intent.removeExtra(Intent.EXTRA_TEXT)
                return
            }
        }

        // Handle deep-link tab extras from Glance home screen widget
        when (intent.getStringExtra(EXTRA_OPEN_TAB)) {
            TAB_REMINDERS -> viewModel.selectTab(MindTickTab.REMINDERS)
            TAB_SETTINGS -> viewModel.selectTab(MindTickTab.SETTINGS)
            TAB_CAPTURE -> viewModel.selectTab(MindTickTab.CAPTURE)
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val TAB_CAPTURE = "capture"
        const val TAB_REMINDERS = "reminders"
        const val TAB_SETTINGS = "settings"
    }
}
