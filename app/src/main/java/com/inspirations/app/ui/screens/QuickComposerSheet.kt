package com.inspirations.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.DiaryImageStore
import com.inspirations.app.data.Priority
import com.inspirations.app.ui.components.DiaryThumbnail
import com.inspirations.app.ui.components.FieldLabel
import com.inspirations.app.ui.components.FilterPill
import com.inspirations.app.ui.components.InspoTextField
import com.inspirations.app.ui.components.ReorderableMediaRow
import com.inspirations.app.ui.components.TagChip
import com.inspirations.app.ui.components.tapHapticFeedback
import com.inspirations.app.ui.components.counterIcon
import com.inspirations.app.ui.components.counterIconOptions
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.ui.theme.pressScale
import com.inspirations.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class QuickComposerKind(val placeholder: String, val sheetTitle: String) {
    DIARY("写点什么…", "写日记"),
    TODO("要做什么？", "新建待办"),
    COUNTER("计数名称", "新建计数")
}

sealed interface QuickComposerSubmission {
    data class Diary(
        val title: String,
        val content: String,
        val tags: List<String>,
        val images: List<String> = emptyList()
    ) : QuickComposerSubmission
    data class Todo(val title: String, val note: String, val priority: Priority, val dueDate: String?) : QuickComposerSubmission
    data class Counter(val name: String, val unit: String, val step: Int, val goal: Int?, val icon: String) : QuickComposerSubmission
}

private fun parseComposerTags(input: String): List<String> =
    input.split(Regex("[,，、;；\\s]+"))
        .map { it.trim().removePrefix("#") }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(8)

/**
 * 新建输入面板：点右下角新建后在底部弹出，大圆角面板内按当前页面展示对应字段，
 * 右下角圆形上箭头发送后由外层按类型创建日记 / 待办 / 计数。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickComposerSheet(
    kind: QuickComposerKind,
    historyTags: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSubmit: (QuickComposerSubmission) -> Unit
) {
    val palette = LocalInspoPalette.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val today = remember { Dates.today() }
    val imageStore = remember(context) { DiaryImageStore(context) }
    val scope = rememberCoroutineScope()

    var diaryTitle by rememberSaveable(kind) { mutableStateOf("") }
    var diaryContent by rememberSaveable(kind) { mutableStateOf("") }
    var diaryTags by rememberSaveable(kind) { mutableStateOf("") }
    val imageListSaver = listSaver<List<String>, String>(save = { it }, restore = { it })
    var diaryImages by rememberSaveable(kind, stateSaver = imageListSaver) {
        mutableStateOf(emptyList())
    }
    var imageNotice by remember { mutableStateOf<String?>(null) }
    var importingImage by remember { mutableStateOf(false) }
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
                    diaryImages = (diaryImages + added).distinct()
                    imageNotice = "已添加 ${added.size} 个媒体"
                } else {
                    imageNotice = "添加失败，请选择图片、视频或 GIF"
                }
            }
        }
    }

    var todoTitle by rememberSaveable(kind) { mutableStateOf("") }
    var todoNote by rememberSaveable(kind) { mutableStateOf("") }
    var todoPriorityName by rememberSaveable(kind) { mutableStateOf(Priority.MEDIUM.name) }
    var todoDueOption by rememberSaveable(kind) { mutableStateOf("none") }

    var counterName by rememberSaveable(kind) { mutableStateOf("") }
    var counterUnit by rememberSaveable(kind) { mutableStateOf("次") }
    var counterStep by rememberSaveable(kind) { mutableStateOf("1") }
    var counterGoal by rememberSaveable(kind) { mutableStateOf("") }
    var counterIconKey by rememberSaveable(kind) { mutableStateOf("spark") }

    val parsedDiaryTags = remember(diaryTags) { parseComposerTags(diaryTags) }
    val todoPriority = remember(todoPriorityName) {
        runCatching { Priority.valueOf(todoPriorityName) }.getOrDefault(Priority.MEDIUM)
    }
    val stepValue = counterStep.toIntOrNull()
    val stepValid = stepValue != null && stepValue in 1..99999
    val goalValue = counterGoal.toIntOrNull()
    val goalValid = counterGoal.isBlank() || (goalValue != null && goalValue in 1..9_999_999)

    val canSend = when (kind) {
        QuickComposerKind.DIARY -> diaryTitle.isNotBlank() || diaryContent.isNotBlank() || diaryImages.isNotEmpty()
        QuickComposerKind.TODO -> todoTitle.isNotBlank()
        QuickComposerKind.COUNTER -> counterName.isNotBlank() && stepValid && goalValid
    }

    fun toggleDiaryTag(tag: String) {
        val next = if (tag in parsedDiaryTags) parsedDiaryTags - tag else (parsedDiaryTags + tag).take(8)
        diaryTags = next.joinToString("，")
    }

    LaunchedEffect(kind) {
        delay(260)
        runCatching { focusRequester.requestFocus() }
    }

    fun buildSubmission(): QuickComposerSubmission? = when (kind) {
        QuickComposerKind.DIARY -> {
            if (!canSend) null
            else QuickComposerSubmission.Diary(
                title = diaryTitle.trim(),
                content = diaryContent.trim(),
                tags = parsedDiaryTags,
                images = diaryImages.distinct()
            )
        }

        QuickComposerKind.TODO -> {
            if (!canSend) null
            else QuickComposerSubmission.Todo(
                title = todoTitle.trim(),
                note = todoNote.trim(),
                priority = todoPriority,
                dueDate = when (todoDueOption) {
                    "today" -> Dates.iso(today)
                    "tomorrow" -> Dates.iso(today.plusDays(1))
                    "week" -> Dates.iso(today.plusDays(7))
                    else -> null
                }
            )
        }

        QuickComposerKind.COUNTER -> {
            if (!canSend) null
            else QuickComposerSubmission.Counter(
                name = counterName.trim(),
                unit = counterUnit.trim().ifBlank { "次" },
                step = stepValue ?: 1,
                goal = if (counterGoal.isBlank()) null else goalValue,
                icon = counterIconKey
            )
        }
    }

    fun send() {
        val submission = buildSubmission() ?: return
        focusManager.clearFocus()
        onSubmit(submission)
    }

    fun dismissWithCleanup() {
        if (kind == QuickComposerKind.DIARY) {
            // 未点发送就退出时默认保存已填写的日记内容
            val submission = buildSubmission()
            if (submission != null) {
                focusManager.clearFocus()
                onSubmit(submission)
                return
            }
            diaryImages.forEach { imageStore.delete(it) }
        }
        onDismiss()
    }

    val panelShape = RoundedCornerShape(32.dp)
    val panelColor = if (palette.dark) Color(0xFF252528) else palette.card

    ModalBottomSheet(
        onDismissRequest = { dismissWithCleanup() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = Color.Transparent,
        contentColor = palette.textPrimary,
        scrimColor = Color.Black.copy(alpha = if (palette.dark) 0.62f else 0.38f),
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 8.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (palette.dark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.20f))
            )
        }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 10.dp)
                .heightIn(min = 188.dp, max = 620.dp)
                .tapHapticFeedback(),
            shape = panelShape,
            color = panelColor,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, if (palette.dark) Color.White.copy(alpha = 0.10f) else palette.border),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 18.dp, top = 16.dp, bottom = 16.dp)
            ) {
                Text(
                    text = kind.sheetTitle,
                    color = palette.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 2.dp, bottom = 12.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (kind) {
                        QuickComposerKind.DIARY -> {
                            InspoTextField(
                                value = diaryTitle,
                                onValueChange = { diaryTitle = it },
                                modifier = Modifier.fillMaxWidth().testTag("composer-diary-title"),
                                placeholder = "标题（可选）",
                                textStyle = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
                                minHeight = 50.dp,
                                accent = palette.accent,
                                maxLength = 60
                            )
                            InspoTextField(
                                value = diaryContent,
                                onValueChange = { diaryContent = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 112.dp, max = 200.dp)
                                    .testTag("composer-input")
                                    .focusRequester(focusRequester),
                                placeholder = kind.placeholder,
                                textStyle = TextStyle(fontSize = 17.sp, lineHeight = 26.sp, fontWeight = FontWeight.Normal),
                                singleLine = false,
                                minHeight = 112.dp,
                                accent = palette.accent,
                                maxLength = 2000
                            )
                            Surface(
                                onClick = {
                                    if (!importingImage) {
                                        imageNotice = null
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                    }
                                },
                                enabled = !importingImage,
                                modifier = Modifier.testTag("composer-diary-add-image"),
                                shape = RoundedCornerShape(14.dp),
                                color = palette.inset,
                                contentColor = palette.textPrimary,
                                border = BorderStroke(1.dp, palette.borderStrong),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            importingImage -> "正在添加媒体…"
                                            diaryImages.isEmpty() -> "添加图片、视频或 GIF"
                                            else -> "添加媒体 · ${diaryImages.size} 个"
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (diaryImages.isNotEmpty()) {
                                ReorderableMediaRow(
                                    items = diaryImages,
                                    onMove = { from, to ->
                                        if (from in diaryImages.indices && to in diaryImages.indices) {
                                            val next = diaryImages.toMutableList()
                                            val moved = next.removeAt(from)
                                            next.add(to, moved)
                                            diaryImages = next
                                        }
                                    },
                                    itemSize = 76.dp,
                                    spacing = 8.dp,
                                    tag = "composer-diary-images",
                                    modifier = Modifier.fillMaxWidth()
                                ) { name, _, dragging ->
                                    Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))) {
                                        DiaryThumbnail(name = name, modifier = Modifier.fillMaxSize())
                                        if (!dragging) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.card.copy(alpha = 0.92f))
                                                    .border(1.dp, palette.border, CircleShape)
                                                    .clickable {
                                                        imageStore.delete(name)
                                                        diaryImages = diaryImages.filterNot { it == name }
                                                        imageNotice = null
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "移除媒体",
                                                    tint = palette.textPrimary,
                                                    modifier = Modifier.size(13.dp)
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
                                    modifier = Modifier.testTag("composer-image-notice")
                                )
                            }
                            InspoTextField(
                                value = diaryTags,
                                onValueChange = { diaryTags = it },
                                modifier = Modifier.fillMaxWidth().testTag("composer-diary-tags"),
                                placeholder = "标签，用空格或逗号分隔（可选）",
                                accent = palette.accent,
                                minHeight = 48.dp,
                                leadingIcon = Icons.Rounded.Label,
                                maxLength = 80
                            )
                            if (parsedDiaryTags.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    parsedDiaryTags.forEach { tag ->
                                        TagChip(text = tag, accent = palette.accent)
                                    }
                                }
                            }
                            if (historyTags.isNotEmpty()) {
                                FieldLabel(text = "历史标签", trailing = "点击选择")
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    historyTags.forEach { tag ->
                                        FilterPill(
                                            text = "#$tag",
                                            selected = tag in parsedDiaryTags,
                                            accent = palette.accent,
                                            onClick = { toggleDiaryTag(tag) },
                                            modifier = Modifier.testTag("composer-history-tag-$tag")
                                        )
                                    }
                                }
                            }
                        }

                        QuickComposerKind.TODO -> {
                            InspoTextField(
                                value = todoTitle,
                                onValueChange = { todoTitle = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("composer-input")
                                    .focusRequester(focusRequester),
                                placeholder = kind.placeholder,
                                textStyle = TextStyle(fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
                                minHeight = 54.dp,
                                accent = palette.accent,
                                maxLength = 80
                            )
                            InspoTextField(
                                value = todoNote,
                                onValueChange = { todoNote = it },
                                modifier = Modifier.fillMaxWidth().testTag("composer-todo-note"),
                                placeholder = "备注（可选）",
                                textStyle = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
                                singleLine = false,
                                minHeight = 72.dp,
                                accent = palette.accent,
                                maxLength = 300
                            )
                            FieldLabel(text = "优先级", trailing = todoPriority.label)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Priority.entries.forEach { item ->
                                    val itemAccent = when (item) {
                                        Priority.HIGH -> palette.danger
                                        Priority.MEDIUM -> palette.accent
                                        Priority.LOW -> palette.textSecondary
                                    }
                                    val selected = item == todoPriority
                                    Surface(
                                        onClick = { todoPriorityName = item.name },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("composer-priority-${item.name}"),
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
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = item.label,
                                                color = if (selected) itemAccent else palette.textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            FieldLabel(
                                text = "截止日期",
                                trailing = when (todoDueOption) {
                                    "today" -> "今天"
                                    "tomorrow" -> "明天"
                                    "week" -> "一周后"
                                    else -> "未设置"
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("none" to "不设截止", "today" to "今天", "tomorrow" to "明天", "week" to "一周后")
                                    .forEach { (option, label) ->
                                        FilterPill(
                                            text = label,
                                            selected = todoDueOption == option,
                                            accent = palette.accent,
                                            onClick = { todoDueOption = option },
                                            modifier = Modifier.testTag("composer-due-$option")
                                        )
                                    }
                            }
                        }

                        QuickComposerKind.COUNTER -> {
                            InspoTextField(
                                value = counterName,
                                onValueChange = { counterName = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("composer-input")
                                    .focusRequester(focusRequester),
                                placeholder = kind.placeholder,
                                textStyle = TextStyle(fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
                                minHeight = 54.dp,
                                accent = palette.accent,
                                maxLength = 20
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    FieldLabel(text = "单位")
                                    InspoTextField(
                                        value = counterUnit,
                                        onValueChange = { counterUnit = it },
                                        modifier = Modifier.fillMaxWidth().testTag("composer-counter-unit"),
                                        placeholder = "次、杯、页",
                                        accent = palette.accent,
                                        minHeight = 48.dp,
                                        maxLength = 6
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    FieldLabel(text = "每次增加", trailing = if (stepValid) "正整数" else "请输入正整数")
                                    InspoTextField(
                                        value = counterStep,
                                        onValueChange = { next ->
                                            if (next.length <= 5 && next.all { it.isDigit() }) counterStep = next
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("composer-counter-step"),
                                        placeholder = "1",
                                        accent = if (stepValid) palette.accent else palette.danger,
                                        minHeight = 48.dp,
                                        keyboardType = KeyboardType.Number,
                                        maxLength = 5
                                    )
                                }
                            }
                            FieldLabel(
                                text = "总目标",
                                trailing = when {
                                    counterGoal.isBlank() -> "不设目标 · 可选"
                                    goalValid -> "目标 $goalValue"
                                    else -> "请输入正整数"
                                }
                            )
                            InspoTextField(
                                value = counterGoal,
                                onValueChange = { next ->
                                    if (next.length <= 7 && next.all { it.isDigit() }) counterGoal = next
                                },
                                modifier = Modifier.fillMaxWidth().testTag("composer-counter-goal"),
                                placeholder = "例如：100（不填则不设目标）",
                                accent = if (goalValid) palette.accent else palette.danger,
                                minHeight = 48.dp,
                                keyboardType = KeyboardType.Number,
                                leadingIcon = Icons.Rounded.Flag,
                                maxLength = 7
                            )
                            FieldLabel(
                                text = "图标",
                                trailing = counterIconOptions.firstOrNull { it.first == counterIconKey }?.second ?: "其他"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                counterIconOptions.forEach { (key, label) ->
                                    val selected = key == counterIconKey
                                    val shape = RoundedCornerShape(14.dp)
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(shape)
                                            .background(
                                                if (selected) palette.accent.copy(alpha = if (palette.dark) 0.18f else 0.12f)
                                                else palette.inset
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (selected) palette.accent.copy(alpha = 0.65f) else palette.border,
                                                shape = shape
                                            )
                                            .clickable { counterIconKey = key }
                                            .testTag("composer-counter-icon-$key")
                                            .semantics { contentDescription = label },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = counterIcon(key),
                                            contentDescription = null,
                                            tint = if (selected) palette.accent else palette.textSecondary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .pressScale(interaction, pressedScale = 0.90f, enabled = canSend)
                            .clip(CircleShape)
                            .background(if (canSend) palette.accent else palette.inset)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                enabled = canSend,
                                role = Role.Button,
                                onClick = { send() }
                            )
                            .semantics { contentDescription = "发送" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = if (canSend) palette.onAccent else palette.textTertiary,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }
    }
}
