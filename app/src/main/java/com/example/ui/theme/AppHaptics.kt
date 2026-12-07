package com.example.ui.theme

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.example.model.AppearanceSettings
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class AppHapticAction(val label: String) {
    CLICK("点击按钮"),
    TOGGLE("开关切换"),
    LONG_PRESS("长按触发"),
    DRAG_REORDER("拖动排序与归属"),
    DESTRUCTIVE("删除 / 危险操作"),
    GESTURE("滑动手势")
}

class AppHapticsController(
    private val view: View,
    private val context: Context,
    private val settings: AppearanceSettings
) {
    @Volatile
    private var lastTriggerUptimeMs: Long = 0L

    fun perform(action: AppHapticAction, forcePreview: Boolean = false) {
        if (!forcePreview) {
            if (!settings.hapticEnabled) return
            val actionAllowed = when (action) {
                AppHapticAction.CLICK -> settings.hapticOnClick
                AppHapticAction.TOGGLE -> settings.hapticOnToggle
                AppHapticAction.LONG_PRESS -> settings.hapticOnLongPress
                AppHapticAction.DRAG_REORDER -> settings.hapticOnDragReorder
                AppHapticAction.DESTRUCTIVE -> settings.hapticOnDestructive
                AppHapticAction.GESTURE -> settings.hapticOnGesture
            }
            if (!actionAllowed) return
            val now = SystemClock.uptimeMillis()
            if (now - lastTriggerUptimeMs in 0L..32L) return
            lastTriggerUptimeMs = now
        }

        if (settings.hapticFollowSystem) {
            val handled = performSystemFeedback(action)
            if (!handled) {
                performCustomVibration(action, 0.45f)
            }
        } else {
            performCustomVibration(action, settings.hapticIntensity.coerceIn(0.15f, 1.0f))
        }
    }

    private fun performSystemFeedback(action: AppHapticAction): Boolean {
        val constant = when (action) {
            AppHapticAction.CLICK -> HapticFeedbackConstants.CONTEXT_CLICK
            AppHapticAction.TOGGLE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.TOGGLE_ON
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            AppHapticAction.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
            AppHapticAction.DRAG_REORDER -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            AppHapticAction.DESTRUCTIVE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            AppHapticAction.GESTURE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.GESTURE_START
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
        }
        return runCatching {
            if (!view.isHapticFeedbackEnabled) {
                view.isHapticFeedbackEnabled = true
            }
            view.performHapticFeedback(constant)
        }.getOrDefault(false)
    }

    private fun performCustomVibration(action: AppHapticAction, intensity: Float) {
        val vibrator = resolveVibrator() ?: run {
            performSystemFeedback(action)
            return
        }
        val (baseDurationMs, weight) = when (action) {
            AppHapticAction.CLICK -> 12L to 0.72f
            AppHapticAction.TOGGLE -> 16L to 0.80f
            AppHapticAction.LONG_PRESS -> 28L to 0.95f
            AppHapticAction.DRAG_REORDER -> 14L to 0.82f
            AppHapticAction.DESTRUCTIVE -> 36L to 1.0f
            AppHapticAction.GESTURE -> 15L to 0.76f
        }
        val durationMs = (baseDurationMs * (0.65f + 0.55f * intensity)).roundToInt().coerceIn(8, 65).toLong()
        val amplitude = (255f * intensity * weight).roundToInt().coerceIn(24, 255)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vibrator.hasAmplitudeControl()) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }.onFailure {
            performSystemFeedback(action)
        }
    }

    private fun resolveVibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()?.takeIf { runCatching { it.hasVibrator() }.getOrDefault(false) }
}

object AppHaptics {
    @Volatile
    private var activeController: AppHapticsController? = null

    fun attach(controller: AppHapticsController) {
        activeController = controller
    }

    fun detach(controller: AppHapticsController) {
        if (activeController === controller) {
            activeController = null
        }
    }

    fun perform(action: AppHapticAction) {
        activeController?.perform(action)
    }

    fun click() = perform(AppHapticAction.CLICK)
    fun toggle() = perform(AppHapticAction.TOGGLE)
    fun longPress() = perform(AppHapticAction.LONG_PRESS)
    fun dragReorder() = perform(AppHapticAction.DRAG_REORDER)
    fun destructive() = perform(AppHapticAction.DESTRUCTIVE)
    fun gesture() = perform(AppHapticAction.GESTURE)

    inline fun wrapClick(
        action: AppHapticAction = AppHapticAction.CLICK,
        crossinline block: () -> Unit
    ): () -> Unit = {
        perform(action)
        block()
    }
}

class AppHapticFeedbackBridge(
    private val controller: AppHapticsController
) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        val action = when (hapticFeedbackType) {
            HapticFeedbackType.LongPress -> AppHapticAction.LONG_PRESS
            HapticFeedbackType.TextHandleMove -> AppHapticAction.GESTURE
            else -> AppHapticAction.CLICK
        }
        controller.perform(action)
    }
}

class AppHapticIndicationNodeFactory(
    private val delegate: IndicationNodeFactory
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode {
        val delegateNode = delegate.create(interactionSource)
        return HapticDelegatingNode(interactionSource, delegateNode)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AppHapticIndicationNodeFactory) return false
        return delegate == other.delegate
    }

    override fun hashCode(): Int = delegate.hashCode()

    private class HapticDelegatingNode(
        private val interactionSource: InteractionSource,
        delegateNode: DelegatableNode
    ) : DelegatingNode() {
        init {
            delegate(delegateNode)
        }

        override fun onAttach() {
            coroutineScope.launch {
                interactionSource.interactions.collect { interaction ->
                    if (interaction is PressInteraction.Release) {
                        AppHaptics.click()
                    }
                }
            }
        }
    }
}

val LocalAppHaptics = staticCompositionLocalOf<AppHapticsController?> { null }

@Composable
fun rememberAppHaptics(appearance: AppearanceSettings): AppHapticsController {
    val view = LocalView.current
    val context = LocalContext.current
    return remember(view, context, appearance) {
        AppHapticsController(view = view, context = context, settings = appearance)
    }
}
