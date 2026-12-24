package com.mindtick.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mindtick.app.data.local.MindTickDatabase
import com.mindtick.app.data.model.ReminderDraft
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.data.repository.ReminderRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReminderRepositoryTest {
    private lateinit var context: Context
    private lateinit var database: MindTickDatabase
    private lateinit var repository: ReminderRepository
    private var widgetSyncCalls = 0

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, MindTickDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        widgetSyncCalls = 0
        repository = ReminderRepository(
            context = context,
            database = database,
            onDataChanged = { widgetSyncCalls += 1 }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveToggleReorderAndWidgetFilterStaySynced() = runTest {
        val ids = repository.saveDrafts(
            drafts = listOf(
                ReminderDraft(title = "Task A", priority = ReminderPriority.HIGH, showInWidget = true),
                ReminderDraft(title = "Task B", priority = ReminderPriority.MEDIUM, showInWidget = true),
                ReminderDraft(title = "Task C", priority = ReminderPriority.LOW, showInWidget = false)
            ),
            sourceText = "Task A, Task B, Task C",
            engineUsed = "Test"
        )
        assertEquals(3, ids.size)
        assertEquals(1, widgetSyncCalls)

        // Toggle Task A completed -> stays in stable sortOrder so widget rows do not jump unexpectedly
        val completed = repository.toggleCompleted(ids[0])
        assertTrue(completed)
        assertEquals(2, widgetSyncCalls)

        val widgetItems = repository.getWidgetSnapshot()
        assertEquals(2, widgetItems.size)
        assertEquals("Task A", widgetItems[0].title)
        assertTrue(widgetItems[0].isCompleted)
        assertEquals("Task B", widgetItems[1].title)
        assertFalse(widgetItems[1].isCompleted)

        // Reorder all items
        repository.reorder(listOf(ids[2], ids[1], ids[0]))
        val allAfterReorder = repository.observeAllReminders().first()
        assertEquals(listOf("Task C", "Task B", "Task A"), allAfterReorder.map { it.title })

        // Clear completed removes only Task A
        val deleted = repository.deleteCompleted()
        assertEquals(1, deleted)
        assertEquals(2, repository.observeAllReminders().first().size)
    }
}
