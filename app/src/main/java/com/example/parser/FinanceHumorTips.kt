package com.example.parser

import com.example.model.TipRotationMode
import kotlin.random.Random

data class RapidTapState(
    val count: Int = 0,
    val firstTapMillis: Long = 0L,
    val lastTapMillis: Long = 0L,
    val triggered: Boolean = false
)

object FinanceHumorTips {
    val tips: List<String> = listOf(
        "复利是世界第八大奇迹——前提是你不是在还信用卡最低还款。",
        "沉没成本不是成本：那张办了没去过几次的健身年卡，其实在刷卡那秒就结束了。",
        "所谓「24 期免息」，本质上是让你产生「四舍五入不要钱」的错觉。",
        "通货膨胀是唯一不用你加班也会自动上涨的东西。",
        "别担心月光，把花出去的钱看作在支持实体经济，格局一下就打开了。",
        "分散投资确实能降低风险，但前提是你的本金足够被分成两份。",
        "记账不能直接让你暴富，但能让你看清自己到底是怎么变穷的。",
        "所谓「平替」，往往是先买一个便宜的失望，再买一个贵的原版，共花两份钱。",
        "不要因为打折而买不需要的东西：原价 1000 打三折也是亏 300，不是赚 700。",
        "应急备用金的真正作用，是让你在周一早上有底气把辞职信放进草稿箱。",
        "「先享后付」并没有消灭账单，只是把快乐提前、把痛苦加上了利息。",
        "财务自由的第一步：分清「我需要」和「算法觉得我需要」。",
        "拿铁效应的真相：不喝咖啡确实省不出房子，但看清小额漏斗能保住月底的体面。",
        "别在深夜做任何消费决策——人在困的时候，对数字最宽容。",
        "如果一笔支出需要靠「人生苦短及时行乐」来说服自己，它大概率超预算了。",
        "高收益承诺通常对应两种结局：要么是骗局，要么你是那个流动性提供者。",
        "发工资那天是你在公司最具人格魅力的五分钟，随后你就要靠花呗维持剩下二十九天的体面。",
        "所谓「财务状况稳定」，就是每个月都很稳定地把卡里的钱按时清空。",
        "只要记账记到足够麻木，账单上的红字就会从焦虑升华成一种统计美学。",
        "医生说少生气能多活十年；我看了一眼银行余额，决定先把那十年的生活费省下来。",
        "「报复性消费」的受害者通常只有一个人，而且正是按下确认支付的你自己。",
        "很多人说钱买不到快乐，主要是因为他们的预算只够买到凑单免运费。",
        "早知道人生最大的固定开销是活着，当年就不该答应这个长期订阅制。",
        "当你开始计算时薪够买几杯奶茶时，恭喜，你已经成功把时间货币化了。",
        "所谓长期主义投资：套牢之前叫价值发现，套牢之后叫陪它慢慢变老。",
        "熬夜加班赚来的体检费，刚好用来证明熬夜加班确实伤身体，商业闭环达成。",
        "每次怀疑自己是不是变有钱了就翻一翻账单，果然，连穷都是有理有据的。",
        "成年人的崩溃往往从看到「自动续费成功」开始，而取消按钮永远藏在第四层菜单。",
        "别灰心，你今天的每一笔冲动消费，都在为月底吃泡面的自己提前制造戏剧冲突。",
        "预算这东西就像新年健身计划：写下来的那一刻，多巴胺就已经先结清了。",
        "真正的断舍离不是扔掉不需要的东西，而是余额帮我主动断了消费念头。",
        "熬夜抢到的满减神券，本质上是平台雇你半夜免费当了一小时数学童工。",
        "每当我想放弃努力，看看账单里的房租和分期，瞬间又燃起了满满的求生欲。",
        "人到一定年纪就会发现，唯一稳定增长的只有年龄、体脂率，以及待还账单。",
        "把钱放进货币基金每天赚两毛，感觉自己离退休只差本金后面那七个零。",
        "所谓「轻奢」，就是用买不起真奢的焦虑，去支付刚好能掏空积蓄的价格。",
        "记账最大的温柔在于：它会精确到分地证明，你的钱只是换成了别人账户里的快乐。",
        "别抱怨钱不经花，至少它离开你的时候干脆利落，连告别都省了。",
        "如果「再买最后一件就剁手」有法律效力，你的购物车早就被判无期了。",
        "理财的第一课叫开源节流；你的现实是水龙头拧紧了，但水箱底本来就有个洞。"
    )

    fun effectiveTips(customRaw: String): List<String> {
        val customLines = customRaw.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return if (customLines.isNotEmpty()) customLines else tips
    }

    fun defaultTipsMultiline(): String = tips.joinToString("\n")

    fun tipAt(index: Int, customRaw: String = ""): String {
        val active = effectiveTips(customRaw)
        if (active.isEmpty()) return ""
        val safeIdx = ((index % active.size) + active.size) % active.size
        return active[safeIdx]
    }

    fun initialTipIndex(
        totalCount: Int,
        mode: TipRotationMode,
        random: Random = Random.Default
    ): Int {
        if (totalCount <= 1) return 0
        return when (mode) {
            TipRotationMode.SEQUENTIAL -> 0
            TipRotationMode.RANDOM -> random.nextInt(totalCount)
        }
    }

    fun nextTipIndex(
        currentIndex: Int,
        totalCount: Int,
        mode: TipRotationMode,
        random: Random = Random.Default
    ): Int {
        if (totalCount <= 1) return 0
        val safeCur = ((currentIndex % totalCount) + totalCount) % totalCount
        return when (mode) {
            TipRotationMode.SEQUENTIAL -> (safeCur + 1) % totalCount
            TipRotationMode.RANDOM -> {
                val pick = random.nextInt(totalCount - 1)
                if (pick >= safeCur) pick + 1 else pick
            }
        }
    }

    fun registerRapidTap(
        previous: RapidTapState,
        nowMillis: Long,
        targetCount: Int = 7,
        maxGapMillis: Long = 450L,
        maxBurstMillis: Long = 2500L
    ): RapidTapState {
        val continuesBurst = previous.count > 0 &&
            nowMillis >= previous.lastTapMillis &&
            (nowMillis - previous.lastTapMillis) <= maxGapMillis &&
            (nowMillis - previous.firstTapMillis) <= maxBurstMillis
        val nextCount = if (continuesBurst) previous.count + 1 else 1
        val nextFirst = if (continuesBurst) previous.firstTapMillis else nowMillis
        return if (nextCount >= targetCount) {
            RapidTapState(count = 0, firstTapMillis = 0L, lastTapMillis = nowMillis, triggered = true)
        } else {
            RapidTapState(count = nextCount, firstTapMillis = nextFirst, lastTapMillis = nowMillis, triggered = false)
        }
    }
}
