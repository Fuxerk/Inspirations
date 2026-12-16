package com.inspirations.app.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * 横向媒体缩略图行：长按某个媒体后左右拖动即可调整顺序，其余时间保持横向滚动与点击。
 */
@Composable
fun ReorderableMediaRow(
    items: List<String>,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    itemSize: Dp = 88.dp,
    spacing: Dp = 8.dp,
    tag: String = "reorderable-media-row",
    content: @Composable (name: String, index: Int, dragging: Boolean) -> Unit
) {
    val pitchPx = with(LocalDensity.current) { (itemSize + spacing).toPx() }
    var draggingName by remember { mutableStateOf<String?>(null) }
    val itemCount by rememberUpdatedState(items.size)
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .horizontalScroll(scrollState)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        items.forEachIndexed { index, name ->
            key(name) {
                val currentOnMove by rememberUpdatedState(onMove)
                var dragIndex by remember(name) { mutableIntStateOf(index) }
                var offsetX by remember(name) { mutableFloatStateOf(0f) }
                val dragging = draggingName == name

                LaunchedEffect(index, dragging) {
                    if (!dragging) dragIndex = index
                }

                Box(
                    modifier = Modifier
                        .size(itemSize)
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer {
                            translationX = if (dragging) offsetX else 0f
                            scaleX = if (dragging) 1.06f else 1f
                            scaleY = if (dragging) 1.06f else 1f
                            alpha = if (dragging) 0.94f else 1f
                        }
                        .testTag("$tag-item-$name")
                        .pointerInput(name) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingName = name
                                    offsetX = 0f
                                },
                                onDragEnd = {
                                    if (draggingName == name) draggingName = null
                                    offsetX = 0f
                                },
                                onDragCancel = {
                                    if (draggingName == name) draggingName = null
                                    offsetX = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    offsetX += dragAmount.x
                                    val threshold = pitchPx * 0.45f
                                    var guard = 0
                                    while (guard < 8) {
                                        guard += 1
                                        val from = dragIndex
                                        if (offsetX > threshold && from < itemCount - 1) {
                                            dragIndex = from + 1
                                            currentOnMove(from, from + 1)
                                            offsetX -= pitchPx
                                        } else if (offsetX < -threshold && from > 0) {
                                            dragIndex = from - 1
                                            currentOnMove(from, from - 1)
                                            offsetX += pitchPx
                                        } else {
                                            break
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    content(name, index, dragging)
                }
            }
        }
    }
}
