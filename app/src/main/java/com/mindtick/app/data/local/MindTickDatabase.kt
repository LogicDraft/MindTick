package com.mindtick.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [ReminderEntity::class, SourceNoteEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class MindTickDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao
    abstract fun sourceNoteDao(): SourceNoteDao

    companion object {
        private const val DB_NAME = "mindtick.db"

        @Volatile
        private var INSTANCE: MindTickDatabase? = null

        fun getInstance(context: Context): MindTickDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MindTickDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
