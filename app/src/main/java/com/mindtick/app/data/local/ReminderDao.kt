package com.mindtick.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY sortOrder ASC, createdAtMillis DESC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE showInWidget = 1 ORDER BY isCompleted ASC, sortOrder ASC, createdAtMillis DESC")
    fun observeWidgetReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE showInWidget = 1 ORDER BY isCompleted ASC, sortOrder ASC, createdAtMillis DESC")
    suspend fun getWidgetRemindersSnapshot(): List<ReminderEntity>

    @Query("SELECT * FROM reminders ORDER BY sortOrder ASC, createdAtMillis DESC")
    suspend fun getAllSnapshot(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ReminderEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM reminders")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<ReminderEntity>): List<Long>

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Delete
    suspend fun delete(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM reminders WHERE isCompleted = 1")
    suspend fun deleteCompleted(): Int

    @Query(
        "UPDATE reminders SET isCompleted = :completed, completedAtMillis = :completedAt, updatedAtMillis = :updatedAt WHERE id = :id"
    )
    suspend fun setCompleted(id: Long, completed: Boolean, completedAt: Long?, updatedAt: Long): Int

    @Query("UPDATE reminders SET showInWidget = :showInWidget, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun setShowInWidget(id: Long, showInWidget: Boolean, updatedAt: Long): Int

    @Query("UPDATE reminders SET sortOrder = :sortOrder, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: Long)

    @Transaction
    suspend fun reorderAll(orderedIds: List<Long>, updatedAt: Long) {
        orderedIds.forEachIndexed { index, id ->
            updateSortOrder(id, index, updatedAt)
        }
    }
}
