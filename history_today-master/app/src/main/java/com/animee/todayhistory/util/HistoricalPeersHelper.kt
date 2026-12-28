package com.animee.todayhistory.util

import java.util.Calendar
import kotlin.math.abs

/**
 * 「历史上的同龄人」精选历史人物典故库与年龄计算工具。
 */
object HistoricalPeersHelper {

    data class HistoricalPeer(
        val name: String,
        val dynasty: String,
        val age: Int,
        val headline: String,
        val story: String,
        val yearLabel: String
    )

    private val ALL_PEERS: List<HistoricalPeer> = listOf(
        HistoricalPeer("甘罗", "战国·秦", 12, "出使赵国，拜为上卿", "十二岁出使赵国，巧言令色促成秦赵外交大胜，不战而得五城，被秦王拜为上卿。", "约前242年"),
        HistoricalPeer("王勃", "初唐", 14, "入长安应举，惊艳文坛", "十四岁便赴长安应举，献文辞气雄浑，名震京师。", "664年"),
        HistoricalPeer("白居易", "中唐", 16, "赋《赋得古原草送别》", "十六岁携诗卷拜谒顾况，以“野火烧不尽，春风吹又生”惊艳文坛。", "788年"),
        HistoricalPeer("霍去病", "西汉", 17, "率八百轻骑深入大漠", "十七岁任票姚校尉，随卫青出征，率八百精骑远击匈奴，斩获甚众。", "前123年"),
        HistoricalPeer("岳飞", "南宋", 19, "应募从军，志在报国", "十九岁投军抗金，枪法出众，开始驰骋沙场的忠勇一生。", "1122年"),
        HistoricalPeer("辛弃疾", "南宋", 21, "率五十骑夜袭金营", "二十一岁于山东起义，率五十余骑闯入数万金军大营生擒叛徒张安国，南归宋朝。", "1162年"),
        HistoricalPeer("霍去病", "西汉", 22, "封狼居胥，饮马瀚海", "二十二岁领兵北击匈奴两千余里，封狼居胥山，禅于姑衍，创汉代武功巅峰。", "前119年"),
        HistoricalPeer("李白", "盛唐", 22, "仗剑去国，辞亲远游", "二十二岁离开蜀地，沿长江东下漫游天下，写下《渡荆门送别》等豪迈诗篇。", "723年"),
        HistoricalPeer("王维", "盛唐", 21, "高中进士，任大乐丞", "二十一岁金榜题名，诗画双绝，在长安崭露头角。", "721年"),
        HistoricalPeer("苏轼", "北宋", 21, "殿试震惊欧阳修", "二十一岁赴京赶考，一篇《刑赏忠厚之至论》让欧阳修赞叹“吾当避此人出一头地”。", "1057年"),
        HistoricalPeer("欧拉", "近代", 20, "获巴黎科学院论文荣誉奖", "二十岁提交关于船桅最佳排列的论文，显露非凡数学天赋。", "1727年"),
        HistoricalPeer("伽利略", "近代", 19, "发现单摆等时性", "十九岁在比萨大教堂观察摇曳的吊灯，凭借脉搏计时发现单摆等时性规律。", "1583年"),
        HistoricalPeer("牛顿", "近代", 23, "“奇迹年”奠定现代物理", "二十三岁因避鼠疫回到乡下，在短短一年内研究微积分、万有引力与光学色散。", "1666年"),
        HistoricalPeer("杜甫", "盛唐", 24, "漫游齐赵，豪情满怀", "二十四岁游历齐赵之间，写下《望岳》“会当凌绝顶，一览众山小”。", "736年"),
        HistoricalPeer("王勃", "初唐", 25, "登滕王阁作《滕王阁序》", "二十五岁路过南昌，挥毫写就“落霞与孤鹜齐飞，秋水共长天一色”的千古名篇。", "675年"),
        HistoricalPeer("李清照", "宋代", 24, "与赵明诚金石相和", "二十四岁生活于青州，整理金石文物、吟咏填词，度过一段温润清雅的岁月。", "1108年"),
        HistoricalPeer("爱因斯坦", "现代", 26, "发表四篇划时代论文", "二十六岁在瑞士专利局业余研究，一年内发表光电效应、布朗运动、狭义相对论等巨著。", "1905年"),
        HistoricalPeer("诸葛亮", "三国", 27, "隆中对策，出山辅刘", "二十七岁在隆中向刘备剖析天下大势，提出三分天下之策，自此出山辅政。", "207年"),
        HistoricalPeer("居里夫人", "现代", 28, "与皮埃尔结为科研伴侣", "二十八岁在巴黎深入研究物理学与放射性，为日后发现镭元素奠定基础。", "1895年"),
        HistoricalPeer("司马迁", "西汉", 30, "继任太史令，筹划史书", "三十岁承继父职出任太史令，开始系统整理皇家藏书，准备撰写《史记》。", "前108年"),
        HistoricalPeer("李商隐", "晚唐", 30, "诗风渐成，沉郁绵密", "三十岁经历仕途波折，笔下诗句愈发深情隽永，形成独特的朦胧之美。", "842年"),
        HistoricalPeer("范仲淹", "北宋", 32, "任兴化县令，修筑捍海堰", "三十二岁主政地方，体恤民瘼，主持修筑百里海堤造福苏北百姓。", "1021年"),
        HistoricalPeer("达·芬奇", "近代", 30, "赴米兰开启文艺复兴杰作", "三十岁自荐前往米兰，涉猎绘画、机械、建筑与解剖，留下无数手稿与杰作。", "1482年"),
        HistoricalPeer("王羲之", "东晋", 35, "兰亭雅集，挥就《兰亭集序》", "三十五岁邀集名士曲水流觞，微醺之际写下被誉为“天下第一行书”的《兰亭集序》。", "353年"),
        HistoricalPeer("莫扎特", "近代", 35, "创作《魔笛》与《安魂曲》", "三十五岁依然保持惊人创作激情，留下多部不朽歌剧与交响经典。", "1791年"),
        HistoricalPeer("鲁迅", "近现代", 37, "发表《狂人日记》", "三十七岁发表中国现代文学史上第一篇白话短篇小说《狂人日记》。", "1918年"),
        HistoricalPeer("苏轼", "北宋", 39, "密州出猎，作《江城子》", "三十九岁任密州知州，豪情万丈写下“会挽雕弓如满月，西北望，射天狼”。", "1075年"),
        HistoricalPeer("司马迁", "西汉", 42, "忍辱发愤著《史记》", "四十二岁身处逆境仍坚持完成“史家之绝唱，无韵之《离骚》”。", "前96年"),
        HistoricalPeer("郑和", "明代", 34, "首次奉命下西洋", "三十四岁率领庞大船队从太仓起航，开启七下西洋的航海壮举。", "1405年"),
        HistoricalPeer("钱学森", "现代", 44, "冲破阻挠回国效力", "四十四岁历经曲折回到祖国，投身火箭与航天事业奠基工作。", "1955年"),
        HistoricalPeer("陶渊明", "东晋", 41, "辞官归隐，作《归去来兮辞》", "四十一岁不为五斗米折腰，辞去彭泽县令，回归田园写就宁静诗篇。", "405年"),
        HistoricalPeer("屠呦呦", "现代", 42, "团队成功提取青蒿素", "四十二岁在中医古籍《肘后备急方》中获得灵感，带领团队成功提取出青蒿素。", "1972年"),
        HistoricalPeer("白居易", "中唐", 44, "作《琵琶行》传唱千古", "四十四岁贬居江州司马，于浔阳江头听琵琶女演奏，写下“同是天涯沦落人”。", "816年"),
        HistoricalPeer("宋应星", "明代", 50, "刊刻《天工开物》", "五十岁汇总中国古代农业与手工业技艺，成书《天工开物》。", "1637年"),
        HistoricalPeer("李时珍", "明代", 55, "历时多年编纂《本草纲目》", "五十五岁已行万里路、访百草，潜心校订医药典籍《本草纲目》。", "1573年"),
        HistoricalPeer("徐霞客", "明代", 51, "踏上西南万里考察", "五十一岁依然背起行囊深入西南山川，记录喀斯特地貌与河流源头。", "1636年"),
        HistoricalPeer("孔子", "春秋", 55, "开始周游列国传道", "五十五岁离开鲁国，率弟子周游列国十四年，传播仁政与礼乐思想。", "前497年"),
        HistoricalPeer("王阳明", "明代", 50, "正式提出“致良知”", "五十岁在历经龙场悟道与平乱之后，提炼出心学核心“致良知”。", "1521年"),
        HistoricalPeer("齐白石", "近现代", 57, "开启“衰年变法”", "五十七岁勇于突破传统画风，创立独具神韵的红花墨叶派。", "1920年"),
        HistoricalPeer("吴承恩", "明代", 60, "晚年潜心润色《西游记》", "六十岁以后淡泊仕途，专心整理润色神魔小说《西游记》，终成四大名著之一。", "约1566年"),
        HistoricalPeer("袁隆平", "现代", 43, "育成首批强优势杂交水稻", "四十三岁带领团队在南繁基地培育出首批强优势杂交水稻，开启“东方魔稻”新纪元。", "1973年"),
        HistoricalPeer("司马光", "北宋", 65, "历经十九年完成《资治通鉴》", "六十五岁主持编纂完成的编年体通史巨著《资治通鉴》正式呈进朝廷。", "1084年")
    )

    fun calculateAge(
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        nowCal: Calendar = Calendar.getInstance()
    ): Int {
        var age = nowCal.get(Calendar.YEAR) - birthYear
        val curMonth = nowCal.get(Calendar.MONTH) + 1
        val curDay = nowCal.get(Calendar.DAY_OF_MONTH)
        if (curMonth < birthMonth || (curMonth == birthMonth && curDay < birthDay)) {
            age--
        }
        return age.coerceIn(10, 80)
    }

    /**
     * 优先返回同岁人物；若该年龄匹配不足 [minCount]，则按年龄差由近及远补齐。
     */
    fun peersForAge(age: Int, minCount: Int = 3, maxCount: Int = 5): List<HistoricalPeer> {
        val target = age.coerceIn(10, 80)
        val exact = ALL_PEERS.filter { it.age == target }
        if (exact.size >= minCount) {
            return exact.take(maxCount)
        }
        val others = ALL_PEERS
            .filter { it.age != target }
            .sortedWith(compareBy({ abs(it.age - target) }, { it.age }, { it.name }))
        return (exact + others.take(minCount - exact.size)).take(maxCount)
    }
}
