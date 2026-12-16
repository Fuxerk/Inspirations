package com.inspirations.app.ui.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.AppData
import com.inspirations.app.data.CounterItem
import com.inspirations.app.ui.components.AppIconTile
import com.inspirations.app.ui.components.CircleIconButton
import com.inspirations.app.ui.components.GlassCard
import com.inspirations.app.ui.components.ItemActionSheet
import com.inspirations.app.ui.components.ProgressBar
import com.inspirations.app.ui.components.ScreenHeader
import com.inspirations.app.ui.components.counterIcon
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.util.Dates
import java.time.LocalDate
import androidx.compose.ui.platform.testTag

@Composable
fun CounterScreen(
    data: AppData,
    listState: LazyListState,
    onEditCounter: (CounterItem) -> Unit,
    onDeleteCounter: (String) -> Unit,
    onIncrement: (String, Int) -> Unit,
    onUndoToday: (String) -> Unit,
    onSearch: () -> Unit = {}
) {
    val palette = LocalInspoPalette.current
    val today = remember { Dates.today() }
    val counters = data.counters
    var actionTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    val actionTarget = actionTargetId?.let { id -> data.counters.firstOrNull { it.id == id } }
    val todayCheckIns = remember(data.counters, today) {
        val iso = Dates.iso(today)
        data.counters.sumOf { counter -> counter.checkIns.count { it.date == iso } }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("counter-list"),
        state = listState,
        contentPadding = PaddingValues(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "counter-header") {
            ScreenHeader(
                title = "计数",
                subtitle = "今日计数 $todayCheckIns 次",
                onSearch = onSearch
            )
        }

        items(items = counters, key = { it.id }) { counter ->
            CounterCard(
                counter = counter,
                today = today,
                onEdit = { onEditCounter(counter) },
                onLongClick = { actionTargetId = counter.id },
                onIncrement = { onIncrement(counter.id, counter.step) },
                onUndoToday = { onUndoToday(counter.id) },
                modifier = Modifier.animateItem().padding(horizontal = 20.dp).testTag("counter-card-${counter.id}")
            )
        }
    }

    if (actionTarget != null) {
        ItemActionSheet(
            title = actionTarget.name,
            subtitle = "计数",
            onEdit = { onEditCounter(actionTarget) },
            onDelete = {
                actionTargetId = null
                onDeleteCounter(actionTarget.id)
            },
            onDismiss = { actionTargetId = null }
        )
    }
}

@Composable
private fun CounterCard(
    counter: CounterItem,
    today: LocalDate,
    onEdit: () -> Unit,
    onLongClick: () -> Unit,
    onIncrement: () -> Unit,
    onUndoToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    val accent = palette.accent(counter.colorKey)
    val total = counter.total
    val animatedTotal by animateIntAsState(
        targetValue = total,
        animationSpec = tween(durationMillis = 380),
        label = "counterTotal"
    )
    val todayIso = Dates.iso(today)
    val todayCheckIns = counter.checkIns.filter { it.date == todayIso }
    val todayAmount = todayCheckIns.sumOf { it.amount }
    val last7 = remember(counter.checkIns, today) {
        (6 downTo 0).map { offset ->
            val iso = Dates.iso(today.minusDays(offset.toLong()))
            counter.checkIns.filter { it.date == iso }.sumOf { it.amount }
        }
    }
    val max7 = last7.maxOrNull() ?: 0

    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(18.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
        onLongClick = onLongClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconTile(
                icon = counterIcon(counter.icon),
                accent = accent,
                size = 44.dp,
                iconSize = 22.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = counter.name,
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = buildString {
                        append("每次 +${counter.step} ${counter.unit}")
                        append(if (todayAmount > 0) " · 今日 +$todayAmount ${counter.unit}" else " · 今日还没有记录")
                    },
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            CircleIconButton(
                icon = Icons.Rounded.Tune,
                contentDescription = "编辑计数",
                onClick = onEdit,
                size = 36.dp,
                iconSize = 17.dp,
                background = palette.inset,
                border = palette.border,
                tint = palette.textSecondary
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = animatedTotal.toString(),
                color = palette.textPrimary,
                fontSize = 40.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.2).sp
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = counter.unit,
                color = accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 7.dp)
            )
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Row(
                    modifier = Modifier.height(30.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    last7.forEachIndexed { index, value ->
                        val fraction = if (max7 > 0) value.toFloat() / max7.toFloat() else 0f
                        val barHeight = (4f + 26f * fraction).dp
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(barHeight)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        index == 6 -> accent
                                        value > 0 -> accent.copy(alpha = 0.42f)
                                        else -> accent.copy(alpha = 0.15f)
                                    }
                                )
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "近 7 天",
                    color = palette.textTertiary,
                    fontSize = 10.sp
                )
            }
        }

        val goal = counter.goal
        if (goal != null && goal > 0) {
            Spacer(Modifier.height(15.dp))
            val progress = total.toFloat() / goal.toFloat()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "目标 $goal ${counter.unit}",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (total >= goal) "已达成" else "${(progress * 100).toInt().coerceIn(0, 100)}%",
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(7.dp))
            ProgressBar(progress = progress, accent = accent, height = 6.dp)
        }

        Spacer(Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onIncrement,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = CircleShape,
                color = accent.copy(alpha = if (palette.dark) 0.17f else 0.12f),
                contentColor = accent,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "加 ${counter.step} ${counter.unit}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            CircleIconButton(
                icon = Icons.Rounded.Undo,
                contentDescription = "撤销今天最后一次",
                onClick = onUndoToday,
                enabled = todayCheckIns.isNotEmpty(),
                size = 46.dp,
                iconSize = 19.dp,
                background = palette.inset,
                border = palette.border,
                tint = if (todayCheckIns.isNotEmpty()) palette.textSecondary else palette.textTertiary.copy(alpha = 0.45f)
            )
        }
    }
}
