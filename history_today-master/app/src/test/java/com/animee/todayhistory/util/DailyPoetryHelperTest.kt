package com.animee.todayhistory.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyPoetryHelperTest {

    @Test
    fun quoteForDate_isDeterministicForSameDate() {
        val dates = listOf(
            1 to 1,
            2 to 29,
            3 to 15,
            6 to 21,
            9 to 30,
            12 to 31
        )
        for ((month, day) in dates) {
            val first = DailyPoetryHelper.quoteForDate(month, day)
            val second = DailyPoetryHelper.quoteForDate(month, day)
            assertEquals("Quote mismatch for $month/$day", first, second)
        }
    }

    @Test
    fun quoteForDate_boundaryDatesReturnNonBlankFields() {
        val boundaryDates = listOf(
            1 to 1,    // Jan 1
            2 to 28,   // End of Feb (common year)
            2 to 29,   // Leap day
            3 to 1,    // Spring start
            5 to 31,   // Spring end
            6 to 1,    // Summer start
            8 to 31,   // Summer end
            9 to 1,    // Autumn start
            11 to 30,  // Autumn end
            12 to 1,   // Winter start
            12 to 31   // Dec 31
        )
        for ((month, day) in boundaryDates) {
            val quote = DailyPoetryHelper.quoteForDate(month, day)
            assertTrue("Blank text for $month/$day", quote.text.isNotBlank())
            assertTrue("Blank source for $month/$day", quote.source.isNotBlank())
        }
    }

    @Test
    fun quoteForDate_allMonthsAndDaysReturnNonBlankQuote() {
        for (month in 1..12) {
            for (day in 1..31) {
                val quote = DailyPoetryHelper.quoteForDate(month, day)
                assertTrue("Blank text for $month/$day", quote.text.isNotBlank())
                assertTrue("Blank source for $month/$day", quote.source.isNotBlank())
            }
        }
    }
}
