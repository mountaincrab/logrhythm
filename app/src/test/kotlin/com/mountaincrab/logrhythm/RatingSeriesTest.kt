package com.mountaincrab.logrhythm.ui.history

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class RatingSeriesTest {
    private val start = LocalDate.of(2026, 12, 1)
    private val entries = listOf(
        RatingEntry(start.minusDays(2).atTime(12, 0), 5),
        RatingEntry(start.atTime(6, 0), 1),
        RatingEntry(start.atTime(18, 0), 3),
        RatingEntry(start.plusDays(1).atTime(12, 0), 2),
    )

    @Test fun dailyMaxKeepsOnlyHighestRating() {
        val series = ratingSeries(entries, start, start.plusDays(1), false, null)
        assertEquals(listOf(3, 2), series.dots.map { it.entry.rating })
        assertEquals(2.5, series.average)
        assertTrue(series.rolling.isEmpty())
    }

    @Test fun rollingCountsEntriesAndIncludesEarlierDaysOnlyInLine() {
        val series = ratingSeries(entries, start, start.plusDays(4), true, 3)
        assertEquals(2.0, series.average)
        assertEquals(listOf(3f, 2f, 2f, 2f, null), series.rolling)
        assertTrue(series.dots[0].x < series.dots[1].x)
    }

    @Test fun windowDoesNotChangeVisibleRatingsOrHeadline() {
        val off = ratingSeries(entries, start, start, true, null)
        assertTrue(off.rolling.isEmpty())
        for (days in listOf(3, 7, 14, 30)) {
            val series = ratingSeries(entries, start, start, true, days)
            assertEquals(off.dots, series.dots)
            assertEquals(off.average, series.average)
            assertEquals(listOf(3f), series.rolling)
        }
        assertNull(ratingSeries(emptyList(), start, start, true, 7).average)
    }
}
