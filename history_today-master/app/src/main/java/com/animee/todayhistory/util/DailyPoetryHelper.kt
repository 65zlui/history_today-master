package com.animee.todayhistory.util

/**
 * 每日诗词 / 名言签文（按季节与日期确定性匹配，纯本地离线可用）
 */
object DailyPoetryHelper {

    data class DailyQuote(
        val text: String,
        val source: String
    )

    private val SPRING_QUOTES = listOf(
        DailyQuote("草长莺飞二月天，拂堤杨柳醉春烟。", "高鼎《村居》"),
        DailyQuote("好雨知时节，当春乃发生。", "杜甫《春夜喜雨》"),
        DailyQuote("等闲识得东风面，万紫千红总是春。", "朱熹《春日》"),
        DailyQuote("春风得意马蹄疾，一日看尽长安花。", "孟郊《登科后》"),
        DailyQuote("人间四月芳菲尽，山寺桃花始盛开。", "白居易《大林寺桃花》"),
        DailyQuote("迟日江山丽，春风花草香。", "杜甫《绝句》"),
        DailyQuote("竹外桃花三两枝，春江水暖鸭先知。", "苏轼《惠崇春江晚景》"),
        DailyQuote("莫道桑榆晚，为霞尚满天。", "刘禹锡《酬乐天咏老见示》")
    )

    private val SUMMER_QUOTES = listOf(
        DailyQuote("接天莲叶无穷碧，映日荷花别样红。", "杨万里《晓出净慈寺送林子方》"),
        DailyQuote("小荷才露尖尖角，早有蜻蜓立上头。", "杨万里《小池》"),
        DailyQuote("绿树阴浓夏日长，楼台倒影入池塘。", "高骈《山亭夏日》"),
        DailyQuote("明月别枝惊鹊，清风半夜鸣蝉。", "辛弃疾《西江月》"),
        DailyQuote("长风破浪会有时，直挂云帆济沧海。", "李白《行路难》"),
        DailyQuote("纸上得来终觉浅，绝知此事要躬行。", "陆游《冬夜读书示子聿》"),
        DailyQuote("山重水复疑无路，柳暗花明又一村。", "陆游《游山西村》"),
        DailyQuote("欲穷千里目，更上一层楼。", "王之涣《登鹳雀楼》")
    )

    private val AUTUMN_QUOTES = listOf(
        DailyQuote("自古逢秋悲寂寥，我言秋日胜春朝。", "刘禹锡《秋词》"),
        DailyQuote("空山新雨后，天气晚来秋。", "王维《山居秋暝》"),
        DailyQuote("停车坐爱枫林晚，霜叶红于二月花。", "杜牧《山行》"),
        DailyQuote("一年好景君须记，最是橙黄橘绿时。", "苏轼《赠刘景文》"),
        DailyQuote("落霞与孤鹜齐飞，秋水共长天一色。", "王勃《滕王阁序》"),
        DailyQuote("但愿人长久，千里共婵娟。", "苏轼《水调歌头》"),
        DailyQuote("明月松间照，清泉石上流。", "王维《山居秋暝》"),
        DailyQuote("行到水穷处，坐看云起时。", "王维《终南别业》")
    )

    private val WINTER_QUOTES = listOf(
        DailyQuote("绿蚁新醅酒，红泥小火炉。晚来天欲雪，能饮一杯无？", "白居易《问刘十九》"),
        DailyQuote("墙角数枝梅，凌寒独自开。", "王安石《梅花》"),
        DailyQuote("柴门闻犬吠，风雪夜归人。", "刘长卿《逢雪宿芙蓉山主人》"),
        DailyQuote("忽如一夜春风来，千树万树梨花开。", "岑参《白雪歌送武判官归京》"),
        DailyQuote("天时人事日相催，冬至阳生春又来。", "杜甫《小至》"),
        DailyQuote("疏影横斜水清浅，暗香浮动月黄昏。", "林逋《山园小梅》"),
        DailyQuote("千山鸟飞绝，万径人踪灭。", "柳宗元《江雪》"),
        DailyQuote("岁寒，然后知松柏之后凋也。", "《论语·子罕》"),
        DailyQuote("竹杖芒鞋轻胜马，谁怕？一蓑烟雨任平生。", "苏轼《定风波》")
    )

    fun quoteForDate(month: Int, day: Int): DailyQuote {
        val pool = when (month) {
            3, 4, 5 -> SPRING_QUOTES
            6, 7, 8 -> SUMMER_QUOTES
            9, 10, 11 -> AUTUMN_QUOTES
            else -> WINTER_QUOTES
        }
        val index = ((month * 31 + day) and 0x7FFFFFFF) % pool.size
        return pool[index]
    }
}
