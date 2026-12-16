package com.asu.fcis.scribl

import com.asu.fcis.scribl.data.Converters
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ConvertersTest {

    private lateinit var converters: Converters

    @Before
    fun setUp() {
        converters = Converters()
    }

    @Test
    fun dateToTimestamp_returnsMilliseconds() {
        assertEquals(1000L, converters.dateToTimestamp(Date(1000L)))
    }

    @Test
    fun fromTimestamp_returnsDate() {
        assertEquals(Date(1000L), converters.fromTimestamp(1000L))
    }

    @Test
    fun fromTimestamp_zero_returnsEpochDate() {
        assertEquals(Date(0L), converters.fromTimestamp(0L))
    }

    @Test
    fun roundTrip_keepsSameDate() {
        val date = Date(1_700_000_000_000L)

        val result = converters.fromTimestamp(converters.dateToTimestamp(date))

        assertEquals(date, result)
    }

    @Test
    fun nullDate_returnsNull() {
        assertNull(converters.dateToTimestamp(null))
    }

    @Test
    fun nullTimestamp_returnsNull() {
        assertNull(converters.fromTimestamp(null))
    }
}
