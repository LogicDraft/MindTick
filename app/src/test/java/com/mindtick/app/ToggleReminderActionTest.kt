package com.mindtick.app

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.actionParametersOf
import androidx.test.core.app.ApplicationProvider
import com.mindtick.app.data.local.MindTickDatabase
import com.mindtick.app.data.local.ReminderEntity
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.widget.ToggleReminderAction
import com.mindtick.app.widget.WidgetActionKeys
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ToggleReminderActionTest {

    private class FakeGlanceId : GlanceId

    @Test
    fun toggleActionPersistsCompletedAndPendingStatesInRoom() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dao = MindTickDatabase.getInstance(context).reminderDao()

        val id = dao.insert(
            ReminderEntity(
                title = "Revise Digital Logic",
                priority = ReminderPriority.HIGH,
                isCompleted = false,
                showInWidget = true,
                sortOrder = 0
            )
        )

        val action = ToggleReminderAction()
        val params = actionParametersOf(WidgetActionKeys.REMINDER_ID to id)
        val glanceId = FakeGlanceId()

        // Toggle pending -> completed
        action.onAction(context, glanceId, params)
        val afterFirstToggle = dao.getById(id)
        assertNotNull(afterFirstToggle)
        assertTrue(afterFirstToggle!!.isCompleted)
        assertNotNull(afterFirstToggle.completedAtMillis)

        // Toggle completed -> pending again
        action.onAction(context, glanceId, params)
        val afterSecondToggle = dao.getById(id)
        assertNotNull(afterSecondToggle)
        assertFalse(afterSecondToggle!!.isCompleted)
    }
}
