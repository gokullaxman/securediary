package com.example.securediary.data.local.entity

import androidx.room.TypeConverter
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class Converters {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? {
        return date?.format(dateFormatter)
    }

    @TypeConverter
    fun toLocalDate(dateString: String?): LocalDate? {
        return if (!dateString.isNullOrBlank()) {
            LocalDate.parse(dateString, dateFormatter)
        } else {
            null
        }
    }

    @TypeConverter
    fun fromMood(mood: Mood?): String? {
        return mood?.name
    }

    @TypeConverter
    fun toMood(moodName: String?): Mood? {
        return Mood.fromString(moodName)
    }
}
