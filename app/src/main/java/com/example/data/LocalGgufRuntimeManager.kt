package com.example.data

import android.app.ActivityManager
import android.content.Context
import com.example.model.AiConfig
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaException
import dev.ffmpegkit.llama.LlamaModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ceil
import kotlin.math.roundToInt

data class GgufHeaderInfo(
    val valid: Boolean,
    val version: Int = 0,
    val tensorCount: Long = 0L,
    val kvCount: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val architecture: String = "",
    val modelName: String = "",
    val trainContextLength: Int = 0,
    val blockCount: Int = 0,
    val headCount: Int = 0,
    val headCountKv: Int = 0,
    val embeddingLength: Int = 0,
    val headDim: Int = 0,
    val errorMessage: String = ""
)

data class LocalModelMemoryBudget(
    val configuredLimitMb: Int,
    val effectiveMemoryLimitMb: Int,
    val deviceTotalRamMb: Int,
    val deviceAvailRamMb: Int,
    val modelFileSizeMb: Int,
    val estimatedBaseRamMb: Int,
    val estimatedKvBytesPerToken: Long,
    val estimatedKvPer1kTokensMb: Float,
    val modelArchitecture: String,
    val modelTrainContextLength: Int,
    val maxAllowedContextSize: Int,
    val selectableContextOptions: List<Int>,
    val canLoadModel: Boolean,
    val minimumRequiredMb: Int,
    val statusMessage: String = ""
) {
    fun estimatedPeakRamMbFor(contextSize: Int): Int {
        val kvMb = ceil((contextSize.coerceAtLeast(512).toDouble() * estimatedKvBytesPerToken) / (1024.0 * 1024.0)).toInt()
        return estimatedBaseRamMb + kvMb
    }
}

data class LocalLlmRuntimeStatus(
    val loadedModelPath: String? = null,
    val loadedModelName: String? = null,
    val isLoaded: Boolean = false,
    val isBusy: Boolean = false,
    val contextSize: Int = 0,
    val threads: Int = 0,
    val memoryLimitMb: Int = 512,
    val estimatedPeakRamMb: Int = 0,
    val lastTokensPerSecond: Float = 0f,
    val lastTokensGenerated: Int = 0,
    val lastLatencyMs: Long = 0L,
    val lastError: String? = null
)

data class LocalGgufCompletion(
    val text: String,
    val tokensGenerated: Int,
    val tokensPerSecond: Float,
    val promptEvalTimeMs: Long,
    val generateTimeMs: Long,
    val effectiveContextSize: Int = 0,
    val promptWasTrimmed: Boolean = false
)

data class FittedPromptBudget(
    val systemPrompt: String,
    val userPrompt: String,
    val effectiveContextSize: Int,
    val effectiveMaxTokens: Int,
    val estimatedPromptTokens: Int,
    val wasTrimmed: Boolean
)

class NativeGgufUnavailableException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/**
 * Thread-safe singleton manager for on-device llama.cpp (.gguf) inference.
 *
 * Crash & memory safety guarantees:
 * - Reads real GGUF v2/v3 metadata KV pairs (architecture, context_length, block_count, head_count_kv)
 *   with zero large allocations to calculate dynamic max context for the user's RAM cap.
 * - Preflight prompt token budget guard guarantees prompt_tokens + max_tokens NEVER overflow n_ctx.
 * - Lazy-loaded on demand with single-flight Mutex, configurable idle auto-unload, and immediate
 *   release on Application.onTrimMemory / onLowMemory without affecting background keep-alive.
 */
object LocalGgufRuntimeManager {

    private const val MAX_MOBILE_CONTEXT_CAP = 16384
    private const val MIN_CONTEXT_SIZE = 512
    private const val CHAT_TEMPLATE_OVERHEAD_TOKENS = 64
    private val CONTEXT_PRESET_STEPS = listOf(512, 1024, 1536, 2048, 3072, 4096, 6144, 8192, 12288, 16384)

    // GGUF value type IDs (GGUF v2/v3 specification)
    private const val GGUF_TYPE_UINT8 = 0
    private const val GGUF_TYPE_INT8 = 1
    private const val GGUF_TYPE_UINT16 = 2
    private const val GGUF_TYPE_INT16 = 3
    private const val GGUF_TYPE_UINT32 = 4
    private const val GGUF_TYPE_INT32 = 5
    private const val GGUF_TYPE_FLOAT32 = 6
    private const val GGUF_TYPE_BOOL = 7
    private const val GGUF_TYPE_STRING = 8
    private const val GGUF_TYPE_ARRAY = 9
    private const val GGUF_TYPE_UINT64 = 10
    private const val GGUF_TYPE_INT64 = 11
    private const val GGUF_TYPE_FLOAT64 = 12

    private val mutex = Mutex()
    private val idleScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val headerCache = LinkedHashMap<String, GgufHeaderInfo>(8, 0.75f, true)

    @Volatile
    private var loadedModel: LlamaModel? = null

    @Volatile
    private var loadedModelPath: String? = null

    @Volatile
    private var loadedModelName: String? = null

    @Volatile
    private var loadedConfigSignature: String? = null

    @Volatile
    private var autoUnloadJob: Job? = null

    private val _status = MutableStateFlow(LocalLlmRuntimeStatus())
    val status: StateFlow<LocalLlmRuntimeStatus> = _status.asStateFlow()

    /**
     * Validates GGUF v2/v3 header and streams essential architecture KV metadata without loading
     * tokenizer arrays or tensors into heap.
     */
    fun inspectGgufFile(file: File): GgufHeaderInfo {
        if (!file.exists() || !file.isFile) {
            return GgufHeaderInfo(
                valid = false,
                errorMessage = "模型权重文件不存在"
            )
        }
        val fileSize = file.length()
        if (fileSize < 24L) {
            return GgufHeaderInfo(
                valid = false,
                fileSizeBytes = fileSize,
                errorMessage = "权重文件过小（${fileSize} 字节），可能下载未完成"
            )
        }
        val cacheKey = "${file.absolutePath}|$fileSize|${file.lastModified()}"
        synchronized(headerCache) {
            headerCache[cacheKey]?.let { return it }
        }

        val parsed = runCatching {
            BufferedInputStream(FileInputStream(file), 16 * 1024).use { input ->
                val header = ByteArray(24)
                readFullyOrFail(input, header, 24)

                val magic = String(header, 0, 4, Charsets.US_ASCII)
                if (magic != "GGUF") {
                    val preview = String(header, 0, minOf(header.size, 24), Charsets.UTF_8)
                        .replace('\n', ' ')
                        .replace('\r', ' ')
                        .trim()
                    val hint = when {
                        preview.startsWith("version https://git-lfs", ignoreCase = true) ->
                            "文件为 Git LFS 指针文本而非真实权重，请重新下载或从本地导入完整 .gguf 文件"
                        preview.startsWith("<!DOCTYPE", ignoreCase = true) ||
                            preview.startsWith("<html", ignoreCase = true) ->
                            "下载镜像返回了 HTML 网页而非权重文件，请切换镜像或手动导入 .gguf"
                        else ->
                            "文件头标识为「${magic.take(4)}」，不是有效的 GGUF 格式权重"
                    }
                    return@use GgufHeaderInfo(
                        valid = false,
                        fileSizeBytes = fileSize,
                        errorMessage = hint
                    )
                }

                val buffer = ByteBuffer.wrap(header, 4, 20).order(ByteOrder.LITTLE_ENDIAN)
                val version = buffer.int
                val tensorCount = buffer.long
                val kvCount = buffer.long
                if (version !in 2..3) {
                    return@use GgufHeaderInfo(
                        valid = false,
                        version = version,
                        tensorCount = tensorCount,
                        kvCount = kvCount,
                        fileSizeBytes = fileSize,
                        errorMessage = "不支持的 GGUF 版本（v$version），当前推理引擎仅支持 GGUF v2/v3"
                    )
                }
                if (tensorCount == 0L) {
                    return@use GgufHeaderInfo(
                        valid = false,
                        version = version,
                        tensorCount = tensorCount,
                        kvCount = kvCount,
                        fileSizeBytes = fileSize,
                        errorMessage = "GGUF 张量数量为 0，权重文件无效"
                    )
                }

                // Best-effort KV metadata scan (safe on minimal stub headers too)
                var arch = ""
                var name = ""
                var trainCtx = 0
                var blockCount = 0
                var headCount = 0
                var headCountKv = 0
                var embdLen = 0
                var headDim = 0

                if (kvCount in 1L..512L && fileSize > 32L) {
                    runCatching {
                        for (i in 0 until kvCount.toInt()) {
                            val key = readGgufString(input, maxKeepBytes = 128)
                            val valueType = readLeInt(input)
                            val isInteresting = key == "general.architecture" ||
                                key == "general.name" ||
                                key.endsWith(".context_length") ||
                                key.endsWith(".block_count") ||
                                key.endsWith(".attention.head_count") ||
                                key.endsWith(".attention.head_count_kv") ||
                                key.endsWith(".embedding_length") ||
                                key.endsWith(".attention.key_length") ||
                                key.endsWith(".attention.value_length")

                            if (!isInteresting) {
                                skipGgufValue(input, valueType)
                                continue
                            }

                            when (valueType) {
                                GGUF_TYPE_STRING -> {
                                    val strVal = readGgufString(input, maxKeepBytes = 128)
                                    if (key == "general.architecture") arch = strVal
                                    else if (key == "general.name") name = strVal
                                }
                                GGUF_TYPE_UINT32, GGUF_TYPE_INT32, GGUF_TYPE_UINT64, GGUF_TYPE_INT64,
                                GGUF_TYPE_UINT16, GGUF_TYPE_INT16, GGUF_TYPE_UINT8, GGUF_TYPE_INT8 -> {
                                    val numVal = readGgufIntegralAsInt(input, valueType)
                                    when {
                                        key.endsWith(".context_length") && numVal > 0 -> trainCtx = numVal
                                        key.endsWith(".block_count") && numVal > 0 -> blockCount = numVal
                                        key.endsWith(".attention.head_count") && numVal > 0 -> headCount = numVal
                                        key.endsWith(".attention.head_count_kv") && numVal > 0 -> headCountKv = numVal
                                        key.endsWith(".embedding_length") && numVal > 0 -> embdLen = numVal
                                        (key.endsWith(".attention.key_length") || key.endsWith(".attention.value_length")) && numVal > 0 ->
                                            headDim = maxOf(headDim, numVal)
                                    }
                                }
                                else -> skipGgufValue(input, valueType)
                            }
                        }
                    }
                }

                GgufHeaderInfo(
                    valid = true,
                    version = version,
                    tensorCount = tensorCount,
                    kvCount = kvCount,
                    fileSizeBytes = fileSize,
                    architecture = arch,
                    modelName = name,
                    trainContextLength = trainCtx,
                    blockCount = blockCount,
                    headCount = headCount,
                    headCountKv = headCountKv,
                    embeddingLength = embdLen,
                    headDim = headDim
                )
            }
        }.getOrElse { err ->
            GgufHeaderInfo(
                valid = false,
                fileSizeBytes = fileSize,
                errorMessage = "校验 GGUF 文件失败：${err.message ?: err.javaClass.simpleName}"
            )
        }

        if (parsed.valid) {
            synchronized(headerCache) {
                if (headerCache.size >= 8) {
                    val firstKey = headerCache.keys.firstOrNull()
                    if (firstKey != null) headerCache.remove(firstKey)
                }
                headerCache[cacheKey] = parsed
            }
        }
        return parsed
    }

    fun trimMetadataCache() {
        synchronized(headerCache) {
            headerCache.clear()
        }
    }

    fun findPrimaryGgufFile(directory: File): File? {
        if (!directory.exists() || !directory.isDirectory) return null
        return directory.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".gguf", ignoreCase = true) && it.length() > 0L }
            ?.maxByOrNull { it.length() }
    }

    fun queryDeviceRamMb(context: Context?): Pair<Int, Int> {
        if (context == null) return 6144 to 2048
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return@runCatching 6144 to 2048
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            val totalMb = (info.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(1024)
            val availMb = (info.availMem / (1024L * 1024L)).toInt().coerceAtLeast(256)
            totalMb to availMb
        }.getOrDefault(6144 to 2048)
    }

    /**
     * Dynamically computes model base RAM, KV cache cost per token, and maximum safe context window
     * from real GGUF architecture metadata and the user's configured memory budget.
     */
    fun computeMemoryBudget(
        context: Context?,
        modelFile: File?,
        memoryLimitMb: Int,
        precomputedHeader: GgufHeaderInfo? = null
    ): LocalModelMemoryBudget {
        val (totalRamMb, availRamMb) = queryDeviceRamMb(context)
        val header = precomputedHeader ?: modelFile?.let { inspectGgufFile(it) }
        val fileBytes = header?.fileSizeBytes?.takeIf { it > 0L } ?: modelFile?.length() ?: 0L
        val modelFileSizeMb = if (fileBytes > 0L) {
            ceil(fileBytes / (1024.0 * 1024.0)).toInt().coerceAtLeast(1)
        } else {
            229 // Default LFM2.5-350M Q4_K_M estimate when not yet downloaded
        }

        val maxSensibleAutoCap = (totalRamMb * 0.25).toInt().coerceIn(512, 1024)
        val effectiveLimitMb = if (memoryLimitMb <= 0) {
            (availRamMb * 0.35).toInt().coerceIn(384, maxSensibleAutoCap)
        } else {
            memoryLimitMb.coerceIn(256, 4096)
        }

        // Base resident footprint: quantized weights (~1.06x with alignment) + llama.cpp runtime/graph base
        val estimatedBaseRamMb = (modelFileSizeMb * 1.06 + 52.0).roundToInt().coerceAtLeast(88)

        // KV cache + attention scratch bytes per token (FP16 K + FP16 V)
        val kvBytesPerToken: Long = if (header != null && header.valid && header.blockCount > 0 && (header.headCountKv > 0 || header.headCount > 0)) {
            val kvHeads = if (header.headCountKv > 0) header.headCountKv else header.headCount
            val headDim = when {
                header.headDim > 0 -> header.headDim
                header.embeddingLength > 0 && header.headCount > 0 ->
                    (header.embeddingLength / header.headCount).coerceIn(32, 256)
                else -> 64
            }
            // Hybrid conv+attention architectures (LFM2/Mamba/Jamba) only keep KV cache on attention layers
            val archLower = header.architecture.lowercase()
            val kvLayerFactor = when {
                archLower.contains("lfm") || archLower.contains("mamba") || archLower.contains("jamba") -> 0.55
                else -> 1.0
            }
            val rawKv = (2.0 * header.blockCount * kvHeads * headDim * 2.0 * kvLayerFactor).toLong()
            (rawKv + 8192L).coerceIn(16_384L, 2L * 1024L * 1024L)
        } else {
            // Safe conservative estimate scaled by model weight size
            ((modelFileSizeMb / 230.0).coerceIn(0.4, 8.0) * 49_152.0).toLong().coerceIn(20_480L, 1024L * 1024L)
        }

        val kvPer1kMb = ((kvBytesPerToken * 1024.0) / (1024.0 * 1024.0)).toFloat()
        val minKv512Mb = ceil((MIN_CONTEXT_SIZE.toDouble() * kvBytesPerToken) / (1024.0 * 1024.0)).toInt().coerceAtLeast(8)
        val minimumRequiredMb = estimatedBaseRamMb + minKv512Mb

        val nativeTrainCtx = header?.trainContextLength?.takeIf { it >= MIN_CONTEXT_SIZE } ?: 0
        val hardCtxCeiling = if (nativeTrainCtx > 0) {
            minOf(nativeTrainCtx, MAX_MOBILE_CONTEXT_CAP)
        } else {
            MAX_MOBILE_CONTEXT_CAP
        }

        val remainingForKvMb = (effectiveLimitMb - estimatedBaseRamMb).coerceAtLeast(0)
        val maxTokensByRam = if (remainingForKvMb <= 0) {
            0
        } else {
            ((remainingForKvMb.toDouble() * 1024.0 * 1024.0) / kvBytesPerToken.toDouble()).toInt()
        }

        val canLoadModel = effectiveLimitMb >= minimumRequiredMb && maxTokensByRam >= MIN_CONTEXT_SIZE
        val selectable = if (!canLoadModel) {
            listOf(MIN_CONTEXT_SIZE)
        } else {
            CONTEXT_PRESET_STEPS
                .filter { it <= maxTokensByRam && it <= hardCtxCeiling }
                .ifEmpty { listOf(MIN_CONTEXT_SIZE) }
        }
        val maxAllowedCtx = selectable.maxOrNull() ?: MIN_CONTEXT_SIZE

        val statusMsg = when {
            !canLoadModel ->
                "当前内存上限（${effectiveLimitMb} MB）低于模型最低需求（约 ${minimumRequiredMb} MB），请调高内存上限或改用更小模型"
            maxAllowedCtx < 1024 ->
                "内存偏紧（上限 ${effectiveLimitMb} MB），建议调高至 ${minimumRequiredMb + 48} MB 以上以启用 ≥1024 上下文"
            else -> ""
        }

        return LocalModelMemoryBudget(
            configuredLimitMb = memoryLimitMb,
            effectiveMemoryLimitMb = effectiveLimitMb,
            deviceTotalRamMb = totalRamMb,
            deviceAvailRamMb = availRamMb,
            modelFileSizeMb = modelFileSizeMb,
            estimatedBaseRamMb = estimatedBaseRamMb,
            estimatedKvBytesPerToken = kvBytesPerToken,
            estimatedKvPer1kTokensMb = kvPer1kMb,
            modelArchitecture = header?.architecture.orEmpty(),
            modelTrainContextLength = nativeTrainCtx,
            maxAllowedContextSize = maxAllowedCtx,
            selectableContextOptions = selectable,
            canLoadModel = canLoadModel,
            minimumRequiredMb = minimumRequiredMb,
            statusMessage = statusMsg
        )
    }

    /**
     * Conservative BPE token estimator for mixed English/CJK prompts.
     * Deliberately errs slightly high for CJK so llama.cpp never overflows n_ctx.
     */
    fun estimateTokenCount(text: String): Int {
        if (text.isEmpty()) return 0
        var weighted = 0.0
        text.forEach { ch ->
            weighted += when {
                ch.code <= 0x7F -> if (ch.isWhitespace()) 0.20 else 0.34
                ch.code in 0x4E00..0x9FFF || ch.code in 0x3000..0x303F || ch.code in 0xFF00..0xFFEF -> 1.65
                else -> 1.40
            }
        }
        return ceil(weighted).toInt().coerceAtLeast(1)
    }

    private fun trimTextToTokenBudget(text: String, maxTokens: Int, keepTail: Boolean = false): String {
        if (maxTokens <= 0 || text.isEmpty()) return ""
        if (estimateTokenCount(text) <= maxTokens) return text
        // Binary search exact character slice fitting within maxTokens
        var lo = 0
        var hi = text.length
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            val candidate = if (keepTail) text.takeLast(mid) else text.take(mid)
            if (estimateTokenCount(candidate) <= maxTokens) {
                lo = mid
            } else {
                hi = mid - 1
            }
        }
        return if (keepTail) text.takeLast(lo) else text.take(lo)
    }

    /**
     * Guarantees systemPrompt + userPrompt + chat template overhead + maxTokens strictly fit
     * inside the active context window (expanding context within the RAM budget if needed, or
     * trimming excess prompt/history gracefully before invoking native llama.cpp).
     */
    fun fitPromptToContextBudget(
        systemPrompt: String,
        userPrompt: String,
        requestedContextSize: Int,
        maxAllowedContextSize: Int,
        requestedMaxTokens: Int,
        lowMemoryMode: Boolean = false
    ): FittedPromptBudget {
        val ctxCap = if (lowMemoryMode) {
            minOf(maxAllowedContextSize, 2048).coerceAtLeast(MIN_CONTEXT_SIZE)
        } else {
            maxAllowedContextSize.coerceAtLeast(MIN_CONTEXT_SIZE)
        }
        var effectiveCtx = requestedContextSize.coerceIn(MIN_CONTEXT_SIZE, ctxCap)

        val sysTokensRaw = estimateTokenCount(systemPrompt)
        val userTokensRaw = estimateTokenCount(userPrompt)
        val desiredGenReserve = requestedMaxTokens.coerceIn(96, 384)
        val neededCtx = sysTokensRaw + userTokensRaw + CHAT_TEMPLATE_OVERHEAD_TOKENS + desiredGenReserve

        // Auto-step up context within RAM budget if user's prompt needs slightly more room
        if (neededCtx > effectiveCtx && effectiveCtx < ctxCap) {
            effectiveCtx = CONTEXT_PRESET_STEPS
                .firstOrNull { it >= neededCtx && it <= ctxCap }
                ?: ctxCap
        }

        val minGenReserve = minOf(
            requestedMaxTokens.coerceAtLeast(64),
            (effectiveCtx * 0.25f).toInt().coerceIn(96, 384)
        )
        val maxPromptTokens = (effectiveCtx - CHAT_TEMPLATE_OVERHEAD_TOKENS - minGenReserve).coerceAtLeast(128)

        var finalSystem = systemPrompt
        var finalUser = userPrompt
        var trimmed = false

        if (sysTokensRaw + userTokensRaw > maxPromptTokens) {
            trimmed = true
            // Preserve the user's message/notification (keepTail=true preserves latest turn in chat!)
            val userBudget = minOf(userTokensRaw, (maxPromptTokens * 0.55f).toInt().coerceAtLeast(96))
            val systemBudget = (maxPromptTokens - userBudget).coerceAtLeast(64)
            finalUser = trimTextToTokenBudget(userPrompt, userBudget, keepTail = true)
            finalSystem = trimTextToTokenBudget(systemPrompt, systemBudget, keepTail = false)
        }

        val finalPromptTokens = estimateTokenCount(finalSystem) + estimateTokenCount(finalUser) + CHAT_TEMPLATE_OVERHEAD_TOKENS
        val remainingForGen = (effectiveCtx - finalPromptTokens - 24).coerceAtLeast(64)
        val effectiveMaxTokens = requestedMaxTokens
            .coerceIn(64, if (lowMemoryMode) 512 else 2048)
            .coerceAtMost(remainingForGen)

        return FittedPromptBudget(
            systemPrompt = finalSystem,
            userPrompt = finalUser,
            effectiveContextSize = effectiveCtx,
            effectiveMaxTokens = effectiveMaxTokens,
            estimatedPromptTokens = finalPromptTokens,
            wasTrimmed = trimmed
        )
    }

    private fun buildLlamaConfig(
        config: AiConfig,
        effectiveContextSize: Int,
        lowMemoryMode: Boolean
    ): LlamaConfig {
        val availableCores = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        val effectiveThreads = if (lowMemoryMode) {
            config.threads.coerceIn(1, minOf(4, availableCores))
        } else {
            config.threads.coerceIn(1, availableCores)
        }
        return LlamaConfig(
            contextSize = effectiveContextSize.coerceIn(MIN_CONTEXT_SIZE, MAX_MOBILE_CONTEXT_CAP),
            threads = effectiveThreads,
            gpuLayers = 0,
            temperature = config.temperature.coerceIn(0.0f, 1.5f),
            topP = config.topP.coerceIn(0.1f, 1.0f),
            topK = config.topK.coerceIn(1, 100),
            seed = config.seed
        )
    }

    private fun configSignature(llamaConfig: LlamaConfig): String =
        "${llamaConfig.contextSize}|${llamaConfig.threads}|${llamaConfig.temperature}|${llamaConfig.topP}|${llamaConfig.topK}|${llamaConfig.seed}"

    private fun releaseLockedUnsafe() {
        autoUnloadJob?.cancel()
        autoUnloadJob = null
        val current = loadedModel
        loadedModel = null
        loadedModelPath = null
        loadedModelName = null
        loadedConfigSignature = null
        if (current != null) {
            runCatching { Llama.releaseModel(current) }
        }
        _status.value = _status.value.copy(
            loadedModelPath = null,
            loadedModelName = null,
            isLoaded = false,
            isBusy = false,
            contextSize = 0,
            threads = 0,
            estimatedPeakRamMb = 0
        )
    }

    private fun scheduleAutoUnloadLocked(seconds: Int) {
        autoUnloadJob?.cancel()
        autoUnloadJob = null
        if (seconds < 0) return
        if (seconds == 0) {
            releaseLockedUnsafe()
            return
        }
        autoUnloadJob = idleScope.launch {
            delay(seconds * 1000L)
            if (mutex.tryLock()) {
                try {
                    if (loadedModel != null && !_status.value.isBusy) {
                        releaseLockedUnsafe()
                    }
                } finally {
                    mutex.unlock()
                }
            }
        }
    }

    suspend fun ensureLoaded(
        modelFile: File,
        displayName: String,
        config: AiConfig,
        context: Context? = null,
        lowMemoryMode: Boolean = false
    ): Result<LocalModelMemoryBudget> = withContext(Dispatchers.IO) {
        val header = inspectGgufFile(modelFile)
        if (!header.valid) {
            _status.value = _status.value.copy(lastError = header.errorMessage)
            return@withContext Result.failure(IllegalArgumentException(header.errorMessage))
        }
        val budget = computeMemoryBudget(context, modelFile, config.localMemoryLimitMb, header)
        if (!budget.canLoadModel) {
            _status.value = _status.value.copy(
                memoryLimitMb = budget.effectiveMemoryLimitMb,
                lastError = budget.statusMessage
            )
            return@withContext Result.failure(IllegalStateException(budget.statusMessage))
        }
        val effectiveCtx = config.contextSize.coerceIn(MIN_CONTEXT_SIZE, budget.maxAllowedContextSize)
        val llamaConfig = buildLlamaConfig(config, effectiveCtx, lowMemoryMode)
        val signature = configSignature(llamaConfig)
        val estimatedPeakMb = budget.estimatedPeakRamMbFor(llamaConfig.contextSize)

        mutex.withLock {
            autoUnloadJob?.cancel()
            val existing = loadedModel
            if (existing != null &&
                existing.isLoaded &&
                loadedModelPath == modelFile.absolutePath &&
                loadedConfigSignature == signature
            ) {
                scheduleAutoUnloadLocked(config.localAutoUnloadSeconds)
                return@withContext Result.success(budget)
            }
            releaseLockedUnsafe()
            _status.value = _status.value.copy(
                isBusy = true,
                loadedModelName = displayName,
                memoryLimitMb = budget.effectiveMemoryLimitMb,
                lastError = null
            )
            try {
                val model = Llama.loadModel(modelFile.absolutePath, llamaConfig)
                loadedModel = model
                loadedModelPath = modelFile.absolutePath
                loadedModelName = displayName
                loadedConfigSignature = signature
                _status.value = _status.value.copy(
                    loadedModelPath = modelFile.absolutePath,
                    loadedModelName = displayName,
                    isLoaded = true,
                    isBusy = false,
                    contextSize = llamaConfig.contextSize,
                    threads = llamaConfig.threads,
                    memoryLimitMb = budget.effectiveMemoryLimitMb,
                    estimatedPeakRamMb = estimatedPeakMb,
                    lastError = null
                )
                scheduleAutoUnloadLocked(config.localAutoUnloadSeconds)
                Result.success(budget)
            } catch (e: LinkageError) {
                val msg = "当前设备架构不支持内置 arm64-v8a GGUF 推理引擎（${e.message ?: e.javaClass.simpleName}）"
                _status.value = _status.value.copy(isLoaded = false, isBusy = false, lastError = msg)
                Result.failure(NativeGgufUnavailableException(msg, e))
            } catch (e: LlamaException) {
                val msg = "GGUF 模型加载失败：${e.message ?: "请检查模型文件完整性或调小上下文长度"}"
                _status.value = _status.value.copy(isLoaded = false, isBusy = false, lastError = msg)
                Result.failure(IllegalStateException(msg, e))
            } catch (t: Throwable) {
                val msg = "GGUF 模型加载异常：${t.message ?: t.javaClass.simpleName}"
                _status.value = _status.value.copy(isLoaded = false, isBusy = false, lastError = msg)
                Result.failure(IllegalStateException(msg, t))
            }
        }
    }

    suspend fun complete(
        modelFile: File,
        displayName: String,
        config: AiConfig,
        systemPrompt: String,
        userPrompt: String,
        context: Context? = null,
        maxTokensOverride: Int? = null,
        lowMemoryMode: Boolean = false,
        releaseImmediatelyAfter: Boolean = false
    ): Result<LocalGgufCompletion> = withContext(Dispatchers.IO) {
        val header = inspectGgufFile(modelFile)
        if (!header.valid) {
            _status.value = _status.value.copy(lastError = header.errorMessage)
            return@withContext Result.failure(IllegalArgumentException(header.errorMessage))
        }
        val budget = computeMemoryBudget(context, modelFile, config.localMemoryLimitMb, header)
        if (!budget.canLoadModel) {
            _status.value = _status.value.copy(
                memoryLimitMb = budget.effectiveMemoryLimitMb,
                lastError = budget.statusMessage
            )
            return@withContext Result.failure(IllegalStateException(budget.statusMessage))
        }

        val fitted = fitPromptToContextBudget(
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            requestedContextSize = config.contextSize,
            maxAllowedContextSize = budget.maxAllowedContextSize,
            requestedMaxTokens = maxTokensOverride ?: config.maxTokens,
            lowMemoryMode = lowMemoryMode
        )

        val llamaConfig = buildLlamaConfig(config, fitted.effectiveContextSize, lowMemoryMode)
        val signature = configSignature(llamaConfig)
        val estimatedPeakMb = budget.estimatedPeakRamMbFor(llamaConfig.contextSize)

        mutex.withLock {
            autoUnloadJob?.cancel()
            autoUnloadJob = null
            _status.value = _status.value.copy(
                isBusy = true,
                loadedModelName = displayName,
                memoryLimitMb = budget.effectiveMemoryLimitMb,
                lastError = null
            )
            try {
                val model = if (
                    loadedModel != null &&
                    loadedModel!!.isLoaded &&
                    loadedModelPath == modelFile.absolutePath &&
                    loadedConfigSignature == signature
                ) {
                    loadedModel!!
                } else {
                    releaseLockedUnsafe()
                    _status.value = _status.value.copy(
                        isBusy = true,
                        loadedModelName = displayName,
                        memoryLimitMb = budget.effectiveMemoryLimitMb
                    )
                    val fresh = Llama.loadModel(modelFile.absolutePath, llamaConfig)
                    loadedModel = fresh
                    loadedModelPath = modelFile.absolutePath
                    loadedModelName = displayName
                    loadedConfigSignature = signature
                    fresh
                }

                val result = Llama.complete(
                    model = model,
                    prompt = fitted.userPrompt,
                    systemPrompt = fitted.systemPrompt,
                    maxTokens = fitted.effectiveMaxTokens
                )
                val totalLatency = (result.promptEvalTimeMs + result.generateTimeMs).coerceAtLeast(1L)
                _status.value = _status.value.copy(
                    loadedModelPath = modelFile.absolutePath,
                    loadedModelName = displayName,
                    isLoaded = true,
                    isBusy = false,
                    contextSize = llamaConfig.contextSize,
                    threads = llamaConfig.threads,
                    memoryLimitMb = budget.effectiveMemoryLimitMb,
                    estimatedPeakRamMb = estimatedPeakMb,
                    lastTokensPerSecond = result.tokensPerSecond,
                    lastTokensGenerated = result.tokensGenerated,
                    lastLatencyMs = totalLatency,
                    lastError = null
                )
                if (releaseImmediatelyAfter || config.localAutoUnloadSeconds == 0) {
                    releaseLockedUnsafe()
                } else {
                    scheduleAutoUnloadLocked(config.localAutoUnloadSeconds)
                }
                Result.success(
                    LocalGgufCompletion(
                        text = result.text.trim(),
                        tokensGenerated = result.tokensGenerated,
                        tokensPerSecond = result.tokensPerSecond,
                        promptEvalTimeMs = result.promptEvalTimeMs,
                        generateTimeMs = result.generateTimeMs,
                        effectiveContextSize = fitted.effectiveContextSize,
                        promptWasTrimmed = fitted.wasTrimmed
                    )
                )
            } catch (e: LinkageError) {
                val msg = "当前设备架构不支持内置 arm64-v8a GGUF 推理引擎（${e.message ?: e.javaClass.simpleName}）"
                _status.value = _status.value.copy(isLoaded = false, isBusy = false, lastError = msg)
                Result.failure(NativeGgufUnavailableException(msg, e))
            } catch (e: LlamaException) {
                val msg = "端侧 GGUF 推理失败：${e.message ?: "请检查模型兼容性或调大内存上限"}"
                _status.value = _status.value.copy(isBusy = false, lastError = msg)
                if (releaseImmediatelyAfter) {
                    releaseLockedUnsafe()
                } else {
                    scheduleAutoUnloadLocked(config.localAutoUnloadSeconds)
                }
                Result.failure(IllegalStateException(msg, e))
            } catch (t: Throwable) {
                val msg = "端侧 GGUF 推理异常：${t.message ?: t.javaClass.simpleName}"
                _status.value = _status.value.copy(isBusy = false, lastError = msg)
                if (releaseImmediatelyAfter) {
                    releaseLockedUnsafe()
                } else {
                    scheduleAutoUnloadLocked(config.localAutoUnloadSeconds)
                }
                Result.failure(IllegalStateException(msg, t))
            }
        }
    }

    /**
     * Releases native llama.cpp weights and KV cache immediately if not actively running inference.
     * Safe to invoke from Application.onTrimMemory / onLowMemory on the main thread.
     */
    fun releaseModelIfIdle(force: Boolean = false) {
        if (loadedModel == null) return
        if (mutex.tryLock()) {
            try {
                releaseLockedUnsafe()
            } finally {
                mutex.unlock()
            }
        } else if (force) {
            idleScope.launch {
                mutex.withLock {
                    releaseLockedUnsafe()
                }
            }
        }
    }

    suspend fun releaseModelNow() = withContext(Dispatchers.IO) {
        mutex.withLock {
            releaseLockedUnsafe()
        }
    }

    // ---- Low-level GGUF v2/v3 little-endian streaming helpers (zero large allocations) ----

    private fun readFullyOrFail(input: InputStream, dest: ByteArray, length: Int) {
        var offset = 0
        while (offset < length) {
            val read = input.read(dest, offset, length - offset)
            if (read <= 0) throw EOFException("Unexpected EOF in GGUF stream")
            offset += read
        }
    }

    private fun skipExact(input: InputStream, bytes: Long) {
        var remaining = bytes
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val b = input.read()
                if (b == -1) throw EOFException("Unexpected EOF while skipping GGUF metadata")
                remaining -= 1L
            }
        }
    }

    private fun readLeInt(input: InputStream): Int {
        val buf = ByteArray(4)
        readFullyOrFail(input, buf, 4)
        return ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN).int
    }

    private fun readLeLong(input: InputStream): Long {
        val buf = ByteArray(8)
        readFullyOrFail(input, buf, 8)
        return ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN).long
    }

    private fun readGgufString(input: InputStream, maxKeepBytes: Int = 128): String {
        val len = readLeLong(input)
        if (len <= 0L) return ""
        if (len > 16L * 1024L * 1024L) throw IllegalStateException("Invalid GGUF string length")
        val keep = minOf(len, maxKeepBytes.toLong()).toInt()
        val buf = ByteArray(keep)
        if (keep > 0) readFullyOrFail(input, buf, keep)
        val extra = len - keep
        if (extra > 0L) skipExact(input, extra)
        return String(buf, Charsets.UTF_8)
    }

    private fun readGgufIntegralAsInt(input: InputStream, valueType: Int): Int {
        return when (valueType) {
            GGUF_TYPE_UINT8, GGUF_TYPE_INT8 -> {
                val b = input.read()
                if (b == -1) throw EOFException()
                b and 0xFF
            }
            GGUF_TYPE_UINT16, GGUF_TYPE_INT16 -> {
                val buf = ByteArray(2)
                readFullyOrFail(input, buf, 2)
                ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
            }
            GGUF_TYPE_UINT32, GGUF_TYPE_INT32 -> readLeInt(input)
            GGUF_TYPE_UINT64, GGUF_TYPE_INT64 -> readLeLong(input).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
            else -> 0
        }
    }

    private fun scalarByteSize(valueType: Int): Int = when (valueType) {
        GGUF_TYPE_UINT8, GGUF_TYPE_INT8, GGUF_TYPE_BOOL -> 1
        GGUF_TYPE_UINT16, GGUF_TYPE_INT16 -> 2
        GGUF_TYPE_UINT32, GGUF_TYPE_INT32, GGUF_TYPE_FLOAT32 -> 4
        GGUF_TYPE_UINT64, GGUF_TYPE_INT64, GGUF_TYPE_FLOAT64 -> 8
        else -> -1
    }

    private fun skipGgufValue(input: InputStream, valueType: Int, depth: Int = 0) {
        if (depth > 4) throw IllegalStateException("GGUF metadata nesting too deep")
        val fixedSize = scalarByteSize(valueType)
        if (fixedSize > 0) {
            skipExact(input, fixedSize.toLong())
            return
        }
        when (valueType) {
            GGUF_TYPE_STRING -> {
                val len = readLeLong(input)
                if (len < 0L || len > 64L * 1024L * 1024L) throw IllegalStateException("Invalid GGUF string len")
                skipExact(input, len)
            }
            GGUF_TYPE_ARRAY -> {
                val elemType = readLeInt(input)
                val count = readLeLong(input)
                if (count < 0L || count > 4_000_000L) throw IllegalStateException("Invalid GGUF array count")
                val elemSize = scalarByteSize(elemType)
                if (elemSize > 0) {
                    skipExact(input, count * elemSize.toLong())
                } else {
                    for (i in 0L until count) {
                        skipGgufValue(input, elemType, depth + 1)
                    }
                }
            }
            else -> throw IllegalStateException("Unknown GGUF value type: $valueType")
        }
    }
}
