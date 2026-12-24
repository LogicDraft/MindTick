package com.mindtick.app.data.repository

import android.content.Context
import com.mindtick.app.data.local.MindTickDatabase
import com.mindtick.app.data.local.ReminderEntity
import com.mindtick.app.data.local.SourceNoteEntity
import com.mindtick.app.data.model.ReminderDraft
import com.mindtick.app.data.model.ReminderPriority
import com.mindtick.app.widget.WidgetSyncHelper
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ReminderRepository(
    private val context: Context,
    private val database: MindTickDatabase,
    private val onDataChanged: suspend (Context) -> Unit = { WidgetSyncHelper.syncAllWidgets(it) }
) {
    private val reminderDao = database.reminderDao()
    private val sourceNoteDao = database.sourceNoteDao()

    fun observeAllReminders(): Flow<List<ReminderEntity>> = reminderDao.observeAll()

    fun observeWidgetReminders(): Flow<List<ReminderEntity>> = reminderDao.observeWidgetReminders()

    fun observeRecentNotes(): Flow<List<SourceNoteEntity>> = sourceNoteDao.observeRecent()

    suspend fun getWidgetSnapshot(): List<ReminderEntity> = reminderDao.getWidgetRemindersSnapshot()

    suspend fun saveDrafts(
        drafts: List<ReminderDraft>,
        sourceText: String? = null,
        engineUsed: String? = null
    ): List<Long> = withContext(NonCancellable) {
        val selected = drafts.filter { it.isSelected && it.title.isNotBlank() }
        if (selected.isEmpty()) return@withContext emptyList()

        val now = System.currentTimeMillis()
        val noteId = if (!sourceText.isNullOrBlank()) {
            sourceNoteDao.insert(
                SourceNoteEntity(
                    rawText = sourceText.trim(),
                    engineUsed = engineUsed ?: "Unknown",
                    extractedCount = selected.size,
                    createdAtMillis = now
                )
            )
        } else {
            null
        }

        val startOrder = reminderDao.getMaxSortOrder() + 1
        val entities = selected.mapIndexed { index, draft ->
            ReminderEntity(
                title = draft.title.trim(),
                notes = draft.notes.trim(),
                dueAtMillis = draft.dueAtMillis,
                dueLabel = draft.dueLabel,
                priority = draft.priority,
                isCompleted = false,
                showInWidget = draft.showInWidget,
                sortOrder = startOrder + index,
                sourceNoteId = noteId,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        }

        val ids = reminderDao.insertAll(entities)
        onDataChanged(context)
        ids
    }

    suspend fun addReminder(
        title: String,
        notes: String = "",
        dueAtMillis: Long? = null,
        dueLabel: String? = null,
        priority: ReminderPriority = ReminderPriority.MEDIUM,
        showInWidget: Boolean = true
    ): Long = withContext(NonCancellable) {
        val now = System.currentTimeMillis()
        val nextOrder = reminderDao.getMaxSortOrder() + 1
        val id = reminderDao.insert(
            ReminderEntity(
                title = title.trim(),
                notes = notes.trim(),
                dueAtMillis = dueAtMillis,
                dueLabel = dueLabel,
                priority = priority,
                isCompleted = false,
                showInWidget = showInWidget,
                sortOrder = nextOrder,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        onDataChanged(context)
        id
    }

    suspend fun restoreReminder(entity: ReminderEntity) = withContext(NonCancellable) {
        reminderDao.insert(entity.copy(updatedAtMillis = System.currentTimeMillis()))
        onDataChanged(context)
    }

    suspend fun updateReminder(entity: ReminderEntity) = withContext(NonCancellable) {
        reminderDao.update(entity.copy(updatedAtMillis = System.currentTimeMillis()))
        onDataChanged(context)
    }

    suspend fun toggleCompleted(id: Long): Boolean = withContext(NonCancellable) {
        val existing = reminderDao.getById(id) ?: return@withContext false
        val newState = !existing.isCompleted
        val now = System.currentTimeMillis()
        reminderDao.setCompleted(
            id = id,
            completed = newState,
            completedAt = if (newState) now else null,
            updatedAt = now
        )
        onDataChanged(context)
        newState
    }

    suspend fun setShowInWidget(id: Long, showInWidget: Boolean) = withContext(NonCancellable) {
        reminderDao.setShowInWidget(id, showInWidget, System.currentTimeMillis())
        onDataChanged(context)
    }

    suspend fun deleteReminder(id: Long) = withContext(NonCancellable) {
        reminderDao.deleteById(id)
        onDataChanged(context)
    }

    suspend fun deleteCompleted(): Int = withContext(NonCancellable) {
        val count = reminderDao.deleteCompleted()
        if (count > 0) onDataChanged(context)
        count
    }

    suspend fun reorder(orderedIds: List<Long>) = withContext(NonCancellable) {
        reminderDao.reorderAll(orderedIds, System.currentTimeMillis())
        onDataChanged(context)
    }
}
