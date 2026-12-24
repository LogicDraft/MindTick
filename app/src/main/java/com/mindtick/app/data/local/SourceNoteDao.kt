package com.mindtick.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceNoteDao {
    @Query("SELECT * FROM source_notes ORDER BY createdAtMillis DESC LIMIT 20")
    fun observeRecent(): Flow<List<SourceNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: SourceNoteEntity): Long

    @Query("DELETE FROM source_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}
