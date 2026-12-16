package com.inspirations.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.AppData
import com.inspirations.app.data.TrashBin
import com.inspirations.app.data.TrashEntry
import com.inspirations.app.data.TrashKind
import com.inspirations.app.ui.components.AppIconTile
import com.inspirations.app.ui.components.CircleIconButton
import com.inspirations.app.ui.components.ConfirmDialog
import com.inspirations.app.ui.components.GlassCard
import com.inspirations.app.ui.components.InspoBackground
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.util.Dates

@Composable
fun RecycleBinScreen(
    data: AppData,
    onBack: () -> Unit,
    onRestore: (String) -> Unit,
    onDeleteForever: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onPurgeExpired: () -> Unit = {}
) {
    val palette = LocalInspoPalette.current
    var confirmEmpty by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TrashEntry?>(null) }
    LaunchedEffect(Unit) { onPurgeExpired() }
    val items = remember(data.trash) { data.trash.sortedByDescending { it.deletedAt } }
    val now = System.currentTimeMillis()

    InspoBackground(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("trash-list")
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "trash-header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = Icons.Rounded.KeyboardArrowLeft,
                        contentDescription = "返回",
                        onClick = onBack,
                        size = 46.dp,
                        iconSize = 24.dp
                    )
                    Spacer(Modifier.width(13.dp))
                    Column {
                        Text(
                            text = "回收站",
                            color = palette.textPrimary,
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.7).sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "删除的记录保留 30 天，到期后自动彻底删除",
                            color = palette.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                item(key = "trash-empty") {
                    GlassCard(
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .testTag("trash-empty"),
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppIconTile(
                                icon = Icons.Rounded.DeleteOutline,
                                accent = palette.textSecondary,
                                size = 48.dp,
                                iconSize = 24.dp
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "回收站为空",
                                color = palette.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "删除的日记、待办与计数会暂存在这里，30 天后自动彻底删除。",
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                item(key = "trash-summary") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "共 ${items.size} 项已删除记录",
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = { confirmEmpty = true },
                            modifier = Modifier.testTag("trash-empty-action"),
                            shape = CircleShape,
                            color = palette.danger.copy(alpha = if (palette.dark) 0.12f else 0.08f),
                            contentColor = palette.danger,
                            border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.26f)),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteForever,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "清空回收站",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                items(items = items, key = { it.id }) { entry ->
                    TrashItemCard(
                        entry = entry,
                        now = now,
                        onRestore = { onRestore(entry.id) },
                        onDeleteForever = { pendingDelete = entry },
                        modifier = Modifier
                            .animateItem()
                            .padding(horizontal = 20.dp)
                            .testTag("trash-item-${entry.id}")
                    )
                }
            }
        }
    }

    if (confirmEmpty) {
        ConfirmDialog(
            title = "清空回收站？",
            message = "回收站中的 ${items.size} 项记录将被彻底删除，无法恢复。",
            confirmText = "确认清空",
            onConfirm = {
                confirmEmpty = false
                onEmptyTrash()
            },
            onDismiss = { confirmEmpty = false },
            destructive = true,
            icon = Icons.Rounded.DeleteForever
        )
    }

    pendingDelete?.let { entry ->
        ConfirmDialog(
            title = "彻底删除这项${entry.kind.label}？",
            message = "彻底删除后无法恢复，相关内容将从本机永久移除。",
            confirmText = "确认彻底删除",
            onConfirm = {
                pendingDelete = null
                onDeleteForever(entry.id)
            },
            onDismiss = { pendingDelete = null },
            destructive = true,
            icon = Icons.Rounded.DeleteForever
        )
    }
}

@Composable
private fun TrashItemCard(
    entry: TrashEntry,
    now: Long,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    val remainingDays = TrashBin.remainingDays(entry, now)
    val title = trashTitle(entry)
    val summary = trashSummary(entry)

    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            AppIconTile(
                icon = trashIcon(entry.kind),
                accent = palette.accent,
                size = 40.dp,
                iconSize = 20.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.kind.label,
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent.copy(alpha = if (palette.dark) 0.16f else 0.10f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "剩余 $remainingDays 天",
                        color = palette.textTertiary,
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.height(7.dp))
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        color = palette.textPrimary,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (summary.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = summary,
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (summary.isNotBlank()) {
                    Text(
                        text = summary,
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "删除于 ${Dates.dateTimeLabel(entry.deletedAt)}",
                    color = palette.textTertiary,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TrashActionButton(
                label = "恢复",
                icon = Icons.Rounded.Restore,
                tint = palette.accent,
                background = palette.accent.copy(alpha = if (palette.dark) 0.14f else 0.09f),
                borderColor = palette.accent.copy(alpha = 0.28f),
                onClick = onRestore,
                modifier = Modifier.weight(1f).testTag("trash-restore-${entry.id}")
            )
            TrashActionButton(
                label = "彻底删除",
                icon = Icons.Rounded.DeleteForever,
                tint = palette.danger,
                background = palette.danger.copy(alpha = if (palette.dark) 0.12f else 0.08f),
                borderColor = palette.danger.copy(alpha = 0.26f),
                onClick = onDeleteForever,
                modifier = Modifier.weight(1f).testTag("trash-delete-${entry.id}")
            )
        }
    }
}

@Composable
private fun TrashActionButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    background: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = background,
        contentColor = tint,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

private fun trashIcon(kind: TrashKind): ImageVector = when (kind) {
    TrashKind.DIARY -> Icons.Rounded.AutoStories
    TrashKind.TODO -> Icons.Rounded.CheckCircle
    TrashKind.COUNTER -> Icons.Rounded.Numbers
}

private fun trashTitle(entry: TrashEntry): String = when (entry.kind) {
    TrashKind.DIARY -> entry.diary?.title?.trim().orEmpty()
    TrashKind.TODO -> entry.todo?.title?.trim().orEmpty().ifBlank { "未命名待办" }
    TrashKind.COUNTER -> entry.counter?.name?.trim().orEmpty().ifBlank { "未命名计数" }
}

private fun trashSummary(entry: TrashEntry): String = when (entry.kind) {
    TrashKind.DIARY -> entry.diary?.let { diary ->
        val content = diary.content.trim().replace(Regex("\\s+"), " ")
        when {
            content.isNotEmpty() -> if (diary.title.isBlank()) diary.content.trim() else content
            diary.images.isNotEmpty() -> "包含 ${diary.images.size} 个图片 / 视频"
            else -> "无正文"
        }
    }.orEmpty()
    TrashKind.TODO -> entry.todo?.let { todo ->
        todo.note.trim().ifBlank { if (todo.done) "已完成待办" else "待办" }
    }.orEmpty()
    TrashKind.COUNTER -> entry.counter?.let { counter ->
        if (counter.checkIns.isEmpty()) {
            "尚未打卡 · 每次 +${counter.step} ${counter.unit}"
        } else {
            "累计 ${counter.total} ${counter.unit} · ${counter.checkIns.size} 次打卡 · 每次 +${counter.step} ${counter.unit}"
        }
    }.orEmpty()
}
