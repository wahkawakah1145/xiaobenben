package com.example.data

import android.content.Context
import android.os.Environment
import com.example.model.AiKeyValueMode
import com.example.model.CategorySplitter
import com.example.model.ChannelSplitter
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class FieldCardinalityPolicy(
    val allowMultiValue: Boolean = false,
    val maxItems: Int = 1,
    val deduplicate: Boolean = true,
    val strictEnum: Boolean = false,
    val includeParentTag: Boolean = false,
    val orderPreference: String = "PAYMENT_APP_FIRST"
)

data class AiSchemaConfig(
    val schemaVersion: Int = 1,
    val keyValueMode: AiKeyValueMode = AiKeyValueMode.STRICT_ONE_TO_ONE,
    val multiValueDelimiter: String = "|",
    val allowJsonArrayValues: Boolean = false,
    val typePolicy: FieldCardinalityPolicy = FieldCardinalityPolicy(
        allowMultiValue = false,
        maxItems = 1,
        strictEnum = true
    ),
    val channelPolicy: FieldCardinalityPolicy = FieldCardinalityPolicy(
        allowMultiValue = true,
        maxItems = 3,
        deduplicate = true,
        includeParentTag = true,
        orderPreference = "PAYMENT_APP_FIRST"
    ),
    val categoryPolicy: FieldCardinalityPolicy = FieldCardinalityPolicy(
        allowMultiValue = true,
        maxItems = 2,
        deduplicate = true,
        strictEnum = true
    ),
    val currencyDefaultIfMissing: String = "CNY",
    val merchantMaxLength: Int = 80,
    val enforceStrictSingleValueOn1To1: Boolean = true,
    val trimAndDropNullTokens: Boolean = true,
    val joinArrayCustomFields: Boolean = true,
    val extraPromptDirective: String = "",
    val sourceFilePath: String = "",
    val loadedFromUserExternalOverride: Boolean = false
) {
    val isChannelMultiValueActive: Boolean
        get() = keyValueMode == AiKeyValueMode.ONE_TO_MANY && channelPolicy.allowMultiValue && channelPolicy.maxItems > 1

    val isCategoryMultiValueActive: Boolean
        get() = keyValueMode == AiKeyValueMode.ONE_TO_MANY && categoryPolicy.allowMultiValue && categoryPolicy.maxItems > 1
}

/**
 * Manages the user-editable fine-grained AI key-value schema configuration file (JSONC with comments).
 *
 * Play-policy & scoped-storage compliant:
 * - Zero broad storage permissions required.
 * - Writes and reads the default editable template inside the app's external directory:
 *   `Android/data/<packageName>/files/xiaobenben/ai_schema_config.jsonc`
 * - Also checks optional user-placed `/sdcard/Android/xiaobenben/ai_schema_config.jsonc` if readable
 *   (catching SecurityException gracefully on scoped storage devices), and supports SAF import/export.
 */
object AiSchemaConfigManager {

    const val CONFIG_DIR_NAME = "xiaobenben"
    const val CONFIG_FILE_NAME = "ai_schema_config.jsonc"
    private const val MAX_CONFIG_FILE_BYTES = 128 * 1024L

    private data class CachedConfig(
        val path: String,
        val lastModified: Long,
        val sizeBytes: Long,
        val config: AiSchemaConfig
    )

    @Volatile
    private var cached: CachedConfig? = null

    fun clearCache() {
        cached = null
    }

    /**
     * App-scoped external directory (`Android/data/<pkg>/files/xiaobenben/ai_schema_config.jsonc`),
     * accessible via Android file managers without requiring MANAGE_EXTERNAL_STORAGE.
     */
    fun resolveAppExternalConfigFile(context: Context): File {
        val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
        return File(File(baseDir, CONFIG_DIR_NAME), CONFIG_FILE_NAME)
    }

    /**
     * Optional shared path (`Android/xiaobenben/ai_schema_config.jsonc`) checked read-only
     * if accessible on the current device (e.g. rooted / custom ROM / user-managed directory).
     */
    fun resolveSharedAndroidXiaobenbenFile(): File? = runCatching {
        val extRoot = Environment.getExternalStorageDirectory() ?: return null
        File(File(File(extRoot, "Android"), CONFIG_DIR_NAME), CONFIG_FILE_NAME)
    }.getOrNull()

    fun displayPathHint(context: Context): String {
        val appFile = resolveAppExternalConfigFile(context)
        val raw = appFile.absolutePath
        val marker = "/Android/"
        val idx = raw.indexOf(marker)
        return if (idx >= 0) raw.substring(idx + 1) else raw
    }

    fun generateDefaultConfigJsonc(
        keyValueMode: AiKeyValueMode = AiKeyValueMode.STRICT_ONE_TO_ONE,
        multiValueDelimiter: String = "|"
    ): String {
        val cleanDelimiter = multiValueDelimiter.trim().take(2).ifEmpty { "|" }
        return """
// ============================================================================
// 小本本 (XiaoBenBen) AI 大模型键值对输出与解析细粒度配置文件 (JSONC)
// 默认目录: Android/data/com.live150yo.lvshuiqingshan/files/xiaobenben/ai_schema_config.jsonc
// (若设备支持访问 Android/xiaobenben/ai_schema_config.jsonc，也会自动优先读取)
// 说明:
//   1. 支持 // 单行注释与 /* ... */ 块注释，方便按需调整每一项细粒度规则。
//   2. 修改保存后，在应用内「AI理解 -> 调参与测试」点击「重载配置」即可立即生效。
// ============================================================================
{
  // 配置文件结构版本号（请保持为 1）
  "schemaVersion": 1,

  // 全局键值对基数模式（核心开关）:
  //   "STRICT_1_TO_1" -> 严格 1:1 键值对：所有字段均输出单个值，如 "type":"INCOME", "channel":"微信支付"
  //   "ONE_TO_MANY"   -> 允许 1:n 键值对：按下方 fields 规则输出多值组合，如 "channel":"微信支付|银行卡|招商银行"
  "keyValueMode": "${keyValueMode.configValue}",

  // 1:n 模式下的标准多值分隔符（推荐 "|"；软件端同时兼容 "|", "&", "、", "," 与 JSON 数组）
  "multiValueDelimiter": "$cleanDelimiter",

  // 1:n 模式下是否引导大模型直接输出 JSON 数组（例如 ["微信支付","银行卡","招商银行"]）
  // false（推荐，更省 Token）: 引导输出分隔字符串 "微信支付|银行卡|招商银行"
  // true: 引导输出 JSON 数组；无论设为 true/false，软件解析器均同时兼容数组与分隔字符串
  "allowJsonArrayValues": false,

  // 细粒度字段级策略（仅在 ONE_TO_MANY 模式下激活 1:n 字段；STRICT_1_TO_1 下强制收敛为 1:1）
  "fields": {
    // 1. 收支类型（强烈建议始终保持 1:1）
    "type": {
      "cardinality": "1:1",
      "strictEnum": true,
      "allowedValues": ["EXPENSE", "INCOME", "TRANSFER"]
    },

    // 2. 支付渠道（推荐在 ONE_TO_MANY 模式下启用 1:n，记录"微信支付使用招商银行卡付款"等复合情境）
    "channel": {
      // "1:n" 允许输出多个渠道/子渠道；改为 "1:1" 则仅输出单一主渠道
      "cardinality": "1:n",
      // 单笔账单最多保留的渠道项数量（范围 1..5）
      "maxItems": 3,
      // 自动去除重复渠道项（忽略大小写）
      "deduplicate": true,
      // 复合渠道排序偏好:
      //   "PAYMENT_APP_FIRST" -> 支付工具在前、资金来源卡在后（如 微信支付|银行卡|招商银行）
      //   "BANK_FIRST"        -> 发卡银行在前、支付工具在后（如 招商银行|银行卡|微信支付）
      "orderPreference": "PAYMENT_APP_FIRST",
      // 识别到具体银行卡扣款时，是否附带 "银行卡" 通用父类标签（如 微信支付|银行卡|招商银行）
      "includeParentTag": true
    },

    // 3. 账单分类（在 ONE_TO_MANY 模式下可给同一笔账单打多个分类标签，如 "餐饮美食|社交聚餐"）
    "category": {
      // "1:n" 允许多个分类；若希望分类保持单选可改为 "1:1"
      "cardinality": "1:n",
      // 单笔账单最多保留的分类数量（范围 1..4）
      "maxItems": 2,
      "deduplicate": true,
      // true: 引导模型严格从当前账本已启用的分类列表中选取
      "strictEnum": true
    },

    // 4. 币种（始终 1:1，采用 ISO-4217 三位代码）
    "currency": {
      "cardinality": "1:1",
      "defaultIfMissing": "CNY"
    },

    // 5. 商户/交易对方名称（始终 1:1）
    "merchant": {
      "cardinality": "1:1",
      "maxLength": 80
    }
  },

  // 解析后处理与防错兜底策略
  "postProcessing": {
    // 当 keyValueMode 为 STRICT_1_TO_1 时，若模型仍输出了 "A|B" 或数组，自动截取为第 1 个值确保严格 1:1
    "enforceStrictSingleValueOn1To1": true,
    // 自动清理首尾空白并丢弃空项或 "null" 字符串
    "trimAndDropNullTokens": true,
    // 当模型在 customFields 自定义字段里返回 JSON 数组时，自动用 multiValueDelimiter 拼接为文本
    "joinArrayCustomFields": true
  },

  // 额外附加到系统提示词末尾的自定义简短指令（可选，留空不附加；端侧小模型建议使用精简英文节省 Token）
  "extraPromptDirective": ""
}
        """.trimIndent() + "\n"
    }

    /**
     * Ensures `Android/data/<pkg>/files/xiaobenben/ai_schema_config.jsonc` exists so users can find and edit it.
     */
    fun ensureDefaultConfigFile(
        context: Context,
        preferredMode: AiKeyValueMode = AiKeyValueMode.STRICT_ONE_TO_ONE
    ): File {
        val target = resolveAppExternalConfigFile(context)
        runCatching {
            if (!target.exists() || target.length() == 0L) {
                target.parentFile?.mkdirs()
                target.writeText(generateDefaultConfigJsonc(preferredMode), Charsets.UTF_8)
            }
        }
        return target
    }

    /**
     * Updates `"keyValueMode"` inside the user-editable config file while preserving user comments.
     */
    fun updateKeyValueModeInFile(
        context: Context,
        mode: AiKeyValueMode
    ): Result<File> = runCatching {
        val target = ensureDefaultConfigFile(context, mode)
        val existing = runCatching { target.readText(Charsets.UTF_8) }.getOrDefault("")
        val modeRegex = Regex("""("keyValueMode"\s*:\s*")([^"]*)(")""")
        val updated = if (modeRegex.containsMatchIn(existing)) {
            modeRegex.replaceFirst(existing, "$1${mode.configValue}$3")
        } else {
            generateDefaultConfigJsonc(mode)
        }
        target.parentFile?.mkdirs()
        target.writeText(updated, Charsets.UTF_8)
        clearCache()
        target
    }

    fun resetDefaultConfigFile(
        context: Context,
        mode: AiKeyValueMode = AiKeyValueMode.STRICT_ONE_TO_ONE
    ): Result<AiSchemaConfig> = runCatching {
        val target = resolveAppExternalConfigFile(context)
        target.parentFile?.mkdirs()
        val text = generateDefaultConfigJsonc(mode)
        target.writeText(text, Charsets.UTF_8)
        clearCache()
        parseJsonc(text, sourceFilePath = target.absolutePath, loadedFromUserExternalOverride = false).getOrThrow()
    }

    fun importConfigText(
        context: Context,
        rawJsonc: String
    ): Result<AiSchemaConfig> = runCatching {
        require(rawJsonc.length <= MAX_CONFIG_FILE_BYTES) { "配置文件体积过大（上限 128KB）" }
        val target = resolveAppExternalConfigFile(context)
        val parsed = parseJsonc(rawJsonc, sourceFilePath = target.absolutePath, loadedFromUserExternalOverride = false)
            .getOrThrow()
        target.parentFile?.mkdirs()
        target.writeText(rawJsonc, Charsets.UTF_8)
        clearCache()
        parsed
    }

    /**
     * Loads the effective schema configuration with tiny mtime-validated in-memory caching.
     * Priority:
     * 1. Optional readable `/sdcard/Android/xiaobenben/ai_schema_config.jsonc` if user placed one there
     * 2. App external `Android/data/<pkg>/files/xiaobenben/ai_schema_config.jsonc` (auto-created on first use)
     * 3. Fallback defaults aligned with [fallbackMode]
     */
    fun loadEffectiveConfig(
        context: Context?,
        fallbackMode: AiKeyValueMode = AiKeyValueMode.STRICT_ONE_TO_ONE,
        forceReload: Boolean = false
    ): AiSchemaConfig {
        if (context == null) {
            return AiSchemaConfig(keyValueMode = fallbackMode)
        }
        val appFile = ensureDefaultConfigFile(context, fallbackMode)
        val sharedOverride = resolveSharedAndroidXiaobenbenFile()
            ?.takeIf { runCatching { it.exists() && it.isFile && it.canRead() && it.length() in 1..MAX_CONFIG_FILE_BYTES }.getOrDefault(false) }

        val activeFile = sharedOverride ?: appFile
        val isExternalOverride = sharedOverride != null
        val mtime = runCatching { activeFile.lastModified() }.getOrDefault(0L)
        val size = runCatching { activeFile.length() }.getOrDefault(0L)

        if (!forceReload) {
            val hit = cached
            if (hit != null && hit.path == activeFile.absolutePath && hit.lastModified == mtime && hit.sizeBytes == size) {
                return hit.config
            }
        }

        val loaded = runCatching {
            if (activeFile.exists() && activeFile.canRead() && size in 1..MAX_CONFIG_FILE_BYTES) {
                val raw = activeFile.readText(Charsets.UTF_8)
                parseJsonc(
                    rawJsonc = raw,
                    sourceFilePath = activeFile.absolutePath,
                    loadedFromUserExternalOverride = isExternalOverride
                ).getOrNull()
            } else {
                null
            }
        }.getOrNull() ?: AiSchemaConfig(
            keyValueMode = fallbackMode,
            sourceFilePath = activeFile.absolutePath,
            loadedFromUserExternalOverride = isExternalOverride
        )

        cached = CachedConfig(
            path = activeFile.absolutePath,
            lastModified = mtime,
            sizeBytes = size,
            config = loaded
        )
        return loaded
    }

    /**
     * Strips `//` line comments and `/* ... */` block comments from JSONC while strictly preserving
     * quoted string literals (so URLs like `"https://..."` inside strings stay intact).
     */
    fun stripJsonComments(raw: String): String {
        val out = StringBuilder(raw.length)
        var i = 0
        val n = raw.length
        var inString = false
        var escaped = false
        while (i < n) {
            val ch = raw[i]
            if (inString) {
                out.append(ch)
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                i++
                continue
            }
            if (ch == '"') {
                inString = true
                out.append(ch)
                i++
                continue
            }
            if (ch == '/' && i + 1 < n) {
                val next = raw[i + 1]
                if (next == '/') {
                    i += 2
                    while (i < n && raw[i] != '\n' && raw[i] != '\r') {
                        i++
                    }
                    continue
                } else if (next == '*') {
                    i += 2
                    while (i + 1 < n && !(raw[i] == '*' && raw[i + 1] == '/')) {
                        if (raw[i] == '\n') out.append('\n')
                        i++
                    }
                    if (i + 1 < n) i += 2
                    continue
                }
            }
            out.append(ch)
            i++
        }
        return out.toString()
    }

    fun parseJsonc(
        rawJsonc: String,
        sourceFilePath: String = "",
        loadedFromUserExternalOverride: Boolean = false
    ): Result<AiSchemaConfig> = runCatching {
        val stripped = stripJsonComments(rawJsonc).trim()
        require(stripped.isNotEmpty()) { "配置文件内容为空" }
        val root = JSONObject(stripped)
        val schemaVersion = root.optInt("schemaVersion", 1).coerceAtLeast(1)
        val mode = AiKeyValueMode.fromRaw(root.optString("keyValueMode", AiKeyValueMode.STRICT_ONE_TO_ONE.configValue))
        val delimiter = root.optString("multiValueDelimiter", "|").trim().take(2).ifEmpty { "|" }
        val allowArray = root.optBoolean("allowJsonArrayValues", false)

        val fields = root.optJSONObject("fields")
        fun parseFieldPolicy(
            key: String,
            defaultAllowMulti: Boolean,
            defaultMax: Int,
            maxCap: Int,
            defaultStrictEnum: Boolean = false,
            defaultIncludeParent: Boolean = false
        ): FieldCardinalityPolicy {
            val obj = fields?.optJSONObject(key)
                ?: return FieldCardinalityPolicy(
                    allowMultiValue = defaultAllowMulti,
                    maxItems = defaultMax,
                    strictEnum = defaultStrictEnum,
                    includeParentTag = defaultIncludeParent
                )
            val card = obj.optString("cardinality", if (defaultAllowMulti) "1:n" else "1:1").trim()
            val multi = card.equals("1:n", ignoreCase = true) || card.equals("ONE_TO_MANY", ignoreCase = true)
            val maxItems = obj.optInt("maxItems", if (multi) defaultMax else 1).coerceIn(1, maxCap)
            return FieldCardinalityPolicy(
                allowMultiValue = multi,
                maxItems = if (multi) maxItems else 1,
                deduplicate = obj.optBoolean("deduplicate", true),
                strictEnum = obj.optBoolean("strictEnum", defaultStrictEnum),
                includeParentTag = obj.optBoolean("includeParentTag", defaultIncludeParent),
                orderPreference = obj.optString("orderPreference", "PAYMENT_APP_FIRST").trim()
                    .ifBlank { "PAYMENT_APP_FIRST" }
            )
        }

        val typePolicy = parseFieldPolicy("type", defaultAllowMulti = false, defaultMax = 1, maxCap = 1, defaultStrictEnum = true)
        val channelPolicy = parseFieldPolicy("channel", defaultAllowMulti = true, defaultMax = 3, maxCap = 5, defaultIncludeParent = true)
        val categoryPolicy = parseFieldPolicy("category", defaultAllowMulti = true, defaultMax = 2, maxCap = 4, defaultStrictEnum = true)
        val currencyObj = fields?.optJSONObject("currency")
        val merchantObj = fields?.optJSONObject("merchant")
        val post = root.optJSONObject("postProcessing")

        AiSchemaConfig(
            schemaVersion = schemaVersion,
            keyValueMode = mode,
            multiValueDelimiter = delimiter,
            allowJsonArrayValues = allowArray,
            typePolicy = typePolicy,
            channelPolicy = channelPolicy,
            categoryPolicy = categoryPolicy,
            currencyDefaultIfMissing = currencyObj?.optString("defaultIfMissing", "CNY")?.trim()?.uppercase()?.take(6)?.ifEmpty { "CNY" } ?: "CNY",
            merchantMaxLength = (merchantObj?.optInt("maxLength", 80) ?: 80).coerceIn(16, 120),
            enforceStrictSingleValueOn1To1 = post?.optBoolean("enforceStrictSingleValueOn1To1", true) ?: true,
            trimAndDropNullTokens = post?.optBoolean("trimAndDropNullTokens", true) ?: true,
            joinArrayCustomFields = post?.optBoolean("joinArrayCustomFields", true) ?: true,
            extraPromptDirective = root.optString("extraPromptDirective", "").trim().take(240),
            sourceFilePath = sourceFilePath,
            loadedFromUserExternalOverride = loadedFromUserExternalOverride
        )
    }

    /**
     * Generates a super-compact English cardinality rule line for the LLM system prompt.
     */
    fun buildPromptCardinalityRule(schema: AiSchemaConfig, ruleIndex: Int): String {
        val delim = schema.multiValueDelimiter
        return when (schema.keyValueMode) {
            AiKeyValueMode.STRICT_ONE_TO_ONE -> {
                buildString {
                    append("$ruleIndex. KV mode 1:1: single scalar per key (no '$delim' or arrays, e.g. \"type\":\"INCOME\").")
                    if (schema.extraPromptDirective.isNotBlank()) {
                        append(' ').append(schema.extraPromptDirective)
                    }
                }
            }
            AiKeyValueMode.ONE_TO_MANY -> {
                val multiParts = buildList {
                    if (schema.isChannelMultiValueActive) {
                        val orderHint = if (schema.channelPolicy.orderPreference.equals("BANK_FIRST", true)) {
                            "bank first"
                        } else {
                            "app first"
                        }
                        val parentExample = if (schema.channelPolicy.includeParentTag) {
                            "微信支付${delim}银行卡${delim}招商银行"
                        } else {
                            "微信支付${delim}招商银行"
                        }
                        add("channel(up to ${schema.channelPolicy.maxItems},$orderHint,e.g.\"$parentExample\")")
                    }
                    if (schema.isCategoryMultiValueActive) {
                        add("category(up to ${schema.categoryPolicy.maxItems})")
                    }
                }
                val formatDesc = if (schema.allowJsonArrayValues) {
                    "JSON array or '$delim'-joined"
                } else {
                    "'$delim'-joined string"
                }
                buildString {
                    if (multiParts.isEmpty()) {
                        append("$ruleIndex. KV mode 1:1: single scalar per key.")
                    } else {
                        append("$ruleIndex. KV mode 1:n: type/currency/amount are strictly 1:1; ")
                        append(multiParts.joinToString(" & "))
                        append(" accept 1:n ($formatDesc).")
                    }
                    if (schema.extraPromptDirective.isNotBlank()) {
                        append(' ').append(schema.extraPromptDirective)
                    }
                }
            }
        }
    }

    /**
     * Extracts raw string or JSONArray values from an AI JSON field, supporting both 1:1 and 1:n formats.
     */
    fun extractFlexibleFieldTokens(
        json: JSONObject,
        key: String,
        splitAsCategory: Boolean
    ): List<String> {
        if (!json.has(key) || json.isNull(key)) return emptyList()
        val raw = json.opt(key) ?: return emptyList()
        val collected = ArrayList<String>()
        when (raw) {
            is JSONArray -> {
                for (i in 0 until raw.length()) {
                    val item = raw.optString(i).trim()
                    if (item.isNotEmpty() && !item.equals("null", ignoreCase = true)) {
                        val parts = if (splitAsCategory) CategorySplitter.splitCategories(item) else ChannelSplitter.splitChannels(item)
                        collected.addAll(parts)
                    }
                }
            }
            else -> {
                val text = raw.toString().trim()
                if (text.isNotEmpty() && !text.equals("null", ignoreCase = true)) {
                    val parts = if (splitAsCategory) CategorySplitter.splitCategories(text) else ChannelSplitter.splitChannels(text)
                    collected.addAll(parts)
                }
            }
        }
        return collected
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }

    /**
     * Normalizes parsed channel tokens according to [schema], preserving 1:n combos when enabled
     * (e.g. `微信支付|银行卡|招商银行`) or enforcing strict 1:1 single value when configured.
     */
    fun applyChannelCardinality(
        tokens: List<String>,
        schema: AiSchemaConfig
    ): String {
        val cleaned = tokens
            .map { it.trim() }
            .filter {
                it.isNotEmpty() &&
                    (!schema.trimAndDropNullTokens || !it.equals("null", ignoreCase = true)) &&
                    it != "未知渠道"
            }
        if (cleaned.isEmpty()) return ""
        val deduped = if (schema.channelPolicy.deduplicate) {
            val seen = HashSet<String>()
            cleaned.filter { seen.add(it.lowercase()) }
        } else {
            cleaned
        }
        if (schema.keyValueMode == AiKeyValueMode.STRICT_ONE_TO_ONE && schema.enforceStrictSingleValueOn1To1) {
            return deduped.first().take(40)
        }
        if (!schema.isChannelMultiValueActive) {
            return deduped.first().take(40)
        }
        val limited = deduped.take(schema.channelPolicy.maxItems.coerceIn(1, 5))
        return limited.joinToString(schema.multiValueDelimiter).take(96)
    }

    /**
     * Normalizes parsed category tokens according to [schema], preserving 1:n multi-category combos
     * when enabled or enforcing strict 1:1 single category when configured.
     */
    fun applyCategoryCardinality(
        tokens: List<String>,
        schema: AiSchemaConfig
    ): String {
        val cleaned = tokens
            .map { it.trim() }
            .filter {
                it.isNotEmpty() &&
                    (!schema.trimAndDropNullTokens || !it.equals("null", ignoreCase = true))
            }
        if (cleaned.isEmpty()) return ""
        val deduped = if (schema.categoryPolicy.deduplicate) {
            val seen = HashSet<String>()
            cleaned.filter { seen.add(it.lowercase()) }
        } else {
            cleaned
        }
        if (schema.keyValueMode == AiKeyValueMode.STRICT_ONE_TO_ONE && schema.enforceStrictSingleValueOn1To1) {
            return deduped.first().take(40)
        }
        if (!schema.isCategoryMultiValueActive) {
            return deduped.first().take(40)
        }
        val limited = deduped.take(schema.categoryPolicy.maxItems.coerceIn(1, 4))
        return limited.joinToString(schema.multiValueDelimiter).take(80)
    }
}
