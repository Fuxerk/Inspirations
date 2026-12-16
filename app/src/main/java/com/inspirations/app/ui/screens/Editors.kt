package com.inspirations.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.CounterItem
import com.inspirations.app.data.DiaryComment
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.data.DiaryImageStore
import com.inspirations.app.data.DiaryMediaKind
import com.inspirations.app.data.DoubanSearchResult
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.MediaType
import com.inspirations.app.data.Priority
import com.inspirations.app.data.TodoItem
import com.inspirations.app.data.labelFor
import com.inspirations.app.data.newId
import com.inspirations.app.ui.components.AppIconTile
import com.inspirations.app.ui.components.ConfirmDialog
import com.inspirations.app.ui.components.DateStepper
import com.inspirations.app.ui.components.DiaryMediaViewer
import com.inspirations.app.ui.components.DiaryThumbnail
import com.inspirations.app.ui.components.EditorTopBar
import com.inspirations.app.ui.components.FieldLabel
import com.inspirations.app.ui.components.FilterPill
import com.inspirations.app.ui.components.GlassCard
import com.inspirations.app.ui.components.GradientCard
import com.inspirations.app.ui.components.InspoBackground
import com.inspirations.app.ui.components.InspoTextField
import com.inspirations.app.ui.components.RatingStars
import com.inspirations.app.ui.components.ReorderableMediaRow
import com.inspirations.app.ui.components.TagChip
import com.inspirations.app.ui.components.counterIcon
import com.inspirations.app.ui.components.counterIconOptions
import com.inspirations.app.ui.components.mediaAccentKey
import com.inspirations.app.ui.components.mediaIcon
import com.inspirations.app.ui.components.openDiaryVideoExternally
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.util.Dates
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------- 共用小组件 ----------

@Composable
private fun EditorScaffold(
    title: String,
    saveEnabled: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    whiteBackground: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalInspoPalette.current
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            EditorTopBar(
                title = title,
                onBack = onBack,
                actionLabel = "保存",
                onAction = onSave,
                actionEnabled = saveEnabled
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                content = content
            )
        }
    }
    if (whiteBackground && !palette.dark) {
        Box(modifier = Modifier.fillMaxSize().background(Color.White)) { body() }
    } else {
        InspoBackground(modifier = Modifier.fillMaxSize()) { body() }
    }
}

private fun parseTags(input: String): List<String> =
    input.split(Regex("[,，、;；\\s]+"))
        .map { it.trim().removePrefix("#") }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(8)

@Composable
private fun TagsInputBlock(
    value: String,
    onValueChange: (String) -> Unit,
    accent: Color,
    placeholder: String,
    suggestions: List<String> = emptyList()
) {
    val tags = remember(value) { parseTags(value) }
    FieldLabel(text = "标签", trailing = "用逗号或空格分隔，最多 8 个")
    InspoTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().testTag("diary-tags-input"),
        placeholder = placeholder,
        accent = accent,
        minHeight = 50.dp,
        leadingIcon = Icons.Rounded.Label,
        maxLength = 80
    )
    if (tags.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tags.forEach { tag -> TagChip(text = tag, accent = accent) }
        }
    }
    if (suggestions.isNotEmpty()) {
        FieldLabel(text = "历史标签", trailing = "点击选择")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { tag ->
                val selected = tag in tags
                FilterPill(
                    text = "#$tag",
                    selected = selected,
                    accent = accent,
                    modifier = Modifier.testTag("diary-history-tag-$tag"),
                    onClick = {
                        val next = if (selected) tags - tag else (tags + tag).take(8)
                        onValueChange(next.joinToString("，"))
                    }
                )
            }
        }
    }
}

@Composable
private fun ImageActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalInspoPalette.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = palette.inset,
        contentColor = palette.textPrimary,
        border = BorderStroke(1.dp, palette.borderStrong),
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
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(text = text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DangerButton(
    text: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.Delete
) {
    val palette = LocalInspoPalette.current
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = if (palette.dark) 0.10f else 0.07f),
        contentColor = accent,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(text = text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun InspoToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color
) {
    val palette = LocalInspoPalette.current
    val offsetX by animateDpAsState(
        targetValue = if (checked) 18.dp else 0.dp,
        animationSpec = tween(180),
        label = "toggleOffset"
    )
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(if (checked) accent else palette.cardElevated)
            .border(1.dp, if (checked) Color.Transparent else palette.borderStrong, CircleShape)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = 3.dp)
                .offset { IntOffset(offsetX.roundToPx(), 0) }
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) palette.onAccent else palette.textSecondary)
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.inset,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            InspoToggle(checked = checked, onCheckedChange = onCheckedChange, accent = accent)
        }
    }
}

// ---------- 日记编辑器 ----------

@Composable
fun DiaryEditor(
    existing: DiaryEntry?,
    initialDate: String?,
    tagSuggestions: List<String> = emptyList(),
    onBack: () -> Unit,
    onSave: (DiaryEntry) -> Unit,
    onDelete: (String) -> Unit
) {
    val palette = LocalInspoPalette.current
    val accent = palette.accent
    val context = LocalContext.current
    val imageStore = remember(context) { DiaryImageStore(context) }
    var title by rememberSaveable(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var content by rememberSaveable(existing?.id) { mutableStateOf(existing?.content ?: "") }
    val dateIso = existing?.date ?: initialDate ?: Dates.todayIso()
    var tagsInput by rememberSaveable(existing?.id) { mutableStateOf(existing?.tags?.joinToString("，") ?: "") }
    var comments by remember(existing?.id) { mutableStateOf(existing?.comments ?: emptyList()) }
    var commentDraft by rememberSaveable(existing?.id) { mutableStateOf("") }
    var commentComposerOpen by rememberSaveable(existing?.id) { mutableStateOf(false) }
    val commentFocusRequester = remember { FocusRequester() }

    LaunchedEffect(commentComposerOpen) {
        if (commentComposerOpen) {
            delay(120)
            runCatching { commentFocusRequester.requestFocus() }
        }
    }
    val imageListSaver = listSaver<List<String>, String>(save = { it }, restore = { it })
    var images by rememberSaveable(existing?.id, stateSaver = imageListSaver) {
        mutableStateOf(existing?.images ?: emptyList())
    }
    var imageNotice by remember { mutableStateOf<String?>(null) }
    var importingImage by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var viewerMedia by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { uris ->
        if (uris.isNotEmpty()) {
            importingImage = true
            imageNotice = "正在添加媒体…"
            scope.launch {
                val added = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri -> imageStore.importFromUri(uri) }
                }
                importingImage = false
                if (added.isNotEmpty()) {
                    images = (images + added).distinct()
                    imageNotice = "已添加 ${added.size} 个媒体"
                } else {
                    imageNotice = "添加失败，请选择图片、视频或 GIF"
                }
            }
        }
    }
    val canSave = title.isNotBlank() || content.isNotBlank() || images.isNotEmpty()

    fun buildEntry(): DiaryEntry {
        val now = System.currentTimeMillis()
        return DiaryEntry(
            id = existing?.id ?: newId(),
            date = dateIso,
            title = title.trim(),
            content = content.trim(),
            tags = parseTags(tagsInput),
            images = images,
            comments = comments,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
    }

    val hasChanges = if (existing == null) {
        canSave
    } else {
        title.trim() != existing.title.trim() ||
            content.trim() != existing.content.trim() ||
            parseTags(tagsInput) != existing.tags ||
            images != existing.images ||
            comments != existing.comments
    }

    fun exitWithAutoSave() {
        if (canSave && hasChanges) onSave(buildEntry()) else onBack()
    }

    BackHandler { exitWithAutoSave() }

    EditorScaffold(
        title = if (existing == null) "新建日记" else "编辑日记",
        saveEnabled = canSave,
        onBack = { exitWithAutoSave() },
        whiteBackground = true,
        onSave = { onSave(buildEntry()) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FieldLabel(text = "标题")
            InspoTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "标题（可选）",
                textStyle = TextStyle(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
                minHeight = 58.dp,
                accent = accent,
                maxLength = 60
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FieldLabel(
                text = "正文",
                trailing = if (images.isEmpty()) "${content.length} 字" else "${content.length} 字 · ${images.size} 个媒体"
            )
            InspoTextField(
                value = content,
                onValueChange = { content = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "写点什么…",
                textStyle = TextStyle(fontSize = 16.sp, lineHeight = 26.sp, fontWeight = FontWeight.Normal),
                singleLine = false,
                minHeight = 260.dp,
                accent = accent,
                maxLength = 5000
            )
            ImageActionButton(
                text = "添加图片、视频或 GIF",
                icon = Icons.Rounded.AddPhotoAlternate,
                accent = accent,
                enabled = !importingImage,
                onClick = {
                    imageNotice = null
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                modifier = Modifier.fillMaxWidth().testTag("diary-add-image")
            )
            if (images.isNotEmpty()) {
                ReorderableMediaRow(
                    items = images,
                    onMove = { from, to ->
                        if (from in images.indices && to in images.indices) {
                            val next = images.toMutableList()
                            val moved = next.removeAt(from)
                            next.add(to, moved)
                            images = next
                            imageNotice = null
                        }
                    },
                    itemSize = 96.dp,
                    spacing = 8.dp,
                    tag = "diary-editor-images",
                    modifier = Modifier.fillMaxWidth()
                ) { name, _, dragging ->
                    Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))) {
                        DiaryThumbnail(
                            name = name,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable {
                                    if (imageStore.kindOf(name) == DiaryMediaKind.VIDEO) {
                                        openDiaryVideoExternally(context, name)
                                    } else {
                                        viewerMedia = name
                                    }
                                }
                                .testTag("diary-editor-image-$name")
                        )
                        if (!dragging) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(palette.card.copy(alpha = 0.92f))
                                    .border(1.dp, palette.border, CircleShape)
                                    .clickable {
                                        images = images.filterNot { it == name }
                                        imageNotice = null
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "移除媒体",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
            imageNotice?.let { notice ->
                Text(
                    text = notice,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.testTag("diary-image-notice")
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            TagsInputBlock(
                value = tagsInput,
                onValueChange = { tagsInput = it },
                accent = accent,
                placeholder = "例如：日常，灵感，阅读",
                suggestions = tagSuggestions
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FieldLabel(
                    text = "评论",
                    trailing = if (comments.isEmpty()) "还没有评论" else "${comments.size} 条",
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = { commentComposerOpen = !commentComposerOpen },
                    modifier = Modifier.testTag("diary-comment-toggle"),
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
                            imageVector = if (commentComposerOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (commentComposerOpen) "收起" else "添加评论",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            comments.forEach { comment ->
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
                            Spacer(Modifier.height(4.dp))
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
                                .clickable {
                                    comments = comments.filterNot { it.id == comment.id }
                                },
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
            if (commentComposerOpen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InspoTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(commentFocusRequester)
                            .testTag("diary-comment-input"),
                        placeholder = "写下评论…",
                        textStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
                        minHeight = 48.dp,
                        accent = accent,
                        maxLength = 500
                    )
                    val commentReady = commentDraft.isNotBlank()
                    Surface(
                        onClick = {
                            val clean = commentDraft.trim()
                            if (clean.isNotEmpty()) {
                                comments = comments + DiaryComment(
                                    id = newId(),
                                    text = clean,
                                    createdAt = System.currentTimeMillis()
                                )
                                commentDraft = ""
                                commentComposerOpen = false
                            }
                        },
                        enabled = commentReady,
                        modifier = Modifier.testTag("diary-add-comment"),
                        shape = CircleShape,
                        color = if (commentReady) accent else palette.cardElevated,
                        contentColor = if (commentReady) palette.onAccent else palette.textTertiary,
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

        if (existing != null) {
            Text(
                text = "创建于 ${Dates.fullDate(existing.date)} ${Dates.timeLabel(existing.createdAt)} · 最后修改 ${Dates.timeLabel(existing.updatedAt)}",
                color = palette.textTertiary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            DangerButton(text = "删除这篇日记", accent = palette.danger, onClick = { confirmDelete = true })
        }
    }

    viewerMedia?.let { name ->
        DiaryMediaViewer(name = name, onDismiss = { viewerMedia = null })
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "删除这篇日记？",
            message = "删除后将移入回收站并保留 30 天，期间可随时恢复；当天的记录与统计也会一并更新。",
            confirmText = "删除",
            onConfirm = {
                confirmDelete = false
                existing?.let { onDelete(it.id) }
            },
            onDismiss = { confirmDelete = false },
            destructive = true,
            icon = Icons.Rounded.Delete
        )
    }
}

// ---------- 待办编辑器 ----------

@Composable
fun TodoEditor(
    existing: TodoItem?,
    onBack: () -> Unit,
    onSave: (TodoItem) -> Unit,
    onDelete: (String) -> Unit
) {
    val palette = LocalInspoPalette.current
    val accent = palette.accent
    val today = remember { Dates.today() }
    val todayIso = remember(today) { Dates.iso(today) }
    var title by rememberSaveable(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var note by rememberSaveable(existing?.id) { mutableStateOf(existing?.note ?: "") }
    var dueEnabled by rememberSaveable(existing?.id) { mutableStateOf(existing?.dueDate != null) }
    var dueIso by rememberSaveable(existing?.id) { mutableStateOf(existing?.dueDate ?: todayIso) }
    var priorityName by rememberSaveable(existing?.id) { mutableStateOf((existing?.priority ?: Priority.MEDIUM).name) }
    var done by rememberSaveable(existing?.id) { mutableStateOf(existing?.done ?: false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val priority = remember(priorityName) { runCatching { Priority.valueOf(priorityName) }.getOrDefault(Priority.MEDIUM) }
    val canSave = title.isNotBlank()

    fun buildItem(): TodoItem {
        val completedDate = when {
            done && existing?.done == true -> existing.completedDate ?: todayIso
            done -> todayIso
            else -> null
        }
        return TodoItem(
            id = existing?.id ?: newId(),
            title = title.trim(),
            note = note.trim(),
            dueDate = if (dueEnabled) dueIso else null,
            priority = priority,
            done = done,
            completedDate = completedDate,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            tags = existing?.tags ?: emptyList()
        )
    }

    val hasChanges = existing == null || buildItem() != existing

    fun exitWithAutoSave() {
        if (canSave && hasChanges) onSave(buildItem()) else onBack()
    }

    BackHandler { exitWithAutoSave() }

    EditorScaffold(
        title = if (existing == null) "新建待办" else "编辑待办",
        saveEnabled = canSave,
        onBack = { exitWithAutoSave() },
        onSave = { onSave(buildItem()) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FieldLabel(text = "要做什么")
            InspoTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "例如：整理本月读书笔记",
                textStyle = TextStyle(fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
                minHeight = 56.dp,
                accent = accent,
                maxLength = 80
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FieldLabel(text = "备注", trailing = "${note.length} 字 · 可选")
            InspoTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "备注",
                textStyle = TextStyle(fontSize = 15.sp, lineHeight = 23.sp, fontWeight = FontWeight.Normal),
                singleLine = false,
                minHeight = 96.dp,
                accent = accent,
                maxLength = 500
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FieldLabel(text = "截止日期", trailing = if (dueEnabled) Dates.relativeDay(dueIso, today) else "未设置")
            ToggleRow(
                title = if (dueEnabled) "已设置截止日期" else "设置截止日期",
                checked = dueEnabled,
                onCheckedChange = { dueEnabled = it },
                accent = accent
            )
            if (dueEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterPill(
                        text = "今天",
                        selected = dueIso == todayIso,
                        accent = accent,
                        onClick = { dueIso = todayIso }
                    )
                    FilterPill(
                        text = "明天",
                        selected = dueIso == Dates.iso(today.plusDays(1)),
                        accent = accent,
                        onClick = { dueIso = Dates.iso(today.plusDays(1)) }
                    )
                    FilterPill(
                        text = "一周后",
                        selected = dueIso == Dates.iso(today.plusDays(7)),
                        accent = accent,
                        onClick = { dueIso = Dates.iso(today.plusDays(7)) }
                    )
                }
                DateStepper(
                    dateIso = dueIso,
                    onChange = { dueIso = it },
                    accent = accent,
                    allowFuture = true,
                    minDateIso = todayIso
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FieldLabel(text = "优先级", trailing = priority.label)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Priority.entries.forEach { item ->
                    val itemAccent = when (item) {
                        Priority.HIGH -> palette.danger
                        Priority.MEDIUM -> palette.accent
                        Priority.LOW -> palette.textSecondary
                    }
                    val selected = item == priority
                    Surface(
                        onClick = { priorityName = item.name },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) itemAccent.copy(alpha = if (palette.dark) 0.17f else 0.11f) else palette.card,
                        contentColor = if (selected) itemAccent else palette.textSecondary,
                        border = BorderStroke(1.dp, if (selected) itemAccent.copy(alpha = 0.6f) else palette.border),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = if (selected) itemAccent else palette.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = item.label.take(1),
                                color = if (selected) itemAccent else palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        if (existing != null) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                FieldLabel(text = "完成状态")
                ToggleRow(
                    title = when {
                        done && existing.done -> "已完成 · ${Dates.shortDate(existing.completedDate)}"
                        done -> "保存后记为今天完成"
                        existing.done -> "重新打开"
                        else -> "标记为已完成"
                    },
                    checked = done,
                    onCheckedChange = { done = it },
                    accent = accent
                )
            }
            DangerButton(text = "删除这项待办", accent = palette.danger, onClick = { confirmDelete = true })
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "删除这项待办？",
            message = "删除后将移入回收站并保留 30 天，期间可随时恢复；相关的统计也会一并更新。",
            confirmText = "删除",
            onConfirm = {
                confirmDelete = false
                existing?.let { onDelete(it.id) }
            },
            onDismiss = { confirmDelete = false },
            destructive = true,
            icon = Icons.Rounded.Delete
        )
    }
}

// ---------- 计数器编辑器 ----------

@Composable
fun CounterEditor(
    existing: CounterItem?,
    onBack: () -> Unit,
    onSave: (CounterItem) -> Unit,
    onDelete: (String) -> Unit,
    onClearCheckIns: (String) -> Unit
) {
    val palette = LocalInspoPalette.current
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var unit by rememberSaveable(existing?.id) { mutableStateOf(existing?.unit ?: "次") }
    var stepText by rememberSaveable(existing?.id) { mutableStateOf((existing?.step ?: 1).toString()) }
    var goalEnabled by rememberSaveable(existing?.id) { mutableStateOf(existing?.goal != null) }
    var goalText by rememberSaveable(existing?.id) { mutableStateOf(existing?.goal?.toString() ?: "100") }
    var iconKey by rememberSaveable(existing?.id) { mutableStateOf(existing?.icon ?: "spark") }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val accent = palette.accent
    val stepValue = stepText.toIntOrNull()
    val stepValid = stepValue != null && stepValue in 1..99999
    val goalValue = goalText.toIntOrNull()
    val goalValid = !goalEnabled || (goalValue != null && goalValue in 1..9_999_999)
    val canSave = name.isNotBlank() && stepValid && goalValid
    val unitPreview = unit.ifBlank { "次" }
    val selectedIconLabel = counterIconOptions.firstOrNull { it.first == iconKey }?.second ?: "其他"

    fun buildCounter(): CounterItem = CounterItem(
        id = existing?.id ?: newId(),
        name = name.trim(),
        unit = unitPreview,
        step = stepValue ?: 1,
        goal = if (goalEnabled) goalValue else null,
        icon = iconKey,
        colorKey = existing?.colorKey ?: "accent",
        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
        checkIns = existing?.checkIns ?: emptyList()
    )

    val hasChanges = existing == null || buildCounter() != existing

    fun exitWithAutoSave() {
        if (canSave && hasChanges) onSave(buildCounter()) else onBack()
    }

    BackHandler { exitWithAutoSave() }

    EditorScaffold(
        title = if (existing == null) "新建计数" else "编辑计数",
        saveEnabled = canSave,
        onBack = { exitWithAutoSave() },
        onSave = { onSave(buildCounter()) }
    ) {
        GradientCard(
            colors = listOf(
                accent.copy(alpha = if (palette.dark) 0.18f else 0.13f),
                palette.card,
                palette.card
            ),
            borderColor = accent.copy(alpha = 0.26f),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconTile(
                    icon = counterIcon(iconKey),
                    accent = accent,
                    size = 46.dp,
                    iconSize = 23.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name.ifBlank { "新的计数" },
                        color = palette.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (existing != null) {
                            "已累计 ${existing.total} ${existing.unit} · 每次 +${stepValue ?: 1} $unitPreview"
                        } else {
                            "每次 +${stepValue ?: 1} $unitPreview"
                        },
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FieldLabel(text = "名称")
            InspoTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "例如：喝水、阅读、跑步",
                textStyle = TextStyle(fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
                minHeight = 56.dp,
                accent = accent,
                maxLength = 20
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                FieldLabel(text = "单位")
                InspoTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "次、杯、页",
                    accent = accent,
                    maxLength = 6
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                FieldLabel(text = "每次增加", trailing = if (stepValid) "正整数" else "请输入正整数")
                InspoTextField(
                    value = stepText,
                    onValueChange = { next -> if (next.length <= 5 && next.all { it.isDigit() }) stepText = next },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "1",
                    accent = if (stepValid) accent else palette.danger,
                    keyboardType = KeyboardType.Number,
                    maxLength = 5
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FieldLabel(
                text = "总目标",
                trailing = if (goalEnabled) {
                    if (goalValid) "还差 ${((goalValue ?: 0) - (existing?.total ?: 0)).coerceAtLeast(0)} $unitPreview" else "请输入正整数"
                } else "不设目标"
            )
            ToggleRow(
                title = if (goalEnabled) "已开启总目标" else "设定总目标",
                checked = goalEnabled,
                onCheckedChange = { goalEnabled = it },
                accent = accent
            )
            if (goalEnabled) {
                InspoTextField(
                    value = goalText,
                    onValueChange = { next -> if (next.length <= 7 && next.all { it.isDigit() }) goalText = next },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "例如：100",
                    accent = if (goalValid) accent else palette.danger,
                    keyboardType = KeyboardType.Number,
                    leadingIcon = Icons.Rounded.Flag,
                    maxLength = 7
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FieldLabel(text = "图标", trailing = selectedIconLabel)
            counterIconOptions.chunked(6).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { (key, label) ->
                        val selected = key == iconKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) accent.copy(alpha = if (palette.dark) 0.18f else 0.12f) else palette.inset)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) accent.copy(alpha = 0.65f) else palette.border,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = counterIcon(key),
                                contentDescription = label,
                                tint = if (selected) accent else palette.textSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }

        if (existing != null) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DangerButton(
                    text = "清空打卡记录",
                    accent = palette.accent,
                    icon = Icons.Rounded.RestartAlt,
                    onClick = { confirmClear = true }
                )
                DangerButton(
                    text = "删除这个计数",
                    accent = palette.danger,
                    icon = Icons.Rounded.Delete,
                    onClick = { confirmDelete = true }
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "删除这个计数？",
            message = "删除后将移入回收站并保留 30 天，期间可随时恢复；${existing?.checkIns?.size ?: 0} 条打卡记录也会一并随附，相关的统计会随之更新。",
            confirmText = "删除",
            onConfirm = {
                confirmDelete = false
                existing?.let { onDelete(it.id) }
            },
            onDismiss = { confirmDelete = false },
            destructive = true,
            icon = Icons.Rounded.Delete
        )
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "清空全部打卡记录？",
            message = "累计数字会归零，但计数器本身和目标会保留。此操作无法撤销。",
            confirmText = "清空",
            onConfirm = {
                confirmClear = false
                existing?.let { onClearCheckIns(it.id) }
            },
            onDismiss = { confirmClear = false },
            destructive = true,
            icon = Icons.Rounded.RestartAlt
        )
    }
}
