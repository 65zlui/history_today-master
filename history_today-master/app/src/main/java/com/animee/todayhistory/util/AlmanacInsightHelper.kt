package com.animee.todayhistory.util

import com.animee.todayhistory.bean.HistoryBean
import kotlin.random.Random

/**
 * 黄历术语白话解读 + 每日历史冷知识小问答生成工具（纯本地、离线可用）
 * 后续若接入服务端或大模型，可直接替换此层数据来源而不影响 Compose UI
 */
object AlmanacInsightHelper {

    data class InsightCardData(
        val category: String,
        val original: String,
        val plainText: String,
        val tip: String,
        val isPositive: Boolean = true
    )

    data class QuizQuestion(
        val prompt: String,
        val options: List<String>,
        val correctIndex: Int,
        val explanation: String,
        val eventId: String? = null,
        val eventDate: String? = null
    )

    private val BAIJI_STEM_MAP = mapOf(
        "甲" to "今天尽量别折腾大额开支或仓促开仓放粮，稳妥守财更安心。",
        "乙" to "适合安静休养，别急着做大变动，也少在植物/环境上大动干戈。",
        "丙" to "情绪容易躁动，重要事情多三思，尽量少跟人争辩或大办灶务。",
        "丁" to "别轻易理发或动刀剪，也少熬夜耗神，照顾好细节和状态。",
        "戊" to "今天不适合大兴土木或彻底翻新计划，把现有工作收尾更稳。",
        "己" to "容易踩小坑或被误解，签署文件、做决定前多核对一遍。",
        "庚" to "做事别太强硬，沟通留三分余地，也适合放下无谓的执念。",
        "辛" to "适合调理情绪和健康，尽量避免在今天做剧烈冲突性的改变。",
        "壬" to "遇事别急着“放水”妥协或盲目推进，看清形势再出手。",
        "癸" to "容易感到疲惫或心浮气躁，说话柔和一点、多喝水早点休息。"
    )

    private val BAIJI_BRANCH_MAP = mapOf(
        "子" to "重要问询、占断或拍板决定可以缓一缓，先收集信息。",
        "丑" to "今天别太钻牛角尖，顺势而为比硬顶更省力。",
        "寅" to "注意口舌与人情往来，少说无谓的承诺。",
        "卯" to "今天适合保持节奏，不必强行打破原有习惯。",
        "辰" to "心态放平、少纠结得失，别为小事内耗。",
        "巳" to "远行或大计划建议提前规划备选方案，别说走就走。",
        "午" to "午后容易犯困或上火，重要事情尽量放上午完成。",
        "未" to "饮食清淡点，注意肠胃舒适，别暴饮暴食。",
        "申" to "注意作息规律，别熬夜透支精力。",
        "酉" to "待客或聚会量力而行，保持舒服的社交距离。",
        "戌" to "遇到意见不合先冷静沟通，少发火更顺利。",
        "亥" to "别急着做重大承诺，早睡养神，明天状态更好。"
    )

    private val DIRECTION_MAP = mapOf(
        "东" to "东方",
        "南" to "南方",
        "西" to "西方",
        "北" to "北方"
    )

    private val GOD_GLOSSARY = mapOf(
        "天德" to "象征贵人与好运加持，遇到卡点多向长辈或朋友请教。",
        "月德" to "寓意温和顺遂、化解小摩擦，适合推进合作与沟通。",
        "天恩" to "整体氛围友善，适合表达感谢、修复关系。",
        "母仓" to "利好积累与学习，适合存钱、整理笔记、打基础。",
        "三合" to "人缘不错，适合团队协作、约见老友或谈合作。",
        "六合" to "容易达成共识，适合推进协商、签约或约会。",
        "吉期" to "适合开启一个小计划，迈出第一步往往更顺。",
        "玉堂" to "思路清晰、适合处理文书、学习和创意工作。",
        "青龙" to "运势相对明朗，保持积极行动更容易收到好反馈。",
        "明堂" to "利于把事情说清楚、做展示或对外沟通。",
        "金匮" to "利于财务规划、复盘预算或整理资产。",
        "宝光" to "灵感不错，适合尝试新方法或记录好点子。",
        "月破" to "容易出现临时变动，重要日程记得多留缓冲时间。",
        "岁破" to "适合稳扎稳打，少冲动做大决定。",
        "五虚" to "别把精力分散在太多事上，先抓最核心的一件。",
        "血支" to "出行和运动注意防磕碰，动作慢一点更安全。",
        "往亡" to "出门多检查证件钥匙，预留充足通勤时间。",
        "天吏" to "遵守规则流程，处理正式事务别图省事。",
        "致死" to "听起来吓人，其实只是提醒今天稳一点、别冒险。",
        "白虎" to "容易情绪上头，遇事深呼吸，少跟人硬碰硬。",
        "朱雀" to "谨防口舌误会，重要沟通尽量留文字记录。",
        "玄武" to "防丢三落四和信息误传，转账或付款多核实。",
        "天刑" to "按规矩办事、别踩红线，谨慎处理细节。",
        "五墓" to "推进节奏可能偏慢，适合沉淀整理而非强推。"
    )

    fun buildDailyOneLiner(yi: String?, ji: String?, chongsha: String?): String {
        val yiFirst = yi?.split(" ", "、", "，", ",")?.firstOrNull { it.isNotBlank() }
        val jiFirst = ji?.split(" ", "、", "，", ",")?.firstOrNull { it.isNotBlank() }
        val chongMatch = Regex("""冲([鼠牛虎兔龙蛇马羊猴鸡狗猪])""").find(chongsha.orEmpty())
        val zodiacTip = chongMatch?.groupValues?.get(1)?.let { "属${it}的朋友今天稳中求进，" }.orEmpty()

        return when {
            yiFirst != null && jiFirst != null ->
                "${zodiacTip}适合「$yiFirst」，少碰「$jiFirst」，把节奏放舒服最顺。"
            yiFirst != null ->
                "${zodiacTip}今天利好「$yiFirst」，顺势而为就好。"
            else ->
                "心态稳、节奏慢，今天把最想完成的一件小事做好就很棒。"
        }
    }

    fun explainBaiji(raw: String?): InsightCardData {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) {
            return InsightCardData(
                category = "彭祖百忌",
                original = "暂无数据",
                plainText = "今天没有获取到彭祖百忌词条。",
                tip = "保持良好作息和轻松心态即可。"
            )
        }
        val stemHint = BAIJI_STEM_MAP.entries.firstOrNull { text.startsWith(it.key) }?.value
            ?: BAIJI_STEM_MAP.entries.firstOrNull { text.contains(it.key) }?.value
        val branchHint = BAIJI_BRANCH_MAP.entries.firstOrNull { text.contains(it.key) }?.value

        val plain = listOfNotNull(stemHint, branchHint).joinToString(" ")
            .ifEmpty { "古人用它提醒今天少冲动、多留心生活与处事细节。" }

        return InsightCardData(
            category = "彭祖百忌",
            original = text,
            plainText = plain,
            tip = "古法讲究“避开浮躁”，现代理解就是提醒你今天注意沟通与休息。"
        )
    }

    fun explainChongsha(raw: String?): InsightCardData {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) {
            return InsightCardData(
                category = "冲煞解读",
                original = "暂无数据",
                plainText = "今天没有获取到冲煞信息。",
                tip = "出门多留意路况与天气。",
                isPositive = false
            )
        }
        val zodiac = Regex("""冲([鼠牛虎兔龙蛇马羊猴鸡狗猪])""").find(text)?.groupValues?.get(1)
        val dirKey = Regex("""煞([东西南北])""").find(text)?.groupValues?.get(1)
        val dir = dirKey?.let { DIRECTION_MAP[it] }

        val plain = buildString {
            if (zodiac != null) {
                append("属${zodiac}的朋友今天可能会觉得节奏略紧，重要决定或大额开销可以多思考一步。")
            } else {
                append("今天的气场偏动，做事尽量求稳不求快。")
            }
            if (dir != null) {
                append(" 往${dir}出行或办事时提前留好余量，少着急。")
            }
        }
        return InsightCardData(
            category = "冲煞解读",
            original = text,
            plainText = plain,
            tip = "“冲煞”不是坏运气的判决，而是古人给的温柔防踩坑提示。",
            isPositive = false
        )
    }

    fun explainGods(category: String, raw: String?, isPositive: Boolean): InsightCardData {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) {
            return InsightCardData(
                category = category,
                original = "暂无数据",
                plainText = if (isPositive) "今日吉神信息暂缺，平常心即为好日。" else "今日暂无特别忌讳的凶神提醒。",
                tip = if (isPositive) "保持积极行动就能攒好运。" else "稳妥做事、早点休息。",
                isPositive = isPositive
            )
        }
        val tokens = text.split(" ", "、", "，", ",").map { it.trim() }.filter { it.isNotEmpty() }
        val matched = tokens.mapNotNull { token ->
            GOD_GLOSSARY[token]?.let { "· $token：$it" }
        }.take(3)

        val plain = if (matched.isNotEmpty()) {
            matched.joinToString("\n")
        } else {
            if (isPositive) {
                "这些传统吉神多代表顺利、贵人与好时机，适合带着好心情去推进想做的事。"
            } else {
                "传统名词听起来略严肃，本质只是提醒今天注意沟通、出行与细节核对。"
            }
        }

        return InsightCardData(
            category = category,
            original = text,
            plainText = plain,
            tip = if (isPositive) "顺势借力，适合把拖延的小事推进一点。" else "理性看待，当成今天的“避坑备忘录”。",
            isPositive = isPositive
        )
    }

    /**
     * 基于当天历史事件列表自动生成冷知识选择题（最多 maxQuestions 题）
     */
    fun generateQuiz(
        events: List<HistoryBean.ResultBean>,
        maxQuestions: Int = 5,
        random: Random = Random.Default
    ): List<QuizQuestion> {
        val valid = events.filter {
            !it.title.isNullOrBlank() && EraFilterHelper.parseYear(it.date) != null
        }
        if (valid.size < 4) return emptyList()

        val allYears = valid.mapNotNull { EraFilterHelper.parseYear(it.date) }.distinct()
        val chosen = valid.shuffled(random).take(maxQuestions)

        return chosen.map { target ->
            val targetYear = EraFilterHelper.parseYear(target.date)!!
            val targetYearLabel = formatYear(targetYear)
            val distractors = allYears
                .filter { it != targetYear }
                .shuffled(random)
                .take(3)
                .toMutableList()

            // 如果不同年份不足 3 个，用邻近年份补齐
            var offset = 7
            while (distractors.size < 3) {
                val fakeYear = (targetYear + offset).coerceAtLeast(1)
                if (fakeYear != targetYear && fakeYear !in distractors) {
                    distractors.add(fakeYear)
                }
                offset += 11
            }

            val options = (listOf(targetYearLabel) + distractors.map { formatYear(it) }).shuffled(random)
            val correctIndex = options.indexOf(targetYearLabel)

            QuizQuestion(
                prompt = "「${target.title!!.trim()}」发生在哪一年？",
                options = options,
                correctIndex = correctIndex,
                explanation = "正确答案是 $targetYearLabel（${target.date.orEmpty()}）：${target.title.trim()}",
                eventId = target.e_id,
                eventDate = target.date
            )
        }
    }

    private fun formatYear(year: Int): String {
        return if (year < 0) "公元前${-year}年" else "${year}年"
    }
}
