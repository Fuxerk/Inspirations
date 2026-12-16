package com.inspirations.app.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.InsertChart
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.ui.theme.Motion
import com.inspirations.app.ui.theme.pressScale
import kotlin.math.roundToInt
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

enum class AppTab(val label: String) {
    DIARY("日记"),
    MEDIA("书影音游"),
    TODO("待办"),
    COUNTER("计数"),
    STATS("统计")
}

fun tabIcon(tab: AppTab): ImageVector = when (tab) {
    AppTab.DIARY -> Icons.Rounded.AutoStories
    AppTab.MEDIA -> Icons.Rounded.MovieFilter
    AppTab.TODO -> Icons.Rounded.CheckCircle
    AppTab.COUNTER -> Icons.Rounded.Numbers
    AppTab.STATS -> Icons.Rounded.InsertChart
}

/**
 * 液态玻璃外观：API 31+ 使用 Backdrop 对底层页面做模糊、增艳与边缘折射；
 * 低版本退回到克制的半透明表面，保持同样的胶囊轮廓。
 */
@Composable
fun Modifier.liquidGlass(
    backdrop: Backdrop,
    strong: Boolean = true
): Modifier {
    val palette = LocalInspoPalette.current
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return this
            .clip(CircleShape)
            .background(palette.glassFallback, CircleShape)
            .border(1.dp, palette.glassBorder, CircleShape)
    }
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { CircleShape },
        effects = {
            vibrancy()
            blur(if (strong) 16.dp.toPx() else 10.dp.toPx())
            if (strong) {
                lens(18.dp.toPx(), 22.dp.toPx())
            }
        },
        highlight = {
            Highlight.Default.copy(alpha = if (palette.dark) 0.30f else 0.55f)
        },
        shadow = {
            if (palette.dark) {
                Shadow(
                    radius = 20.dp,
                    offset = DpOffset(0.dp, 6.dp),
                    color = Color.Black.copy(alpha = 0.42f)
                )
            } else {
                Shadow(
                    radius = 0.dp,
                    offset = DpOffset(0.dp, 0.dp),
                    color = Color.Transparent
                )
            }
        },
        onDrawSurface = { drawRect(palette.glassTint) }
    )
}

private enum class NavAction(val label: String) {
    ADD("新建"),
    SETTINGS("设置")
}

@Composable
fun FloatingNavBar(
    pagerPosition: () -> Float,
    onSelectTab: (AppTab) -> Unit,
    onAction: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    val lastIndex = AppTab.entries.lastIndex
    // 用 rememberUpdatedState 让 BoxWithConstraints 内容始终读取到最新的分页位置
    val positionState = rememberUpdatedState(pagerPosition)
    val selectTabState = rememberUpdatedState(onSelectTab)
    // 指示片逐帧跟随；选中图标与右侧按钮在越过相邻页中点时切换
    val visualIndex by remember {
        derivedStateOf {
            positionState.value().coerceIn(0f, lastIndex.toFloat()).roundToInt().coerceIn(0, lastIndex)
        }
    }
    val visualTab = AppTab.entries[visualIndex]
    val actionMode = if (visualTab == AppTab.STATS) NavAction.SETTINGS else NavAction.ADD
    val actionLabel = actionMode.label
    val indicatorPosition by animateFloatAsState(
        targetValue = pagerPosition().coerceIn(0f, lastIndex.toFloat()),
        animationSpec = Motion.slide(),
        label = "navIndicatorPosition"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("floating-nav")
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(60.dp)
                .liquidGlass(backdrop = backdrop, strong = true)
                .padding(4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val itemWidth = maxWidth / AppTab.entries.size

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((itemWidth.toPx() * indicatorPosition).roundToInt(), 0)
                    }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .testTag("nav-indicator")
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = if (palette.dark) 0.20f else 0.12f))
                    .border(1.dp, palette.accent.copy(alpha = if (palette.dark) 0.34f else 0.22f), CircleShape)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = tab == visualTab
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val iconScale by animateFloatAsState(
                        targetValue = when {
                            pressed -> 0.86f
                            selected -> 1.1f
                            else -> 1f
                        },
                        animationSpec = if (pressed) {
                            tween(durationMillis = Motion.PressInMs, easing = Motion.EaseOut)
                        } else {
                            Motion.settle()
                        },
                        label = "navIconScale"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) palette.accent else palette.textSecondary,
                        animationSpec = tween(durationMillis = Motion.FastMs, easing = Motion.EaseOut),
                        label = "navIconTint"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav-item-${tab.name}")
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                                onClick = { selectTabState.value(tab) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tabIcon(tab),
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                    }
                }
            }
        }

        val actionInteraction = remember { MutableInteractionSource() }
        val actionModifier = Modifier
            .size(60.dp)
            .testTag("nav-action")
            .pressScale(actionInteraction, pressedScale = 0.93f)
            .clip(CircleShape)
            .background(palette.accent)
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            .clip(CircleShape)
            .clickable(
                interactionSource = actionInteraction,
                indication = null,
                role = Role.Button,
                onClick = onAction
            )
            .semantics { contentDescription = actionLabel }
        Box(
            modifier = actionModifier,
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = actionMode,
                transitionSpec = {
                    val enter = tween<Float>(durationMillis = Motion.FastMs, easing = Motion.EaseOut)
                    val exit = tween<Float>(durationMillis = Motion.ExitMs, easing = Motion.EaseOut)
                    (fadeIn(enter) + scaleIn(initialScale = 0.9f, animationSpec = enter)) togetherWith
                        (fadeOut(exit) + scaleOut(targetScale = 0.92f, animationSpec = exit))
                },
                label = "navActionIcon"
            ) { mode ->
                Icon(
                    imageVector = when (mode) {
                        NavAction.ADD -> Icons.Rounded.Add
                        NavAction.SETTINGS -> Icons.Rounded.Settings
                    },
                    contentDescription = null,
                    tint = palette.onAccent,
                    modifier = Modifier.size(if (mode == NavAction.ADD) 26.dp else 23.dp)
                )
            }
        }
    }
}
