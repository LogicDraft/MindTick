package com.mindtick.app.data.local

import androidx.room.TypeConverter
import com.mindtick.app.data.model.ReminderPriority

class Converters {
    @TypeConverter
    fun fromPriority(value: ReminderPriority): String = value.name

    @TypeConverter
    fun toPriority(value: String): ReminderPriority = ReminderPriority.fromString(value)
}
