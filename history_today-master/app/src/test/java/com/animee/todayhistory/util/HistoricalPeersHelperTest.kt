package com.animee.todayhistory.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class HistoricalPeersHelperTest {

    @Test
    fun peersForAge_returnsExactMatchesFirst() {
        val peers22 = HistoricalPeersHelper.peersForAge(22)
        assertTrue(peers22.size >= 3)
        assertEquals(22, peers22[0].age)
        assertTrue(peers22.any { it.name == "霍去病" })
        assertTrue(peers22.any { it.name == "李白" })
    }

    @Test
    fun peersForAge_alwaysReturnsAtLeastMinCountAcrossRange() {
        for (age in listOf(10, 15, 18, 25, 30, 38, 50, 65, 80)) {
            val peers = HistoricalPeersHelper.peersForAge(age, minCount = 3, maxCount = 5)
            assertTrue("Expected at least 3 peers for age $age", peers.size >= 3)
            assertTrue(peers.all { it.name.isNotBlank() && it.headline.isNotBlank() && it.story.isNotBlank() })
        }
    }

    @Test
    fun calculateAge_handlesBirthdayBeforeAndAfterToday() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 26, 12, 0, 0)
        }
        assertEquals(26, HistoricalPeersHelper.calculateAge(2000, 12, 26, now))
        assertEquals(25, HistoricalPeersHelper.calculateAge(2000, 12, 27, now))
        assertEquals(28, HistoricalPeersHelper.calculateAge(1998, 5, 1, now))
    }
}
