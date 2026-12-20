package com.animee.todayhistory.reminder

import com.animee.todayhistory.widget.WidgetDataStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MorningBriefSchedulerTest {

    @Test
    fun computeNextTriggerTimeMillis_returnsSameDayWhenInFuture() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 21, 7, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val next = MorningBriefScheduler.computeNextTriggerTimeMillis(8, 0, now)
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(21, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
    }

    @Test
    fun computeNextTriggerTimeMillis_returnsNextDayWhenPassed() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 21, 8, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val next = MorningBriefScheduler.computeNextTriggerTimeMillis(8, 0, now)
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(22, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
    }

    @Test
    fun buildBriefText_formatsHuangLiAndHistoryEvent() {
        val snapshot = WidgetDataStore.Snapshot(
            date = "2026-12-21",
            yangli = "2026-12-21",
            yinli = "丙午年冬月十三",
            yi = "祈福 纳采 订盟",
            ji = "动土 破土",
            eventId = "123",
            eventDate = "1968年12月21日",
            eventTitle = "阿波罗8号发射升空"
        )
        val (title, body) = MorningBriefScheduler.buildBriefText(snapshot)
        assertTrue(title.contains("丙午年冬月十三"))
        assertTrue(body.contains("宜：祈福 纳采 订盟"))
        assertTrue(body.contains("忌：动土 破土"))
        assertTrue(body.contains("阿波罗8号发射升空"))
    }
}
