package com.example.model

import java.util.UUID

enum class TransactionType(val label: String) {
    EXPENSE("支出"),
    INCOME("收入"),
    TRANSFER("转账");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

enum class SourceApp(val label: String) {
    ALIPAY("支付宝"),
    WECHAT("微信支付"),
    UNIONPAY("云闪付"),
    BANK_APP("银行App"),
    BANK_SMS("银行短信"),
    MANUAL("手动记账"),
    IMPORT("手动导入"),
    LOCAL_BENCH("识别测试");

    companion object {
        fun fromRaw(raw: String?): SourceApp =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

enum class ParseMethod(val label: String) {
    RULE_ENGINE("规则匹配"),
    LOCAL_NLP("AI理解"),
    MANUAL("手动录入"),
    IMPORT("导入");

    companion object {
        fun fromRaw(raw: String?): ParseMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

data class CurrencyInfo(
    val code: String,
    val symbol: String,
    val chineseName: String,
    val defaultRateToCny: Double,
    val zeroDecimalDisplay: Boolean = false,
    val aliases: List<String> = emptyList()
)

object CurrencyCatalog {
    val currencies = listOf(
        CurrencyInfo("CNY", "¥", "人民币", 1.0, aliases = listOf("RMB", "元", "中国元", "人名币")),
        CurrencyInfo("USD", "$", "美元", 7.24, aliases = listOf("US$", "美金", "美刀", "美圆")),
        CurrencyInfo("HKD", "HK$", "港币", 0.93, aliases = listOf("港元", "香港元", "港纸")),
        CurrencyInfo("EUR", "€", "欧元", 7.82, aliases = listOf("欧圆")),
        CurrencyInfo("JPY", "JP¥", "日元", 0.047, zeroDecimalDisplay = true, aliases = listOf("日圆", "日币", "円")),
        CurrencyInfo("GBP", "£", "英镑", 9.21, aliases = listOf("镑", "英国镑")),
        CurrencyInfo("SGD", "S$", "新加坡元", 5.42, aliases = listOf("新币", "坡币", "星币")),
        CurrencyInfo("KRW", "₩", "韩元", 0.0052, zeroDecimalDisplay = true, aliases = listOf("韩币", "韩国元")),
        CurrencyInfo("AUD", "A$", "澳元", 4.72, aliases = listOf("澳币", "澳大利亚元")),
        CurrencyInfo("CAD", "C$", "加元", 5.18, aliases = listOf("加币", "加拿大元")),
        CurrencyInfo("MOP", "MOP$", "澳门元", 0.90, aliases = listOf("澳门币", "葡币")),
        CurrencyInfo("TWD", "NT$", "新台币", 0.225, aliases = listOf("台币", "台湾元")),
        CurrencyInfo("CHF", "CHF", "瑞士法郎", 8.20, aliases = listOf("瑞郎", "法郎")),
        CurrencyInfo("NZD", "NZ$", "新西兰元", 4.30, aliases = listOf("纽元", "纽币")),
        CurrencyInfo("THB", "฿", "泰铢", 0.21, aliases = listOf("泰国铢", "铢")),
        CurrencyInfo("MYR", "RM", "马来西亚林吉特", 1.63, aliases = listOf("马币", "林吉特", "令吉")),
        CurrencyInfo("IDR", "Rp", "印尼盾", 0.00046, zeroDecimalDisplay = true, aliases = listOf("印尼卢比")),
        CurrencyInfo("VND", "₫", "越南盾", 0.00028, zeroDecimalDisplay = true, aliases = listOf("越盾")),
        CurrencyInfo("PHP", "₱", "菲律宾比索", 0.125, aliases = listOf("菲比索", "比索")),
        CurrencyInfo("INR", "₹", "印度卢比", 0.086, aliases = listOf("卢比")),
        CurrencyInfo("RUB", "₽", "俄罗斯卢布", 0.075, aliases = listOf("卢布")),
        CurrencyInfo("BRL", "R$", "巴西雷亚尔", 1.25, aliases = listOf("雷亚尔")),
        CurrencyInfo("MXN", "MX$", "墨西哥比索", 0.36, aliases = listOf("墨比索")),
        CurrencyInfo("ZAR", "R", "南非兰特", 0.40, aliases = listOf("兰特")),
        CurrencyInfo("TRY", "₺", "土耳其里拉", 0.21, aliases = listOf("里拉")),
        CurrencyInfo("SEK", "kr", "瑞典克朗", 0.67, aliases = listOf("瑞典币", "克朗")),
        CurrencyInfo("NOK", "kr", "挪威克朗", 0.66, aliases = listOf("挪威币", "克朗")),
        CurrencyInfo("DKK", "kr", "丹麦克朗", 1.05, aliases = listOf("丹麦币", "克朗")),
        CurrencyInfo("PLN", "zł", "波兰兹罗提", 1.80, aliases = listOf("兹罗提")),
        CurrencyInfo("CZK", "Kč", "捷克克朗", 0.31, aliases = listOf("捷克币")),
        CurrencyInfo("HUF", "Ft", "匈牙利福林", 0.019, zeroDecimalDisplay = true, aliases = listOf("福林")),
        CurrencyInfo("AED", "AED", "阿联酋迪拉姆", 1.97, aliases = listOf("迪拉姆")),
        CurrencyInfo("SAR", "SAR", "沙特里亚尔", 1.93, aliases = listOf("里亚尔")),
        CurrencyInfo("QAR", "QAR", "卡塔尔里亚尔", 1.99, aliases = listOf("卡塔尔币")),
        CurrencyInfo("ILS", "₪", "以色列新谢克尔", 1.95, aliases = listOf("谢克尔")),
        CurrencyInfo("ARS", "ARS$", "阿根廷比索", 0.0072, aliases = listOf("阿比索"))
    )

    val byCode: Map<String, CurrencyInfo> = currencies.associateBy { it.code }

    val defaultRatesToCny: Map<String, Double> = currencies.associate { it.code to it.defaultRateToCny }

    /** Default 5 most commonly used foreign currencies for exchange rates (CNY is always active as base). */
    val defaultEnabledForeignCodes: List<String> = listOf("USD", "HKD", "EUR", "JPY", "GBP")

    /** Official ECB reference currencies supported by Frankfurter. */
    val frankfurterCodes: List<String> = listOf(
        "AUD", "BGN", "BRL", "CAD", "CHF", "CNY", "CZK", "DKK", "EUR", "GBP",
        "HKD", "HUF", "IDR", "ILS", "INR", "ISK", "JPY", "KRW", "MXN", "MYR",
        "NOK", "NZD", "PHP", "PLN", "RON", "SEK", "SGD", "THB", "TRY", "USD", "ZAR"
    )

    /** Popular crypto / precious-metal codes commonly included in Currency-API sources. */
    private val currencyApiExtraCodes: List<String> = listOf(
        "BTC", "ETH", "USDT", "USDC", "BNB", "SOL", "XRP", "DOGE", "LTC", "ADA",
        "TRX", "TON", "XAU", "XAG", "XPT", "XPD"
    )

    private val dynamicInfoCache = java.util.concurrent.ConcurrentHashMap<String, CurrencyInfo>()

    /** All active ISO-4217 currency codes available from Android's built-in ICU data (0 KB APK cost). */
    val allIsoCurrencyCodes: List<String> by lazy {
        val codes = LinkedHashSet<String>()
        currencies.forEach { codes.add(it.code) }
        runCatching {
            java.util.Currency.getAvailableCurrencies()
                .asSequence()
                .map { it.currencyCode.trim().uppercase() }
                .filter { it.length == 3 && it.all { ch -> ch in 'A'..'Z' } }
                .filterNot { it.startsWith("X") && it !in setOf("XAF", "XCD", "XOF", "XPF", "XAU", "XAG", "XPT", "XPD") }
                .sorted()
                .forEach { codes.add(it) }
        }
        codes.toList()
    }

    fun isValidCurrencyCode(raw: String?): Boolean {
        val upper = raw?.trim()?.uppercase().orEmpty()
        if (upper.length !in 2..8) return false
        return upper.all { it in 'A'..'Z' || it in '0'..'9' } && upper.any { it in 'A'..'Z' }
    }

    fun resolve(code: String?): CurrencyInfo {
        val upper = code?.trim()?.uppercase().orEmpty()
        if (upper.isEmpty()) return currencies.first()
        byCode[upper]?.let { return it }
        if (!isValidCurrencyCode(upper)) return currencies.first()
        return dynamicInfoCache.getOrPut(upper) { buildDynamicCurrencyInfo(upper) }
    }

    private fun buildDynamicCurrencyInfo(upper: String): CurrencyInfo {
        val builtInCustomNames = mapOf(
            "BTC" to ("比特币" to "₿"),
            "ETH" to ("以太坊" to "Ξ"),
            "USDT" to ("泰达币" to "USDT"),
            "USDC" to ("美元稳定币" to "USDC"),
            "BNB" to ("币安币" to "BNB"),
            "SOL" to ("索拉纳" to "SOL"),
            "XRP" to ("瑞波币" to "XRP"),
            "DOGE" to ("狗狗币" to "DOGE"),
            "LTC" to ("莱特币" to "LTC"),
            "ADA" to ("艾达币" to "ADA"),
            "TRX" to ("波场币" to "TRX"),
            "TON" to ("TON 币" to "TON"),
            "XAU" to ("黄金(盎司)" to "XAU"),
            "XAG" to ("白银(盎司)" to "XAG"),
            "XPT" to ("铂金(盎司)" to "XPT"),
            "XPD" to ("钯金(盎司)" to "XPD"),
            "CNH" to ("离岸人民币" to "¥")
        )
        builtInCustomNames[upper]?.let { (zh, sym) ->
            return CurrencyInfo(
                code = upper,
                symbol = sym,
                chineseName = zh,
                defaultRateToCny = 1.0,
                zeroDecimalDisplay = false
            )
        }
        val jvmCurrency = runCatching { java.util.Currency.getInstance(upper) }.getOrNull()
        val zhName = runCatching {
            jvmCurrency?.getDisplayName(java.util.Locale.SIMPLIFIED_CHINESE)?.trim()
        }.getOrNull()?.takeIf { it.isNotEmpty() && !it.equals(upper, ignoreCase = true) } ?: upper
        val enName = runCatching {
            jvmCurrency?.getDisplayName(java.util.Locale.US)?.trim()
        }.getOrNull()?.takeIf { it.isNotEmpty() && !it.equals(upper, ignoreCase = true) }
        val symbol = runCatching {
            jvmCurrency?.getSymbol(java.util.Locale.SIMPLIFIED_CHINESE)?.trim()
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: upper
        val zeroDecimal = runCatching { jvmCurrency?.defaultFractionDigits == 0 }.getOrDefault(false)
        return CurrencyInfo(
            code = upper,
            symbol = symbol,
            chineseName = zhName,
            defaultRateToCny = 1.0,
            zeroDecimalDisplay = zeroDecimal,
            aliases = listOfNotNull(enName)
        )
    }

    fun normalizeEnabledForeignCodes(raw: List<String>, ensureCode: String? = null): List<String> {
        val valid = raw.mapNotNull { code ->
            val upper = code.trim().uppercase()
            if (upper != "CNY" && isValidCurrencyCode(upper)) upper else null
        }.distinct().toMutableList()
        val extra = ensureCode?.trim()?.uppercase()
        if (extra != null && extra != "CNY" && isValidCurrencyCode(extra) && extra !in valid) {
            valid.add(extra)
        }
        return valid
    }

    fun enabledCurrenciesWithCny(enabledForeignCodes: List<String>, ensureCode: String? = null): List<CurrencyInfo> {
        val normalized = normalizeEnabledForeignCodes(enabledForeignCodes, ensureCode)
        val result = mutableListOf(byCode.getValue("CNY"))
        normalized.forEach { code -> result.add(resolve(code)) }
        return result
    }

    /**
     * Returns all selectable currencies covered by the selected exchange rate [source].
     * - For built-in sources, covers the source's full currency set union any synced codes.
     * - For [ExchangeRateSource.CUSTOM], automatically derives selectable currencies from
     *   the custom endpoint's returned payload codes (falling back to built-in catalog before first sync).
     */
    fun availableCurrenciesForSource(
        source: ExchangeRateSource,
        exchangeRates: ExchangeRateState
    ): List<CurrencyInfo> {
        val syncedMatchesSource = exchangeRates.sourceId.equals(source.name, ignoreCase = true) &&
            exchangeRates.sourceAvailableCodes.isNotEmpty()
        val orderedCodes = LinkedHashSet<String>()
        orderedCodes.add("CNY")
        when (source) {
            ExchangeRateSource.FRANKFURTER -> {
                if (syncedMatchesSource) {
                    exchangeRates.sourceAvailableCodes.forEach { if (isValidCurrencyCode(it)) orderedCodes.add(it.uppercase()) }
                }
                frankfurterCodes.forEach { orderedCodes.add(it) }
            }
            ExchangeRateSource.EXCHANGE_RATE_API -> {
                currencies.forEach { orderedCodes.add(it.code) }
                if (syncedMatchesSource) {
                    exchangeRates.sourceAvailableCodes.forEach { if (isValidCurrencyCode(it)) orderedCodes.add(it.uppercase()) }
                }
                allIsoCurrencyCodes.forEach { orderedCodes.add(it) }
            }
            ExchangeRateSource.CURRENCY_API_JSDELIVR,
            ExchangeRateSource.CURRENCY_API_PAGES -> {
                currencies.forEach { orderedCodes.add(it.code) }
                if (syncedMatchesSource) {
                    exchangeRates.sourceAvailableCodes.forEach { if (isValidCurrencyCode(it)) orderedCodes.add(it.uppercase()) }
                }
                allIsoCurrencyCodes.forEach { orderedCodes.add(it) }
                currencyApiExtraCodes.forEach { orderedCodes.add(it) }
            }
            ExchangeRateSource.CUSTOM -> {
                if (syncedMatchesSource) {
                    // Prioritize popular built-in ones that exist in custom payload, then all custom codes
                    val customSet = exchangeRates.sourceAvailableCodes
                        .map { it.trim().uppercase() }
                        .filter { isValidCurrencyCode(it) }
                        .toSet()
                    currencies.forEach { if (it.code in customSet) orderedCodes.add(it.code) }
                    customSet.sorted().forEach { orderedCodes.add(it) }
                } else {
                    currencies.forEach { orderedCodes.add(it.code) }
                }
            }
        }
        return orderedCodes.map { resolve(it) }
    }

    fun matchesQuery(info: CurrencyInfo, rawQuery: String): Boolean {
        val q = rawQuery.trim()
        if (q.isEmpty()) return true
        return info.code.contains(q, ignoreCase = true) ||
            info.symbol.contains(q, ignoreCase = true) ||
            info.chineseName.contains(q, ignoreCase = true) ||
            info.aliases.any { it.contains(q, ignoreCase = true) }
    }

    fun search(rawQuery: String, pool: List<CurrencyInfo> = currencies): List<CurrencyInfo> {
        val q = rawQuery.trim()
        if (q.isEmpty()) return pool
        return pool.filter { matchesQuery(it, q) }
    }

    fun findByToken(rawToken: String?): CurrencyInfo? {
        val t = rawToken?.trim().orEmpty()
        if (t.isEmpty() || t == "/") return null
        val upper = t.uppercase()
        byCode[upper]?.let { return it }
        return currencies.firstOrNull { info ->
            info.chineseName.equals(t, ignoreCase = true) ||
                info.symbol.equals(t, ignoreCase = true) ||
                info.aliases.any { it.equals(t, ignoreCase = true) }
        } ?: currencies.firstOrNull { info ->
            t.contains(info.chineseName, ignoreCase = true) ||
                info.aliases.any { alias -> alias.length >= 2 && t.contains(alias, ignoreCase = true) }
        }
    }
}

enum class ExchangeRateSource(
    val label: String,
    val endpointUrl: String,
    val description: String
) {
    EXCHANGE_RATE_API(
        label = "ExchangeRate-API",
        endpointUrl = "https://open.er-api.com/v6/latest/CNY",
        description = "免 Key · 稳定覆盖 166 种主流货币"
    ),
    CURRENCY_API_JSDELIVR(
        label = "Currency-API (jsDelivr)",
        endpointUrl = "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/cny.json",
        description = "免 Key · 300+ 货币 · CDN 节点国内访问更稳"
    ),
    CURRENCY_API_PAGES(
        label = "Currency-API (Cloudflare)",
        endpointUrl = "https://latest.currency-api.pages.dev/v1/currencies/cny.json",
        description = "免 Key · Cloudflare Pages 备用节点"
    ),
    FRANKFURTER(
        label = "Frankfurter (欧洲央行)",
        endpointUrl = "https://api.frankfurter.dev/v1/latest?base=CNY",
        description = "开源免费 · 欧洲央行官方参考汇率"
    ),
    CUSTOM(
        label = "自定义链接",
        endpointUrl = "",
        description = "填入返回 JSON 汇率表的自定义接口 URL"
    );

    companion object {
        fun fromRaw(raw: String?): ExchangeRateSource =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXCHANGE_RATE_API
    }
}

enum class GitHubUpdateMirror(
    val label: String,
    val proxyPrefix: String,
    val description: String
) {
    DIRECT(
        label = "GitHub 官方直连",
        proxyPrefix = "",
        description = "直接连接 api.github.com 与 github.com"
    ),
    GITHUB_AKAMS(
        label = "国内镜像 · akams.cn",
        proxyPrefix = "https://github.akams.cn/",
        description = "国内免费公益镜像，支持检查更新与 APK 加速下载"
    ),
    GH_PROXY_COM(
        label = "国内镜像 · gh-proxy.com",
        proxyPrefix = "https://gh-proxy.com/",
        description = "国内免费加速节点，支持 Release 与安装包下载加速"
    ),
    GHPROXY_NET(
        label = "国内镜像 · ghproxy.net",
        proxyPrefix = "https://ghproxy.net/",
        description = "免费镜像节点，适合大文件 APK 加速下载"
    );

    companion object {
        fun fromRaw(raw: String?): GitHubUpdateMirror =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DIRECT
    }
}

data class ExchangeRateState(
    val ratesToCny: Map<String, Double> = CurrencyCatalog.defaultRatesToCny,
    val updatedAtMillis: Long = 0L,
    val lastStatus: String = "",
    val dataSource: String = "内置参考汇率（初始基准）",
    val rateDateText: String = "",
    val sourceId: String = "",
    val sourceAvailableCodes: List<String> = emptyList()
)

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class LatinNumberFont(val label: String) {
    BUILTIN("内置字体"),
    SYSTEM("系统默认");

    companion object {
        fun fromRaw(raw: String?): LatinNumberFont =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BUILTIN
    }
}

enum class CardDensity(val label: String) {
    COMPACT("紧凑"),
    STANDARD("标准"),
    COMFORTABLE("舒展");

    companion object {
        fun fromRaw(raw: String?): CardDensity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

enum class HomeHeaderOrder(val label: String) {
    TIPS_TOP("Tips 置顶"),
    SUMMARY_TOP("汇总置顶"),
    HIDE_TIPS("隐藏 Tips");

    companion object {
        fun fromRaw(raw: String?): HomeHeaderOrder =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TIPS_TOP
    }
}

enum class FabPlacement(val label: String) {
    BOTTOM_END("右下角"),
    BOTTOM_START("左下角");

    companion object {
        fun fromRaw(raw: String?): FabPlacement =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BOTTOM_END
    }
}

enum class ExchangeRateAutoUpdateFrequency(
    val label: String,
    val intervalHours: Int
) {
    MANUAL("仅手动更新", 0),
    EVERY_6_HOURS("每 6 小时", 6),
    DAILY("每天", 24),
    EVERY_3_DAYS("每 3 天", 72),
    WEEKLY("每周", 168);

    companion object {
        fun fromRaw(raw: String?): ExchangeRateAutoUpdateFrequency =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

enum class AiProviderMode(val label: String, val description: String) {
    DISABLED("关闭", "仅使用内置规则与本地基础正则语义"),
    LOCAL_SMALL_MODEL("本地开源小模型", "按需下载开源中文轻量模型词表与配置，离线推理"),
    ONLINE_API("在线 API 接口", "连接自定义 OpenAI 兼容在线大模型接口")
    ;

    companion object {
        fun fromRaw(raw: String?): AiProviderMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DISABLED
    }
}

data class LocalModelFileSpec(
    val fileName: String,
    val repoPath: String
)

data class LocalModelPreset(
    val id: String,
    val name: String,
    val repoId: String,
    val license: String,
    val sizeHint: String,
    val summary: String,
    val files: List<LocalModelFileSpec>
)

enum class AiKeyValueMode(val label: String, val configValue: String, val description: String) {
    STRICT_ONE_TO_ONE(
        label = "严格 1:1 单值",
        configValue = "STRICT_1_TO_1",
        description = "每个键严格输出单个值（如 \"type\":\"INCOME\"、\"channel\":\"微信支付\"）"
    ),
    ONE_TO_MANY(
        label = "1:n 多值组合",
        configValue = "ONE_TO_MANY",
        description = "分类与渠道支持 1:n 组合输出（如 \"channel\":\"微信支付|银行卡|招商银行\"）"
    );

    companion object {
        fun fromRaw(raw: String?): AiKeyValueMode {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.name.equals(clean, ignoreCase = true) ||
                    it.configValue.equals(clean, ignoreCase = true) ||
                    (clean.equals("1:1", ignoreCase = true) && it == STRICT_ONE_TO_ONE) ||
                    (clean.equals("1:n", ignoreCase = true) && it == ONE_TO_MANY)
            } ?: STRICT_ONE_TO_ONE
        }
    }
}

data class AiConfig(
    val providerMode: AiProviderMode = AiProviderMode.DISABLED,
    val localModelId: String = "lfm25-350m-q4km",
    val localModelMirror: String = "https://hf-mirror.com",
    val apiBaseUrl: String = "",
    val apiKey: String = "",
    val apiModelName: String = "",
    val useAiAsFallbackOnly: Boolean = true,
    val customSystemPrompt: String = "",
    val selectedPromptRuleIds: List<String> = emptyList(),
    val temperature: Float = 0.2f,
    val topP: Float = 0.9f,
    val topK: Int = 40,
    val maxTokens: Int = 384,
    val contextSize: Int = 2048,
    val threads: Int = 4,
    val repeatPenalty: Float = 1.1f,
    val seed: Int = -1,
    val localAutoUnloadSeconds: Int = 45,
    val localMemoryLimitMb: Int = 512,
    val keyValueMode: AiKeyValueMode = AiKeyValueMode.STRICT_ONE_TO_ONE
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val content: String,
    val meta: String = "",
    val isError: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

enum class TabClickAnimationStyle(val label: String) {
    SLIDE("平滑滑动"),
    FADE("淡入渐隐"),
    NONE("无动画");

    companion object {
        fun fromRaw(raw: String?): TabClickAnimationStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SLIDE
    }
}

enum class PredictiveBackStyle(val label: String, val description: String) {
    SYSTEM_SCALE("缩放退场（推荐）", "前页按手势比例缩小并淡出，贴合系统预测性返回"),
    SLIDE_RIGHT("右滑退场", "前页向右滑出，上一级菜单从左侧柔滑复原"),
    FADE("轻柔淡出", "仅执行柔和透明度渐变过渡");

    companion object {
        fun fromRaw(raw: String?): PredictiveBackStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM_SCALE
    }
}

enum class GlobalToastDuration(val label: String, val durationMillis: Long) {
    SHORT("较短 (2 秒)", 2000L),
    STANDARD("标准 (4 秒)", 4000L),
    LONG("较长 (7 秒)", 7000L),
    EXTRA_LONG("超长 (12 秒)", 12000L),
    MANUAL_ONLY("仅手动关闭", -1L);

    companion object {
        fun fromRaw(raw: String?): GlobalToastDuration =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

enum class DeleteUndoDuration(val label: String, val durationMillis: Long) {
    MANUAL_ONLY("仅手动关闭", -1L),
    SHORT("较短 (4 秒)", 4000L),
    STANDARD("标准 (8 秒)", 8000L),
    LONG("较长 (15 秒)", 15000L);

    companion object {
        fun fromRaw(raw: String?): DeleteUndoDuration =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MANUAL_ONLY
    }
}

enum class CustomPaletteStyle(val label: String, val description: String) {
    TONAL_SPOT("Tonal Spot（经典色调）", "柔和平衡的 Material You 主次协调配色"),
    EXPRESSIVE("Expressive（鲜明表现）", "互补高活力对比配色，视觉张力更强"),
    NEUTRAL("Neutral（沉稳中性）", "低饱和灰阶质感，专注数据与阅读"),
    VIBRANT("Vibrant（高饱和）", "高亮纯正色阶，色彩更加饱满"),
    MONOCHROME("Monochrome（极简黑白）", "纯粹无彩单色调，极简克制");

    companion object {
        fun fromRaw(raw: String?): CustomPaletteStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TONAL_SPOT
    }
}

enum class AppIconColorMode(
    val id: String,
    val label: String,
    val description: String
) {
    CLASSIC("classic", "经典配色", "使用该风格原版亮暗自适应配色"),
    MONET("monet", "莫奈取色", "随系统壁纸动态提取莫奈配色"),
    THEME_CUSTOM("theme_custom", "跟随主题色", "按当前应用主题色或自定义主色渲染");

    companion object {
        fun fromId(id: String?): AppIconColorMode =
            entries.firstOrNull {
                it.id.equals(id?.trim(), ignoreCase = true) ||
                    it.name.equals(id?.trim(), ignoreCase = true)
            } ?: CLASSIC
    }
}

enum class TipRotationMode(
    val id: String,
    val label: String
) {
    SEQUENTIAL("sequential", "顺序轮换"),
    RANDOM("random", "随机展示");

    companion object {
        fun fromRaw(raw: String?): TipRotationMode =
            entries.firstOrNull {
                it.id.equals(raw?.trim(), ignoreCase = true) ||
                    it.name.equals(raw?.trim(), ignoreCase = true)
            } ?: SEQUENTIAL
    }
}

enum class AppIconStyle(
    val id: String,
    val label: String,
    val description: String
) {
    EMERALD("emerald", "翠绿经典", "经典绿水青山小本本图标"),
    MINIMAL("minimal", "极简白金", "瑞士扁平几何票据徽章"),
    INK("ink", "水墨青峦", "宋韵淡彩山水金湾意境"),
    CYBER("cyber", "棱镜深眸", "深色玻璃拟态全息霓虹"),
    VINTAGE("vintage", "复古皮本", "暖纸棕革铜扣手账风"),
    MONET_ADAPTIVE("monet", "莫奈徽标", "随当前主题主色实时染色适配");

    companion object {
        fun fromId(id: String?): AppIconStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: EMERALD
    }
}

enum class IconVisualStyle(
    val label: String,
    val description: String
) {
    FILLED("柔彩圆底", "柔和纯色圆底搭配核心图标"),
    OUTLINED("极简线框", "通透细线圆环搭配轻盈图标"),
    DUOTONE("双色渐变", "双色调微渐变圆角徽章"),
    SQUIRCLE("方圆印章", "润角方章底纹与高对比色调");

    companion object {
        fun fromRaw(raw: String?): IconVisualStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FILLED
    }
}

data class CustomLocalModelInfo(
    val id: String,
    val displayName: String,
    val fileName: String,
    val formatLabel: String,
    val sizeBytes: Long,
    val importedAtMillis: Long,
    val vocabTokenCount: Int = 0
)

enum class AnalyticsGranularity(val label: String) {
    YEAR("年度"),
    MONTH("月"),
    WEEK("周"),
    DAY("日")
}


enum class MainBottomTab(val id: String, val label: String) {
    LEDGER("ledger", "账单"),
    BOOKS("books", "账本"),
    ANALYTICS("analytics", "收支分析"),
    SETTINGS("settings", "设置");

    companion object {
        val defaultOrder: List<MainBottomTab> = listOf(LEDGER, BOOKS, ANALYTICS, SETTINGS)

        fun fromRaw(raw: String?): MainBottomTab? =
            entries.firstOrNull {
                it.name.equals(raw?.trim(), ignoreCase = true) ||
                    it.id.equals(raw?.trim(), ignoreCase = true)
            }

        fun normalizeOrder(order: List<MainBottomTab>): List<MainBottomTab> {
            val distinct = order.distinct().toMutableList()
            defaultOrder.forEach { tab ->
                if (tab !in distinct) distinct.add(tab)
            }
            return distinct
        }

        fun decodeOrder(raw: String?): List<MainBottomTab> {
            if (raw.isNullOrBlank()) return defaultOrder
            val parsed = raw.split(",").mapNotNull { fromRaw(it) }
            return normalizeOrder(parsed)
        }

        fun encodeOrder(order: List<MainBottomTab>): String =
            normalizeOrder(order).joinToString(",") { it.name }
    }
}

data class LedgerBook(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val colorArgb: Long = 0xFF0F6B54L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class TransactionBookLink(
    val transactionId: String,
    val bookId: String,
    val addedAtMillis: Long = System.currentTimeMillis()
)

data class AppearanceSettings(
    val dynamicColor: Boolean = true,
    val customPrimaryColorArgb: Long = 0xFF0F6B54L,
    val customPaletteStyle: CustomPaletteStyle = CustomPaletteStyle.TONAL_SPOT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val latinNumberFont: LatinNumberFont = LatinNumberFont.BUILTIN,
    val uiDensityScale: Float = 1.0f,
    val cardDensity: CardDensity = CardDensity.STANDARD,
    val homeHeaderOrder: HomeHeaderOrder = HomeHeaderOrder.TIPS_TOP,
    val fabPlacement: FabPlacement = FabPlacement.BOTTOM_END,
    val showChannelBadge: Boolean = true,
    val showParseBadge: Boolean = true,
    val tipTagText: String = "",
    val customTipsRaw: String = "",
    val tipRotationMode: TipRotationMode = TipRotationMode.SEQUENTIAL,
    val tabClickAnimation: TabClickAnimationStyle = TabClickAnimationStyle.SLIDE,
    val predictiveBackEnabled: Boolean = true,
    val predictiveBackStyle: PredictiveBackStyle = PredictiveBackStyle.SYSTEM_SCALE,
    val homeBrandShowIcon: Boolean = true,
    val homeBrandShowTitle: Boolean = true,
    val homeBrandCustomName: String = "",
    val homeBrandCustomSubtitle: String = "",
    val homeBrandIconSizeDp: Int = 34,
    val homeBrandIconCornerDp: Int = 10,
    val homeBrandIconSpacingDp: Int = 10,
    val homeBrandTitleSizeSp: Int = 24,
    val homeBrandTitleBold: Boolean = true,
    val homeBrandSubtitleSizeSp: Int = 11,
    val analyticsPieSizeDp: Int = 220,
    val analyticsPullCalendarDistanceDp: Int = 260,
    val appIconStyleId: String = AppIconStyle.EMERALD.id,
    val appIconColorMode: AppIconColorMode = AppIconColorMode.CLASSIC,
    val iconVisualStyle: IconVisualStyle = IconVisualStyle.FILLED,
    val oledPureBlack: Boolean = false,
    val showBooksTab: Boolean = true,
    val bottomTabOrder: List<MainBottomTab> = MainBottomTab.defaultOrder,
    val globalSnackbarDuration: GlobalToastDuration = GlobalToastDuration.STANDARD,
    val deleteUndoDuration: DeleteUndoDuration = DeleteUndoDuration.MANUAL_ONLY,
    val hideAllFeatureTips: Boolean = false,
    val dismissedTipIds: Set<String> = emptySet(),
    val homePageLoadBatchSize: Int = 100,
    val hapticEnabled: Boolean = true,
    val hapticFollowSystem: Boolean = true,
    val hapticIntensity: Float = 0.65f,
    val hapticOnClick: Boolean = true,
    val hapticOnToggle: Boolean = true,
    val hapticOnLongPress: Boolean = true,
    val hapticOnDragReorder: Boolean = true,
    val hapticOnDestructive: Boolean = true,
    val hapticOnGesture: Boolean = true
) {
    fun visibleBottomTabs(): List<MainBottomTab> {
        val normalized = MainBottomTab.normalizeOrder(bottomTabOrder)
        return if (showBooksTab) normalized else normalized.filter { it != MainBottomTab.BOOKS }
    }

    fun isFeatureTipVisible(tipId: String): Boolean =
        !hideAllFeatureTips && tipId !in dismissedTipIds
}

data class FeatureTipSpec(
    val id: String,
    val title: String,
    val shortText: String
)

object FeatureTipsCatalog {
    const val HOME_MULTI_SELECT = "home_multi_select"
    const val HOME_SEARCH_SYNTAX = "home_search_syntax"
    const val BOOKS_OVERVIEW = "books_overview"
    const val BOOK_DETAIL_GESTURE = "book_detail_gesture"
    const val ANALYTICS_CALENDAR_LEGEND = "analytics_calendar_legend"
    const val ANALYTICS_PIE_PINCH = "analytics_pie_pinch"
    const val CALENDAR_GESTURES = "calendar_gestures"
    const val DEDUP_RULE = "dedup_rule"
    const val CHANNEL_ATTRIBUTION = "channel_attribution"
    const val MANUAL_IMPORT_FORMAT = "manual_import_format"
    const val AI_AMOUNT_GUARD = "ai_amount_guard"
    const val AI_LOCAL_MODEL_INTRO = "ai_local_model_intro"
    const val AI_FALLBACK_STRATEGY = "ai_fallback_strategy"
    const val AI_SCHEMA_CONFIG_HINT = "ai_schema_config_hint"
    const val AI_TUNING_CHAT_HINT = "ai_tuning_chat_hint"
    const val CATEGORY_HIERARCHY = "category_hierarchy"
    const val BILL_FIELDS_ORDER = "bill_fields_order"
    const val LOCAL_BACKUP_ENCRYPTION = "local_backup_encryption"
    const val APP_LIST_PERMISSION = "app_list_permission"
    const val TREND_CHART_SCRUB = "trend_chart_scrub"
    const val EDITOR_LONG_PRESS_MULTISELECT = "editor_long_press_multiselect"
    const val EDITOR_SIMILAR_MATCH = "editor_similar_match"
    const val BATCH_EDIT_HINT = "batch_edit_hint"
    const val EXPORT_PRIVACY_HINT = "export_privacy_hint"
    const val EXPORT_INTRO_HINT = "export_intro_hint"
    const val LOCAL_BACKUP_REMINDER_HINT = "local_backup_reminder_hint"
    const val AI_ONLINE_API_HINT = "ai_online_api_hint"
    const val AI_TUNING_ENTRY_HINT = "ai_tuning_entry_hint"
    const val STORAGE_MAINTENANCE_HINT = "storage_maintenance_hint"
    const val EXCHANGE_RATE_GUIDE = "exchange_rate_guide"
    const val ICON_STYLE_ADAPTIVE_HINT = "icon_style_adaptive_hint"
    const val APPEARANCE_OPTION_HINTS = "appearance_option_hints"
    const val MONITORED_APPS_EXTRA_HINT = "monitored_apps_extra_hint"
    const val PERMISSIONS_SHORTCUT_HINT = "permissions_shortcut_hint"
    const val BILL_FIELDS_DETAIL_HINT = "bill_fields_detail_hint"
    const val CATEGORY_CHANNEL_DISPLAY_HINT = "category_channel_display_hint"
    const val ANALYTICS_MULTI_CHANNEL_HINT = "analytics_multi_channel_hint"
    const val ABOUT_PROJECT_HINT = "about_project_hint"
    const val BOOKS_USAGE_HINT = "books_usage_hint"
    const val NOTIFICATION_LOG_HINT = "notification_log_hint"
    const val DEDUP_IGNORED_HINT = "dedup_ignored_hint"
    const val SETTINGS_SEARCH_HINT = "settings_search_hint"

    val allTips: List<FeatureTipSpec> = listOf(
        FeatureTipSpec(
            id = HOME_MULTI_SELECT,
            title = "账单主页多选与分页提示",
            shortText = "点击统计卡片切维度；长按账单多选批量操作；触底上划加载更多"
        ),
        FeatureTipSpec(
            id = HOME_SEARCH_SYNTAX,
            title = "账单搜索与筛选说明",
            shortText = "多关键词用空格隔开，搜对方/商品/分类/币种/单号/备注及自定义字段；日期输数字自动补全 -"
        ),
        FeatureTipSpec(
            id = BOOKS_OVERVIEW,
            title = "账本主页使用说明",
            shortText = "点击账本进明细，明细页横滑可看本账本分析；可在主页多选或详情页归入账本"
        ),
        FeatureTipSpec(
            id = BOOK_DETAIL_GESTURE,
            title = "账本详情手势与多选提示",
            shortText = "右滑/顶下拉返回账本，左滑看该账本分析；支持多关键词搜索，长按账单可多选"
        ),
        FeatureTipSpec(
            id = ANALYTICS_CALENDAR_LEGEND,
            title = "收支分析日历与图例提示",
            shortText = "顶部下拉跟随手势展开全屏日历；点图例筛选明细，长按明细编辑"
        ),
        FeatureTipSpec(
            id = ANALYTICS_PIE_PINCH,
            title = "饼图双指缩放提示",
            shortText = "双指捏合饼图可无级调节大小"
        ),
        FeatureTipSpec(
            id = CALENDAR_GESTURES,
            title = "收支日历手势提示",
            shortText = "左右横滑切周期 · 双指缩放切 年 / 月 / 周 / 日"
        ),
        FeatureTipSpec(
            id = DEDUP_RULE,
            title = "智能去重聚类说明",
            shortText = "按同金额+近时间聚类，优先保留信息较全的一条；搜索后批量操作仅影响当前搜索结果，长按可看详情"
        ),
        FeatureTipSpec(
            id = CATEGORY_HIERARCHY,
            title = "分类排序与归属说明",
            shortText = "长按拖动排序；将 A 拖到 B 上稍作停顿待 B 高光后松手即可归属进 B，点击含子类项可展开/收起，各项修改均可撤回"
        ),
        FeatureTipSpec(
            id = CHANNEL_ATTRIBUTION,
            title = "渠道归属与排序说明",
            shortText = "长按拖动排序，拖到目标项高亮时松手即可归属；支持仅显示父类或全部子类，默认花呗/余额宝归属支付宝，零钱/零钱通归属微信支付"
        ),
        FeatureTipSpec(
            id = BILL_FIELDS_ORDER,
            title = "账单字段排序与折叠说明",
            shortText = "长按条目上下拖动可调整账单详情与编辑页各大项顺序；可选信息支持自定义新增、折叠并同步 AI 提示词与全局搜索"
        ),
        FeatureTipSpec(
            id = MANUAL_IMPORT_FORMAT,
            title = "导入文件格式说明",
            shortText = "支持微信/支付宝 11 列及农行等银行流水 CSV / XLSX / JSON，自动识别重复与互转"
        ),
        FeatureTipSpec(
            id = LOCAL_BACKUP_ENCRYPTION,
            title = "加密备份与恢复说明",
            shortText = "本地备份采用 AES-256-GCM 加密 ZIP 归档保存，支持自定义密码并向下兼容旧版明文 JSON 导入"
        ),
        FeatureTipSpec(
            id = AI_AMOUNT_GUARD,
            title = "AI 金额单位防误触说明",
            shortText = "仅识别含明确货币单位的金额，自动过滤 10086、验证码等无单位裸数字通知"
        ),
        FeatureTipSpec(
            id = AI_LOCAL_MODEL_INTRO,
            title = "本地端侧大模型简介说明",
            shortText = "内置轻量词表模型与 ≤350MB 端侧 GGUF 大模型（如 LiquidAI LFM2.5-350M Q4_K_M），按需下载后纯离线运行（零额外可执行代码加载，合规安全）。"
        ),
        FeatureTipSpec(
            id = AI_FALLBACK_STRATEGY,
            title = "AI 兜底触发策略说明",
            shortText = "关闭「仅规则兜底」后将优先调用 AI 对所有动账通知进行深度语义、多渠道与分类提取"
        ),
        FeatureTipSpec(
            id = AI_SCHEMA_CONFIG_HINT,
            title = "大模型 1:1 / 1:n 配置文件说明",
            shortText = "可在外部目录 xiaobenben/ai_schema_config.jsonc 中用注释方式精细定制各字段 1:1 / 1:n 输出策略与分隔符，修改后点击重载即生效"
        ),
        FeatureTipSpec(
            id = AI_TUNING_CHAT_HINT,
            title = "调参与对话测试使用提示",
            shortText = "发送任意消息可实测端侧 GGUF 或在线 API 速率与输出；端侧模型按需加载并在空闲后自动释放内存"
        ),
        FeatureTipSpec(
            id = APP_LIST_PERMISSION,
            title = "读取应用列表权限提示",
            shortText = "若应用列表不完整，点此前往系统权限管理页开启「读取应用列表」权限"
        ),
        FeatureTipSpec(
            id = TREND_CHART_SCRUB,
            title = "收支趋势图交互说明",
            shortText = "按住图表左右滑动可查看任意时间点精确坐标，支持切换所有时间与年/月/日/时/分坐标精度"
        ),
        FeatureTipSpec(
            id = EDITOR_LONG_PRESS_MULTISELECT,
            title = "编辑账单长按多选提示",
            shortText = "长按任意支付渠道或分类标签即可开启 1:n 多选组合，再点选其他标签拼接复合场景"
        ),
        FeatureTipSpec(
            id = EDITOR_SIMILAR_MATCH,
            title = "相似账单联动修改说明",
            shortText = "按商户/商品/渠道/分类等条件查找同特征账单，并勾选需要一键同步的字段"
        ),
        FeatureTipSpec(
            id = BATCH_EDIT_HINT,
            title = "批量编辑提示",
            shortText = "保持「不修改」的字段将保留原记录不变"
        ),
        FeatureTipSpec(
            id = EXPORT_PRIVACY_HINT,
            title = "导出明文文件隐私提示",
            shortText = "导出的 CSV / XLSX / JSON 为明文未加密格式，包含财务敏感信息，请妥善保管；长期归档建议使用加密本地备份"
        ),
        FeatureTipSpec(
            id = EXPORT_INTRO_HINT,
            title = "账单导出功能说明",
            shortText = "支持导出全部账单或指定账本为 CSV / XLSX / JSON，可选附带完整收支分析文本"
        ),
        FeatureTipSpec(
            id = LOCAL_BACKUP_REMINDER_HINT,
            title = "备份提醒与密码说明",
            shortText = "到达设定周期后发送横幅与响铃震动通知；本地备份默认 AES-256-GCM 加密，可选自定义密码加强保护"
        ),
        FeatureTipSpec(
            id = AI_ONLINE_API_HINT,
            title = "在线 AI 接口说明",
            shortText = "支持填入任意 OpenAI 兼容接口（DeepSeek、硅基流动、通义千问、OpenAI 或自建网关），密钥仅保存在本地"
        ),
        FeatureTipSpec(
            id = AI_TUNING_ENTRY_HINT,
            title = "AI 调参与测试入口说明",
            shortText = "大模型参数调节、对话测试、账单解析验证与内存释放"
        ),
        FeatureTipSpec(
            id = STORAGE_MAINTENANCE_HINT,
            title = "数据库空间回收与清理说明",
            shortText = "已启用 SQLite 增量空间回收与 WAL 归档收缩；清理历史原文仅删除冗长通知文本，金额与分类完整保留"
        ),
        FeatureTipSpec(
            id = EXCHANGE_RATE_GUIDE,
            title = "汇率接口与外币说明",
            shortText = "兼容标准 JSON 汇率格式与非 CNY 基准交叉换算；默认启用 5 种常用外币，其余可随时增删"
        ),
        FeatureTipSpec(
            id = ICON_STYLE_ADAPTIVE_HINT,
            title = "桌面图标色彩与快捷方式说明",
            shortText = "全部图标风格均支持亮暗自适应、系统莫奈取色与跟随主题色渲染，亦支持创建自定义桌面快捷方式"
        ),
        FeatureTipSpec(
            id = APPEARANCE_OPTION_HINTS,
            title = "个性化选项功能说明",
            shortText = "包含主页分页加载、隐藏账本页、纯黑深色、DPI 缩放、调色盘、触感反馈与预测性返回等辅助说明"
        ),
        FeatureTipSpec(
            id = MONITORED_APPS_EXTRA_HINT,
            title = "监听应用与包名说明",
            shortText = "默认监听微信、支付宝、短信与各大银行；可开启严格过滤或手动输入应用包名加入监听"
        ),
        FeatureTipSpec(
            id = PERMISSIONS_SHORTCUT_HINT,
            title = "系统权限与 Root 保活说明",
            shortText = "快捷进入系统权限页集中管理通知、桌面快捷方式、自启动与省电策略；Root 保活通过 su 维持后台常驻"
        ),
        FeatureTipSpec(
            id = BILL_FIELDS_DETAIL_HINT,
            title = "账单可选字段折叠与 AI 提取说明",
            shortText = "关闭折叠则直接在账单详情与编辑主区域展示；开启 AI 提取将在解析账单时尝试识别该字段"
        ),
        FeatureTipSpec(
            id = CATEGORY_CHANNEL_DISPLAY_HINT,
            title = "分类与渠道显示及图标说明",
            shortText = "子类/子渠道原名显示不修改原始账单；更换图标或恢复默认集合均即时生效且支持撤回"
        ),
        FeatureTipSpec(
            id = ANALYTICS_MULTI_CHANNEL_HINT,
            title = "多渠道组合拆分统计说明",
            shortText = "组合支付已按「| / &」拆分分别统计 · 点击图例筛选明细"
        ),
        FeatureTipSpec(
            id = ABOUT_PROJECT_HINT,
            title = "关于页更新与开源提示",
            shortText = "监听 GitHub Release 最新版本（仅手动检查更新）；点击开发者或协议卡片可跳转查看详情"
        ),
        FeatureTipSpec(
            id = BOOKS_USAGE_HINT,
            title = "多账本归属与分享说明",
            shortText = "支持单笔账单归属多个账本；复制分析报告为纯文本摘要，便于直接粘贴分享"
        ),
        FeatureTipSpec(
            id = NOTIFICATION_LOG_HINT,
            title = "通知日志记录策略说明",
            shortText = "开启通知使用权后，所选监听应用的通知会按当前保留策略记录于此，支持规则或 AI 重新解析"
        ),
        FeatureTipSpec(
            id = DEDUP_IGNORED_HINT,
            title = "智能去重忽略名单说明",
            shortText = "已忽略账单不再出现在去重候选组中，点击右侧可随时恢复参与去重"
        ),
        FeatureTipSpec(
            id = SETTINGS_SEARCH_HINT,
            title = "设置搜索关键词提示",
            shortText = "可尝试搜索：预算、分类、渠道、账单字段、通知日志、去重、汇率、AI、备份、导出、个性化、触感、DPI、图标、权限"
        )
    )
}

data class BillFieldConfig(
    val id: String,
    val label: String,
    val isBuiltIn: Boolean = true,
    val isMajorItem: Boolean = false,
    val foldedInMore: Boolean = false,
    val enabled: Boolean = true
)

object BillFieldCatalog {
    const val ID_AMOUNT = "amount"
    const val ID_MERCHANT = "merchant"
    const val ID_CHANNEL = "channel"
    const val ID_CATEGORY = "category"
    const val ID_OCCURRED_AT = "occurredAt"
    const val ID_BOOKS = "books"
    const val ID_CARD_TAIL = "cardLastFour"
    const val ID_NOTE = "note"
    const val ID_PRODUCT_NAME = "productName"
    const val ID_TRADE_TYPE = "tradeType"
    const val ID_TRADE_STATUS = "tradeStatus"
    const val ID_BALANCE_AFTER = "balanceAfterCents"
    const val ID_TRANSACTION_NO = "transactionNo"
    const val ID_MERCHANT_ORDER_NO = "merchantOrderNo"
    const val ID_RAW_NOTIFICATION = "rawNotification"

    val defaultFields: List<BillFieldConfig> = listOf(
        BillFieldConfig(ID_AMOUNT, "金额与币种", isBuiltIn = true, isMajorItem = true, foldedInMore = false, enabled = true),
        BillFieldConfig(ID_MERCHANT, "商户 / 交易对象", isBuiltIn = true, isMajorItem = true, foldedInMore = false, enabled = true),
        BillFieldConfig(ID_CHANNEL, "支付渠道", isBuiltIn = true, isMajorItem = true, foldedInMore = false, enabled = true),
        BillFieldConfig(ID_CATEGORY, "分类", isBuiltIn = true, isMajorItem = true, foldedInMore = false, enabled = true),
        BillFieldConfig(ID_BOOKS, "所属账本", isBuiltIn = true, isMajorItem = true, foldedInMore = false, enabled = true),
        BillFieldConfig(ID_CARD_TAIL, "卡尾号", isBuiltIn = true, isMajorItem = false, foldedInMore = false, enabled = true),
        BillFieldConfig(ID_NOTE, "备注", isBuiltIn = true, isMajorItem = false, foldedInMore = false, enabled = true),
        BillFieldConfig(ID_PRODUCT_NAME, "商品 / 说明", isBuiltIn = true, isMajorItem = false, foldedInMore = true, enabled = true),
        BillFieldConfig(ID_TRADE_TYPE, "交易类型", isBuiltIn = true, isMajorItem = false, foldedInMore = true, enabled = true),
        BillFieldConfig(ID_TRADE_STATUS, "当前状态", isBuiltIn = true, isMajorItem = false, foldedInMore = true, enabled = true),
        BillFieldConfig(ID_BALANCE_AFTER, "本次余额", isBuiltIn = true, isMajorItem = false, foldedInMore = true, enabled = true),
        BillFieldConfig(ID_TRANSACTION_NO, "交易单号", isBuiltIn = true, isMajorItem = false, foldedInMore = true, enabled = true),
        BillFieldConfig(ID_MERCHANT_ORDER_NO, "商户单号", isBuiltIn = true, isMajorItem = false, foldedInMore = true, enabled = true),
        BillFieldConfig(ID_OCCURRED_AT, "记账时间", isBuiltIn = true, isMajorItem = true, foldedInMore = false, enabled = true),
        BillFieldConfig(ID_RAW_NOTIFICATION, "原始记录", isBuiltIn = true, isMajorItem = false, foldedInMore = false, enabled = true)
    )

    val builtInById: Map<String, BillFieldConfig> = defaultFields.associateBy { it.id }

    fun normalizeFields(raw: List<BillFieldConfig>?): List<BillFieldConfig> {
        if (raw.isNullOrEmpty()) return defaultFields
        val seen = LinkedHashSet<String>()
        val result = ArrayList<BillFieldConfig>(raw.size + defaultFields.size)
        raw.forEach { item ->
            val id = item.id.trim().take(48)
            val label = item.label.trim().take(24)
            if (id.isEmpty() || label.isEmpty() || !seen.add(id)) return@forEach
            val builtIn = builtInById[id]
            if (builtIn != null) {
                result.add(
                    builtIn.copy(
                        label = label,
                        foldedInMore = if (builtIn.isMajorItem) false else item.foldedInMore,
                        enabled = if (builtIn.isMajorItem) true else item.enabled
                    )
                )
            } else {
                result.add(
                    item.copy(
                        id = id,
                        label = label,
                        isBuiltIn = false,
                        isMajorItem = false
                    )
                )
            }
        }
        defaultFields.forEach { builtIn ->
            if (builtIn.id !in seen) {
                result.add(builtIn)
            }
        }
        return result
    }

    fun customFields(fields: List<BillFieldConfig>): List<BillFieldConfig> =
        normalizeFields(fields).filter { !it.isBuiltIn && it.enabled }

    fun optionalFields(fields: List<BillFieldConfig>): List<BillFieldConfig> =
        normalizeFields(fields).filter { !it.isMajorItem && it.id != ID_RAW_NOTIFICATION }
}

enum class HomeStatsDimension(val label: String, val shortLabel: String) {
    TODAY("今天收支", "今日"),
    THIS_WEEK("本周收支", "本周"),
    THIS_MONTH("本月收支", "本月"),
    LAST_MONTH("上月收支", "上月"),
    THIS_YEAR("本年收支", "本年"),
    ALL_TIME("全部账单", "全部")
}

data class StorageFootprintInfo(
    val databaseBytes: Long = 0L,
    val walBytes: Long = 0L,
    val preferencesBytes: Long = 0L,
    val aiModelBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val transactionCount: Int = 0,
    val rawNotificationCount: Int = 0,
    val inquiryCount: Int = 0
) {
    val totalUserDataBytes: Long get() = databaseBytes + walBytes + preferencesBytes + aiModelBytes + cacheBytes
}

data class StorageOptimizeResult(
    val beforeBytes: Long,
    val afterBytes: Long,
    val prunedRawLogs: Int,
    val prunedInquiries: Int,
    val clearedCacheBytes: Long
)

enum class NumberFormatStyle(val label: String, val example: String) {
    AUTO("自动等价识别", "2111.10 与 2,111.10 等价"),
    COMMA_THOUSANDS_DOT("逗号千分位", "2,111.10 / 2111.10"),
    DOT_THOUSANDS_COMMA("欧式逗号小数", "2.111,10 / 2111,10"),
    PLAIN_INTEGER("无小数整数", "2111 / 2,111");

    companion object {
        fun fromRaw(raw: String?): NumberFormatStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

data class LedgerTransaction(
    val id: String = UUID.randomUUID().toString(),
    val amountCents: Long = 0L,
    val currencyCode: String = "CNY",
    val type: String = TransactionType.EXPENSE.name,
    val category: String = "其他",
    val merchant: String = "",
    val channel: String = "支付宝",
    val cardLastFour: String? = null,
    val sourceApp: String = SourceApp.MANUAL.name,
    val parseMethod: String = ParseMethod.MANUAL.name,
    val rawNotification: String? = null,
    val note: String? = null,
    val tradeType: String? = null,
    val productName: String? = null,
    val tradeStatus: String? = null,
    val transactionNo: String? = null,
    val merchantOrderNo: String? = null,
    val balanceAfterCents: Long? = null,
    val customFields: Map<String, String> = emptyMap(),
    val occurredAtMillis: Long = System.currentTimeMillis(),
    val confirmed: Boolean = true,
    val recordedBaseCurrencyCode: String = "CNY",
    val recordedRateToBase: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val txType: TransactionType get() = TransactionType.fromRaw(type)
    val txSourceApp: SourceApp get() = SourceApp.fromRaw(sourceApp)
    val txParseMethod: ParseMethod get() = ParseMethod.fromRaw(parseMethod)
    val currencyInfo: CurrencyInfo get() = CurrencyCatalog.resolve(currencyCode)
    val splitChannels: List<String> get() = ChannelSplitter.splitChannels(channel)
    val splitCategories: List<String> get() = CategorySplitter.splitCategories(category)

    fun matchesSearchQuery(
        rawQuery: String,
        categoryParentMap: Map<String, String> = emptyMap(),
        channelParentMap: Map<String, String> = emptyMap()
    ): Boolean {
        val tokens = rawQuery
            .trim()
            .split(Regex("""[\s\u3000]+"""))
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true

        val amountStr = "%.2f".format(java.util.Locale.US, amountCents / 100.0)
        val amountCompact = if (amountCents % 100L == 0L) (amountCents / 100L).toString() else amountStr
        val balanceStr = balanceAfterCents?.let { "%.2f".format(java.util.Locale.US, it / 100.0) }
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = occurredAtMillis }
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val dateDash = "%04d-%02d-%02d".format(java.util.Locale.US, year, month, day)
        val dateCompact = "%04d%02d%02d".format(java.util.Locale.US, year, month, day)
        val resolvedCategoryParents = if (categoryParentMap.isNotEmpty()) {
            splitCategories.map { CategoryCatalog.resolveRootParent(it, categoryParentMap) }
        } else emptyList()
        val resolvedChannelParents = if (channelParentMap.isNotEmpty()) {
            splitChannels.map { ChannelCatalog.resolveRootParent(it, channelParentMap) }
        } else emptyList()

        return tokens.all { q ->
            merchant.contains(q, ignoreCase = true) ||
                category.contains(q, ignoreCase = true) ||
                splitCategories.any { it.contains(q, ignoreCase = true) } ||
                resolvedCategoryParents.any { it.contains(q, ignoreCase = true) } ||
                channel.contains(q, ignoreCase = true) ||
                splitChannels.any { it.contains(q, ignoreCase = true) } ||
                resolvedChannelParents.any { it.contains(q, ignoreCase = true) } ||
                txType.label.contains(q, ignoreCase = true) ||
                txSourceApp.label.contains(q, ignoreCase = true) ||
                txParseMethod.label.contains(q, ignoreCase = true) ||
                CurrencyCatalog.matchesQuery(currencyInfo, q) ||
                amountStr.contains(q, ignoreCase = true) ||
                amountCompact.contains(q, ignoreCase = true) ||
                (balanceStr?.contains(q, ignoreCase = true) == true) ||
                dateDash.contains(q, ignoreCase = true) ||
                dateCompact.contains(q, ignoreCase = true) ||
                (cardLastFour?.contains(q, ignoreCase = true) == true) ||
                (tradeType?.contains(q, ignoreCase = true) == true) ||
                (productName?.contains(q, ignoreCase = true) == true) ||
                (tradeStatus?.contains(q, ignoreCase = true) == true) ||
                (transactionNo?.contains(q, ignoreCase = true) == true) ||
                (merchantOrderNo?.contains(q, ignoreCase = true) == true) ||
                (note?.contains(q, ignoreCase = true) == true) ||
                (rawNotification?.contains(q, ignoreCase = true) == true) ||
                customFields.any { (k, v) ->
                    k.contains(q, ignoreCase = true) || v.contains(q, ignoreCase = true)
                }
        }
    }

    fun matchesSimilarCriteria(
        target: LedgerTransaction,
        criteria: Set<SimilarBillCriterion>
    ): Boolean {
        if (criteria.isEmpty()) return false
        return criteria.all { criterion ->
            when (criterion) {
                SimilarBillCriterion.MERCHANT -> {
                    val a = merchant.trim()
                    val b = target.merchant.trim()
                    a.isNotEmpty() && b.isNotEmpty() && a.equals(b, ignoreCase = true)
                }
                SimilarBillCriterion.PRODUCT -> {
                    val a = productName?.trim().orEmpty()
                    val b = target.productName?.trim().orEmpty()
                    a.isNotEmpty() && b.isNotEmpty() && a.equals(b, ignoreCase = true)
                }
                SimilarBillCriterion.TRADE_TYPE -> {
                    val a = tradeType?.trim().orEmpty()
                    val b = target.tradeType?.trim().orEmpty()
                    a.isNotEmpty() && b.isNotEmpty() && a.equals(b, ignoreCase = true)
                }
                SimilarBillCriterion.CHANNEL -> {
                    val a = channel.trim()
                    val b = target.channel.trim()
                    a.isNotEmpty() && b.isNotEmpty() && (
                        a.equals(b, ignoreCase = true) ||
                            splitChannels.any { ch -> target.splitChannels.any { it.equals(ch, ignoreCase = true) } }
                        )
                }
                SimilarBillCriterion.CATEGORY -> {
                    val a = category.trim()
                    val b = target.category.trim()
                    a.isNotEmpty() && b.isNotEmpty() && (
                        a.equals(b, ignoreCase = true) ||
                            splitCategories.any { cat -> target.splitCategories.any { it.equals(cat, ignoreCase = true) } }
                        )
                }
                SimilarBillCriterion.TYPE -> txType == target.txType
                SimilarBillCriterion.AMOUNT -> amountCents == target.amountCents
                SimilarBillCriterion.CURRENCY -> currencyCode.equals(target.currencyCode, ignoreCase = true)
                SimilarBillCriterion.CARD_TAIL -> {
                    val a = cardLastFour?.trim().orEmpty()
                    val b = target.cardLastFour?.trim().orEmpty()
                    a.isNotEmpty() && b.isNotEmpty() && a.equals(b, ignoreCase = true)
                }
            }
        }
    }
}

enum class SimilarBillCriterion(val label: String) {
    MERCHANT("商户"),
    PRODUCT("商品"),
    TRADE_TYPE("交易类型"),
    CHANNEL("渠道"),
    CATEGORY("分类"),
    TYPE("收支方向"),
    AMOUNT("金额"),
    CURRENCY("币种"),
    CARD_TAIL("卡尾号");

    fun previewValue(tx: LedgerTransaction): String? = when (this) {
        MERCHANT -> tx.merchant.trim().takeIf { it.isNotEmpty() }
        PRODUCT -> tx.productName?.trim()?.takeIf { it.isNotEmpty() }
        TRADE_TYPE -> tx.tradeType?.trim()?.takeIf { it.isNotEmpty() }
        CHANNEL -> tx.channel.trim().takeIf { it.isNotEmpty() }
        CATEGORY -> tx.category.trim().takeIf { it.isNotEmpty() }
        TYPE -> tx.txType.label
        AMOUNT -> "%.2f".format(java.util.Locale.US, tx.amountCents / 100.0)
        CURRENCY -> tx.currencyCode
        CARD_TAIL -> tx.cardLastFour?.trim()?.takeIf { it.isNotEmpty() }
    }
}

object ChannelSplitter {
    const val CANONICAL_SEPARATOR = "|"
    private val COMPOSITE_DELIMITER_REGEX = Regex("""[&＆+＋、/|｜;；,，]+""")

    fun splitChannels(rawChannel: String?): List<String> {
        val cleaned = rawChannel?.trim().orEmpty()
        if (cleaned.isEmpty()) return listOf("未知渠道")
        val seenLower = HashSet<String>()
        val parts = cleaned
            .split(COMPOSITE_DELIMITER_REGEX)
            .map { it.trim() }
            .filter { token ->
                token.isNotEmpty() && token != "-" && token != "/" && !token.equals("null", ignoreCase = true) &&
                    seenLower.add(token.lowercase())
            }
        return if (parts.isEmpty()) listOf(cleaned) else parts
    }

    fun joinChannels(
        items: Collection<String>,
        delimiter: String = CANONICAL_SEPARATOR,
        maxItems: Int = 5,
        maxLength: Int = 96
    ): String {
        val sep = delimiter.ifBlank { CANONICAL_SEPARATOR }
        val seenLower = HashSet<String>()
        val cleaned = items
            .flatMap { splitChannels(it) }
            .map { it.trim() }
            .filter { token ->
                token.isNotEmpty() && token != "未知渠道" && !token.equals("null", ignoreCase = true) &&
                    seenLower.add(token.lowercase())
            }
            .take(maxItems.coerceAtLeast(1))
        return if (cleaned.isEmpty()) "未知渠道" else cleaned.joinToString(sep).take(maxLength)
    }

    fun matchesChannel(rawChannel: String?, targetChannel: String): Boolean {
        val target = targetChannel.trim()
        if (target.isEmpty()) return false
        return splitChannels(rawChannel).any { it.equals(target, ignoreCase = true) }
    }
}

object CategorySplitter {
    const val CANONICAL_SEPARATOR = "|"
    private val COMPOSITE_DELIMITER_REGEX = Regex("""[|｜&＆+＋、/;；,，]+""")

    fun splitCategories(rawCategory: String?): List<String> {
        val cleaned = rawCategory?.trim().orEmpty()
        if (cleaned.isEmpty()) return listOf("其他")
        val seenLower = HashSet<String>()
        val parts = cleaned
            .split(COMPOSITE_DELIMITER_REGEX)
            .map { it.trim() }
            .filter { token ->
                token.isNotEmpty() && token != "-" && token != "/" && !token.equals("null", ignoreCase = true) &&
                    seenLower.add(token.lowercase())
            }
        return if (parts.isEmpty()) listOf(cleaned) else parts
    }

    fun primaryCategory(rawCategory: String?): String =
        splitCategories(rawCategory).firstOrNull()?.ifBlank { "其他" } ?: "其他"

    fun joinCategories(
        items: Collection<String>,
        delimiter: String = CANONICAL_SEPARATOR,
        maxItems: Int = 4,
        maxLength: Int = 80
    ): String {
        val sep = delimiter.ifBlank { CANONICAL_SEPARATOR }
        val seenLower = HashSet<String>()
        val cleaned = items
            .flatMap { splitCategories(it) }
            .map { it.trim() }
            .filter { token ->
                token.isNotEmpty() && !token.equals("null", ignoreCase = true) &&
                    seenLower.add(token.lowercase())
            }
            .take(maxItems.coerceAtLeast(1))
        return if (cleaned.isEmpty()) "其他" else cleaned.joinToString(sep).take(maxLength)
    }

    fun matchesCategory(rawCategory: String?, targetCategory: String): Boolean {
        val target = targetCategory.trim()
        if (target.isEmpty()) return false
        return splitCategories(rawCategory).any { it.equals(target, ignoreCase = true) }
    }
}

data class CustomParsingRule(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val packageFilter: String = "*",
    val keywordPattern: String = "",
    val templateSignature: String = "",
    val channelName: String = "",
    val defaultCategory: String = "自动",
    val defaultType: String = "AUTO",
    val merchantOverride: String = "",
    val numberFormatPattern: String = NumberFormatStyle.AUTO.name,
    val priority: Int = 10,
    val enabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val isIgnoreRule: Boolean get() = defaultType.equals("IGNORE", ignoreCase = true)
    val isTemplateRule: Boolean get() = templateSignature.isNotBlank() && !isIgnoreRule
}

data class NotificationInquiry(
    val id: String = UUID.randomUUID().toString(),
    val packageName: String = "",
    val appLabel: String = "",
    val title: String = "",
    val content: String = "",
    val suggestedAmountCents: Long = 0L,
    val suggestedCurrencyCode: String = "CNY",
    val suggestedType: String = TransactionType.EXPENSE.name,
    val suggestedCategory: String = "其他",
    val suggestedMerchant: String = "",
    val suggestedChannel: String = "未知渠道",
    val cardLastFour: String? = null,
    val reason: String = "",
    val occurredAtMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class AnalyticsChartStyle(val label: String) {
    PIE("饼图"),
    BAR("柱状图")
}

data class BudgetSettings(
    val monthlyBudgetCents: Long = 500_000L,
    val autoRecordEnabled: Boolean = true,
    val requireManualConfirm: Boolean = false,
    val smartSemanticEnabled: Boolean = true,
    val notifyOnRecorded: Boolean = true,
    val baseCurrencyCode: String = "CNY",
    val rootKeepAliveEnabled: Boolean = false,
    val backupReminderEnabled: Boolean = false,
    val backupReminderIntervalHours: Int = 168,
    val lastLocalBackupMillis: Long = 0L,
    val lastBackupReminderMillis: Long = 0L,
    val exchangeRateUpdateFrequency: String = ExchangeRateAutoUpdateFrequency.MANUAL.name,
    val exchangeRateSource: String = ExchangeRateSource.EXCHANGE_RATE_API.name,
    val customExchangeRateUrl: String = "",
    val githubUpdateMirror: String = GitHubUpdateMirror.DIRECT.name,
    val enabledCurrencyCodes: List<String> = CurrencyCatalog.defaultEnabledForeignCodes,
    val expenseCategories: List<String> = CategoryCatalog.expenseCategories,
    val incomeCategories: List<String> = CategoryCatalog.incomeCategories,
    val transferCategories: List<String> = CategoryCatalog.transferCategories,
    val categoryIcons: Map<String, String> = emptyMap(),
    val customChannels: List<String> = ChannelCatalog.defaultChannels,
    val dedupExcludedTransactionIds: List<String> = emptyList(),
    val monitoredAppsCustomized: Boolean = false,
    val monitoredAppPackages: List<String> = emptyList(),
    val allowOtherFinancialAppsFallback: Boolean = true,
    val categoryParentMap: Map<String, String> = emptyMap(),
    val categoryShowChildren: Boolean = true,
    val channelParentMap: Map<String, String> = ChannelCatalog.defaultChannelParentMap,
    val channelShowChildren: Boolean = true,
    val billFieldsConfig: List<BillFieldConfig> = BillFieldCatalog.defaultFields,
    val notificationLogMaxCount: Int = 500,
    val notificationLogMaxDays: Int = 30
)

data class WebDavConfig(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val remoteFolder: String = "XiaoBenBen",
    val lastSyncMillis: Long = 0L,
    val lastSyncStatus: String = ""
)

data class ParsedNotificationResult(
    val isFinancialTransaction: Boolean,
    val amountCents: Long,
    val currencyCode: String = "CNY",
    val type: TransactionType,
    val category: String,
    val merchant: String,
    val channel: String,
    val cardLastFour: String?,
    val sourceApp: SourceApp,
    val parseMethod: ParseMethod,
    val confidence: Float,
    val reasoning: String,
    val needsInquiry: Boolean = false,
    val inquiryReason: String = "",
    val occurredAtMillis: Long? = null,
    val customFields: Map<String, String> = emptyMap()
)

data class CapturedNotificationLog(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val content: String,
    val capturedAtMillis: Long,
    val status: String,
    val summary: String
)

typealias NotificationLogRecord = CapturedNotificationLog

data class ChannelCatalogItem(
    val id: String,
    val name: String,
    val shortCode: String,
    val categoryLabel: String,
    val packageNames: List<String>,
    val smsCodes: List<String>,
    val sampleNotificationTitle: String,
    val sampleNotificationBody: String
)

object CategoryCatalog {
    val expenseCategories = listOf(
        "餐饮美食",
        "交通出行",
        "购物消费",
        "居家生活",
        "休闲娱乐",
        "医疗健康",
        "转账红包",
        "其他"
    )

    val incomeCategories = listOf(
        "工资奖金",
        "理财收益",
        "退款返现",
        "转账收款",
        "其他"
    )

    val transferCategories = listOf("不计收支", "账户互转", "转账红包", "其他")

    val allCategories = (expenseCategories + incomeCategories + transferCategories).distinct()

    fun normalizeCategoryList(raw: List<String>, defaults: List<String>): List<String> {
        val cleaned = raw
            .map { it.trim().take(24) }
            .filter { it.isNotEmpty() }
            .distinct()
        return if (cleaned.isEmpty()) defaults else cleaned
    }

    fun activeExpenseCategories(settings: BudgetSettings?): List<String> =
        normalizeCategoryList(settings?.expenseCategories ?: expenseCategories, expenseCategories)

    fun activeIncomeCategories(settings: BudgetSettings?): List<String> =
        normalizeCategoryList(settings?.incomeCategories ?: incomeCategories, incomeCategories)

    fun activeTransferCategories(settings: BudgetSettings?): List<String> =
        normalizeCategoryList(settings?.transferCategories ?: transferCategories, transferCategories)

    fun categoriesForType(type: TransactionType, settings: BudgetSettings? = null): List<String> = when (type) {
        TransactionType.EXPENSE -> activeExpenseCategories(settings)
        TransactionType.INCOME -> activeIncomeCategories(settings)
        TransactionType.TRANSFER -> activeTransferCategories(settings)
    }

    fun allActiveCategories(settings: BudgetSettings? = null): List<String> =
        (activeExpenseCategories(settings) + activeIncomeCategories(settings) + activeTransferCategories(settings)).distinct()

    /**
     * Reads all existing categories for [type]: configured categories in [settings],
     * plus any categories present in historical [transactions] or [rules] for that type.
     */
    fun allExistingCategoriesForType(
        type: TransactionType,
        settings: BudgetSettings?,
        transactions: List<LedgerTransaction>,
        rules: List<CustomParsingRule>
    ): List<String> {
        val result = LinkedHashSet<String>()
        result.addAll(categoriesForType(type, settings))
        transactions.forEach { tx ->
            if (tx.txType == type) {
                CategorySplitter.splitCategories(tx.category).forEach { token ->
                    val cat = token.trim().take(24)
                    if (cat.isNotEmpty() && cat != "自动" && cat != "非账单") {
                        result.add(cat)
                    }
                }
            }
        }
        val configuredAll = allActiveCategories(settings).toHashSet()
        rules.forEach { rule ->
            if (rule.isIgnoreRule) return@forEach
            CategorySplitter.splitCategories(rule.defaultCategory).forEach { token ->
                val cat = token.trim().take(24)
                if (cat.isEmpty() || cat == "自动" || cat == "非账单") return@forEach
                val matchesType = rule.defaultType.equals(type.name, ignoreCase = true) ||
                    (rule.defaultType.equals("AUTO", ignoreCase = true) && type == TransactionType.EXPENSE && cat !in configuredAll)
                if (matchesType) {
                    result.add(cat)
                }
            }
        }
        return result.toList()
    }

    fun allExistingCategories(
        settings: BudgetSettings?,
        transactions: List<LedgerTransaction>,
        rules: List<CustomParsingRule>
    ): List<String> {
        val result = LinkedHashSet<String>()
        result.addAll(allExistingCategoriesForType(TransactionType.EXPENSE, settings, transactions, rules))
        result.addAll(allExistingCategoriesForType(TransactionType.INCOME, settings, transactions, rules))
        result.addAll(allExistingCategoriesForType(TransactionType.TRANSFER, settings, transactions, rules))
        transactions.forEach { tx ->
            CategorySplitter.splitCategories(tx.category).forEach { token ->
                val cat = token.trim().take(24)
                if (cat.isNotEmpty() && cat != "自动" && cat != "非账单") result.add(cat)
            }
        }
        rules.forEach { rule ->
            if (!rule.isIgnoreRule) {
                CategorySplitter.splitCategories(rule.defaultCategory).forEach { token ->
                    val cat = token.trim().take(24)
                    if (cat.isNotEmpty() && cat != "自动" && cat != "非账单") result.add(cat)
                }
            }
        }
        return result.toList()
    }

    fun resolveDirectParent(name: String, parentMap: Map<String, String>): String? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        return parentMap[clean]?.trim()?.takeIf { it.isNotEmpty() && it != clean }
    }

    fun resolveRootParent(name: String, parentMap: Map<String, String>): String {
        var cur = name.trim()
        if (cur.isEmpty()) return cur
        val visited = HashSet<String>(8)
        visited.add(cur)
        repeat(8) {
            val parent = parentMap[cur]?.trim()?.takeIf { it.isNotEmpty() } ?: return cur
            if (!visited.add(parent)) return cur
            cur = parent
        }
        return cur
    }

    fun resolveDisplayCategory(
        rawCategory: String,
        parentMap: Map<String, String>,
        showChildren: Boolean
    ): String {
        val clean = rawCategory.trim().ifBlank { "其他" }
        val parts = CategorySplitter.splitCategories(clean)
        if (parts.size <= 1) {
            val single = parts.firstOrNull() ?: clean
            return if (showChildren || parentMap.isEmpty()) single else resolveRootParent(single, parentMap)
        }
        val mapped = parts
            .map { token -> if (showChildren || parentMap.isEmpty()) token else resolveRootParent(token, parentMap) }
            .filter { it.isNotBlank() }
            .distinct()
        return if (mapped.isEmpty()) "其他" else mapped.joinToString(CategorySplitter.CANONICAL_SEPARATOR).take(80)
    }

    fun replaceCategoryToken(rawCategory: String, oldName: String, newName: String): String {
        val cleanOld = oldName.trim()
        val cleanNew = newName.trim().take(24)
        if (cleanOld.isEmpty() || cleanNew.isEmpty()) return rawCategory
        if (rawCategory.trim().equals(cleanOld, ignoreCase = true)) return cleanNew
        val parts = CategorySplitter.splitCategories(rawCategory)
        if (parts.none { it.equals(cleanOld, ignoreCase = true) }) return rawCategory
        val replaced = parts
            .map { if (it.equals(cleanOld, ignoreCase = true)) cleanNew else it }
            .filter { it.isNotBlank() }
            .distinct()
        return if (replaced.isEmpty()) cleanNew else replaced.joinToString(CategorySplitter.CANONICAL_SEPARATOR).take(80)
    }

    fun canAssignParent(child: String, targetParent: String, parentMap: Map<String, String>): Boolean {
        val c = child.trim()
        val p = targetParent.trim()
        if (c.isEmpty() || p.isEmpty() || c == p) return false
        var cur: String? = p
        val visited = HashSet<String>(8)
        while (!cur.isNullOrBlank() && visited.add(cur)) {
            if (cur == c) return false
            cur = parentMap[cur]?.trim()
        }
        return true
    }

    fun childrenOf(parent: String, allCategories: List<String>, parentMap: Map<String, String>): List<String> =
        allCategories.filter { resolveDirectParent(it, parentMap) == parent }

    fun descendantsOf(parent: String, allCategories: List<String>, parentMap: Map<String, String>): List<String> {
        val result = ArrayList<String>()
        val seen = HashSet<String>()
        fun collect(curParent: String) {
            for (cat in allCategories) {
                if (cat != parent && resolveDirectParent(cat, parentMap) == curParent && seen.add(cat)) {
                    result.add(cat)
                    collect(cat)
                }
            }
        }
        collect(parent)
        return result
    }

    fun topLevelCategories(allCategories: List<String>, parentMap: Map<String, String>): List<String> {
        val validSet = allCategories.toHashSet()
        return allCategories.filter { cat ->
            val parent = resolveDirectParent(cat, parentMap)
            parent == null || parent !in validSet
        }
    }
}

object ChannelCatalog {
    val defaultChannels: List<String> = listOf(
        "支付宝",
        "花呗",
        "余额宝",
        "微信支付",
        "零钱",
        "零钱通",
        "云闪付",
        "银行卡",
        "招商银行",
        "工商银行",
        "建设银行",
        "农业银行",
        "中国银行",
        "交通银行",
        "邮储银行",
        "平安银行",
        "中信银行",
        "浦发银行",
        "兴业银行",
        "民生银行",
        "光大银行",
        "广发银行",
        "京东金融",
        "现金",
        "其他"
    )

    val defaultChannelParentMap: Map<String, String> = linkedMapOf(
        "花呗" to "支付宝",
        "蚂蚁花呗" to "支付宝",
        "花呗分期" to "支付宝",
        "余额宝" to "支付宝",
        "零钱" to "微信支付",
        "微信零钱" to "微信支付",
        "零钱通" to "微信支付"
    )

    private val alipaySubChannels = setOf("花呗", "蚂蚁花呗", "花呗分期", "余额宝")
    private val wechatSubChannels = setOf("零钱", "微信零钱", "零钱通")

    fun resolveDirectParent(name: String, parentMap: Map<String, String>): String? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val exact = parentMap[clean]?.trim()?.takeIf { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
        if (exact != null) return exact
        return parentMap.entries.firstOrNull { it.key.equals(clean, ignoreCase = true) }
            ?.value?.trim()?.takeIf { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
    }

    fun resolveRootParent(name: String, parentMap: Map<String, String>): String {
        var cur = name.trim()
        if (cur.isEmpty()) return cur
        val visited = HashSet<String>(8)
        visited.add(cur.lowercase())
        repeat(8) {
            val parent = resolveDirectParent(cur, parentMap) ?: return cur
            if (!visited.add(parent.lowercase())) return cur
            cur = parent
        }
        return cur
    }

    fun canAssignParent(child: String, targetParent: String, parentMap: Map<String, String>): Boolean {
        val c = child.trim()
        val p = targetParent.trim()
        if (c.isEmpty() || p.isEmpty() || c.equals(p, ignoreCase = true)) return false
        var cur: String? = p
        val visited = HashSet<String>(8)
        while (!cur.isNullOrBlank() && visited.add(cur.lowercase())) {
            if (cur.equals(c, ignoreCase = true)) return false
            cur = resolveDirectParent(cur, parentMap)
        }
        return true
    }

    fun childrenOf(parent: String, allChannels: List<String>, parentMap: Map<String, String>): List<String> =
        allChannels.filter { ch ->
            resolveDirectParent(ch, parentMap)?.equals(parent, ignoreCase = true) == true
        }

    fun descendantsOf(parent: String, allChannels: List<String>, parentMap: Map<String, String>): List<String> {
        val result = ArrayList<String>()
        val seenLower = HashSet<String>()
        seenLower.add(parent.lowercase())
        fun collect(curParent: String) {
            for (ch in allChannels) {
                if (resolveDirectParent(ch, parentMap)?.equals(curParent, ignoreCase = true) == true &&
                    seenLower.add(ch.lowercase())
                ) {
                    result.add(ch)
                    collect(ch)
                }
            }
        }
        collect(parent)
        return result
    }

    fun topLevelChannels(allChannels: List<String>, parentMap: Map<String, String>): List<String> {
        val validLower = allChannels.mapTo(HashSet()) { it.lowercase() }
        return allChannels.filter { ch ->
            val parent = resolveDirectParent(ch, parentMap)
            parent == null || parent.lowercase() !in validLower
        }
    }

    fun attributeSingleChannelToken(
        rawToken: String,
        parentMap: Map<String, String> = defaultChannelParentMap
    ): String {
        val token = rawToken.trim()
        if (token.isEmpty()) return token
        val mappedFromTable = resolveRootParent(token, parentMap)
        if (!mappedFromTable.equals(token, ignoreCase = true)) {
            return mappedFromTable
        }
        if (token in alipaySubChannels ||
            token.contains("花呗") ||
            token.contains("余额宝")
        ) {
            return resolveRootParent("支付宝", parentMap)
        }
        if (token in wechatSubChannels ||
            token.contains("零钱通") ||
            token == "零钱" ||
            token.contains("微信零钱")
        ) {
            return resolveRootParent("微信支付", parentMap)
        }
        return token
    }

    /**
     * Resolves channel attribution for display or analytics according to [parentMap] and [showChildren].
     * When [showChildren] is false, sub-channels collapse to their configured root parent.
     */
    fun resolveDisplayChannel(
        rawChannel: String?,
        parentMap: Map<String, String> = defaultChannelParentMap,
        showChildren: Boolean = true
    ): String {
        val trimmed = rawChannel?.trim().orEmpty()
        if (trimmed.isEmpty()) return "未知渠道"
        if (showChildren) return trimmed
        return normalizeRecognizedChannel(trimmed, parentMap = parentMap, collapseToParent = true)
    }

    /**
     * Normalizes recognized payment channels using attribution logic:
     * - By default (`collapseToParent = true`), attributes sub-channels via [parentMap]
     *   (e.g. "花呗"/"余额宝" -> "支付宝", "零钱"/"零钱通" -> "微信支付", plus any custom mappings).
     * - When `collapseToParent = false`, keeps the exact recognized sub-channel token intact.
     * Preserves composite channels separated by '&' (deduplicating mapped tokens in order).
     */
    fun normalizeRecognizedChannel(
        rawChannel: String?,
        parentMap: Map<String, String> = defaultChannelParentMap,
        collapseToParent: Boolean = true,
        preferredSeparator: String? = null
    ): String {
        val trimmed = rawChannel?.trim().orEmpty()
        if (trimmed.isEmpty()) return "未知渠道"
        val sep = preferredSeparator?.takeIf { it.isNotBlank() }
            ?: if (trimmed.contains('|') || trimmed.contains('｜')) ChannelSplitter.CANONICAL_SEPARATOR else "&"
        val parts = ChannelSplitter.splitChannels(trimmed)
        if (!collapseToParent) {
            return if (parts.isEmpty()) trimmed.take(96) else parts.joinToString(sep).take(96)
        }
        if (parts.size <= 1) {
            return attributeSingleChannelToken(parts.firstOrNull() ?: trimmed, parentMap).ifBlank { "未知渠道" }
        }
        val mapped = parts
            .map { attributeSingleChannelToken(it, parentMap) }
            .filter { it.isNotBlank() }
            .distinct()
        return if (mapped.isEmpty()) "未知渠道" else mapped.joinToString(sep).take(96)
    }

    fun normalizeChannelList(raw: List<String>, defaults: List<String> = defaultChannels): List<String> {
        val cleaned = raw
            .map { it.trim().take(28) }
            .filter { it.isNotEmpty() && it != "自动" && it != "未知渠道" && it != "已忽略" }
            .distinct()
        return if (cleaned.isEmpty()) defaults else cleaned
    }

    fun activeChannels(settings: BudgetSettings?): List<String> =
        normalizeChannelList(settings?.customChannels ?: defaultChannels, defaultChannels)

    fun selectableChannels(settings: BudgetSettings?): List<String> {
        val all = activeChannels(settings)
        if (settings == null || settings.channelShowChildren) return all
        return topLevelChannels(all, settings.channelParentMap)
    }

    fun allExistingChannels(
        settings: BudgetSettings?,
        transactions: List<LedgerTransaction>,
        rules: List<CustomParsingRule>
    ): List<String> {
        val result = LinkedHashSet<String>()
        result.addAll(activeChannels(settings))
        transactions.forEach { tx ->
            ChannelSplitter.splitChannels(tx.channel).forEach { token ->
                val clean = token.trim().take(28)
                if (clean.isNotEmpty() && clean != "自动" && clean != "未知渠道" && clean != "已忽略") {
                    result.add(clean)
                }
            }
        }
        rules.forEach { rule ->
            if (!rule.isIgnoreRule) {
                ChannelSplitter.splitChannels(rule.channelName).forEach { token ->
                    val clean = token.trim().take(28)
                    if (clean.isNotEmpty() && clean != "自动" && clean != "未知渠道" && clean != "已忽略") {
                        result.add(clean)
                    }
                }
            }
        }
        return result.toList()
    }

    fun replaceChannelToken(rawChannel: String, oldName: String, newName: String): String {
        val cleanOld = oldName.trim()
        val cleanNew = newName.trim().take(28)
        if (cleanOld.isEmpty() || cleanNew.isEmpty()) return rawChannel
        if (rawChannel.trim().equals(cleanOld, ignoreCase = true)) return cleanNew
        val sep = if (rawChannel.contains('|') || rawChannel.contains('｜')) ChannelSplitter.CANONICAL_SEPARATOR else "&"
        val parts = ChannelSplitter.splitChannels(rawChannel)
        if (parts.none { it.equals(cleanOld, ignoreCase = true) }) return rawChannel
        val replaced = parts
            .map { if (it.equals(cleanOld, ignoreCase = true)) cleanNew else it }
            .filter { it.isNotBlank() }
            .distinct()
        return if (replaced.isEmpty()) cleanNew else replaced.joinToString(sep).take(96)
    }
}

