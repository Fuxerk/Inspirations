package com.inspirations.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.AppData
import com.inspirations.app.data.DoubanApi
import com.inspirations.app.data.DoubanSession
import com.inspirations.app.data.MediaDisplay
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.MediaType
import com.inspirations.app.data.labelFor
import com.inspirations.app.ui.components.AppIconTile
import com.inspirations.app.ui.components.DoubanCover
import com.inspirations.app.ui.components.EmptyState
import com.inspirations.app.ui.components.FilterPill
import com.inspirations.app.ui.components.GlassCard
import com.inspirations.app.ui.components.RatingStars
import com.inspirations.app.ui.components.ScreenHeader
import com.inspirations.app.ui.components.SectionTitle
import com.inspirations.app.ui.components.TagChip
import com.inspirations.app.ui.components.mediaIcon
import com.inspirations.app.ui.components.tapHapticFeedback
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.ui.theme.pressScale
import com.inspirations.app.util.Dates
import kotlinx.coroutines.launch

private fun genericStatusLabel(status: MediaStatus): String = when (status) {
    MediaStatus.WISH -> "想要"
    MediaStatus.DOING -> "正在"
    MediaStatus.DONE -> "已经"
}

/**
 * 书影音游呈现当前登录豆瓣账号的收藏（想看 / 在看 / 看过等）。
 * 数据由 AppViewModel 通过豆瓣接口拉取并缓存在 AppData.media 中；
 * 右下角新建按钮在底部输入面板内搜索豆瓣条目并标记想看 / 在看 / 看过，同时同步到豆瓣。
 */
@Composable
fun MediaScreen(
    data: AppData,
    listState: LazyListState,
    doubanSession: DoubanSession?,
    loginTick: Int,
    onNewMedia: () -> Unit,
    onOpenMedia: (MediaEntry) -> Unit,
    onDoubanLogin: suspend (String) -> Result<DoubanSession>,
    onDoubanLogout: () -> Unit,
    onRefreshDouban: suspend (Boolean) -> Result<Int>,
    onSearch: () -> Unit = {}
) {
    val palette = LocalInspoPalette.current
    val scope = rememberCoroutineScope()

    var showLogin by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var forceNext by remember { mutableStateOf(false) }
    var handledLoginTick by remember { mutableIntStateOf(loginTick) }
    var statusFilterName by rememberSaveable { mutableStateOf<String?>(null) }
    var typeFilterName by rememberSaveable { mutableStateOf<String?>(null) }
    var accountMenuOpen by remember { mutableStateOf(false) }

    val statusFilter = remember(statusFilterName) { statusFilterName?.let { runCatching { MediaStatus.valueOf(it) }.getOrNull() } }
    val typeFilter = remember(typeFilterName) { typeFilterName?.let { runCatching { MediaType.valueOf(it) }.getOrNull() } }
    val allMedia = remember(data.media) { MediaDisplay.sort(data.media) }
    val filtered = remember(allMedia, statusFilter, typeFilter) {
        MediaDisplay.filter(allMedia, statusFilter, typeFilter)
    }
    val typeScoped = remember(allMedia, statusFilter) {
        MediaDisplay.scopedByStatus(allMedia, statusFilter)
    }
    val statusScoped = remember(allMedia, typeFilter) {
        MediaDisplay.scopedByType(allMedia, typeFilter)
    }
    val typeCounts = remember(allMedia, statusFilter) {
        MediaDisplay.typeCounts(allMedia, statusFilter)
    }
    val statusCounts = remember(allMedia, typeFilter) {
        MediaDisplay.statusCounts(allMedia, typeFilter)
    }
    val orderedTypes = remember(allMedia, statusFilter) {
        MediaDisplay.orderedTypes(allMedia, statusFilter)
    }
    val session = doubanSession
    val sessionUid = session?.uid

    // 进入页面或切换账号时读取收藏；2 分钟内复用缓存
    LaunchedEffect(sessionUid, retryNonce) {
        if (sessionUid == null) {
            loading = false
            refreshing = false
            error = null
        } else {
            loading = data.media.isEmpty()
            refreshing = true
            error = null
            val force = forceNext
            forceNext = false
            val result = onRefreshDouban(force)
            result.onFailure { error = it.message ?: "读取豆瓣标记失败" }
            loading = false
            refreshing = false
        }
    }

    // 新建面板未登录时点击「去登录」：弹出豆瓣登录弹窗
    LaunchedEffect(loginTick) {
        if (loginTick != handledLoginTick) {
            handledLoginTick = loginTick
            showLogin = true
        }
    }

    fun refreshCollections() {
        if (sessionUid == null || refreshing) return
        scope.launch {
            refreshing = true
            error = null
            onRefreshDouban(true).onFailure { error = it.message ?: "读取豆瓣标记失败" }
            refreshing = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("media-list"),
        state = listState,
        contentPadding = PaddingValues(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "media-header") {
            ScreenHeader(
                title = MediaDisplay.mediaTerm(allMedia),
                subtitle = when {
                    session == null -> "豆瓣"
                    else -> "豆瓣 · ${allMedia.size} 条标记"
                },
                onSearch = onSearch,
                trailing = if (session != null) {
                    {
                        Box {
                            Surface(
                                onClick = { accountMenuOpen = true },
                                modifier = Modifier.testTag("media-account-chip"),
                                shape = RoundedCornerShape(18.dp),
                                color = palette.card,
                                contentColor = palette.textPrimary,
                                border = BorderStroke(1.dp, palette.border),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 9.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (refreshing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            color = palette.accent,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.ManageAccounts,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = session.name,
                                        color = palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 84.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "账号菜单",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = accountMenuOpen,
                                onDismissRequest = { accountMenuOpen = false },
                                modifier = Modifier.tapHapticFeedback()
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (refreshing) "正在同步…" else "刷新豆瓣标记", fontSize = 14.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    enabled = !refreshing,
                                    onClick = {
                                        accountMenuOpen = false
                                        refreshCollections()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("退出豆瓣登录", fontSize = 14.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Logout,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        accountMenuOpen = false
                                        onDoubanLogout()
                                        statusFilterName = null
                                        typeFilterName = null
                                        error = null
                                    }
                                )
                            }
                        }
                    }
                } else {
                    null
                }
            )
        }

        if (session == null) {
            item(key = "media-login") {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppIconTile(
                            icon = Icons.Rounded.Language,
                            accent = palette.accent,
                            size = 54.dp,
                            iconSize = 25.dp
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "登录后查看豆瓣标记",
                            color = palette.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "同步想看、在看、看过",
                            color = palette.textSecondary,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(20.dp))
                        val interaction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { showLogin = true },
                            modifier = Modifier.pressScale(interaction, pressedScale = 0.96f),
                            shape = CircleShape,
                            color = palette.accent,
                            contentColor = palette.onAccent,
                            tonalElevation = 0.dp,
                            interactionSource = interaction
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Login,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "登录豆瓣",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            error?.let { message ->
                item(key = "media-error") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.danger.copy(alpha = if (palette.dark) 0.11f else 0.08f))
                            .clickable {
                                forceNext = true
                                retryNonce += 1
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Error,
                            contentDescription = null,
                            tint = palette.danger,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = message,
                            color = palette.danger,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "重试",
                            color = palette.danger,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            when {
                loading && allMedia.isEmpty() -> {
                    item(key = "media-loading") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 44.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = palette.accent,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(text = "正在读取豆瓣标记…", color = palette.textSecondary, fontSize = 13.sp)
                        }
                    }
                }

                allMedia.isEmpty() && !refreshing && error == null -> {
                    item(key = "media-empty") {
                        EmptyState(
                            icon = Icons.Rounded.MovieFilter,
                            title = "豆瓣标记为空",
                            accent = palette.accent,
                            actionLabel = "添加标记",
                            onAction = onNewMedia,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                allMedia.isNotEmpty() -> {
                    item(key = "media-type-filters") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterPill(
                                text = "全部类型 ${typeScoped.size}",
                                selected = typeFilter == null,
                                accent = palette.accent,
                                onClick = { typeFilterName = null }
                            )
                            orderedTypes.forEach { type ->
                                val count = typeCounts[type] ?: 0
                                FilterPill(
                                    text = "${type.label} $count",
                                    selected = typeFilter == type,
                                    accent = palette.accent,
                                    leadingIcon = mediaIcon(type),
                                    onClick = { typeFilterName = if (typeFilter == type) null else type.name }
                                )
                            }
                        }
                    }

                    item(key = "media-status-filters") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterPill(
                                text = "全部 ${statusScoped.size}",
                                selected = statusFilter == null,
                                accent = palette.accent,
                                onClick = { statusFilterName = null }
                            )
                            MediaStatus.entries.forEach { status ->
                                val label = typeFilter?.let { status.labelFor(it) } ?: genericStatusLabel(status)
                                val count = statusCounts[status] ?: 0
                                FilterPill(
                                    text = "$label $count",
                                    selected = statusFilter == status,
                                    accent = palette.accent,
                                    onClick = { statusFilterName = if (statusFilter == status) null else status.name }
                                )
                            }
                        }
                    }

                    item(key = "media-section") {
                        SectionTitle(
                            title = "我的标记",
                            subtitle = "${filtered.size} 条",
                            modifier = Modifier.padding(horizontal = 20.dp).padding(top = 2.dp)
                        )
                    }

                    if (filtered.isEmpty()) {
                        item(key = "media-filter-empty") {
                            EmptyState(
                                icon = Icons.Rounded.FilterList,
                                title = "没有符合条件的标记",
                                accent = palette.accent,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    } else {
                        items(items = filtered, key = { it.id }) { entry ->
                            DoubanMediaCard(
                                entry = entry,
                                onClick = { onOpenMedia(entry) },
                                modifier = Modifier.animateItem().padding(horizontal = 20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLogin) {
        DoubanLoginDialog(
            onDismiss = { showLogin = false },
            onSubmitCookie = onDoubanLogin,
            onLoggedIn = { showLogin = false }
        )
    }
}

@Composable
private fun DoubanMediaCard(
    entry: MediaEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    val doubanRating = DoubanApi.formatRating(entry.doubanRating)
    GlassCard(
        modifier = modifier.testTag("media-card-${entry.id}"),
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.Top) {
            DoubanCover(
                url = entry.coverUrl,
                fallbackIcon = mediaIcon(entry.type),
                modifier = Modifier.width(70.dp).height(96.dp),
                shape = RoundedCornerShape(16.dp),
                iconSize = 28.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.type.label,
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = entry.status.labelFor(entry.type),
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = Dates.shortDate(entry.date),
                        color = palette.textTertiary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "查看详情",
                        tint = palette.textTertiary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = entry.title,
                    color = palette.textPrimary,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.creator.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = entry.creator,
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entry.rating > 0) {
                        RatingStars(rating = entry.rating, accent = palette.accent, starSize = 13.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${entry.rating}.0",
                            color = palette.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (doubanRating != null) {
                        if (entry.rating > 0) Spacer(Modifier.width(10.dp))
                        Text(
                            text = "豆瓣 $doubanRating",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (entry.rating == 0 && doubanRating == null) {
                        Text(
                            text = "暂无评分",
                            color = palette.textTertiary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
        if (entry.review.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = entry.review,
                color = palette.textSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (entry.tags.isNotEmpty()) {
            Spacer(Modifier.height(11.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                entry.tags.take(4).forEach { tag -> TagChip(text = tag) }
            }
        }
    }
}
