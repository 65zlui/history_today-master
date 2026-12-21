package com.animee.todayhistory.util

import com.animee.todayhistory.bean.HistoryBean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AlmanacInsightHelperTest {

    @Test
    fun explainBaijiAndChongsha_returnsPlainChinese() {
        val baiji = AlmanacInsightHelper.explainBaiji("甲不开仓财物耗散 子不问卜自惹祸殃")
        assertTrue(baiji.plainText.contains("大额开支") || baiji.plainText.contains("稳妥守财"))
        assertTrue(baiji.plainText.contains("收集信息"))

        val chongsha = AlmanacInsightHelper.explainChongsha("冲鼠(丙子)煞北")
        assertTrue(chongsha.plainText.contains("属鼠"))
        assertTrue(chongsha.plainText.contains("北方"))
    }

    @Test
    fun buildDailyOneLiner_combinesYiJiAndZodiac() {
        val text = AlmanacInsightHelper.buildDailyOneLiner("祈福 纳采", "动土", "冲虎(戊寅)煞南")
        assertTrue(text.contains("属虎"))
        assertTrue(text.contains("祈福"))
        assertTrue(text.contains("动土"))
    }

    @Test
    fun generateQuiz_buildsValidMultipleChoiceQuestions() {
        val events = listOf(
            HistoryBean.ResultBean(date = "1903年12月17日", title = "莱特兄弟试飞成功", e_id = "1"),
            HistoryBean.ResultBean(date = "1968年12月21日", title = "阿波罗8号发射", e_id = "2"),
            HistoryBean.ResultBean(date = "1991年12月21日", title = "独立国家联合体成立", e_id = "3"),
            HistoryBean.ResultBean(date = "2001年12月21日", title = "某重大科技事件", e_id = "4")
        )
        val quiz = AlmanacInsightHelper.generateQuiz(events, maxQuestions = 3, random = Random(42))
        assertEquals(3, quiz.size)
        quiz.forEach { q ->
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.distinct().size)
            assertTrue(q.correctIndex in 0..3)
        }
    }
}
