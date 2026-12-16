package com.inspirations.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * 动效参数取自 emilkowalski/skills：
 * - 进场 / 按压反馈用强 ease-out，退场比进场更快；
 * - 普通 UI 动效控制在 300ms 内；
 * - 按压缩放 0.93 - 0.97，绝不做 scale(0)。
 */
object Motion {
    val EaseOut: CubicBezierEasing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOut: CubicBezierEasing = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

    const val PressInMs = 110
    const val PressOutMs = 180
    const val FastMs = 180
    const val ExitMs = 130

    /** 通用落位弹簧：临界阻尼，无回弹。 */
    fun <T> settle(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = 420f)

    /** 可拖动指示器：轻微回弹，只在拖拽 / 选择切换这类带方向的交互里使用。 */
    fun <T> slide(): SpringSpec<T> = spring(dampingRatio = 0.86f, stiffness = 480f)
}

@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f,
    enabled: Boolean = true
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val active = pressed && enabled
    val scale by animateFloatAsState(
        targetValue = if (active) pressedScale else 1f,
        animationSpec = tween(
            durationMillis = if (active) Motion.PressInMs else Motion.PressOutMs,
            easing = Motion.EaseOut
        ),
        label = "pressScale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
