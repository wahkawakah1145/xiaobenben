package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CurrencyExchangeManager
import com.example.model.AnalyticsGranularity
import com.example.model.CategorySplitter
import com.example.model.ChannelSplitter
import com.example.model.CurrencyCatalog
import com.example.model.FeatureTipsCatalog
import com.example.model.LedgerTransaction
import com.example.model.TransactionType
import com.example.ui.theme.AppHaptics
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeJade
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TreeMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

enum class TrendChartStyle(val label: String) {
    AREA("折线图"),
    BAR("柱状图")
}

enum class TrendTimeRange(val label: String) {
    ALL("所有"),
    YEAR("年"),
    MONTH("月"),
    WEEK("周"),
    DAY("日")
}

enum class TrendPointPrecision(val label: String, val unitTitle: String) {
    AUTO("自动", "自动"),
    YEAR("按年", "按年"),
    MONTH("按月", "按月"),
    DAY("按日", "按日"),
    HOUR("按时", "按时"),
    MINUTE("按分", "按分")
}

enum class TrendMetricMode(val label: String) {
    EXPENSE("支出"),
    INCOME("收入"),
    NET("结余"),
    COMPARE("收支对比")
}

data class TrendBucketPoint(
    val shortLabel: String,
    val fullLabel: String,
    val expenseCents: Long,
    val incomeCents: Long,
    val txCount: Int
) {
    val netCents: Long get() = incomeCents - expenseCents

    fun metricValueCents(mode: TrendMetricMode): Long = when (mode) {
        TrendMetricMode.EXPENSE -> expenseCents
        TrendMetricMode.INCOME -> incomeCents
        TrendMetricMode.NET -> netCents
        TrendMetricMode.COMPARE -> max(expenseCents, incomeCents)
    }
}

object SpendingTrendCalculator {
    private const val MAX_DENSE_BUCKETS = 96

    fun resolveEffectivePrecision(
        timeRange: TrendTimeRange,
        requested: TrendPointPrecision,
        rangeStartMillis: Long,
        rangeEndMillis: Long
    ): TrendPointPrecision {
        if (requested != TrendPointPrecision.AUTO) return requested
        return when (timeRange) {
            TrendTimeRange.ALL -> {
                val spanDays = ((rangeEndMillis - rangeStartMillis).coerceAtLeast(0L) / 86_400_000L)
                when {
                    spanDays > 730L -> TrendPointPrecision.YEAR
                    spanDays > 45L -> TrendPointPrecision.MONTH
                    spanDays > 2L -> TrendPointPrecision.DAY
                    else -> TrendPointPrecision.HOUR
                }
            }
            TrendTimeRange.YEAR -> TrendPointPrecision.MONTH
            TrendTimeRange.MONTH -> TrendPointPrecision.DAY
            TrendTimeRange.WEEK -> TrendPointPrecision.DAY
            TrendTimeRange.DAY -> TrendPointPrecision.HOUR
        }
    }

    fun buildSeries(
        transactions: List<LedgerTransaction>,
        granularity: AnalyticsGranularity,
        periodOffset: Int,
        baseCurrencyCode: String = "CNY",
        ratesToCny: Map<String, Double> = CurrencyCatalog.defaultRatesToCny,
        categoryFilter: String? = null,
        channelFilter: String? = null,
        referenceTimeMillis: Long = System.currentTimeMillis()
    ): Pair<String, List<TrendBucketPoint>> {
        val range = when (granularity) {
            AnalyticsGranularity.YEAR -> TrendTimeRange.YEAR
            AnalyticsGranularity.MONTH -> TrendTimeRange.MONTH
            AnalyticsGranularity.WEEK -> TrendTimeRange.WEEK
            AnalyticsGranularity.DAY -> TrendTimeRange.DAY
        }
        return buildSeries(
            transactions = transactions,
            timeRange = range,
            precision = TrendPointPrecision.AUTO,
            periodOffset = periodOffset,
            baseCurrencyCode = baseCurrencyCode,
            ratesToCny = ratesToCny,
            categoryFilter = categoryFilter,
            channelFilter = channelFilter,
            referenceTimeMillis = referenceTimeMillis
        )
    }

    fun buildSeries(
        transactions: List<LedgerTransaction>,
        timeRange: TrendTimeRange,
        precision: TrendPointPrecision = TrendPointPrecision.AUTO,
        periodOffset: Int = 0,
        baseCurrencyCode: String = "CNY",
        ratesToCny: Map<String, Double> = CurrencyCatalog.defaultRatesToCny,
        categoryFilter: String? = null,
        channelFilter: String? = null,
        referenceTimeMillis: Long = System.currentTimeMillis()
    ): Pair<String, List<TrendBucketPoint>> {
        val filtered = transactions.filter { tx ->
            val catOk = categoryFilter.isNullOrBlank() || CategorySplitter.matchesCategory(tx.category, categoryFilter)
            val chOk = channelFilter.isNullOrBlank() || ChannelSplitter.matchesChannel(tx.channel, channelFilter)
            catOk && chOk
        }

        fun toBase(tx: LedgerTransaction): Long =
            CurrencyExchangeManager.convertCents(tx.amountCents, tx.currencyCode, baseCurrencyCode, ratesToCny)

        val baseCal = Calendar.getInstance().apply { timeInMillis = referenceTimeMillis }
        val rangeStart: Long
        val rangeEnd: Long
        val rangeLabel: String

        when (timeRange) {
            TrendTimeRange.ALL -> {
                if (filtered.isEmpty()) {
                    rangeStart = referenceTimeMillis
                    rangeEnd = referenceTimeMillis + 1L
                    rangeLabel = "全部时间"
                } else {
                    val minTs = filtered.minOf { it.occurredAtMillis }
                    val maxTs = filtered.maxOf { it.occurredAtMillis }
                    rangeStart = minTs
                    rangeEnd = maxTs + 1L
                    val ymFmt = SimpleDateFormat("yyyy-MM", Locale.US)
                    val sTxt = ymFmt.format(Date(minTs))
                    val eTxt = ymFmt.format(Date(maxTs))
                    rangeLabel = if (sTxt == eTxt) "全部时间（$sTxt）" else "全部时间（$sTxt 至 $eTxt）"
                }
            }
            TrendTimeRange.YEAR -> {
                baseCal.add(Calendar.YEAR, periodOffset)
                val targetYear = baseCal.get(Calendar.YEAR)
                rangeStart = Calendar.getInstance().apply {
                    set(targetYear, Calendar.JANUARY, 1, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                rangeEnd = Calendar.getInstance().apply {
                    set(targetYear + 1, Calendar.JANUARY, 1, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                rangeLabel = "${targetYear}年"
            }
            TrendTimeRange.MONTH -> {
                baseCal.set(Calendar.DAY_OF_MONTH, 1)
                baseCal.add(Calendar.MONTH, periodOffset)
                val year = baseCal.get(Calendar.YEAR)
                val month = baseCal.get(Calendar.MONTH)
                rangeStart = Calendar.getInstance().apply {
                    set(year, month, 1, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                rangeEnd = Calendar.getInstance().apply {
                    set(year, month, 1, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.MONTH, 1)
                }.timeInMillis
                rangeLabel = "${year}年${month + 1}月"
            }
            TrendTimeRange.WEEK -> {
                baseCal.firstDayOfWeek = Calendar.MONDAY
                baseCal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                baseCal.set(Calendar.HOUR_OF_DAY, 0)
                baseCal.set(Calendar.MINUTE, 0)
                baseCal.set(Calendar.SECOND, 0)
                baseCal.set(Calendar.MILLISECOND, 0)
                baseCal.add(Calendar.WEEK_OF_YEAR, periodOffset)
                rangeStart = baseCal.timeInMillis
                rangeEnd = rangeStart + 7L * 86_400_000L
                val endLabelCal = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
                val mdFmt = SimpleDateFormat("MM-dd", Locale.US)
                rangeLabel = "${mdFmt.format(Date(rangeStart))} 至 ${mdFmt.format(Date(endLabelCal.timeInMillis))}"
            }
            TrendTimeRange.DAY -> {
                baseCal.set(Calendar.HOUR_OF_DAY, 0)
                baseCal.set(Calendar.MINUTE, 0)
                baseCal.set(Calendar.SECOND, 0)
                baseCal.set(Calendar.MILLISECOND, 0)
                baseCal.add(Calendar.DAY_OF_YEAR, periodOffset)
                rangeStart = baseCal.timeInMillis
                rangeEnd = rangeStart + 86_400_000L
                rangeLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(rangeStart))
            }
        }

        val effectivePrecision = resolveEffectivePrecision(timeRange, precision, rangeStart, rangeEnd)
        val periodTitle = "$rangeLabel（${effectivePrecision.unitTitle}）"
        val inRangeTxs = if (timeRange == TrendTimeRange.ALL) {
            filtered
        } else {
            filtered.filter { it.occurredAtMillis in rangeStart until rangeEnd }
        }

        if (timeRange == TrendTimeRange.ALL && inRangeTxs.isEmpty()) {
            return periodTitle to emptyList()
        }

        val denseBuckets = buildDenseBucketsIfSmall(timeRange, effectivePrecision, rangeStart, rangeEnd)
        if (denseBuckets != null) {
            val points = denseBuckets.map { (shortLabel, fullLabel, range) ->
                var exp = 0L
                var inc = 0L
                var count = 0
                inRangeTxs.forEach { tx ->
                    if (tx.occurredAtMillis in range.first until range.second) {
                        count++
                        when (tx.txType) {
                            TransactionType.EXPENSE -> exp += toBase(tx)
                            TransactionType.INCOME -> inc += toBase(tx)
                            TransactionType.TRANSFER -> Unit
                        }
                    }
                }
                TrendBucketPoint(
                    shortLabel = shortLabel,
                    fullLabel = fullLabel,
                    expenseCents = exp,
                    incomeCents = inc,
                    txCount = count
                )
            }
            return periodTitle to points
        }

        val grouped = TreeMap<Long, MutableTriple>()
        val cal = Calendar.getInstance()
        inRangeTxs.forEach { tx ->
            cal.timeInMillis = tx.occurredAtMillis
            val bucketKey = truncateToPrecisionStart(cal, effectivePrecision)
            val acc = grouped.getOrPut(bucketKey) { MutableTriple() }
            acc.count++
            when (tx.txType) {
                TransactionType.EXPENSE -> acc.expense += toBase(tx)
                TransactionType.INCOME -> acc.income += toBase(tx)
                TransactionType.TRANSFER -> Unit
            }
        }
        val points = grouped.entries.map { (bucketStart, acc) ->
            val (shortL, fullL) = formatBucketLabels(bucketStart, timeRange, effectivePrecision)
            TrendBucketPoint(
                shortLabel = shortL,
                fullLabel = fullL,
                expenseCents = acc.expense,
                incomeCents = acc.income,
                txCount = acc.count
            )
        }
        return periodTitle to points
    }

    private class MutableTriple(
        var expense: Long = 0L,
        var income: Long = 0L,
        var count: Int = 0
    )

    private fun truncateToPrecisionStart(cal: Calendar, precision: TrendPointPrecision): Long {
        cal.set(Calendar.MILLISECOND, 0)
        cal.set(Calendar.SECOND, 0)
        when (precision) {
            TrendPointPrecision.YEAR -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
            }
            TrendPointPrecision.MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
            }
            TrendPointPrecision.DAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
            }
            TrendPointPrecision.HOUR -> {
                cal.set(Calendar.MINUTE, 0)
            }
            TrendPointPrecision.MINUTE, TrendPointPrecision.AUTO -> Unit
        }
        return cal.timeInMillis
    }

    private fun advanceOnePrecision(cal: Calendar, precision: TrendPointPrecision) {
        when (precision) {
            TrendPointPrecision.YEAR -> cal.add(Calendar.YEAR, 1)
            TrendPointPrecision.MONTH -> cal.add(Calendar.MONTH, 1)
            TrendPointPrecision.DAY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            TrendPointPrecision.HOUR -> cal.add(Calendar.HOUR_OF_DAY, 1)
            TrendPointPrecision.MINUTE, TrendPointPrecision.AUTO -> cal.add(Calendar.MINUTE, 1)
        }
    }

    private fun formatBucketLabels(
        bucketStart: Long,
        timeRange: TrendTimeRange,
        precision: TrendPointPrecision
    ): Pair<String, String> {
        val cal = Calendar.getInstance().apply { timeInMillis = bucketStart }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        return when (precision) {
            TrendPointPrecision.YEAR -> "${y}年" to "${y}年"
            TrendPointPrecision.MONTH -> {
                val shortL = if (timeRange == TrendTimeRange.YEAR) "${m}月" else "%02d-%02d".format(y % 100, m)
                shortL to "${y}年${m}月"
            }
            TrendPointPrecision.DAY -> {
                val fullDate = "%04d-%02d-%02d".format(y, m, d)
                val shortL = when (timeRange) {
                    TrendTimeRange.MONTH -> "${d}日"
                    TrendTimeRange.WEEK -> {
                        val names = arrayOf("", "周日", "周一", "周二", "周三", "周四", "周五", "周六")
                        names.getOrElse(cal.get(Calendar.DAY_OF_WEEK)) { "${d}日" }
                    }
                    else -> "%02d-%02d".format(m, d)
                }
                shortL to fullDate
            }
            TrendPointPrecision.HOUR -> {
                val fullDate = "%04d-%02d-%02d".format(y, m, d)
                val shortL = if (timeRange == TrendTimeRange.DAY) "${h}时" else "%02d-%02d %02d时".format(m, d, h)
                shortL to "$fullDate %02d:00-%02d:59".format(h, h)
            }
            TrendPointPrecision.MINUTE, TrendPointPrecision.AUTO -> {
                val fullDate = "%04d-%02d-%02d".format(y, m, d)
                val shortL = if (timeRange == TrendTimeRange.DAY) {
                    "%02d:%02d".format(h, min)
                } else {
                    "%02d-%02d %02d:%02d".format(m, d, h, min)
                }
                shortL to "$fullDate %02d:%02d".format(h, min)
            }
        }
    }

    private fun buildDenseBucketsIfSmall(
        timeRange: TrendTimeRange,
        precision: TrendPointPrecision,
        rangeStart: Long,
        rangeEnd: Long
    ): List<Triple<String, String, Pair<Long, Long>>>? {
        if (precision == TrendPointPrecision.MINUTE) return null
        val startCal = Calendar.getInstance().apply { timeInMillis = rangeStart }
        val alignedStart = truncateToPrecisionStart(startCal, precision)
        val cursor = Calendar.getInstance().apply { timeInMillis = alignedStart }
        val result = ArrayList<Triple<String, String, Pair<Long, Long>>>(32)
        while (cursor.timeInMillis < rangeEnd) {
            if (result.size >= MAX_DENSE_BUCKETS) return null
            val bStart = cursor.timeInMillis
            advanceOnePrecision(cursor, precision)
            val bEnd = cursor.timeInMillis
            val (shortL, fullL) = formatBucketLabels(bStart, timeRange, precision)
            result.add(Triple(shortL, fullL, bStart to bEnd))
        }
        return result
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpendingTrendChartDialog(
    transactions: List<LedgerTransaction>,
    baseCurrencyCode: String,
    ratesToCny: Map<String, Double>,
    initialYearMonth: Pair<Int, Int>? = null,
    scopeTitle: String = "全部账单",
    onDismiss: () -> Unit
) {
    val currencySymbol = remember(baseCurrencyCode) { CurrencyCatalog.resolve(baseCurrencyCode).symbol }

    val initialMonthOffset = remember(initialYearMonth) {
        if (initialYearMonth == null) {
            0
        } else {
            val now = Calendar.getInstance()
            val curY = now.get(Calendar.YEAR)
            val curM = now.get(Calendar.MONTH) + 1
            (initialYearMonth.first - curY) * 12 + (initialYearMonth.second - curM)
        }
    }

    var timeRange by remember { mutableStateOf(TrendTimeRange.MONTH) }
    var pointPrecision by remember { mutableStateOf(TrendPointPrecision.AUTO) }
    var periodOffset by remember { mutableIntStateOf(initialMonthOffset) }
    var chartStyle by remember { mutableStateOf(TrendChartStyle.AREA) }
    var metricMode by remember { mutableStateOf(TrendMetricMode.EXPENSE) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedChannel by remember { mutableStateOf<String?>(null) }
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var channelMenuOpen by remember { mutableStateOf(false) }

    val availableCategories = remember(transactions) {
        transactions.flatMap { CategorySplitter.splitCategories(it.category) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }
    val availableChannels = remember(transactions) {
        transactions.flatMap { ChannelSplitter.splitChannels(it.channel) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }

    val (periodTitle, points) = remember(
        transactions,
        timeRange,
        pointPrecision,
        periodOffset,
        baseCurrencyCode,
        ratesToCny,
        selectedCategory,
        selectedChannel
    ) {
        SpendingTrendCalculator.buildSeries(
            transactions = transactions,
            timeRange = timeRange,
            precision = pointPrecision,
            periodOffset = periodOffset,
            baseCurrencyCode = baseCurrencyCode,
            ratesToCny = ratesToCny,
            categoryFilter = selectedCategory,
            channelFilter = selectedChannel
        )
    }

    var activeIndex by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(periodTitle, timeRange, pointPrecision, selectedCategory, selectedChannel, metricMode) {
        activeIndex = points.indices.maxByOrNull { points[it].metricValueCents(metricMode) }
            ?.takeIf { points[it].txCount > 0 }
    }

    val totalExpenseCents = remember(points) { points.sumOf { it.expenseCents } }
    val totalIncomeCents = remember(points) { points.sumOf { it.incomeCents } }
    val totalTxCount = remember(points) { points.sumOf { it.txCount } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp)
                .testTag("spending_trend_chart_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            AppIcons.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "收支趋势图",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = scopeTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            AppHaptics.click()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("trend_chart_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭趋势图")
                    }
                }

                DismissibleHintBanner(
                    tipId = FeatureTipsCatalog.TREND_CHART_SCRUB,
                    text = "按住图表左右滑动查看任意坐标点，支持「所有」时间维度及年/月/日/时/分坐标精度"
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TrendTimeRange.entries.forEachIndexed { idx, range ->
                        SegmentedButton(
                            selected = timeRange == range,
                            onClick = {
                                AppHaptics.click()
                                if (timeRange != range) {
                                    timeRange = range
                                    periodOffset = 0
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, TrendTimeRange.entries.size),
                            modifier = Modifier.testTag("trend_gran_${range.name}")
                        ) {
                            Text(range.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                AppHaptics.click()
                                periodOffset -= 1
                            },
                            enabled = timeRange != TrendTimeRange.ALL
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "上一周期")
                        }
                        Text(
                            text = periodTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = {
                                AppHaptics.click()
                                if (periodOffset < 0) periodOffset += 1
                            },
                            enabled = timeRange != TrendTimeRange.ALL && periodOffset < 0
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "下一周期")
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TrendChartStyle.entries.forEachIndexed { idx, style ->
                        SegmentedButton(
                            selected = chartStyle == style,
                            onClick = {
                                AppHaptics.click()
                                chartStyle = style
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, TrendChartStyle.entries.size),
                            modifier = Modifier.testTag("trend_style_${style.name}")
                        ) {
                            Text(style.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "精度",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TrendPointPrecision.entries.forEach { prec ->
                        FilterChip(
                            selected = pointPrecision == prec,
                            onClick = {
                                AppHaptics.click()
                                pointPrecision = prec
                            },
                            label = { Text(prec.label) },
                            modifier = Modifier.testTag("trend_precision_${prec.name}")
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrendMetricMode.entries.forEach { mode ->
                        FilterChip(
                            selected = metricMode == mode,
                            onClick = {
                                AppHaptics.click()
                                metricMode = mode
                            },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("trend_metric_${mode.name}")
                        )
                    }

                    Box {
                        FilterChip(
                            selected = selectedCategory != null,
                            onClick = {
                                AppHaptics.click()
                                categoryMenuOpen = true
                            },
                            label = { Text(selectedCategory?.let { "分类:$it" } ?: "全部分类") },
                            modifier = Modifier.testTag("trend_filter_category")
                        )
                        DropdownMenu(
                            expanded = categoryMenuOpen,
                            onDismissRequest = { categoryMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("全部分类") },
                                onClick = {
                                    AppHaptics.click()
                                    selectedCategory = null
                                    categoryMenuOpen = false
                                }
                            )
                            availableCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        AppHaptics.click()
                                        selectedCategory = cat
                                        categoryMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        FilterChip(
                            selected = selectedChannel != null,
                            onClick = {
                                AppHaptics.click()
                                channelMenuOpen = true
                            },
                            label = { Text(selectedChannel?.let { "渠道:$it" } ?: "全部渠道") },
                            modifier = Modifier.testTag("trend_filter_channel")
                        )
                        DropdownMenu(
                            expanded = channelMenuOpen,
                            onDismissRequest = { channelMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("全部渠道") },
                                onClick = {
                                    AppHaptics.click()
                                    selectedChannel = null
                                    channelMenuOpen = false
                                }
                            )
                            availableChannels.forEach { ch ->
                                DropdownMenuItem(
                                    text = { Text(ch) },
                                    onClick = {
                                        AppHaptics.click()
                                        selectedChannel = ch
                                        channelMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }

                val inspectedPoint = activeIndex?.let { points.getOrNull(it) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trend_coordinate_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (inspectedPoint != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "坐标点 · ${inspectedPoint.fullLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${inspectedPoint.txCount} 笔账单",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "支出 $currencySymbol${formatCompactYuan(inspectedPoint.expenseCents)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ExpenseCoral
                                )
                                Text(
                                    text = "收入 $currencySymbol${formatCompactYuan(inspectedPoint.incomeCents)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IncomeJade
                                )
                                val netPrefix = if (inspectedPoint.netCents >= 0L) "+" else "-"
                                Text(
                                    text = "结余 $netPrefix$currencySymbol${formatCompactYuan(abs(inspectedPoint.netCents))}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            Text(
                                text = "当前范围共 $totalTxCount 笔账单",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                InteractiveTrendCanvas(
                    points = points,
                    chartStyle = chartStyle,
                    metricMode = metricMode,
                    currencySymbol = currencySymbol,
                    activeIndex = activeIndex,
                    onActiveIndexChange = { nextIdx ->
                        if (nextIdx != activeIndex && nextIdx != null) {
                            AppHaptics.gesture()
                        }
                        activeIndex = nextIdx
                    }
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("周期总支出", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$currencySymbol${formatCompactYuan(totalExpenseCents)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseCoral
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("周期总收入", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$currencySymbol${formatCompactYuan(totalIncomeCents)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = IncomeJade
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("周期笔数", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$totalTxCount 笔",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveTrendCanvas(
    points: List<TrendBucketPoint>,
    chartStyle: TrendChartStyle,
    metricMode: TrendMetricMode,
    currencySymbol: String,
    activeIndex: Int?,
    onActiveIndexChange: (Int?) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    val primarySeriesColor = when (metricMode) {
        TrendMetricMode.EXPENSE -> ExpenseCoral
        TrendMetricMode.INCOME -> IncomeJade
        TrendMetricMode.NET -> primaryColor
        TrendMetricMode.COMPARE -> ExpenseCoral
    }

    val minValCents: Long
    val maxValCents: Long
    if (metricMode == TrendMetricMode.NET) {
        val minN = points.minOfOrNull { it.netCents } ?: 0L
        val maxN = points.maxOfOrNull { it.netCents } ?: 0L
        minValCents = minOf(0L, minN)
        maxValCents = maxOf(100L, maxN, abs(minN))
    } else {
        minValCents = 0L
        val peak = points.maxOfOrNull { it.metricValueCents(metricMode) } ?: 0L
        maxValCents = maxOf(100L, peak)
    }

    val spanCents = (maxValCents - minValCents).coerceAtLeast(100L)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "峰值 $currencySymbol${formatCompactYuan(maxValCents)}",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
            if (metricMode == TrendMetricMode.COMPARE) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("● 支出", style = MaterialTheme.typography.labelSmall, color = ExpenseCoral)
                    Text("● 收入", style = MaterialTheme.typography.labelSmall, color = IncomeJade)
                }
            } else {
                Text(
                    text = if (minValCents < 0L) "谷值 -$currencySymbol${formatCompactYuan(abs(minValCents))}" else "基准 0",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(232.dp)
        ) {
            if (points.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无趋势数据", style = MaterialTheme.typography.bodyMedium, color = labelColor)
                }
            } else {
                fun indexForX(x: Float, width: Float): Int {
                    val leftPad = 24f
                    val rightPad = 24f
                    val usable = (width - leftPad - rightPad).coerceAtLeast(1f)
                    val ratio = ((x - leftPad) / usable).coerceIn(0f, 1f)
                    return if (points.size <= 1) 0 else (ratio * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                        .testTag("trend_chart_canvas")
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                onActiveIndexChange(indexForX(offset.x, size.width.toFloat()))
                            }
                        }
                        .pointerInput(points) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    onActiveIndexChange(indexForX(offset.x, size.width.toFloat()))
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    onActiveIndexChange(indexForX(change.position.x, size.width.toFloat()))
                                }
                            )
                        }
                ) {
                    val leftPad = 20f
                    val rightPad = 20f
                    val topPad = 18f
                    val bottomPad = 18f
                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    fun xFor(index: Int): Float {
                        if (points.size <= 1) return leftPad + chartW / 2f
                        return leftPad + (index.toFloat() / points.lastIndex.toFloat()) * chartW
                    }

                    fun yFor(cents: Long): Float {
                        val norm = ((cents - minValCents).toDouble() / spanCents.toDouble()).toFloat().coerceIn(0f, 1f)
                        return topPad + chartH * (1f - norm)
                    }

                    val zeroY = yFor(0L)

                    val gridEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    for (step in 0..3) {
                        val gy = topPad + chartH * (step / 3f)
                        drawLine(
                            color = outlineColor.copy(alpha = 0.45f),
                            start = Offset(leftPad, gy),
                            end = Offset(leftPad + chartW, gy),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = gridEffect
                        )
                    }

                    drawLine(
                        color = outlineColor.copy(alpha = 0.85f),
                        start = Offset(leftPad, zeroY),
                        end = Offset(leftPad + chartW, zeroY),
                        strokeWidth = 1.2.dp.toPx()
                    )

                    fun drawAreaLineSeries(values: List<Long>, color: Color) {
                        if (values.isEmpty()) return
                        val strokePath = Path()
                        val areaPath = Path()
                        values.forEachIndexed { idx, v ->
                            val px = xFor(idx)
                            val py = yFor(v)
                            if (idx == 0) {
                                strokePath.moveTo(px, py)
                                areaPath.moveTo(px, zeroY)
                                areaPath.lineTo(px, py)
                            } else {
                                val prevX = xFor(idx - 1)
                                val prevY = yFor(values[idx - 1])
                                val midX = (prevX + px) / 2f
                                strokePath.cubicTo(midX, prevY, midX, py, px, py)
                                areaPath.cubicTo(midX, prevY, midX, py, px, py)
                            }
                            if (idx == values.lastIndex) {
                                areaPath.lineTo(px, zeroY)
                                areaPath.close()
                            }
                        }
                        if (values.size > 1) {
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(color.copy(alpha = 0.34f), color.copy(alpha = 0.02f)),
                                    startY = topPad,
                                    endY = topPad + chartH
                                )
                            )
                        }
                        drawPath(
                            path = strokePath,
                            color = color,
                            style = Stroke(
                                width = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        if (values.size <= 16) {
                            values.forEachIndexed { idx, v ->
                                val px = xFor(idx)
                                val py = yFor(v)
                                drawCircle(color = surfaceColor, radius = 3.5.dp.toPx(), center = Offset(px, py))
                                drawCircle(color = color, radius = 2.2.dp.toPx(), center = Offset(px, py))
                            }
                        }
                    }

                    when (chartStyle) {
                        TrendChartStyle.BAR -> {
                            val slotW = chartW / points.size.coerceAtLeast(1)
                            if (metricMode == TrendMetricMode.COMPARE) {
                                val barW = (slotW * 0.34f).coerceIn(3f, 22f)
                                points.forEachIndexed { idx, pt ->
                                    val cx = xFor(idx)
                                    val expY = yFor(pt.expenseCents)
                                    val incY = yFor(pt.incomeCents)
                                    val alpha = if (activeIndex == null || activeIndex == idx) 0.95f else 0.55f
                                    drawRoundRect(
                                        color = ExpenseCoral.copy(alpha = alpha),
                                        topLeft = Offset(cx - barW - 1.5f, expY),
                                        size = Size(barW, (zeroY - expY).coerceAtLeast(2f)),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                    drawRoundRect(
                                        color = IncomeJade.copy(alpha = alpha),
                                        topLeft = Offset(cx + 1.5f, incY),
                                        size = Size(barW, (zeroY - incY).coerceAtLeast(2f)),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                }
                            } else {
                                val barW = (slotW * 0.56f).coerceIn(4f, 28f)
                                points.forEachIndexed { idx, pt ->
                                    val valCents = pt.metricValueCents(metricMode)
                                    val cx = xFor(idx)
                                    val py = yFor(valCents)
                                    val topY = minOf(py, zeroY)
                                    val h = abs(zeroY - py).coerceAtLeast(2f)
                                    val barColor = if (metricMode == TrendMetricMode.NET) {
                                        if (valCents >= 0L) IncomeJade else ExpenseCoral
                                    } else {
                                        primarySeriesColor
                                    }
                                    val alpha = if (activeIndex == null || activeIndex == idx) 0.95f else 0.55f
                                    drawRoundRect(
                                        color = barColor.copy(alpha = alpha),
                                        topLeft = Offset(cx - barW / 2f, topY),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(5f, 5f)
                                    )
                                }
                            }
                        }
                        TrendChartStyle.AREA -> {
                            if (metricMode == TrendMetricMode.COMPARE) {
                                drawAreaLineSeries(points.map { it.incomeCents }, IncomeJade)
                                drawAreaLineSeries(points.map { it.expenseCents }, ExpenseCoral)
                            } else {
                                drawAreaLineSeries(points.map { it.metricValueCents(metricMode) }, primarySeriesColor)
                            }
                        }
                    }

                    activeIndex?.takeIf { it in points.indices }?.let { selIdx ->
                        val sx = xFor(selIdx)
                        drawLine(
                            color = primaryColor.copy(alpha = 0.85f),
                            start = Offset(sx, topPad - 6f),
                            end = Offset(sx, topPad + chartH + 6f),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                        )
                        val pt = points[selIdx]
                        if (metricMode == TrendMetricMode.COMPARE) {
                            listOf(pt.expenseCents to ExpenseCoral, pt.incomeCents to IncomeJade).forEach { (v, c) ->
                                val sy = yFor(v)
                                drawCircle(color = c.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = Offset(sx, sy))
                                drawCircle(color = surfaceColor, radius = 5.5.dp.toPx(), center = Offset(sx, sy))
                                drawCircle(color = c, radius = 4.dp.toPx(), center = Offset(sx, sy))
                            }
                        } else {
                            val sy = yFor(pt.metricValueCents(metricMode))
                            drawCircle(color = primarySeriesColor.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = Offset(sx, sy))
                            drawCircle(color = surfaceColor, radius = 5.5.dp.toPx(), center = Offset(sx, sy))
                            drawCircle(color = primarySeriesColor, radius = 4.dp.toPx(), center = Offset(sx, sy))
                        }
                    }
                }
            }
        }

        if (points.isNotEmpty()) {
            val midIdx = points.size / 2
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(points.first().shortLabel, style = MaterialTheme.typography.labelSmall, color = labelColor)
                if (points.size >= 3) {
                    Text(points[midIdx].shortLabel, style = MaterialTheme.typography.labelSmall, color = labelColor)
                }
                if (points.size >= 2) {
                    Text(points.last().shortLabel, style = MaterialTheme.typography.labelSmall, color = labelColor)
                }
            }
        }
    }
}

private fun formatCompactYuan(cents: Long): String {
    val yuan = cents / 100.0
    return if (yuan >= 100_000.0) {
        String.format(Locale.US, "%.1f万", yuan / 10_000.0)
    } else {
        String.format(Locale.US, "%.2f", yuan)
    }
}
