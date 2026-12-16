package com.inspirations.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.AppData
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.ui.components.CircleIconButton
import com.inspirations.app.ui.components.DiaryThumbnail
import com.inspirations.app.ui.components.FilterPill
import com.inspirations.app.ui.components.GlassCard
import com.inspirations.app.ui.components.InspoTextField
import com.inspirations.app.ui.components.ItemActionSheet
import com.inspirations.app.ui.components.ScreenHeader
import com.inspirations.app.ui.components.TagChip
import com.inspirations.app.ui.components.tapHapticFeedback
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.util.Dates
import com.inspirations.app.util.TagUsage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.testTag

@Composable
fun DiaryScreen(
    data: AppData,
    listState: LazyListState,
    onOpenDiary: (DiaryEntry) -> Unit,
    onEditDiary: (DiaryEntry) -> Unit,
    onDeleteDiary: (String) -> Unit,
    onAddComment: (diaryId: String, text: String) -> Unit,
    onDeleteComment: (diaryId: String, commentId: String) -> Unit,
    onSearch: () -> Unit = {}
) {
    val palette = LocalInspoPalette.current
    var commentTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    val commentTarget = commentTargetId?.let { id -> data.diaries.firstOrNull { it.id == id } }
    var actionTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    val actionTarget = actionTargetId?.let { id -> data.diaries.firstOrNull { it.id == id } }
    val expandedComments = remember { mutableStateMapOf<String, Boolean>() }
    val diaries = remember(data.diaries) {
        data.diaries.sortedWith(compareByDescending<DiaryEntry> { it.date }.thenByDescending { it.createdAt })
    }
    // 标签分类查询：按出现次数排序，点击卡片上的标签也会同步选中
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    val tagCounts = remember(diaries) {
        val counts = diaries.flatMap { entry -> entry.tags.map { it.trim() } }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
        TagUsage.orderedDiaryTags(diaries).map { tag -> tag to (counts[tag] ?: 0) }
    }
    val activeTag = selectedTag?.takeIf { tag -> tagCounts.any { it.first == tag } }
    val filteredDiaries = remember(diaries, activeTag) {
        if (activeTag == null) diaries else diaries.filter { activeTag in it.tags }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("diary-list"),
        state = listState,
        contentPadding = PaddingValues(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "diary-header") {
            ScreenHeader(
                title = "日记",
                subtitle = "共 ${diaries.size} 篇",
                onSearch = onSearch
            )
        }

        if (tagCounts.isNotEmpty()) {
            item(key = "diary-tag-filter") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill(
                        text = "全部 ${diaries.size}",
                        selected = activeTag == null,
                        accent = palette.accent,
                        onClick = { selectedTag = null }
                    )
                    tagCounts.forEach { (tag, count) ->
                        FilterPill(
                            text = "#$tag $count",
                            selected = activeTag == tag,
                            accent = palette.accent,
                            onClick = { selectedTag = if (activeTag == tag) null else tag }
                        )
                    }
                }
            }
        }

        items(items = filteredDiaries, key = { it.id }) { entry ->
            DiaryCard(
                entry = entry,
                onClick = { onOpenDiary(entry) },
                onLongClick = { actionTargetId = entry.id },
                onTagClick = { tag -> selectedTag = if (activeTag == tag) null else tag },
                onCommentClick = { commentTargetId = entry.id },
                commentsExpanded = expandedComments[entry.id] == true,
                onToggleComments = { expandedComments[entry.id] = expandedComments[entry.id] != true },
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .testTag("diary-card-${entry.id}")
            )
        }
    }

    if (commentTarget != null) {
        DiaryCommentsSheet(
            entry = commentTarget,
            onDismiss = { commentTargetId = null },
            onAddComment = { text -> onAddComment(commentTarget.id, text) },
            onDeleteComment = { commentId -> onDeleteComment(commentTarget.id, commentId) }
        )
    }

    if (actionTarget != null) {
        ItemActionSheet(
            title = actionTarget.title.ifBlank {
                actionTarget.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(30)
                    ?: "无标题日记"
            },
            subtitle = "日记",
            onEdit = { onEditDiary(actionTarget) },
            onDelete = {
                actionTargetId = null
                onDeleteDiary(actionTarget.id)
            },
            onDismiss = { actionTargetId = null }
        )
    }
}

@Composable
private fun DiaryCard(
    entry: DiaryEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTagClick: (String) -> Unit,
    onCommentClick: () -> Unit,
    commentsExpanded: Boolean,
    onToggleComments: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    val accent = palette.accent
    val dateLabel = remember(entry.date, entry.createdAt) {
        val date = Dates.parseOrToday(entry.date)
        buildString {
            if (date.year != Dates.today().year) append("${date.year}年")
            append(Dates.monthDay(date))
            append(" · ")
            append(Dates.weekdayShort(date))
            append(" · ")
            append(Dates.timeLabel(entry.createdAt))
        }
    }
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(18.dp),
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = dateLabel,
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
                modifier = Modifier.weight(1f).testTag("diary-time")
            )
        }
        Spacer(Modifier.height(11.dp))
        if (entry.title.isNotBlank()) {
            Text(
                text = entry.title,
                color = palette.textPrimary,
                fontSize = 19.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.content.isNotBlank() && entry.content.trim() != entry.title.trim()) {
                Spacer(Modifier.height(7.dp))
                Text(
                    text = entry.content,
                    color = palette.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (entry.content.isNotBlank()) {
            Text(
                text = entry.content,
                color = palette.textPrimary,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("diary-body")
            )
        }
        if (entry.images.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("diary-images"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                entry.images.take(6).forEach { name ->
                    DiaryThumbnail(
                        name = name,
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }
        }
        if (entry.tags.isNotEmpty()) {
            Spacer(Modifier.height(13.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    entry.tags.take(4).forEach { tag ->
                        TagChip(text = tag, onClick = { onTagClick(tag) })
                    }
                    if (entry.tags.size > 4) {
                        Text(
                            text = "+${entry.tags.size - 4}",
                            color = palette.textTertiary,
                            fontSize = 11.sp
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                DiaryCardCommentButton(
                    commentCount = entry.comments.size,
                    accent = accent,
                    onClick = onCommentClick
                )
            }
        } else {
            Spacer(
                Modifier.height(
                    if (entry.comments.isNotEmpty() || entry.images.isNotEmpty()) 8.dp else 6.dp
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                DiaryCardCommentButton(
                    commentCount = entry.comments.size,
                    accent = accent,
                    onClick = onCommentClick
                )
            }
        }
        if (entry.comments.isNotEmpty()) {
            Spacer(Modifier.height(9.dp))
            val visibleComments = if (commentsExpanded) entry.comments else entry.comments.take(1)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                visibleComments.forEach { comment ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = comment.text,
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = Dates.dateTimeLabel(comment.createdAt),
                            color = palette.textTertiary,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
        if (entry.comments.size > 1) {
            Spacer(Modifier.height(4.dp))
            Surface(
                onClick = onToggleComments,
                modifier = Modifier.testTag("diary-comments-toggle"),
                shape = CircleShape,
                color = Color.Transparent,
                contentColor = palette.textSecondary,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (commentsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = if (commentsExpanded) "收起" else "展开 ${entry.comments.size} 条",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun DiaryCardCommentButton(
    commentCount: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "diary-comment-button"
) {
    val palette = LocalInspoPalette.current
    Surface(
        onClick = onClick,
        modifier = modifier.testTag(tag),
        shape = CircleShape,
        color = accent.copy(alpha = if (palette.dark) 0.14f else 0.10f),
        contentColor = accent,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubbleOutline,
                contentDescription = "添加评论",
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (commentCount == 0) "添加评论" else "评论 $commentCount",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryCommentsSheet(
    entry: DiaryEntry,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    val palette = LocalInspoPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var draft by rememberSaveable(entry.id) { mutableStateOf("") }
    val panelColor = if (palette.dark) Color(0xFF252528) else palette.card

    LaunchedEffect(entry.id) {
        delay(260)
        runCatching { focusRequester.requestFocus() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = panelColor,
        contentColor = palette.textPrimary,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .tapHapticFeedback()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "评论",
                        color = palette.textPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = entry.title.ifBlank {
                            entry.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(24)
                                ?: "无标题日记"
                        },
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CircleIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "关闭",
                    onClick = onDismiss,
                    size = 36.dp,
                    iconSize = 17.dp,
                    background = palette.inset,
                    border = palette.border,
                    tint = palette.textSecondary
                )
            }
            Spacer(Modifier.height(14.dp))

            if (entry.comments.isEmpty()) {
                Text(
                    text = "还没有评论，写下第一条吧",
                    color = palette.textTertiary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.comments.forEach { comment ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = palette.inset,
                            border = BorderStroke(1.dp, palette.border),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = comment.text,
                                        color = palette.textPrimary,
                                        fontSize = 14.sp,
                                        lineHeight = 21.sp
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = Dates.dateTimeLabel(comment.createdAt),
                                        color = palette.textTertiary,
                                        fontSize = 11.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .clickable { onDeleteComment(comment.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "删除评论",
                                        tint = palette.textTertiary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InspoTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("diary-sheet-comment-input"),
                    placeholder = "写下评论…",
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    minHeight = 48.dp,
                    accent = palette.accent,
                    maxLength = 500
                )
                val ready = draft.isNotBlank()
                Surface(
                    onClick = {
                        val clean = draft.trim()
                        if (clean.isNotEmpty()) {
                            focusManager.clearFocus()
                            onAddComment(clean)
                            draft = ""
                        }
                    },
                    enabled = ready,
                    modifier = Modifier.testTag("diary-sheet-add-comment"),
                    shape = CircleShape,
                    color = if (ready) palette.accent else palette.cardElevated,
                    contentColor = if (ready) palette.onAccent else palette.textTertiary,
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = "添加",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
