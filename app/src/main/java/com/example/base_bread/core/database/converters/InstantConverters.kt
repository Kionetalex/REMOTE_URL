package com.example.base_bread.core.database.converters

import androidx.room.TypeConverter
import java.time.Instant

class InstantConverters {

    @TypeConverter
    fun fromEpochMillis(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun instantToEpochMillis(value: Instant?): Long? = value?.toEpochMilli()
}
