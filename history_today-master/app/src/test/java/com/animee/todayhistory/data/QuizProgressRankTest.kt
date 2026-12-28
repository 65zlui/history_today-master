package com.animee.todayhistory.data

import com.animee.todayhistory.data.QuizProgressStore.HistorianRank
import org.junit.Assert.assertEquals
import org.junit.Test

class QuizProgressRankTest {

    @Test
    fun rankForCorrectCount_matchesThresholds() {
        assertEquals(HistorianRank.SHUTONG, QuizProgressStore.rankForCorrectCount(-1))
        assertEquals(HistorianRank.SHUTONG, QuizProgressStore.rankForCorrectCount(0))
        assertEquals(HistorianRank.SHUTONG, QuizProgressStore.rankForCorrectCount(9))
        assertEquals(HistorianRank.XIUCAI, QuizProgressStore.rankForCorrectCount(10))
        assertEquals(HistorianRank.XIUCAI, QuizProgressStore.rankForCorrectCount(19))
        assertEquals(HistorianRank.HANLIN, QuizProgressStore.rankForCorrectCount(20))
        assertEquals(HistorianRank.HANLIN, QuizProgressStore.rankForCorrectCount(39))
        assertEquals(HistorianRank.TAISHILING, QuizProgressStore.rankForCorrectCount(40))
        assertEquals(HistorianRank.TAISHILING, QuizProgressStore.rankForCorrectCount(120))
    }

    @Test
    fun rankProgress_computesExpectedFraction() {
        assertEquals(0f, QuizProgressStore.rankProgress(0), 0.001f)
        assertEquals(0.5f, QuizProgressStore.rankProgress(5), 0.001f)
        assertEquals(0.6f, QuizProgressStore.rankProgress(16), 0.001f)
        assertEquals(0.5f, QuizProgressStore.rankProgress(30), 0.001f)
        assertEquals(1f, QuizProgressStore.rankProgress(40), 0.001f)
        assertEquals(1f, QuizProgressStore.rankProgress(88), 0.001f)
    }

    @Test
    fun overallRankProgress_alignsWithFourMilestones() {
        assertEquals(0f, QuizProgressStore.overallRankProgress(0), 0.001f)
        assertEquals(1f / 6f, QuizProgressStore.overallRankProgress(5), 0.001f)
        assertEquals(1f / 3f, QuizProgressStore.overallRankProgress(10), 0.001f)
        assertEquals(0.5f, QuizProgressStore.overallRankProgress(15), 0.001f)
        assertEquals(2f / 3f, QuizProgressStore.overallRankProgress(20), 0.001f)
        assertEquals(5f / 6f, QuizProgressStore.overallRankProgress(30), 0.001f)
        assertEquals(1f, QuizProgressStore.overallRankProgress(40), 0.001f)
        assertEquals(1f, QuizProgressStore.overallRankProgress(88), 0.001f)
    }
}
