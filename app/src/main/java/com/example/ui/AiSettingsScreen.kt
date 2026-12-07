package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import com.example.ui.theme.AppIcons
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiUnderstandingManager
import com.example.data.LocalModelCatalog
import com.example.model.AiConfig
import com.example.model.AiProviderMode
import com.example.model.CategoryCatalog
import com.example.model.ChannelCatalog
import com.example.model.FeatureTipsCatalog
import com.example.ui.components.FeatureTipBanner
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeJade
import com.example.viewmodel.AiModelDownloadState
import com.example.viewmodel.LedgerViewModel
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiSettingsScreen(
    viewModel: LedgerViewModel,
    onShowMessage: (String) -> Unit,
    onOpenTuningAndTest: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val aiConfig by viewModel.aiConfigState.collectAsStateWithLifecycle()
    val downloadState by viewModel.aiModelDownloadState.collectAsStateWithLifecycle()
    val customModels by viewModel.customModelsState.collectAsStateWithLifecycle()
    val runtimeStatus by viewModel.localLlmRuntimeStatus.collectAsStateWithLifecycle()
    val rulesState by viewModel.rulesState.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val appearance by viewModel.appearanceState.collectAsStateWithLifecycle()
    val aiManager = remember { AiUnderstandingManager() }
    val allRules = (rulesState as? UiState.Success)?.data ?: emptyList()
    val activeCategories = remember(settings) { CategoryCatalog.allActiveCategories(settings) }
    val activeChannels = remember(settings) { ChannelCatalog.activeChannels(settings) }
    val defaultSystemPrompt = remember(
        activeCategories,
        activeChannels,
        settings.billFieldsConfig,
        settings.categoryParentMap,
        settings.channelParentMap
    ) {
        AiUnderstandingManager.buildDefaultSystemPrompt(
            categories = activeCategories,
            channels = activeChannels,
            billFieldsConfig = settings.billFieldsConfig,
            categoryParentMap = settings.categoryParentMap,
            channelParentMap = settings.channelParentMap
        )
    }

    LaunchedEffect(Unit) {
        viewModel.refreshCustomModels(context)
    }

    val importWeightLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importLocalAiWeight(context, uri)
        }
    }

    var selectedMode by remember(aiConfig.providerMode) { mutableStateOf(aiConfig.providerMode) }
    var selectedLocalModelId by remember(aiConfig.localModelId) { mutableStateOf(aiConfig.localModelId) }
    var selectedMirror by remember(aiConfig.localModelMirror) { mutableStateOf(aiConfig.localModelMirror) }
    var apiUrlInput by remember(aiConfig.apiBaseUrl) { mutableStateOf(aiConfig.apiBaseUrl) }
    var apiKeyInput by remember(aiConfig.apiKey) { mutableStateOf(aiConfig.apiKey) }
    var apiModelInput by remember(aiConfig.apiModelName) { mutableStateOf(aiConfig.apiModelName) }
    var fallbackOnly by remember(aiConfig.useAiAsFallbackOnly) { mutableStateOf(aiConfig.useAiAsFallbackOnly) }
    val sanitizedStoredPrompt = remember(aiConfig.customSystemPrompt, defaultSystemPrompt) {
        val cleaned = AiUnderstandingManager.sanitizeStoredCustomPrompt(
            raw = aiConfig.customSystemPrompt,
            activeCategories = activeCategories,
            activeChannels = activeChannels,
            billFieldsConfig = settings.billFieldsConfig,
            categoryParentMap = settings.categoryParentMap,
            channelParentMap = settings.channelParentMap
        )
        if (cleaned == defaultSystemPrompt) "" else cleaned
    }
    var promptEditorInput by remember(sanitizedStoredPrompt, defaultSystemPrompt) {
        mutableStateOf(sanitizedStoredPrompt.ifBlank { defaultSystemPrompt })
    }
    var selectedPromptRuleIds by remember(aiConfig.selectedPromptRuleIds) {
        mutableStateOf(aiConfig.selectedPromptRuleIds)
    }
    var showPromptPreview by remember { mutableStateOf(false) }
    var rulesReferenceExpanded by rememberSaveable { mutableStateOf(false) }
    var showApiKey by remember { mutableStateOf(false) }

    fun normalizedCustomPromptValue(raw: String): String {
        val cleaned = AiUnderstandingManager.sanitizeStoredCustomPrompt(
            raw = raw,
            activeCategories = activeCategories,
            activeChannels = activeChannels,
            billFieldsConfig = settings.billFieldsConfig,
            categoryParentMap = settings.categoryParentMap,
            channelParentMap = settings.channelParentMap
        )
        return if (cleaned == defaultSystemPrompt) "" else cleaned
    }

    fun formatModelBytes(bytes: Long): String = when {
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "${bytes / 1024L} KB"
        else -> "$bytes B"
    }

    fun currentEditedConfig(): AiConfig = aiConfig.copy(
        providerMode = selectedMode,
        localModelId = selectedLocalModelId,
        localModelMirror = selectedMirror,
        apiBaseUrl = apiUrlInput.trim(),
        apiKey = apiKeyInput.trim(),
        apiModelName = apiModelInput.trim(),
        useAiAsFallbackOnly = fallbackOnly,
        customSystemPrompt = normalizedCustomPromptValue(promptEditorInput),
        selectedPromptRuleIds = selectedPromptRuleIds
    )

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val sectionKeysInOrder = remember(selectedMode) {
        buildList {
            add("ai_mode_card")
            if (selectedMode == AiProviderMode.LOCAL_SMALL_MODEL) add("local_model_card")
            if (selectedMode == AiProviderMode.ONLINE_API) add("online_api_card")
            if (selectedMode != AiProviderMode.DISABLED) {
                add("ai_prompt_card")
            }
            add("ai_tuning_entry_card")
        }
    }
    SettingsAutoScrollEffect(
        listState = listState,
        route = ROUTE_SETTINGS_AI,
        sectionKeysInOrder = sectionKeysInOrder
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Mode Switcher Card
            item(key = "ai_mode_card") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSearchArrivalBanner(
                        route = ROUTE_SETTINGS_AI,
                        onDismiss = { viewModel.clearSettingsHighlight() }
                    )
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsHighlightSection(ROUTE_SETTINGS_AI, "ai_mode_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(AppIcons.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = settingsHighlightedText("AI理解模式", ROUTE_SETTINGS_AI),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = settingsHighlightedText(selectedMode.description, ROUTE_SETTINGS_AI),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FeatureTipBanner(
                                tipId = FeatureTipsCatalog.AI_AMOUNT_GUARD,
                                text = "AI 自动过滤无金额单位的普通数字（如验证码、10086 等）；误识别账单可标记为「非账单」并支持撤回。",
                                appearance = appearance,
                                onDismiss = { viewModel.dismissFeatureTip(it) }
                            )

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AiProviderMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = selectedMode == mode,
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        selectedMode = mode
                                        viewModel.saveAiConfig(currentEditedConfig().copy(providerMode = mode))
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = AiProviderMode.entries.size
                                    ),
                                    modifier = Modifier.testTag("ai_mode_${mode.name}")
                                ) {
                                    Text(mode.label, maxLines = 1)
                                }
                            }
                        }

                        if (selectedMode != AiProviderMode.DISABLED) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "仅在规则无法确定时触发 AI（推荐）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = fallbackOnly,
                                    onCheckedChange = { checked ->
                                        com.example.ui.theme.AppHaptics.toggle()
                                        fallbackOnly = checked
                                        viewModel.saveAiConfig(currentEditedConfig().copy(useAiAsFallbackOnly = checked))
                                    },
                                    modifier = Modifier.testTag("ai_fallback_switch")
                                )
                            }
                            FeatureTipBanner(
                                tipId = FeatureTipsCatalog.AI_FALLBACK_STRATEGY,
                                text = "关闭后将优先调用 AI 对所有动账通知进行深度语义与分类提取。",
                                appearance = appearance,
                                onDismiss = { viewModel.dismissFeatureTip(it) }
                            )
                        }
                    }
                    }
                }
            }

            // 2. Local Small Model On-Demand Download Card
            if (selectedMode == AiProviderMode.LOCAL_SMALL_MODEL) {
                item(key = "local_model_card") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("本地端侧大模型与开源小模型（按需下载）", style = MaterialTheme.typography.titleMedium)
                            FeatureTipBanner(
                                tipId = FeatureTipsCatalog.AI_LOCAL_MODEL_INTRO,
                                text = "内置轻量词表模型与 ≤350MB 端侧 GGUF 大模型（如 LiquidAI LFM2.5-350M Q4_K_M），按需下载后纯离线运行（零额外可执行代码加载，合规安全）。",
                                appearance = appearance,
                                onDismiss = { viewModel.dismissFeatureTip(it) }
                            )

                            Text("模型下载源", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "https://hf-mirror.com" to "HF-Mirror 国内加速",
                                    "https://huggingface.co" to "HuggingFace 官方源"
                                ).forEach { (url, label) ->
                                    FilterChip(
                                        selected = selectedMirror == url,
                                        onClick = {
                                            com.example.ui.theme.AppHaptics.click()
                                            selectedMirror = url
                                            viewModel.saveAiConfig(currentEditedConfig().copy(localModelMirror = url))
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            when (val dState = downloadState) {
                                is AiModelDownloadState.Downloading -> {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(dState.statusText, style = MaterialTheme.typography.bodySmall)
                                            LinearProgressIndicator(
                                                progress = { dState.progress },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                                is AiModelDownloadState.Success -> {
                                    Text(dState.message, color = IncomeJade, style = MaterialTheme.typography.bodySmall)
                                }
                                is AiModelDownloadState.Error -> {
                                    Text(dState.message, color = ExpenseCoral, style = MaterialTheme.typography.bodySmall)
                                }
                                is AiModelDownloadState.Idle -> Unit
                            }

                            fun openUrlInBrowser(url: String) {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching {
                                    context.startActivity(intent)
                                }.onFailure { err ->
                                    onShowMessage("无法打开浏览器：${err.message ?: "请检查系统浏览器"}")
                                }
                            }

                            OutlinedButton(
                                enabled = downloadState !is AiModelDownloadState.Downloading,
                                onClick = { com.example.ui.theme.AppHaptics.click();  importWeightLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("import_custom_model_weight_button")
                            ) {
                                Icon(AppIcons.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("从本地导入模型权重 / 词表 (.gguf / .onnx / .tflite / .json)")
                            }

                            OutlinedButton(
                                onClick = { com.example.ui.theme.AppHaptics.click();  openUrlInBrowser(LocalModelCatalog.weightsBrowserPortalUrl(selectedMirror)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_weights_website_button")
                            ) {
                                Icon(AppIcons.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("打开浏览器查找/下载模型权重 (${if (selectedMirror.contains("hf-mirror")) "HF-Mirror" else "HuggingFace"})")
                            }

                            if (customModels.isNotEmpty()) {
                                HorizontalDivider()
                                Text("已导入的自定义本地权重 (${customModels.size})", style = MaterialTheme.typography.labelLarge)
                                customModels.forEach { custom ->
                                    val isSelected = selectedLocalModelId == custom.id
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(custom.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                    val vocabText = if (custom.vocabTokenCount > 0) " · 词元 ${custom.vocabTokenCount}" else ""
                                                    Text(
                                                        text = "${custom.formatLabel} · ${custom.fileName} (${formatModelBytes(custom.sizeBytes)}$vocabText)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "已导入",
                                                    tint = IncomeJade
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        com.example.ui.theme.AppHaptics.click()
                                                        selectedLocalModelId = custom.id
                                                        viewModel.saveAiConfig(
                                                            currentEditedConfig().copy(
                                                                providerMode = AiProviderMode.LOCAL_SMALL_MODEL,
                                                                localModelId = custom.id
                                                            )
                                                        )
                                                        onShowMessage("已启用自导入模型：${custom.displayName}")
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("select_custom_model_${custom.id}")
                                                ) {
                                                    Text(if (isSelected) "当前已启用" else "切换使用")
                                                }
                                                OutlinedButton(
                                                    onClick = { com.example.ui.theme.AppHaptics.click();  viewModel.deleteCustomImportedModel(context, custom.id) },
                                                    modifier = Modifier.testTag("delete_custom_model_${custom.id}")
                                                ) {
                                                    Icon(AppIcons.DeleteOutline, contentDescription = "移除自定义模型", modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("移除")
                                                }
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider()
                            }

                            Text("内置推荐端侧与轻量模型（${LocalModelCatalog.presets.size} 档由轻到强）", style = MaterialTheme.typography.labelLarge)

                            LocalModelCatalog.presets.forEach { preset ->
                                val status = remember(preset.id, downloadState, selectedLocalModelId, customModels) {
                                    aiManager.getInstallStatus(context, preset.id)
                                }
                                val isSelected = selectedLocalModelId == preset.id
                                val isDownloadingThis = downloadState is AiModelDownloadState.Downloading &&
                                    (downloadState as AiModelDownloadState.Downloading).modelId == preset.id
                                val presetRepoUrl = LocalModelCatalog.modelRepoUrl(selectedMirror, preset.repoId)

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(preset.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    text = "${preset.repoId} · ${preset.license} · ${preset.sizeHint}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (status.installed) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "已下载",
                                                    tint = IncomeJade
                                                )
                                            }
                                        }
                                        Text(
                                            text = preset.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (status.isGgufModel && status.installed) {
                                            Text(
                                                text = "GGUF v${status.ggufVersion} 已校验通过（${status.ggufTensorCount} 张量）· 端侧 llama.cpp 推理引擎就绪",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = IncomeJade
                                            )
                                        } else if (status.validationError.isNotBlank()) {
                                            Text(
                                                text = "权重校验异常：${status.validationError}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ExpenseCoral
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!status.installed) {
                                                Button(
                                                    enabled = downloadState !is AiModelDownloadState.Downloading,
                                                    onClick = {
                                                        com.example.ui.theme.AppHaptics.click()
                                                        selectedLocalModelId = preset.id
                                                        viewModel.downloadLocalAiModel(context, preset.id, selectedMirror)
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("download_model_${preset.id}")
                                                ) {
                                                    Icon(AppIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(if (isDownloadingThis) "下载中..." else "按需下载模型")
                                                }
                                            } else {
                                                val sizeLabel = formatModelBytes(status.totalBytes)
                                                Button(
                                                    onClick = {
                                                        com.example.ui.theme.AppHaptics.click()
                                                        selectedLocalModelId = preset.id
                                                        viewModel.saveAiConfig(
                                                            currentEditedConfig().copy(
                                                                providerMode = AiProviderMode.LOCAL_SMALL_MODEL,
                                                                localModelId = preset.id
                                                            )
                                                        )
                                                        onShowMessage("已启用本地模型：${preset.name}")
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(if (isSelected) "当前已启用 ($sizeLabel)" else "切换使用 ($sizeLabel)")
                                                }
                                                OutlinedButton(
                                                    enabled = downloadState !is AiModelDownloadState.Downloading,
                                                    onClick = { com.example.ui.theme.AppHaptics.click();  viewModel.deleteLocalAiModel(context, preset.id) }
                                                ) {
                                                    Icon(AppIcons.DeleteOutline, contentDescription = "删除本地模型", modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("清理")
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { com.example.ui.theme.AppHaptics.click();  openUrlInBrowser(presetRepoUrl) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("open_model_site_${preset.id}")
                                            ) {
                                                Icon(AppIcons.OpenInNew, contentDescription = "浏览器打开权重下载页", modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("网页下载")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Online OpenAI-Compatible API Card
            if (selectedMode == AiProviderMode.ONLINE_API) {
                item(key = "online_api_card") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("在线 AI API 配置（OpenAI 兼容格式）", style = MaterialTheme.typography.titleMedium)
                            com.example.ui.components.DismissibleHintBanner(
                                tipId = com.example.model.FeatureTipsCatalog.AI_ONLINE_API_HINT,
                                text = "支持填入任意 OpenAI 兼容接口（DeepSeek、硅基流动、通义千问、OpenAI 或自建 Ollama/vLLM 网关），密钥仅保存在本地。"
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        apiUrlInput = "https://api.deepseek.com/v1/chat/completions"
                                        apiModelInput = "deepseek-chat"
                                    },
                                    label = { Text("DeepSeek") }
                                )
                                AssistChip(
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        apiUrlInput = "https://api.siliconflow.cn/v1/chat/completions"
                                        apiModelInput = "Qwen/Qwen2.5-7B-Instruct"
                                    },
                                    label = { Text("硅基流动") }
                                )
                                AssistChip(
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        apiUrlInput = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions"
                                        apiModelInput = "qwen-turbo"
                                    },
                                    label = { Text("通义千问") }
                                )
                                AssistChip(
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        apiUrlInput = "https://api.openai.com/v1/chat/completions"
                                        apiModelInput = "gpt-4o-mini"
                                    },
                                    label = { Text("OpenAI") }
                                )
                            }

                            OutlinedTextField(
                                value = apiUrlInput,
                                onValueChange = { apiUrlInput = it },
                                label = { Text("API 地址 (Base URL 或完整 /chat/completions)") },
                                placeholder = { Text("https://api.deepseek.com/v1/chat/completions") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_api_url_input")
                            )

                            OutlinedTextField(
                                value = apiKeyInput,
                                onValueChange = { apiKeyInput = it },
                                label = { Text("API Key") },
                                placeholder = { Text("sk-...") },
                                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { com.example.ui.theme.AppHaptics.click();  showApiKey = !showApiKey }) {
                                        Icon(
                                            imageVector = if (showApiKey) AppIcons.VisibilityOff else AppIcons.Visibility,
                                            contentDescription = if (showApiKey) "隐藏密钥" else "显示密钥"
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_api_key_input")
                            )

                            OutlinedTextField(
                                value = apiModelInput,
                                onValueChange = { apiModelInput = it },
                                label = { Text("模型名称 (Model ID)") },
                                placeholder = { Text("例如：deepseek-chat / qwen-turbo") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_api_model_input")
                            )

                            Button(
                                onClick = {
                                    com.example.ui.theme.AppHaptics.click()
                                    viewModel.saveAiConfig(currentEditedConfig())
                                    onShowMessage("已保存在线 AI 接口配置")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("ai_save_config_button")
                            ) {
                                Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("保存 API 配置")
                            }
                        }
                    }
                }
            }

            // 3.5 Prompt Customization & Rules Reference Card
            if (selectedMode != AiProviderMode.DISABLED) {
                item(key = "ai_prompt_card") {
                    val editedConfig = currentEditedConfig()
                    val selectedRuleObjects = AiUnderstandingManager.resolveSelectedRules(editedConfig, allRules)
                    val effectivePromptPreview = AiUnderstandingManager.buildEffectiveSystemPrompt(
                        config = editedConfig,
                        selectedRules = selectedRuleObjects,
                        activeCategories = activeCategories
                    )
                    val isUsingCustomPrompt = normalizedCustomPromptValue(promptEditorInput).isNotEmpty()

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsHighlightSection(ROUTE_SETTINGS_AI, "ai_prompt_card")
                            .testTag("ai_prompt_settings_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = settingsHighlightedText("提示词与规则参考", ROUTE_SETTINGS_AI),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (isUsingCustomPrompt) {
                                            "当前使用自定义提示词 · 已选 ${selectedRuleObjects.size} 条规则作为参考"
                                        } else {
                                            "当前使用内置预设提示词 · 已选 ${selectedRuleObjects.size} 条规则作为参考"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        promptEditorInput = defaultSystemPrompt
                                        viewModel.saveAiConfig(currentEditedConfig().copy(customSystemPrompt = ""))
                                        onShowMessage("已重置为最新默认预设提示词（已同步当前分类与本人转账不计收支规则）")
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ai_reset_prompt_button")
                                ) {
                                    Icon(AppIcons.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("重置预设")
                                }
                            }

                            OutlinedTextField(
                                value = promptEditorInput,
                                onValueChange = { promptEditorInput = it.take(4000) },
                                label = { Text("系统提示词（System Prompt）") },
                                minLines = 5,
                                maxLines = 10,
                                textStyle = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_prompt_editor_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        com.example.ui.theme.AppHaptics.click()
                                        viewModel.saveAiConfig(currentEditedConfig())
                                        onShowMessage("已保存提示词与规则参考配置")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("ai_save_prompt_button")
                                ) {
                                    Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("保存提示词")
                                }
                                OutlinedButton(
                                    onClick = { com.example.ui.theme.AppHaptics.click();  showPromptPreview = !showPromptPreview },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ai_toggle_prompt_preview_button")
                                ) {
                                    Text(if (showPromptPreview) "收起预览" else "查看最终提示词")
                                }
                            }

                            HorizontalDivider()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { rulesReferenceExpanded = !rulesReferenceExpanded }
                                    .padding(vertical = 6.dp)
                                    .testTag("ai_prompt_rules_collapse_header"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("选择识别规则作为 AI 提示词参考", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = "已选 ${selectedPromptRuleIds.size} / ${allRules.size} 条 · 点击${if (rulesReferenceExpanded) "收起" else "展开"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (rulesReferenceExpanded) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = if (rulesReferenceExpanded) "收起参考规则" else "展开参考规则",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = rulesReferenceExpanded) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (allRules.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            AssistChip(
                                                onClick = {
                                                    com.example.ui.theme.AppHaptics.click()
                                                    selectedPromptRuleIds = if (selectedPromptRuleIds.size >= allRules.size) {
                                                        emptyList()
                                                    } else {
                                                        allRules.map { it.id }
                                                    }
                                                    viewModel.saveAiConfig(
                                                        currentEditedConfig().copy(selectedPromptRuleIds = selectedPromptRuleIds)
                                                    )
                                                },
                                                label = {
                                                    Text(if (selectedPromptRuleIds.size >= allRules.size) "全不选" else "全选")
                                                },
                                                modifier = Modifier.testTag("ai_prompt_rules_select_all")
                                            )
                                            AssistChip(
                                                onClick = {
                                                    com.example.ui.theme.AppHaptics.click()
                                                    val currentSet = selectedPromptRuleIds.toSet()
                                                    selectedPromptRuleIds = allRules
                                                        .map { it.id }
                                                        .filter { it !in currentSet }
                                                    viewModel.saveAiConfig(
                                                        currentEditedConfig().copy(selectedPromptRuleIds = selectedPromptRuleIds)
                                                    )
                                                },
                                                label = { Text("反选") },
                                                modifier = Modifier.testTag("ai_prompt_rules_invert")
                                            )
                                        }
                                    }

                                    if (allRules.isEmpty()) {
                                        Text(
                                            text = "暂无自定义或内置识别规则，前往「识别规则」添加后即可在此勾选。",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            allRules.forEach { rule ->
                                                val isChecked = rule.id in selectedPromptRuleIds
                                                val ruleLabel = buildString {
                                                    append(rule.name.ifBlank { rule.channelName.ifBlank { "规则" } })
                                                    if (rule.isIgnoreRule) append("(忽略)")
                                                    else if (rule.defaultCategory.isNotBlank() && rule.defaultCategory != "自动") {
                                                        append("·${rule.defaultCategory}")
                                                    }
                                                }
                                                FilterChip(
                                                    selected = isChecked,
                                                    onClick = {
                                                        com.example.ui.theme.AppHaptics.click()
                                                        selectedPromptRuleIds = if (isChecked) {
                                                            selectedPromptRuleIds - rule.id
                                                        } else {
                                                            selectedPromptRuleIds + rule.id
                                                        }
                                                        viewModel.saveAiConfig(
                                                            currentEditedConfig().copy(selectedPromptRuleIds = selectedPromptRuleIds)
                                                        )
                                                    },
                                                    label = { Text(ruleLabel) },
                                                    modifier = Modifier.testTag("ai_prompt_rule_chip_${rule.id}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (showPromptPreview) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ai_effective_prompt_preview")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "最终发送给模型的完整系统提示词预览",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = effectivePromptPreview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Bottom Sub-Menu Entry: 调参与测试
            item(key = "ai_tuning_entry_card") {
                val unloadDesc = when (aiConfig.localAutoUnloadSeconds) {
                    0 -> "推理后立即释放"
                    -1 -> "内存紧张时释放"
                    else -> "${aiConfig.localAutoUnloadSeconds}s 空闲卸载"
                }
                val memCapDesc = if (aiConfig.localMemoryLimitMb <= 0) "内存自动" else "内存上限 ${aiConfig.localMemoryLimitMb}MB"
                val tuningSummary = buildString {
                    append(String.format(Locale.US, "Temp %.2f · 上下文 %d", aiConfig.temperature, aiConfig.contextSize))
                    if (selectedMode == AiProviderMode.LOCAL_SMALL_MODEL) {
                        append(" · $memCapDesc · $unloadDesc")
                    }
                }
                Card(
                    onClick = {
                        viewModel.saveAiConfig(currentEditedConfig())
                        onOpenTuningAndTest()
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("ai_open_tuning_and_test_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "调参与测试",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (runtimeStatus.isLoaded) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = IncomeJade.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "模型已载入",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IncomeJade,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            com.example.ui.components.DismissibleHintBanner(
                                tipId = com.example.model.FeatureTipsCatalog.AI_TUNING_ENTRY_HINT,
                                text = "大模型参数调节、对话测试、账单解析验证与内存释放"
                            )
                            Text(
                                text = tuningSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "进入调参与测试",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
