package com.inspirations.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.DoubanApi
import com.inspirations.app.data.DoubanSearchResult
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.MediaType
import com.inspirations.app.data.labelFor
import com.inspirations.app.ui.components.CircleIconButton
import com.inspirations.app.ui.components.DoubanCover
import com.inspirations.app.ui.components.FieldLabel
import com.inspirations.app.ui.components.FilterPill
import com.inspirations.app.ui.components.InspoTextField
import com.inspirations.app.ui.components.RatingStars
import com.inspirations.app.ui.components.mediaIcon
import com.inspirations.app.ui.components.tapHapticFeedback
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.ui.theme.pressScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 书影音游新建面板：底部大圆角面板内选择类型并搜索豆瓣条目，
 * 点击搜索结果进入条目详情，可设置想看 / 在看 / 看过、评分与短评后保存并同步豆瓣。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaComposerSheet(
    sessionName: String?,
    onDismiss: () -> Unit,
    onRequestLogin: () -> Unit,
    onSearch: suspend (MediaType, String) -> Result<List<DoubanSearchResult>>,
    onAdd: suspend (MediaType, MediaStatus, Int, String, DoubanSearchResult) -> Result<Unit>,
    mediaTerm: String = "书影音游",
    typeCounts: Map<MediaType, Int> = emptyMap()
) {
    val palette = LocalInspoPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(260)
        runCatching { searchFocusRequester.requestFocus() }
    }

    val orderedTypes = remember(typeCounts) {
        MediaType.entries.sortedWith(
            compareByDescending<MediaType> { typeCounts[it] ?: 0 }.thenBy { it.ordinal }
        )
    }
    var typeName by rememberSaveable { mutableStateOf((orderedTypes.firstOrNull() ?: MediaType.MOVIE).name) }
    var statusName by rememberSaveable { mutableStateOf(MediaStatus.WISH.name) }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<DoubanSearchResult>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var selectedItem by remember { mutableStateOf<DoubanSearchResult?>(null) }
    var rating by remember { mutableStateOf(0) }
    var review by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val added = remember { mutableStateMapOf<String, MediaStatus>() }
    val savedDrafts = remember { mutableStateMapOf<String, Pair<Int, String>>() }

    val type = remember(typeName) { runCatching { MediaType.valueOf(typeName) }.getOrDefault(MediaType.MOVIE) }
    val status = remember(statusName) { runCatching { MediaStatus.valueOf(statusName) }.getOrDefault(MediaStatus.WISH) }
    val canSearch = query.isNotBlank() && !searching

    fun submitSearch() {
        val clean = query.trim()
        if (clean.isEmpty() || searching) return
        focusManager.clearFocus()
        scope.launch {
            searching = true
            error = null
            notice = null
            val result = onSearch(type, clean)
            searching = false
            searched = true
            result.fold(
                onSuccess = { results = it },
                onFailure = {
                    results = emptyList()
                    error = it.message ?: "搜索失败，请稍后重试"
                }
            )
        }
    }

    fun openDetail(item: DoubanSearchResult) {
        focusManager.clearFocus()
        selectedItem = item
        added[item.id]?.let { statusName = it.name }
        val draft = savedDrafts[item.id]
        rating = draft?.first ?: 0
        review = draft?.second.orEmpty()
        error = null
        notice = null
    }

    fun saveSelected() {
        val item = selectedItem ?: return
        if (saving) return
        scope.launch {
            saving = true
            error = null
            notice = null
            val result = onAdd(type, status, rating, review, item)
            saving = false
            result.fold(
                onSuccess = {
                    added[item.id] = status
                    savedDrafts[item.id] = (if (status == MediaStatus.WISH) 0 else rating) to review.trim()
                    notice = "已标记为「${status.labelFor(type)}」并同步到豆瓣"
                },
                onFailure = {
                    error = "保存失败：${it.message ?: "请稍后重试"}"
                }
            )
        }
    }

    val panelColor = if (palette.dark) Color(0xFF252528) else palette.card

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .tapHapticFeedback(),
            shape = RoundedCornerShape(32.dp),
            color = panelColor,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, if (palette.dark) Color.White.copy(alpha = 0.10f) else palette.border),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            val item = selectedItem
            if (item != null) {
                ComposerItemDetail(
                    item = item,
                    type = type,
                    status = status,
                    rating = rating,
                    review = review,
                    saving = saving,
                    error = error,
                    notice = notice,
                    onBack = {
                        selectedItem = null
                        error = null
                        notice = null
                    },
                    onClose = onDismiss,
                    onStatusChange = {
                        statusName = it.name
                        if (it == MediaStatus.WISH) rating = 0
                        error = null
                        notice = null
                    },
                    onRatingChange = {
                        rating = if (status == MediaStatus.WISH) 0 else it
                        error = null
                        notice = null
                    },
                    onReviewChange = {
                        review = it
                        error = null
                        notice = null
                    },
                    onSave = { saveSelected() }
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "添加到$mediaTerm",
                                color = palette.textPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.2).sp
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (sessionName == null) "搜索影视、书籍、音乐或游戏并查看详情" else "同步到豆瓣账号 · $sessionName",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        CircleIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "关闭",
                            onClick = onDismiss,
                            size = 34.dp,
                            iconSize = 17.dp,
                            background = palette.inset,
                            border = palette.border,
                            tint = palette.textSecondary
                        )
                    }
                    Spacer(Modifier.height(16.dp))

                    if (sessionName == null) {
                        Text(
                            text = "登录豆瓣账号后，可直接在软件内搜索条目并标记想看、在看、看过，标记结果会同步到豆瓣。",
                            color = palette.textSecondary,
                            fontSize = 14.sp,
                            lineHeight = 21.sp
                        )
                        Spacer(Modifier.height(18.dp))
                        val interaction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = onRequestLogin,
                            modifier = Modifier
                                .align(Alignment.End)
                                .pressScale(interaction, pressedScale = 0.95f),
                            shape = CircleShape,
                            color = palette.accent,
                            contentColor = palette.onAccent,
                            tonalElevation = 0.dp,
                            interactionSource = interaction
                        ) {
                            Text(
                                text = "去登录豆瓣",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            orderedTypes.forEach { option ->
                                FilterPill(
                                    text = option.label,
                                    selected = type == option,
                                    accent = palette.accent,
                                    leadingIcon = mediaIcon(option),
                                    modifier = Modifier.testTag("media-composer-type-${option.name}"),
                                    onClick = {
                                        if (typeName != option.name) {
                                            typeName = option.name
                                            results = emptyList()
                                            searched = false
                                            selectedItem = null
                                            error = null
                                            notice = null
                                        }
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(24.dp),
                                color = palette.inset,
                                border = BorderStroke(1.dp, palette.border),
                                tonalElevation = 0.dp
                            ) {
                                BasicTextField(
                                    value = query,
                                    onValueChange = { if (it.length <= 60) query = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .focusRequester(searchFocusRequester)
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("media-composer-input"),
                                    textStyle = TextStyle(
                                        color = palette.textPrimary,
                                        fontSize = 17.sp,
                                        lineHeight = 24.sp
                                    ),
                                    singleLine = true,
                                    cursorBrush = SolidColor(palette.accent),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                                    decorationBox = { innerTextField ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (query.isEmpty()) {
                                                Text(
                                                    text = "搜索${type.label}…",
                                                    color = palette.textSecondary.copy(alpha = 0.82f),
                                                    fontSize = 18.sp
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            val searchInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .pressScale(searchInteraction, pressedScale = 0.90f, enabled = canSearch)
                                    .clip(CircleShape)
                                    .background(if (canSearch) palette.accent else palette.inset)
                                    .clickable(
                                        interactionSource = searchInteraction,
                                        indication = null,
                                        enabled = canSearch,
                                        role = Role.Button,
                                        onClick = { submitSearch() }
                                    )
                                    .semantics { contentDescription = "搜索豆瓣条目" },
                                contentAlignment = Alignment.Center
                            ) {
                                if (searching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = palette.onAccent,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = null,
                                        tint = if (canSearch) palette.onAccent else palette.textTertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        error?.let { message ->
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = message,
                                color = palette.danger,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.testTag("media-composer-error")
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        when {
                            searching -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = palette.accent,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Text(text = "正在搜索豆瓣…", color = palette.textSecondary, fontSize = 13.sp)
                                }
                            }

                            results.isNotEmpty() -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 360.dp)
                                        .testTag("media-composer-results"),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(items = results, key = { it.id }) { result ->
                                        MediaResultRow(
                                            item = result,
                                            type = type,
                                            addedStatus = added[result.id],
                                            onClick = { openDetail(result) }
                                        )
                                    }
                                }
                            }

                            searched && error == null -> {
                                Text(
                                    text = "没有找到相关${type.label}，换个关键词试试",
                                    color = palette.textSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(vertical = 16.dp)
                                )
                            }

                            else -> {
                                Text(
                                    text = "输入名称搜索豆瓣${type.label}，点击结果查看详情并设置想看 / 在看 / 看过、评分与短评。",
                                    color = palette.textSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerItemDetail(
    item: DoubanSearchResult,
    type: MediaType,
    status: MediaStatus,
    rating: Int,
    review: String,
    saving: Boolean,
    error: String?,
    notice: String?,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onStatusChange: (MediaStatus) -> Unit,
    onRatingChange: (Int) -> Unit,
    onReviewChange: (String) -> Unit,
    onSave: () -> Unit
) {
    val palette = LocalInspoPalette.current
    val accent = palette.accent
    val doubanRating = DoubanApi.formatRating(item.rating)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(
                icon = Icons.Rounded.KeyboardArrowLeft,
                contentDescription = "返回搜索结果",
                onClick = onBack,
                modifier = Modifier.testTag("media-composer-back"),
                size = 34.dp,
                iconSize = 20.dp,
                background = palette.inset,
                border = palette.border,
                tint = palette.textSecondary
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${type.label}详情",
                    color = palette.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "同步到豆瓣账号",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
            CircleIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "关闭",
                onClick = onClose,
                size = 34.dp,
                iconSize = 17.dp,
                background = palette.inset,
                border = palette.border,
                tint = palette.textSecondary
            )
        }
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                DoubanCover(
                    url = item.coverUrl,
                    fallbackIcon = mediaIcon(type),
                    modifier = Modifier.width(84.dp).height(118.dp),
                    shape = RoundedCornerShape(16.dp),
                    iconSize = 28.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = palette.textPrimary,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("media-composer-detail-title")
                    )
                    val meta = listOf(item.creator, item.year).filter { it.isNotBlank() }.joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = meta,
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "豆瓣评分",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = doubanRating ?: "暂无评分",
                            color = if (doubanRating != null) palette.textPrimary else palette.textTertiary,
                            fontSize = if (doubanRating != null) 16.sp else 12.sp,
                            fontWeight = if (doubanRating != null) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.testTag("media-composer-detail-rating")
                        )
                        val count = item.ratingCount
                        if (doubanRating != null && count != null && count > 0) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "$count 人评价",
                                color = palette.textTertiary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel(text = "标记状态")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MediaStatus.entries.forEach { option ->
                        FilterPill(
                            text = option.labelFor(type),
                            selected = status == option,
                            accent = accent,
                            modifier = Modifier.testTag("media-composer-status-${option.name}"),
                            onClick = { onStatusChange(option) }
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel(text = "我的评分")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingStars(
                        rating = rating,
                        accent = accent,
                        starSize = 16.dp,
                        onRatingChange = onRatingChange
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (rating > 0) "$rating.0" else "暂无评分",
                        color = if (rating > 0) accent else palette.textTertiary,
                        fontSize = 13.sp,
                        fontWeight = if (rating > 0) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.testTag("media-composer-my-rating")
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel(text = "短评", trailing = "${review.trim().length}/1000")
                InspoTextField(
                    value = review,
                    onValueChange = onReviewChange,
                    modifier = Modifier.fillMaxWidth().testTag("media-composer-review"),
                    placeholder = "写点短评…",
                    singleLine = false,
                    minHeight = 92.dp,
                    accent = accent,
                    maxLength = 1000
                )
            }
            error?.let { message ->
                Text(
                    text = message,
                    color = palette.danger,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.testTag("media-composer-error")
                )
            }
            notice?.let { message ->
                Text(
                    text = message,
                    color = accent,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("media-composer-notice")
                )
            }
            val interaction = remember { MutableInteractionSource() }
            Surface(
                onClick = onSave,
                enabled = !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(interaction, pressedScale = 0.97f, enabled = !saving)
                    .testTag("media-composer-detail-save"),
                shape = CircleShape,
                color = accent,
                contentColor = palette.onAccent,
                tonalElevation = 0.dp,
                interactionSource = interaction
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = palette.onAccent,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "正在同步…",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(
                            text = "保存并同步豆瓣",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaResultRow(
    item: DoubanSearchResult,
    type: MediaType,
    addedStatus: MediaStatus?,
    onClick: () -> Unit
) {
    val palette = LocalInspoPalette.current
    val rating = DoubanApi.formatRating(item.rating)
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("media-result-${item.id}"),
        shape = RoundedCornerShape(20.dp),
        color = palette.inset,
        contentColor = palette.textPrimary,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DoubanCover(
                url = item.coverUrl,
                fallbackIcon = mediaIcon(type),
                modifier = Modifier.width(46.dp).height(64.dp),
                shape = RoundedCornerShape(12.dp),
                iconSize = 20.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.creator.isNotBlank() || item.year.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = listOf(item.creator, item.year).filter { it.isNotBlank() }.joinToString(" · "),
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (rating != null) "豆瓣 $rating" else "豆瓣 暂无评分",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.width(10.dp))
            if (addedStatus != null) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = if (palette.dark) 0.16f else 0.11f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = addedStatus.labelFor(type),
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = if (palette.dark) 0.16f else 0.11f))
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "详情",
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
