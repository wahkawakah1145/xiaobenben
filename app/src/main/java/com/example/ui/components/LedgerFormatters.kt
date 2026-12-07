package com.example.ui.components

import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.R
import com.example.model.LedgerBook
import com.example.ui.theme.AppIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.util.DesktopIconSyncManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AppIconColorMode
import com.example.model.AppIconStyle
import com.example.model.BillFieldCatalog
import com.example.model.BillFieldConfig
import com.example.model.CategoryCatalog
import com.example.model.CategorySplitter
import com.example.model.ChannelCatalog
import com.example.model.ChannelSplitter
import com.example.model.CurrencyCatalog
import com.example.model.IconVisualStyle
import com.example.model.LedgerTransaction
import com.example.model.ParseMethod
import com.example.model.SimilarBillCriterion
import com.example.model.TransactionType
import com.example.ui.theme.AlipayBlue
import com.example.ui.theme.BankAmber
import com.example.ui.theme.BankCrimson
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeJade
import com.example.ui.theme.LocalNumberFontFamily
import com.example.ui.theme.TransferCobalt
import com.example.ui.theme.UnionPayBlue
import com.example.ui.theme.WechatGreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

fun formatCurrency(
    cents: Long,
    currencyCode: String = "CNY",
    showSign: Boolean = false,
    type: TransactionType? = null
): String {
    val info = CurrencyCatalog.resolve(currencyCode)
    val absValue = kotlin.math.abs(cents) / 100.0
    val formatted = if (info.zeroDecimalDisplay && kotlin.math.abs(cents) % 100L == 0L) {
        "%.0f".format(absValue)
    } else {
        "%.2f".format(absValue)
    }
    val base = "${info.symbol}$formatted"
    if (!showSign || type == null) return base
    return when (type) {
        TransactionType.EXPENSE -> "-$base"
        TransactionType.INCOME -> "+$base"
        TransactionType.TRANSFER -> base
    }
}

fun formatYuan(cents: Long, showSign: Boolean = false, type: TransactionType? = null): String =
    formatCurrency(cents, "CNY", showSign, type)

private val tlCalendar: ThreadLocal<Calendar> = object : ThreadLocal<Calendar>() {
    override fun initialValue(): Calendar = Calendar.getInstance()
}
private val tlTimeShortFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("HH:mm:ss", Locale.CHINA)
}
private val tlDateHeaderThisYearFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("MM月dd日 EEEE", Locale.CHINA)
}
private val tlDateHeaderOtherYearFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy年MM月dd日 EEEE", Locale.CHINA)
}
private val tlDateTimeFullFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA)
}

fun formatTimeShort(millis: Long): String {
    return tlTimeShortFmt.get()!!.format(Date(millis))
}

fun formatDateHeader(
    millis: Long,
    nowYear: Int = tlCalendar.get()!!.apply { timeInMillis = System.currentTimeMillis() }.get(Calendar.YEAR)
): String {
    val txCal = tlCalendar.get()!!.apply { timeInMillis = millis }
    val fmt = if (txCal.get(Calendar.YEAR) != nowYear) {
        tlDateHeaderOtherYearFmt.get()!!
    } else {
        tlDateHeaderThisYearFmt.get()!!
    }
    return fmt.format(Date(millis))
}

fun formatItemTimeCompact(
    millis: Long,
    nowYear: Int = tlCalendar.get()!!.apply { timeInMillis = System.currentTimeMillis() }.get(Calendar.YEAR)
): String {
    val txCal = tlCalendar.get()!!.apply { timeInMillis = millis }
    val fmt = if (txCal.get(Calendar.YEAR) != nowYear) {
        tlDateTimeFullFmt.get()!!
    } else {
        tlTimeShortFmt.get()!!
    }
    return fmt.format(Date(millis))
}

fun formatDateTimeFull(millis: Long): String {
    return tlDateTimeFullFmt.get()!!.format(Date(millis))
}

fun channelBrandColor(channel: String): Color {
    return when {
        channel.contains("支付宝") -> AlipayBlue
        channel.contains("微信") -> WechatGreen
        channel.contains("云闪付") || channel.contains("银联") -> UnionPayBlue
        channel.contains("招商") || channel.contains("工商") || channel.contains("中国银行") ||
            channel.contains("中信") || channel.contains("广发") -> BankCrimson
        channel.contains("建设") || channel.contains("农业") || channel.contains("交通") ||
            channel.contains("邮储") || channel.contains("平安") || channel.contains("浦发") -> BankAmber
        else -> Color(0xFF0F6B54)
    }
}

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIconCatalog {
    val options: List<CategoryIconOption> by lazy {
        listOf(
            CategoryIconOption("restaurant", "餐饮", AppIcons.Restaurant),
            CategoryIconOption("car", "交通", AppIcons.DirectionsCar),
            CategoryIconOption("shopping", "购物", AppIcons.ShoppingBag),
            CategoryIconOption("home", "居家", Icons.Rounded.Home),
            CategoryIconOption("movie", "娱乐", AppIcons.Movie),
            CategoryIconOption("hospital", "医疗", AppIcons.LocalHospital),
            CategoryIconOption("payments", "工资", AppIcons.Payments),
            CategoryIconOption("savings", "理财", AppIcons.Savings),
            CategoryIconOption("receipt", "账单", AppIcons.ReceiptLong),
            CategoryIconOption("gift", "红包", AppIcons.CardGiftcard),
            CategoryIconOption("bank", "金融", AppIcons.AccountBalance),
            CategoryIconOption("wallet", "钱包", AppIcons.AccountBalanceWallet),
            CategoryIconOption("exchange", "转账", AppIcons.CurrencyExchange),
            CategoryIconOption("book", "学习", AppIcons.MenuBook),
            CategoryIconOption("cleaning", "日用", AppIcons.CleaningServices),
            CategoryIconOption("bolt", "水电", AppIcons.Bolt),
            CategoryIconOption("insights", "投资", AppIcons.Insights),
            CategoryIconOption("palette", "兴趣", AppIcons.Palette),
            CategoryIconOption("sparkles", "精选", AppIcons.AutoAwesome),
            CategoryIconOption("description", "办公", AppIcons.Description),
            CategoryIconOption("star", "重要", Icons.Rounded.Star),
            CategoryIconOption("favorite", "人情", Icons.Rounded.Favorite)
        )
    }

    fun iconByKey(key: String?): ImageVector? {
        if (key.isNullOrBlank()) return null
        return options.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) }?.icon
    }

    fun optionByKey(key: String?): CategoryIconOption? {
        if (key.isNullOrBlank()) return null
        return options.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) }
    }
}

val LocalCategoryIcons = compositionLocalOf<Map<String, String>> { emptyMap() }

data class HierarchyDisplayConfig(
    val categoryParentMap: Map<String, String> = emptyMap(),
    val categoryShowChildren: Boolean = true,
    val channelParentMap: Map<String, String> = ChannelCatalog.defaultChannelParentMap,
    val channelShowChildren: Boolean = true
)

val LocalHierarchyDisplay = compositionLocalOf { HierarchyDisplayConfig() }
val LocalBillFieldsConfig = compositionLocalOf<List<BillFieldConfig>> { BillFieldCatalog.defaultFields }

fun defaultCategoryIcon(category: String): ImageVector {
    return when {
        category == "餐饮美食" || category.contains("餐") || category.contains("食") || category.contains("奶茶") || category.contains("咖啡") -> AppIcons.Restaurant
        category == "交通出行" || category.contains("交通") || category.contains("出行") || category.contains("打车") || category.contains("车") -> AppIcons.DirectionsCar
        category == "购物消费" || category.contains("购物") || category.contains("服饰") || category.contains("数码") -> AppIcons.ShoppingBag
        category == "居家生活" || category.contains("居家") || category.contains("房") || category.contains("水电") -> Icons.Rounded.Home
        category == "休闲娱乐" || category.contains("娱乐") || category.contains("游戏") || category.contains("电影") || category.contains("旅游") -> AppIcons.Movie
        category == "医疗健康" || category.contains("医疗") || category.contains("健康") || category.contains("运动") -> AppIcons.LocalHospital
        category == "工资奖金" || category.contains("工资") || category.contains("薪") || category.contains("奖金") -> AppIcons.Payments
        category == "理财收益" || category.contains("理财") || category.contains("收益") || category.contains("投资") -> AppIcons.Savings
        category == "退款返现" || category.contains("退款") || category.contains("返现") || category.contains("报销") -> AppIcons.ReceiptLong
        category == "转账红包" || category == "转账收款" || category.contains("红包") || category.contains("礼") -> AppIcons.CardGiftcard
        category == "账户互转" || category == "不计收支" || category.contains("互转") || category.contains("转账") -> AppIcons.CurrencyExchange
        category.contains("学习") || category.contains("教育") || category.contains("书") -> AppIcons.MenuBook
        category.contains("宠物") || category.contains("爱") || category.contains("人情") -> Icons.Rounded.Favorite
        else -> AppIcons.AccountBalance
    }
}

fun categoryIcon(
    category: String,
    customIcons: Map<String, String> = emptyMap()
): ImageVector {
    val primary = CategorySplitter.primaryCategory(category)
    val customKey = customIcons[category]
        ?: customIcons[category.trim()]
        ?: customIcons[primary]
    return CategoryIconCatalog.iconByKey(customKey) ?: defaultCategoryIcon(primary)
}

fun transactionTypeColor(type: TransactionType): Color {
    return when (type) {
        TransactionType.EXPENSE -> ExpenseCoral
        TransactionType.INCOME -> IncomeJade
        TransactionType.TRANSFER -> TransferCobalt
    }
}

@Composable
fun ChannelBadge(channel: String, modifier: Modifier = Modifier) {
    val hierarchy = LocalHierarchyDisplay.current
    val displayChannel = ChannelCatalog.resolveDisplayChannel(
        rawChannel = channel,
        parentMap = hierarchy.channelParentMap,
        showChildren = hierarchy.channelShowChildren
    )
    val color = channelBrandColor(displayChannel)
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = displayChannel,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ParseMethodBadge(method: ParseMethod, modifier: Modifier = Modifier) {
    val (bg, fg) = when (method) {
        ParseMethod.LOCAL_NLP -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ParseMethod.RULE_ENGINE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ParseMethod.IMPORT -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ParseMethod.MANUAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (method == ParseMethod.LOCAL_NLP) {
                Icon(
                    imageVector = AppIcons.AutoAwesome,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = method.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionDetailSheet(
    transaction: LedgerTransaction,
    baseCurrencyCode: String,
    liveRateToBase: Double,
    liveConvertedBaseCents: Long,
    recordedBaseCurrencyCode: String,
    recordedRateToBase: Double,
    recordedConvertedBaseCents: Long,
    onDismiss: () -> Unit,
    onConfirmPending: (() -> Unit)? = null,
    onMarkNonBill: (() -> Unit)? = null,
    books: List<LedgerBook> = emptyList(),
    assignedBookIds: Set<String> = emptySet(),
    onUpdateTransactionBooks: ((Set<String>) -> Unit)? = null,
    onCreateBookQuick: ((String, (LedgerBook) -> Unit) -> Unit)? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val numberFont = LocalNumberFontFamily.current
    val customIcons = LocalCategoryIcons.current
    val hierarchy = LocalHierarchyDisplay.current
    val billFields = BillFieldCatalog.normalizeFields(LocalBillFieldsConfig.current)
    val displayCategory = CategoryCatalog.resolveDisplayCategory(
        rawCategory = transaction.category,
        parentMap = hierarchy.categoryParentMap,
        showChildren = hierarchy.categoryShowChildren
    )
    val isForeignFromCurrentBase = !transaction.currencyCode.equals(baseCurrencyCode, ignoreCase = true)
    val isForeignFromRecordedBase = !transaction.currencyCode.equals(recordedBaseCurrencyCode, ignoreCase = true)
    var showBookPickerDialog by remember(transaction.id) { mutableStateOf(false) }
    var showFoldedMoreFields by remember(transaction.id) { mutableStateOf(false) }
    val assignedBooks = remember(books, assignedBookIds) {
        books.filter { it.id in assignedBookIds }
    }

    fun resolveOptionalFieldValue(field: BillFieldConfig): String? = when (field.id) {
        BillFieldCatalog.ID_CARD_TAIL -> transaction.cardLastFour?.takeIf { it.isNotBlank() }?.let { "尾号 $it" }
        BillFieldCatalog.ID_NOTE -> transaction.note?.takeIf { it.isNotBlank() }
        BillFieldCatalog.ID_PRODUCT_NAME -> transaction.productName?.takeIf { it.isNotBlank() }
        BillFieldCatalog.ID_TRADE_TYPE -> transaction.tradeType?.takeIf { it.isNotBlank() }
        BillFieldCatalog.ID_TRADE_STATUS -> transaction.tradeStatus?.takeIf { it.isNotBlank() }
        BillFieldCatalog.ID_BALANCE_AFTER -> transaction.balanceAfterCents?.let { bal ->
            val prefix = if (bal < 0L) "-" else ""
            "$prefix${formatCurrency(kotlin.math.abs(bal), transaction.currencyCode)}"
        }
        BillFieldCatalog.ID_TRANSACTION_NO -> transaction.transactionNo?.takeIf { it.isNotBlank() }
        BillFieldCatalog.ID_MERCHANT_ORDER_NO -> transaction.merchantOrderNo?.takeIf { it.isNotBlank() }
        else -> (transaction.customFields[field.id] ?: transaction.customFields[field.label])?.takeIf { it.isNotBlank() }
    }

    val foldedInfoEntries = remember(transaction, billFields) {
        val entries = billFields
            .filter { it.enabled && it.foldedInMore && !it.isMajorItem && it.id != BillFieldCatalog.ID_RAW_NOTIFICATION }
            .mapNotNull { f -> resolveOptionalFieldValue(f)?.let { f.label to it } }
        // Also surface any orphaned customFields not currently in billFields so no user data is ever hidden
        val knownKeys = billFields.mapTo(HashSet()) { it.id } + billFields.mapTo(HashSet()) { it.label }
        val orphans = transaction.customFields.entries
            .filter { (k, v) -> v.isNotBlank() && k !in knownKeys }
            .map { (k, v) -> k to v }
        entries + orphans
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(transactionTypeColor(transaction.txType).copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(displayCategory, customIcons),
                        contentDescription = displayCategory,
                        tint = transactionTypeColor(transaction.txType)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transaction.merchant,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "$displayCategory · ${formatDateTimeFull(transaction.occurredAtMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCurrency(
                            cents = transaction.amountCents,
                            currencyCode = transaction.currencyCode,
                            showSign = true,
                            type = transaction.txType
                        ),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = numberFont),
                        color = transactionTypeColor(transaction.txType),
                        fontWeight = FontWeight.Bold
                    )
                    if (isForeignFromRecordedBase) {
                        Text(
                            text = "记账 ≈ ${formatCurrency(recordedConvertedBaseCents, recordedBaseCurrencyCode)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelBadge(channel = transaction.channel)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${transaction.currencyCode} ${transaction.currencyInfo.chineseName}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                val cardTailField = billFields.firstOrNull { it.id == BillFieldCatalog.ID_CARD_TAIL }
                if (!transaction.cardLastFour.isNullOrBlank() && (cardTailField?.enabled != false) && (cardTailField?.foldedInMore != true)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "尾号 ${transaction.cardLastFour}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                ParseMethodBadge(method = transaction.txParseMethod)
            }

            if (isForeignFromCurrentBase || isForeignFromRecordedBase) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_exchange_comparison_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "汇率快照与实时换汇",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "记录当时汇率 (1 ${transaction.currencyCode} = %.4f $recordedBaseCurrencyCode)".format(Locale.US, recordedRateToBase),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatCurrency(recordedConvertedBaseCents, recordedBaseCurrencyCode),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = numberFont),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "当前实时汇率 (1 ${transaction.currencyCode} = %.4f $baseCurrencyCode)".format(Locale.US, liveRateToBase),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = formatCurrency(liveConvertedBaseCents, baseCurrencyCode),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = numberFont),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("detail_live_converted_amount")
                            )
                        }
                    }
                }
            }

            // Render non-folded enabled bill sections dynamically in user-configured order
            billFields.filter { it.enabled && !it.foldedInMore }.forEach { field ->
                when (field.id) {
                    BillFieldCatalog.ID_BOOKS -> {
                        if (assignedBooks.isNotEmpty() || onUpdateTransactionBooks != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("detail_books_membership_section")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.MenuBook,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (assignedBooks.isNotEmpty()) {
                                                    "${field.label} (${assignedBooks.size})"
                                                } else {
                                                    field.label
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (onUpdateTransactionBooks != null) {
                                            TextButton(
                                                onClick = { com.example.ui.theme.AppHaptics.click();  showBookPickerDialog = true },
                                                modifier = Modifier.testTag("detail_manage_books_button")
                                            ) {
                                                Icon(
                                                    imageVector = if (assignedBooks.isEmpty()) Icons.Rounded.Add else AppIcons.LibraryAdd,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (assignedBooks.isEmpty()) "添加到账本" else "管理账本")
                                            }
                                        }
                                    }
                                    if (assignedBooks.isEmpty()) {
                                        Text(
                                            text = "未加入账本",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            assignedBooks.forEach { book ->
                                                val accent = Color(book.colorArgb.toInt())
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = accent.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                                    modifier = Modifier.testTag("detail_book_badge_${book.id}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(accent)
                                                        )
                                                        Text(
                                                            text = book.name,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    BillFieldCatalog.ID_RAW_NOTIFICATION -> {
                        if (!transaction.rawNotification.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = field.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = transaction.rawNotification,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    BillFieldCatalog.ID_AMOUNT,
                    BillFieldCatalog.ID_MERCHANT,
                    BillFieldCatalog.ID_CHANNEL,
                    BillFieldCatalog.ID_CATEGORY,
                    BillFieldCatalog.ID_OCCURRED_AT,
                    BillFieldCatalog.ID_CARD_TAIL -> Unit // already presented in header & badge strip

                    else -> {
                        val value = resolveOptionalFieldValue(field)
                        if (value != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = field.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (foldedInfoEntries.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_extended_bill_fields")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showFoldedMoreFields = !showFoldedMoreFields }
                                .testTag("detail_toggle_more_bill_fields"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "更多账单信息 (${foldedInfoEntries.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (showFoldedMoreFields) "收起 ▲" else "展开 ▼",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (showFoldedMoreFields) {
                            foldedInfoEntries.forEach { (label, value) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!transaction.confirmed && onConfirmPending != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onMarkNonBill != null) {
                        OutlinedButton(
                            onClick = { com.example.ui.theme.AppHaptics.click(); onMarkNonBill() },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseCoral),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_mark_non_bill_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("非账单")
                        }
                    }
                    Button(
                        onClick = { com.example.ui.theme.AppHaptics.click(); onConfirmPending() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheet_confirm_pending_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("确认入账")
                    }
                }
            } else if (onMarkNonBill != null && !transaction.rawNotification.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { com.example.ui.theme.AppHaptics.click(); onMarkNonBill() },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_mark_non_bill_confirmed_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("标记为非账单（不再识别此类通知）")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { com.example.ui.theme.AppHaptics.click(); onDelete() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("delete_tx_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseCoral)
                ) {
                    Icon(AppIcons.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("删除")
                }
                Button(
                    onClick = { com.example.ui.theme.AppHaptics.click(); onEdit() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_tx_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("编辑")
                }
            }
        }
    }

    if (showBookPickerDialog && onUpdateTransactionBooks != null) {
        com.example.ui.AddToBooksMultiSelectDialog(
            selectedTxCount = 1,
            books = books,
            preselectedBookIds = assignedBookIds,
            allowEmptySelection = true,
            titleText = if (assignedBookIds.isEmpty()) "添加到账本" else "管理所属账本",
            confirmButtonLabel = { count -> if (count == 0) "移出全部" else "保存 ($count)" },
            onCreateBookQuick = { name, onCreated ->
                onCreateBookQuick?.invoke(name, onCreated)
            },
            onDismiss = { showBookPickerDialog = false },
            onConfirm = { chosenBookIds ->
                onUpdateTransactionBooks(chosenBookIds)
                showBookPickerDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorDialog(
    initialTransaction: LedgerTransaction?,
    defaultCurrencyCode: String = "CNY",
    enabledCurrencyCodes: List<String> = CurrencyCatalog.defaultEnabledForeignCodes,
    expenseCategories: List<String> = CategoryCatalog.expenseCategories,
    incomeCategories: List<String> = CategoryCatalog.incomeCategories,
    transferCategories: List<String> = CategoryCatalog.transferCategories,
    channelOptions: List<String> = com.example.model.ChannelCatalog.defaultChannels,
    allTransactions: List<LedgerTransaction> = emptyList(),
    onBatchApplySimilar: ((
        matchedIds: List<String>,
        type: TransactionType?,
        category: String?,
        channel: String?,
        merchant: String?,
        currencyCode: String?,
        note: String?
    ) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (
        amountCents: Long,
        currencyCode: String,
        type: TransactionType,
        category: String,
        merchant: String,
        channel: String,
        cardLastFour: String?,
        note: String?,
        occurredAtMillis: Long
    ) -> Unit,
    onSaveExtended: ((
        tradeType: String?,
        productName: String?,
        tradeStatus: String?,
        transactionNo: String?,
        merchantOrderNo: String?
    ) -> Unit)? = null,
    onSaveCustomFields: ((Map<String, String>) -> Unit)? = null,
    onSetLearnTemplate: ((Boolean) -> Unit)? = null,
    onMarkAsNonBill: (() -> Unit)? = null
) {
    val billFields = BillFieldCatalog.normalizeFields(LocalBillFieldsConfig.current)
    val hierarchy = LocalHierarchyDisplay.current
    var selectedType by remember {
        mutableStateOf(initialTransaction?.txType ?: TransactionType.EXPENSE)
    }
    var selectedCurrency by remember {
        mutableStateOf(initialTransaction?.currencyCode ?: defaultCurrencyCode)
    }
    var amountText by remember {
        mutableStateOf(
            if (initialTransaction != null) "%.2f".format(initialTransaction.amountCents / 100.0)
            else ""
        )
    }
    var merchant by remember { mutableStateOf(initialTransaction?.merchant ?: "") }
    var channel by remember { mutableStateOf(initialTransaction?.channel ?: "支付宝") }
    var category by remember {
        mutableStateOf(initialTransaction?.category ?: "餐饮美食")
    }
    var cardTail by remember { mutableStateOf(initialTransaction?.cardLastFour ?: "") }
    var note by remember { mutableStateOf(initialTransaction?.note ?: "") }
    var tradeType by remember { mutableStateOf(initialTransaction?.tradeType ?: "") }
    var productName by remember { mutableStateOf(initialTransaction?.productName ?: "") }
    var tradeStatus by remember { mutableStateOf(initialTransaction?.tradeStatus ?: "") }
    var transactionNo by remember { mutableStateOf(initialTransaction?.transactionNo ?: "") }
    var merchantOrderNo by remember { mutableStateOf(initialTransaction?.merchantOrderNo ?: "") }
    val customFieldValues = remember(initialTransaction?.id) {
        mutableStateMapOf<String, String>().apply {
            initialTransaction?.customFields?.forEach { (k, v) -> put(k, v) }
        }
    }
    val foldedEditableFields = remember(billFields) {
        billFields.filter {
            it.enabled && it.foldedInMore && !it.isMajorItem &&
                it.id != BillFieldCatalog.ID_RAW_NOTIFICATION &&
                it.id != BillFieldCatalog.ID_BALANCE_AFTER
        }
    }
    var showMoreFields by remember {
        mutableStateOf(
            !initialTransaction?.tradeType.isNullOrBlank() ||
                !initialTransaction?.productName.isNullOrBlank() ||
                !initialTransaction?.tradeStatus.isNullOrBlank() ||
                !initialTransaction?.transactionNo.isNullOrBlank() ||
                !initialTransaction?.merchantOrderNo.isNullOrBlank() ||
                !initialTransaction?.customFields.isNullOrEmpty()
        )
    }
    var currencyQuery by remember { mutableStateOf("") }
    val allSearchableCurrencies = remember(enabledCurrencyCodes, selectedCurrency) {
        val codes = LinkedHashSet<String>()
        codes.add("CNY")
        enabledCurrencyCodes.forEach { if (CurrencyCatalog.isValidCurrencyCode(it)) codes.add(it.uppercase()) }
        if (CurrencyCatalog.isValidCurrencyCode(selectedCurrency)) codes.add(selectedCurrency.uppercase())
        CurrencyCatalog.allIsoCurrencyCodes.forEach { codes.add(it) }
        codes.map { CurrencyCatalog.resolve(it) }
    }
    val filteredCurrencies = remember(currencyQuery, enabledCurrencyCodes, selectedCurrency, allSearchableCurrencies) {
        if (currencyQuery.isBlank()) {
            CurrencyCatalog.enabledCurrenciesWithCny(enabledCurrencyCodes, ensureCode = selectedCurrency)
        } else {
            CurrencyCatalog.search(currencyQuery, pool = allSearchableCurrencies).take(40)
        }
    }
    val initialMillis = remember(initialTransaction) {
        initialTransaction?.occurredAtMillis ?: System.currentTimeMillis()
    }
    var dateText by remember(initialMillis) {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(initialMillis)))
    }
    var timeText by remember(initialMillis) {
        mutableStateOf(SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(initialMillis)))
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val availableCategories = remember(
        selectedType,
        expenseCategories,
        incomeCategories,
        transferCategories,
        category,
        hierarchy
    ) {
        val raw = when (selectedType) {
            TransactionType.INCOME -> incomeCategories
            TransactionType.EXPENSE -> expenseCategories
            TransactionType.TRANSFER -> transferCategories
        }
        val base = if (hierarchy.categoryShowChildren) {
            raw
        } else {
            CategoryCatalog.topLevelCategories(raw, hierarchy.categoryParentMap)
        }
        val extra = CategorySplitter.splitCategories(category).filter { it.isNotBlank() && it !in base }
        if (extra.isNotEmpty()) base + extra else base
    }
    var multiSelectChannelMode by remember(initialTransaction?.id) {
        mutableStateOf(ChannelSplitter.splitChannels(channel).size > 1)
    }
    var multiSelectCategoryMode by remember(initialTransaction?.id) {
        mutableStateOf(CategorySplitter.splitCategories(category).size > 1)
    }
    var learnTemplateOnSave by remember(initialTransaction?.id) { mutableStateOf(false) }

    val canFindSimilar = initialTransaction != null && allTransactions.isNotEmpty() && onBatchApplySimilar != null
    var showSimilarPanel by remember(initialTransaction?.id) { mutableStateOf(false) }
    val availableSimilarCriteria = remember(initialTransaction) {
        if (initialTransaction == null) {
            emptyList()
        } else {
            SimilarBillCriterion.entries.filter { it.previewValue(initialTransaction) != null }
        }
    }
    var selectedSimilarCriteria by remember(initialTransaction?.id) {
        mutableStateOf(
            if (initialTransaction != null && SimilarBillCriterion.MERCHANT.previewValue(initialTransaction) != null) {
                setOf(SimilarBillCriterion.MERCHANT)
            } else {
                availableSimilarCriteria.take(1).toSet()
            }
        )
    }
    val matchedSimilarTransactions = remember(initialTransaction, allTransactions, selectedSimilarCriteria) {
        if (initialTransaction == null || selectedSimilarCriteria.isEmpty()) {
            emptyList()
        } else {
            allTransactions.filter { other ->
                other.id != initialTransaction.id &&
                    other.matchesSimilarCriteria(initialTransaction, selectedSimilarCriteria)
            }
        }
    }
    var selectedSimilarIds by remember(initialTransaction?.id, matchedSimilarTransactions) {
        mutableStateOf<Set<String>>(matchedSimilarTransactions.mapTo(LinkedHashSet()) { it.id })
    }
    var syncTypeToSimilar by remember(initialTransaction?.id) { mutableStateOf(true) }
    var syncCategoryToSimilar by remember(initialTransaction?.id) { mutableStateOf(true) }
    var syncMerchantToSimilar by remember(initialTransaction?.id) { mutableStateOf(false) }
    var syncChannelToSimilar by remember(initialTransaction?.id) { mutableStateOf(false) }
    var syncCurrencyToSimilar by remember(initialTransaction?.id) { mutableStateOf(false) }
    var syncNoteToSimilar by remember(initialTransaction?.id) { mutableStateOf(false) }

    val quickChannels = remember(channelOptions, channel, hierarchy) {
        val raw = channelOptions.ifEmpty { ChannelCatalog.defaultChannels }
        val base = if (hierarchy.channelShowChildren) {
            raw
        } else {
            ChannelCatalog.topLevelChannels(raw, hierarchy.channelParentMap)
        }
        val extra = ChannelSplitter.splitChannels(channel).filter { it.isNotBlank() && it !in base }
        if (extra.isNotEmpty()) base + extra else base
    }
    val currencyInfo = CurrencyCatalog.resolve(selectedCurrency)
    val buildCleanedCustomFields: () -> Map<String, String> = {
        customFieldValues.entries
            .mapNotNull { (k, v) ->
                val clean = v.trim()
                if (clean.isEmpty()) null else k to clean
            }
            .toMap()
    }

    val clipboardManager = LocalClipboardManager.current
    var rawCopied by remember(initialTransaction?.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialTransaction == null) "记一笔" else "编辑账单")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val rawRecord = initialTransaction?.rawNotification?.takeIf { it.isNotBlank() }
                if (rawRecord != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_raw_record_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "原始记录（可长按选区复制）",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        clipboardManager.setText(AnnotatedString(rawRecord))
                                        rawCopied = true
                                    },
                                    modifier = Modifier.testTag("editor_copy_raw_button")
                                ) {
                                    Icon(
                                        imageVector = if (rawCopied) Icons.Rounded.Check else AppIcons.ContentCopy,
                                        contentDescription = "复制原始记录",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (rawCopied) "已复制" else "复制")
                                }
                            }
                            SelectionContainer {
                                Text(
                                    text = rawRecord,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("editor_raw_record_text")
                                )
                            }
                        }
                    }
                }

                @Composable
                fun RenderOptionalEditorField(field: BillFieldConfig) {
                    when (field.id) {
                        BillFieldCatalog.ID_CARD_TAIL -> {
                            OutlinedTextField(
                                value = cardTail,
                                onValueChange = { cardTail = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("${field.label} (可选)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BillFieldCatalog.ID_NOTE -> {
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it.take(120) },
                                label = { Text("${field.label} (可选)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BillFieldCatalog.ID_PRODUCT_NAME -> {
                            OutlinedTextField(
                                value = productName,
                                onValueChange = { productName = it.take(120) },
                                label = { Text("${field.label} (可选)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BillFieldCatalog.ID_TRADE_TYPE -> {
                            OutlinedTextField(
                                value = tradeType,
                                onValueChange = { tradeType = it.take(60) },
                                label = { Text("${field.label} (可选)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BillFieldCatalog.ID_TRADE_STATUS -> {
                            OutlinedTextField(
                                value = tradeStatus,
                                onValueChange = { tradeStatus = it.take(40) },
                                label = { Text("${field.label} (可选)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BillFieldCatalog.ID_TRANSACTION_NO -> {
                            OutlinedTextField(
                                value = transactionNo,
                                onValueChange = { transactionNo = it.take(80) },
                                label = { Text("${field.label} (可选)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BillFieldCatalog.ID_MERCHANT_ORDER_NO -> {
                            OutlinedTextField(
                                value = merchantOrderNo,
                                onValueChange = { merchantOrderNo = it.take(80) },
                                label = { Text("${field.label} (可选)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BillFieldCatalog.ID_BALANCE_AFTER,
                        BillFieldCatalog.ID_RAW_NOTIFICATION,
                        BillFieldCatalog.ID_BOOKS -> Unit
                        else -> {
                            val currentVal = customFieldValues[field.id] ?: customFieldValues[field.label].orEmpty()
                            OutlinedTextField(
                                value = currentVal,
                                onValueChange = { next ->
                                    customFieldValues[field.id] = next.take(120)
                                    if (field.label != field.id) customFieldValues.remove(field.label)
                                },
                                label = { Text("${field.label} (可选)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_custom_field_${field.id}")
                            )
                        }
                    }
                }

                // Render major & non-folded fields dynamically in user-configured order
                billFields.filter { it.enabled && !it.foldedInMore }.forEach { field ->
                    when (field.id) {
                        BillFieldCatalog.ID_AMOUNT -> {
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                TransactionType.entries.forEachIndexed { index, txType ->
                                    SegmentedButton(
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = TransactionType.entries.size
                                        ),
                                        onClick = {
                                            com.example.ui.theme.AppHaptics.click()
                                            selectedType = txType
                                            if (txType == TransactionType.INCOME && category !in incomeCategories) {
                                                category = incomeCategories.firstOrNull() ?: "工资奖金"
                                            } else if (txType == TransactionType.EXPENSE && category !in expenseCategories) {
                                                category = expenseCategories.firstOrNull() ?: "餐饮美食"
                                            } else if (txType == TransactionType.TRANSFER && category !in transferCategories) {
                                                category = transferCategories.firstOrNull() ?: "不计收支"
                                            }
                                        },
                                        selected = selectedType == txType
                                    ) {
                                        Text(txType.label)
                                    }
                                }
                            }

                            Text("币种", style = MaterialTheme.typography.labelMedium)
                            OutlinedTextField(
                                value = currencyQuery,
                                onValueChange = { currencyQuery = it },
                                placeholder = { Text("搜索币种") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_currency_search")
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                filteredCurrencies.forEach { c ->
                                    FilterChip(
                                        selected = selectedCurrency.equals(c.code, ignoreCase = true),
                                        onClick = { com.example.ui.theme.AppHaptics.click();  selectedCurrency = c.code },
                                        label = { Text("${c.code} ${c.chineseName}") }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it; validationError = null },
                                label = { Text("金额 (${currencyInfo.chineseName})") },
                                prefix = { Text(currencyInfo.symbol) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_amount_input")
                            )
                        }

                        BillFieldCatalog.ID_MERCHANT -> {
                            OutlinedTextField(
                                value = merchant,
                                onValueChange = { merchant = it; validationError = null },
                                label = { Text(field.label) },
                                placeholder = { Text("例如：星巴克、美团外卖") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_merchant_input")
                            )
                        }

                        BillFieldCatalog.ID_CHANNEL -> {
                            val selectedChannelTokens = ChannelSplitter.splitChannels(channel)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (multiSelectChannelMode || selectedChannelTokens.size > 1) {
                                        "${field.label}（多选 · 已选 ${selectedChannelTokens.size} 项）"
                                    } else {
                                        field.label
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                                if (multiSelectChannelMode) {
                                    TextButton(
                                        onClick = {
                                            com.example.ui.theme.AppHaptics.click()
                                            multiSelectChannelMode = false
                                        },
                                        modifier = Modifier.testTag("editor_channel_exit_multiselect")
                                    ) {
                                        Text("退出多选", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            DismissibleHintBanner(
                                tipId = com.example.model.FeatureTipsCatalog.EDITOR_LONG_PRESS_MULTISELECT,
                                text = "长按任意支付渠道或分类标签即可开启 1:n 多选组合，再点选拼接多个标签"
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                quickChannels.forEach { item ->
                                    val isSelected = selectedChannelTokens.any { it.equals(item, ignoreCase = true) }
                                    EditorLongPressSelectableChip(
                                        label = item,
                                        selected = isSelected,
                                        onClick = {
                                            com.example.ui.theme.AppHaptics.click()
                                            if (!multiSelectChannelMode) {
                                                channel = item
                                            } else {
                                                val current = ChannelSplitter.splitChannels(channel)
                                                val next = if (isSelected) {
                                                    val removed = current.filterNot { it.equals(item, ignoreCase = true) }
                                                    if (removed.isEmpty()) listOf(item) else removed
                                                } else {
                                                    (current + item).distinctBy { it.lowercase() }.take(5)
                                                }
                                                channel = ChannelSplitter.joinChannels(next)
                                            }
                                        },
                                        onLongClick = {
                                            com.example.ui.theme.AppHaptics.longPress()
                                            multiSelectChannelMode = true
                                            val current = ChannelSplitter.splitChannels(channel)
                                            val next = if (current.any { it.equals(item, ignoreCase = true) }) {
                                                current
                                            } else {
                                                (current + item).distinctBy { it.lowercase() }.take(5)
                                            }
                                            channel = ChannelSplitter.joinChannels(next)
                                        },
                                        modifier = Modifier.testTag("editor_channel_chip_$item")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = channel,
                                onValueChange = { channel = it.take(96) },
                                label = { Text("渠道或银行名（可用 | 组合多个）") },
                                placeholder = { Text("如 微信支付|银行卡|招商银行") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_channel_input")
                            )
                        }

                        BillFieldCatalog.ID_CATEGORY -> {
                            val selectedCategoryTokens = CategorySplitter.splitCategories(category)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (multiSelectCategoryMode || selectedCategoryTokens.size > 1) {
                                        "${field.label}（多选 · 已选 ${selectedCategoryTokens.size} 项）"
                                    } else {
                                        field.label
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                                if (multiSelectCategoryMode) {
                                    TextButton(
                                        onClick = {
                                            com.example.ui.theme.AppHaptics.click()
                                            multiSelectCategoryMode = false
                                        },
                                        modifier = Modifier.testTag("editor_category_exit_multiselect")
                                    ) {
                                        Text("退出多选", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableCategories.forEach { cat ->
                                    val isSelected = selectedCategoryTokens.any { it.equals(cat, ignoreCase = true) }
                                    EditorLongPressSelectableChip(
                                        label = cat,
                                        selected = isSelected,
                                        onClick = {
                                            com.example.ui.theme.AppHaptics.click()
                                            if (!multiSelectCategoryMode) {
                                                category = cat
                                            } else {
                                                val current = CategorySplitter.splitCategories(category)
                                                val next = if (isSelected) {
                                                    val removed = current.filterNot { it.equals(cat, ignoreCase = true) }
                                                    if (removed.isEmpty()) listOf(cat) else removed
                                                } else {
                                                    (current + cat).distinctBy { it.lowercase() }.take(4)
                                                }
                                                category = CategorySplitter.joinCategories(next)
                                            }
                                        },
                                        onLongClick = {
                                            com.example.ui.theme.AppHaptics.longPress()
                                            multiSelectCategoryMode = true
                                            val current = CategorySplitter.splitCategories(category)
                                            val next = if (current.any { it.equals(cat, ignoreCase = true) }) {
                                                current
                                            } else {
                                                (current + cat).distinctBy { it.lowercase() }.take(4)
                                            }
                                            category = CategorySplitter.joinCategories(next)
                                        },
                                        modifier = Modifier.testTag("editor_category_chip_$cat")
                                    )
                                }
                            }
                            if (selectedCategoryTokens.size > 1) {
                                Text(
                                    text = "当前组合：${selectedCategoryTokens.joinToString(" | ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        BillFieldCatalog.ID_OCCURRED_AT -> {
                            Text("${field.label}（精确到秒）", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = dateText,
                                    onValueChange = { dateText = it.take(10); validationError = null },
                                    label = { Text("日期 (yyyy-MM-dd)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .testTag("editor_date_input")
                                )
                                OutlinedTextField(
                                    value = timeText,
                                    onValueChange = { timeText = it.take(8); validationError = null },
                                    label = { Text("时间 (HH:mm:ss)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .testTag("editor_time_input")
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AssistChip(
                                    onClick = { com.example.ui.theme.AppHaptics.click();  showDatePicker = true },
                                    label = { Text("日历选日期") }
                                )
                                AssistChip(
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        val now = Date(System.currentTimeMillis())
                                        dateText = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
                                        timeText = SimpleDateFormat("HH:mm:ss", Locale.US).format(now)
                                    },
                                    label = { Text("此刻") }
                                )
                                AssistChip(
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        val millis = (parseDateTimeInputMillis(dateText, timeText) ?: System.currentTimeMillis()) - 3_600_000L
                                        val d = Date(millis)
                                        dateText = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d)
                                        timeText = SimpleDateFormat("HH:mm:ss", Locale.US).format(d)
                                    },
                                    label = { Text("-1小时") }
                                )
                                AssistChip(
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        val millis = System.currentTimeMillis() - 86_400_000L
                                        val d = Date(millis)
                                        dateText = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d)
                                        timeText = SimpleDateFormat("HH:mm:ss", Locale.US).format(d)
                                    },
                                    label = { Text("昨天此时") }
                                )
                            }
                        }

                        else -> RenderOptionalEditorField(field)
                    }
                }

                if (foldedEditableFields.isNotEmpty()) {
                    val foldedPreview = foldedEditableFields.take(4).joinToString("/") { it.label }
                    TextButton(
                        onClick = { com.example.ui.theme.AppHaptics.click();  showMoreFields = !showMoreFields },
                        modifier = Modifier.testTag("editor_toggle_extended_fields")
                    ) {
                        Text(
                            if (showMoreFields) {
                                "收起更多账单信息 ▲"
                            } else {
                                "展开更多账单信息（$foldedPreview）▼"
                            }
                        )
                    }
                    if (showMoreFields) {
                        foldedEditableFields.forEach { field ->
                            RenderOptionalEditorField(field)
                        }
                    }
                }

                if (canFindSimilar && initialTransaction != null) {
                    HorizontalDivider()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showSimilarPanel = !showSimilarPanel }
                                    .testTag("editor_similar_bills_toggle"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "查找相似账单并一键更改",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    com.example.ui.components.DismissibleHintBanner(
                                        tipId = com.example.model.FeatureTipsCatalog.EDITOR_SIMILAR_MATCH,
                                        text = "按商户/商品/渠道/分类等条件查找同特征账单"
                                    )
                                }
                                Text(
                                    text = if (showSimilarPanel) "收起 ▲" else "展开 ▼",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (showSimilarPanel) {
                                Text(
                                    text = "1. 选择匹配要素（可多选，需同时满足）：",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    availableSimilarCriteria.forEach { criterion ->
                                        val isPicked = criterion in selectedSimilarCriteria
                                        val previewVal = criterion.previewValue(initialTransaction).orEmpty().take(12)
                                        FilterChip(
                                            selected = isPicked,
                                            onClick = {
                                                com.example.ui.theme.AppHaptics.click()
                                                selectedSimilarCriteria = if (isPicked) {
                                                    selectedSimilarCriteria - criterion
                                                } else {
                                                    selectedSimilarCriteria + criterion
                                                }
                                            },
                                            label = { Text("${criterion.label}:$previewVal") },
                                            modifier = Modifier.testTag("editor_similar_criterion_${criterion.name}")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "命中 ${matchedSimilarTransactions.size} 笔，已选 ${selectedSimilarIds.size} 笔",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (matchedSimilarTransactions.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(
                                                onClick = {
                                                    com.example.ui.theme.AppHaptics.click()
                                                    val allIds = matchedSimilarTransactions.mapTo(LinkedHashSet()) { it.id }
                                                    selectedSimilarIds = if (selectedSimilarIds.size >= allIds.size) {
                                                        emptySet()
                                                    } else {
                                                        allIds
                                                    }
                                                }
                                            ) {
                                                Text(
                                                    if (selectedSimilarIds.size >= matchedSimilarTransactions.size) "全不选" else "全选",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            TextButton(
                                                onClick = {
                                                    com.example.ui.theme.AppHaptics.click()
                                                    val allIds = matchedSimilarTransactions.mapTo(LinkedHashSet()) { it.id }
                                                    selectedSimilarIds = allIds - selectedSimilarIds
                                                },
                                                modifier = Modifier.testTag("editor_similar_invert_button")
                                            ) {
                                                Text("反选", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }

                                if (matchedSimilarTransactions.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        matchedSimilarTransactions.take(25).forEach { sim ->
                                            val checked = sim.id in selectedSimilarIds
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        selectedSimilarIds = if (checked) {
                                                            selectedSimilarIds - sim.id
                                                        } else {
                                                            selectedSimilarIds + sim.id
                                                        }
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Checkbox(
                                                        checked = checked,
                                                        onCheckedChange = {
                                                            com.example.ui.theme.AppHaptics.toggle()
                                                            selectedSimilarIds = if (checked) {
                                                                selectedSimilarIds - sim.id
                                                            } else {
                                                                selectedSimilarIds + sim.id
                                                            }
                                                        }
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = sim.merchant,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = "${sim.category} · ${sim.channel} · ${formatDateHeader(sim.occurredAtMillis)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Text(
                                                        text = formatCurrency(sim.amountCents, sim.currencyCode, showSign = true, type = sim.txType),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                        if (matchedSimilarTransactions.size > 25) {
                                            Text(
                                                text = "仅预览前 25 笔，一键更改将作用于全部已勾选的 ${selectedSimilarIds.size} 笔相似账单",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Text(
                                        text = "2. 选择要一键同步给相似账单的字段：",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FilterChip(
                                            selected = syncTypeToSimilar,
                                            onClick = { com.example.ui.theme.AppHaptics.click();  syncTypeToSimilar = !syncTypeToSimilar },
                                            label = { Text("收支(${selectedType.label})") }
                                        )
                                        FilterChip(
                                            selected = syncCategoryToSimilar,
                                            onClick = { com.example.ui.theme.AppHaptics.click();  syncCategoryToSimilar = !syncCategoryToSimilar },
                                            label = { Text("分类($category)") }
                                        )
                                        FilterChip(
                                            selected = syncMerchantToSimilar,
                                            onClick = { com.example.ui.theme.AppHaptics.click();  syncMerchantToSimilar = !syncMerchantToSimilar },
                                            label = { Text("商户") }
                                        )
                                        FilterChip(
                                            selected = syncChannelToSimilar,
                                            onClick = { com.example.ui.theme.AppHaptics.click();  syncChannelToSimilar = !syncChannelToSimilar },
                                            label = { Text("渠道") }
                                        )
                                        FilterChip(
                                            selected = syncCurrencyToSimilar,
                                            onClick = { com.example.ui.theme.AppHaptics.click();  syncCurrencyToSimilar = !syncCurrencyToSimilar },
                                            label = { Text("币种($selectedCurrency)") }
                                        )
                                        FilterChip(
                                            selected = syncNoteToSimilar,
                                            onClick = { com.example.ui.theme.AppHaptics.click();  syncNoteToSimilar = !syncNoteToSimilar },
                                            label = { Text("备注") }
                                        )
                                    }

                                    val hasAnySyncField = syncTypeToSimilar || syncCategoryToSimilar ||
                                        syncMerchantToSimilar || syncChannelToSimilar ||
                                        syncCurrencyToSimilar || syncNoteToSimilar
                                    Button(
                                        enabled = selectedSimilarIds.isNotEmpty() && hasAnySyncField,
                                        onClick = {
                                            com.example.ui.theme.AppHaptics.click()
                                            val yuan = amountText.trim().toDoubleOrNull()
                                            if (yuan == null || yuan <= 0.0 || yuan > 10_000_000.0) {
                                                validationError = "请输入有效的交易金额（大于 0）"
                                                return@Button
                                            }
                                            val parsedTimeMillis = parseDateTimeInputMillis(dateText, timeText)
                                            if (parsedTimeMillis == null) {
                                                validationError = "请输入有效日期和时间，例如 2026-11-19 与 08:30:00"
                                                return@Button
                                            }
                                            val cents = (yuan * 100.0).roundToLong().coerceAtLeast(1L)
                                            val cleanMerchant = merchant.trim().ifBlank { category }
                                            val cleanChannel = channel.trim().ifBlank { "手动记账" }
                                            val cleanNote = note.trim().ifBlank { null }
                                            onSaveExtended?.invoke(
                                                tradeType.trim().ifBlank { null },
                                                productName.trim().ifBlank { null },
                                                tradeStatus.trim().ifBlank { null },
                                                transactionNo.trim().ifBlank { null },
                                                merchantOrderNo.trim().ifBlank { null }
                                            )
                                            onSaveCustomFields?.invoke(buildCleanedCustomFields())
                                            onSetLearnTemplate?.invoke(learnTemplateOnSave)
                                            onSave(
                                                cents,
                                                selectedCurrency,
                                                selectedType,
                                                category,
                                                cleanMerchant,
                                                cleanChannel,
                                                cardTail.trim().ifBlank { null },
                                                cleanNote,
                                                parsedTimeMillis
                                            )
                                            onBatchApplySimilar?.invoke(
                                                selectedSimilarIds.toList(),
                                                if (syncTypeToSimilar) selectedType else null,
                                                if (syncCategoryToSimilar) category else null,
                                                if (syncChannelToSimilar) cleanChannel else null,
                                                if (syncMerchantToSimilar) cleanMerchant else null,
                                                if (syncCurrencyToSimilar) selectedCurrency else null,
                                                if (syncNoteToSimilar) (cleanNote ?: "") else null
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("editor_apply_similar_button")
                                    ) {
                                        Text("保存并一键更改 ${selectedSimilarIds.size + 1} 笔相似账单")
                                    }
                                }
                            }
                        }
                    }
                }

                if (initialTransaction != null && !initialTransaction.rawNotification.isNullOrBlank() && onSetLearnTemplate != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { learnTemplateOnSave = !learnTemplateOnSave }
                            .testTag("editor_learn_template_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = learnTemplateOnSave,
                            onCheckedChange = { com.example.ui.theme.AppHaptics.toggle();  learnTemplateOnSave = it },
                            modifier = Modifier.testTag("editor_learn_template_checkbox")
                        )
                        Text(
                            text = "同时更新该通知的规则模板（默认不更新）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = ExpenseCoral,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    com.example.ui.theme.AppHaptics.click()
                    val yuan = amountText.trim().toDoubleOrNull()
                    if (yuan == null || yuan <= 0.0 || yuan > 10_000_000.0) {
                        validationError = "请输入有效的交易金额（大于 0）"
                        return@Button
                    }
                    val parsedTimeMillis = parseDateTimeInputMillis(dateText, timeText)
                    if (parsedTimeMillis == null) {
                        validationError = "请输入有效日期和时间，例如 2026-11-19 与 08:30:00"
                        return@Button
                    }
                    val cents = (yuan * 100.0).roundToLong().coerceAtLeast(1L)
                    onSaveExtended?.invoke(
                        tradeType.trim().ifBlank { null },
                        productName.trim().ifBlank { null },
                        tradeStatus.trim().ifBlank { null },
                        transactionNo.trim().ifBlank { null },
                        merchantOrderNo.trim().ifBlank { null }
                    )
                    onSaveCustomFields?.invoke(buildCleanedCustomFields())
                    onSetLearnTemplate?.invoke(learnTemplateOnSave)
                    onSave(
                        cents,
                        selectedCurrency,
                        selectedType,
                        category,
                        merchant.trim().ifBlank { category },
                        channel.trim().ifBlank { "手动记账" },
                        cardTail.trim().ifBlank { null },
                        note.trim().ifBlank { null },
                        parsedTimeMillis
                    )
                },
                modifier = Modifier.testTag("editor_save_button")
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialTransaction != null && onMarkAsNonBill != null) {
                    TextButton(
                        onClick = { com.example.ui.theme.AppHaptics.click(); onMarkAsNonBill() },
                        colors = ButtonDefaults.textButtonColors(contentColor = ExpenseCoral),
                        modifier = Modifier.testTag("editor_mark_non_bill_button")
                    ) {
                        Text("非账单")
                    }
                }
                TextButton(onClick = { com.example.ui.theme.AppHaptics.click(); onDismiss() }) {
                    Text("取消")
                }
            }
        }
    )

    if (showDatePicker) {
        val initialPickerUtc = remember(dateText) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = parseDateTimeInputMillis(dateText, "12:00") ?: initialMillis
            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            utc.clear()
            utc.set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
            utc.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialPickerUtc)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        com.example.ui.theme.AppHaptics.click()
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            dateText = "%04d-%02d-%02d".format(
                                Locale.US,
                                utcCal.get(Calendar.YEAR),
                                utcCal.get(Calendar.MONTH) + 1,
                                utcCal.get(Calendar.DAY_OF_MONTH)
                            )
                            validationError = null
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { com.example.ui.theme.AppHaptics.click();  showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

fun parseDateTimeInputMillis(dateInput: String, timeInput: String): Long? {
    val cleanDate = dateInput.trim().replace('/', '-').replace('.', '-')
    val cleanTime = timeInput.trim().replace('：', ':')
    val patterns = listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm")
    for (p in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(p, Locale.US).apply { isLenient = false }.parse("$cleanDate $cleanTime")?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}

private fun DrawScope.drawMinimalYenSymbol(
    cx: Float,
    cy: Float,
    scale: Float,
    color: Color,
    strokeWidth: Float
) {
    val arm = scale * 0.34f
    drawLine(color, Offset(cx - arm, cy - scale * 0.36f), Offset(cx, cy - scale * 0.04f), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(cx + arm, cy - scale * 0.36f), Offset(cx, cy - scale * 0.04f), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(cx, cy - scale * 0.04f), Offset(cx, cy + scale * 0.38f), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(cx - arm * 0.92f, cy + scale * 0.06f), Offset(cx + arm * 0.92f, cy + scale * 0.06f), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(cx - arm * 0.92f, cy + scale * 0.22f), Offset(cx + arm * 0.92f, cy + scale * 0.22f), strokeWidth, cap = StrokeCap.Round)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorLongPressSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun AppBrandIconAvatar(
    styleId: String,
    size: Dp,
    cornerDp: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "小本本应用图标",
    colorMode: AppIconColorMode? = null,
    overridePrimaryColor: Color? = null,
    overrideContainerColor: Color? = null,
    overrideOnPrimaryColor: Color? = null,
    overrideTertiaryColor: Color? = null
) {
    val context = LocalContext.current
    val effectiveColorMode = colorMode ?: LocalFeatureTipHost.current.appearance.appIconColorMode
    val style = AppIconStyle.fromId(styleId)
    val shape = RoundedCornerShape(cornerDp.coerceAtLeast(0.dp))
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.42f else 0.22f)
    val themePrimary = overridePrimaryColor ?: MaterialTheme.colorScheme.primary
    val themeContainer = overrideContainerColor ?: MaterialTheme.colorScheme.primaryContainer
    val themeOnPrimary = overrideOnPrimaryColor ?: MaterialTheme.colorScheme.onPrimary
    val themeTertiary = overrideTertiaryColor ?: MaterialTheme.colorScheme.tertiary

    Surface(
        shape = shape,
        shadowElevation = 2.dp,
        border = BorderStroke(0.9.dp, borderColor),
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
        ) {
            val w = this.size.width
            val h = this.size.height
            drawIntoCanvas { composeCanvas ->
                val native = composeCanvas.nativeCanvas
                native.save()
                val rendered = if (effectiveColorMode == AppIconColorMode.THEME_CUSTOM || overridePrimaryColor != null) {
                    DesktopIconSyncManager.drawThemedSvgToCanvas(
                        canvas = native,
                        widthPx = w,
                        heightPx = h,
                        styleId = style.id,
                        primaryArgb = themePrimary.toArgb(),
                        primaryContainerArgb = themeContainer.toArgb(),
                        onPrimaryArgb = themeOnPrimary.toArgb(),
                        tertiaryArgb = themeTertiary.toArgb(),
                        cornerRadiusRatio = 0f
                    )
                    true
                } else {
                    DesktopIconSyncManager.drawAdaptiveIconLayers(
                        context = context,
                        style = style,
                        isDark = isDark,
                        canvas = native,
                        widthPx = w,
                        heightPx = h,
                        colorMode = effectiveColorMode
                    )
                }
                native.restore()
                if (!rendered) {
                    drawRect(color = Color(0xFF086350))
                    drawMinimalYenSymbol(
                        cx = w * 0.5f,
                        cy = h * 0.5f,
                        scale = w * 0.34f,
                        color = Color.White,
                        strokeWidth = w * 0.055f
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryIconAvatar(
    category: String,
    tintColor: Color,
    visualStyle: IconVisualStyle,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val customIcons = LocalCategoryIcons.current
    val hierarchy = LocalHierarchyDisplay.current
    val displayCategory = CategoryCatalog.resolveDisplayCategory(
        rawCategory = category,
        parentMap = hierarchy.categoryParentMap,
        showChildren = hierarchy.categoryShowChildren
    )
    val iconVec = categoryIcon(displayCategory, customIcons)
    val iconSize = size * 0.5f
    when (visualStyle) {
        IconVisualStyle.FILLED -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(tintColor.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVec,
                    contentDescription = category,
                    tint = tintColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        IconVisualStyle.OUTLINED -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(tintColor.copy(alpha = 0.04f))
                    .border(1.4.dp, tintColor.copy(alpha = 0.58f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVec,
                    contentDescription = category,
                    tint = tintColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        IconVisualStyle.DUOTONE -> {
            val squircle = RoundedCornerShape(13.dp)
            Box(
                modifier = modifier
                    .size(size)
                    .clip(squircle)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                tintColor.copy(alpha = 0.24f),
                                tintColor.copy(alpha = 0.07f)
                            )
                        )
                    )
                    .border(0.8.dp, tintColor.copy(alpha = 0.22f), squircle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVec,
                    contentDescription = category,
                    tint = tintColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        IconVisualStyle.SQUIRCLE -> {
            val stampShape = RoundedCornerShape(13.dp)
            Box(
                modifier = modifier
                    .size(size)
                    .clip(stampShape)
                    .background(tintColor.copy(alpha = 0.90f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVec,
                    contentDescription = category,
                    tint = Color.White,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}
