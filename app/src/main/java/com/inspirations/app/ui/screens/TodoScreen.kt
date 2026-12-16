package com.inspirations.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.AppData
import com.inspirations.app.data.Priority
import com.inspirations.app.data.TodoItem
import com.inspirations.app.ui.components.GlassCard
import com.inspirations.app.ui.components.ItemActionSheet
import com.inspirations.app.ui.components.MetaPill
import com.inspirations.app.ui.components.ScreenHeader
import com.inspirations.app.ui.components.SectionTitle
import com.inspirations.app.ui.components.SegmentTabs
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.util.Dates
import java.time.LocalDate
import androidx.compose.ui.platform.testTag

@Composable
fun TodoScreen(
    data: AppData,
    listState: LazyListState,
    onEditTodo: (TodoItem) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onToggleTodo: (String) -> Unit,
    onSearch: () -> Unit = {}
) {
    val palette = LocalInspoPalette.current
    val today = remember { Dates.today() }
    val todayIso = remember(today) { Dates.iso(today) }
    var showDone by rememberSaveable { mutableStateOf(false) }
    var actionTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    val actionTarget = actionTargetId?.let { id -> data.todos.firstOrNull { it.id == id } }

    val pending = remember(data.todos, today) {
        data.todos.filter { !it.done }.sortedWith(
            compareBy<TodoItem> { todo ->
                val due = Dates.parse(todo.dueDate)
                when {
                    due == null -> 3
                    due.isBefore(today) -> 0
                    due == today -> 1
                    else -> 2
                }
            }.thenBy { it.priority.ordinal }
                .thenBy { Dates.parse(it.dueDate) ?: LocalDate.MAX }
                .thenByDescending { it.createdAt }
        )
    }
    val done = remember(data.todos) {
        data.todos.filter { it.done }.sortedWith(
            compareByDescending<TodoItem> { it.completedDate ?: "" }.thenByDescending { it.createdAt }
        )
    }
    val todayDone = remember(data.todos, todayIso) {
        data.todos.count { it.done && it.completedDate == todayIso }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("todo-list"),
        state = listState,
        contentPadding = PaddingValues(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "todo-header") {
            ScreenHeader(
                title = "待办",
                subtitle = "今日完成 $todayDone 项",
                onSearch = onSearch
            )
        }

        item(key = "todo-section") {
            SectionTitle(
                title = if (showDone) "已完成 ${done.size}" else "待完成 ${pending.size}",
                modifier = Modifier.padding(horizontal = 20.dp).padding(top = 2.dp),
                trailing = {
                    SegmentTabs(
                        options = listOf("待办", "已完成"),
                        selectedIndex = if (showDone) 1 else 0,
                        onSelect = { showDone = it == 1 },
                        accent = palette.accent
                    )
                }
            )
        }

        if (showDone) {
            items(items = done, key = { "done-${it.id}" }) { todo ->
                TodoCard(
                    todo = todo,
                    today = today,
                    doneStyle = true,
                    onToggle = { onToggleTodo(todo.id) },
                    onClick = { onEditTodo(todo) },
                    onLongClick = { actionTargetId = todo.id },
                    modifier = Modifier.animateItem().padding(horizontal = 20.dp).testTag("todo-card-${todo.id}")
                )
            }
        } else {
            items(items = pending, key = { "pending-${it.id}" }) { todo ->
                TodoCard(
                    todo = todo,
                    today = today,
                    doneStyle = false,
                    onToggle = { onToggleTodo(todo.id) },
                    onClick = { onEditTodo(todo) },
                    onLongClick = { actionTargetId = todo.id },
                    modifier = Modifier.animateItem().padding(horizontal = 20.dp).testTag("todo-card-${todo.id}")
                )
            }
        }
    }

    if (actionTarget != null) {
        ItemActionSheet(
            title = actionTarget.title,
            subtitle = "待办",
            onEdit = { onEditTodo(actionTarget) },
            onDelete = {
                actionTargetId = null
                onDeleteTodo(actionTarget.id)
            },
            onDismiss = { actionTargetId = null }
        )
    }
}

@Composable
private fun TodoCard(
    todo: TodoItem,
    today: LocalDate,
    doneStyle: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    val checkAccent = if (doneStyle) palette.accent else when (todo.priority) {
        Priority.HIGH -> palette.danger
        Priority.MEDIUM -> palette.accent.copy(alpha = 0.8f)
        Priority.LOW -> palette.borderStrong
    }
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (doneStyle) palette.accent else Color.Transparent)
                    .border(1.6.dp, checkAccent, CircleShape)
                    .clickable { onToggle() },
                contentAlignment = Alignment.Center
            ) {
                if (doneStyle) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "标记为未完成",
                        tint = palette.onAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = todo.title,
                    color = if (doneStyle) palette.textSecondary else palette.textPrimary,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (doneStyle) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (todo.note.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = todo.note,
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(9.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (doneStyle) {
                        MetaPill(
                            text = "完成于 ${Dates.shortDate(todo.completedDate)}",
                            accent = palette.accent,
                            icon = Icons.Rounded.CheckCircle
                        )
                    } else {
                        val due = Dates.parse(todo.dueDate)
                        if (due != null) {
                            val overdue = due.isBefore(today)
                            val dueToday = due == today
                            val dueAccent = when {
                                overdue -> palette.danger
                                dueToday -> palette.accent
                                else -> palette.textSecondary
                            }
                            val dueText = buildString {
                                if (overdue) append("已逾期 · ")
                                append(Dates.relativeDay(todo.dueDate, today))
                            }
                            MetaPill(text = dueText, accent = dueAccent, icon = Icons.Rounded.DateRange)
                        }
                        if (todo.priority == Priority.HIGH) {
                            MetaPill(
                                text = "高优先级",
                                accent = palette.danger,
                                icon = Icons.Rounded.Flag
                            )
                        } else if (due == null) {
                            Text(
                                text = todo.priority.label,
                                color = palette.textTertiary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
