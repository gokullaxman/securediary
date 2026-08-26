package com.example.securediary.data.local.entity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ConvertersTest {

    private lateinit var converters: Converters

    @Before
    fun setUp() {
        converters = Converters()
    }

    @Test
    fun fromLocalDate_convertsToIsoString() {
        val date = LocalDate.of(2026, 8, 25)
        val result = converters.fromLocalDate(date)
        assertEquals("2026-08-25", result)
    }

    @Test
    fun toLocalDate_parsesIsoString() {
        val dateString = "2026-08-25"
        val result = converters.toLocalDate(dateString)
        assertEquals(LocalDate.of(2026, 8, 25), result)
    }

    @Test
    fun localDate_nullHandling() {
        assertNull(converters.fromLocalDate(null))
        assertNull(converters.toLocalDate(null))
        assertNull(converters.toLocalDate(""))
    }

    @Test
    fun fromMood_convertsToName() {
        assertEquals("HAPPY", converters.fromMood(Mood.HAPPY))
        assertEquals("ANXIOUS", converters.fromMood(Mood.ANXIOUS))
        assertEquals("GRATEFUL", converters.fromMood(Mood.GRATEFUL))
    }

    @Test
    fun toMood_parsesName() {
        assertEquals(Mood.HAPPY, converters.toMood("HAPPY"))
        assertEquals(Mood.HAPPY, converters.toMood("happy"))
        assertEquals(Mood.SAD, converters.toMood("SAD"))
        assertEquals(Mood.NEUTRAL, converters.toMood("NEUTRAL"))
        assertEquals(Mood.EXCITED, converters.toMood("EXCITED"))
        assertEquals(Mood.ANGRY, converters.toMood("ANGRY"))
        assertEquals(Mood.TIRED, converters.toMood("TIRED"))
    }

    @Test
    fun mood_nullAndInvalidHandling() {
        assertNull(converters.fromMood(null))
        assertNull(converters.toMood(null))
        assertNull(converters.toMood(""))
        assertNull(converters.toMood("INVALID_MOOD"))
    }
}
