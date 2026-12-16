package com.inspirations.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.DoubanApi
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.labelFor
import com.inspirations.app.ui.components.CircleIconButton
import com.inspirations.app.ui.components.DoubanCover
import com.inspirations.app.ui.components.FieldLabel
import com.inspirations.app.ui.components.FilterPill
import com.inspirations.app.ui.components.GlassCard
import com.inspirations.app.ui.components.InspoBackground
import com.inspirations.app.ui.components.InspoTextField
import com.inspirations.app.ui.components.RatingStars
import com.inspirations.app.ui.components.TagChip
import com.inspirations.app.ui.components.mediaIcon
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.ui.theme.pressScale
import com.inspirations.app.util.Dates
import kotlinx.coroutines.launch

@Composable
fun MediaDetailScreen(
    entry: MediaEntry,
    onBack: () -> Unit,
    onOpenDouban: () -> Unit,
    mediaTerm: String = "书影音游",
    onSave: suspend (MediaStatus, Int, String) -> Result<Unit> = { _, _, _ -> Result.success(Unit) }
) {
    val palette = LocalInspoPalette.current
    val accent = palette.accent
    val scope = rememberCoroutineScope()
    val doubanRating = DoubanApi.formatRating(entry.doubanRating)

    var statusName by rememberSaveable(entry.id, entry.status, entry.rating, entry.review) { mutableStateOf(entry.status.name) }
    var rating by rememberSaveable(entry.id, entry.status, entry.rating, entry.review) { mutableStateOf(entry.rating) }
    var review by rememberSaveable(entry.id, entry.status, entry.rating, entry.review) { mutableStateOf(entry.review) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val status = remember(statusName) { runCatching { MediaStatus.valueOf(statusName) }.getOrDefault(entry.status) }
    val canSync = entry.doubanId.isNotBlank()

    fun save() {
        if (saving || !canSync) return
        scope.launch {
            saving = true
            error = null
            notice = null
            val result = onSave(status, if (status == MediaStatus.WISH) 0 else rating, review)
            saving = false
            result.fold(
                onSuccess = { notice = "已保存并同步到豆瓣" },
                onFailure = { error = "保存失败：${it.message ?: "请稍后重试"}" }
            )
        }
    }

    InspoBackground(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(
                    icon = Icons.Rounded.KeyboardArrowLeft,
                    contentDescription = "返回",
                    onClick = onBack,
                    size = 42.dp,
                    iconSize = 24.dp
                )
                Text(
                    text = "${mediaTerm}详情",
                    color = palette.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).testTag("media-detail-title")
                )
                Spacer(Modifier.size(42.dp))
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    DoubanCover(
                        url = entry.coverUrl,
                        fallbackIcon = mediaIcon(entry.type),
                        modifier = Modifier.width(112.dp).height(156.dp),
                        shape = RoundedCornerShape(20.dp),
                        iconSize = 36.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = if (palette.dark) 0.14f else 0.10f),
                                contentColor = accent,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = entry.type.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = palette.inset,
                                contentColor = palette.textSecondary,
                                border = BorderStroke(1.dp, palette.border),
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = status.labelFor(entry.type),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = entry.title,
                            color = palette.textPrimary,
                            fontSize = 21.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("media-detail-name")
                        )
                        if (entry.creator.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = entry.creator,
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "标记于 ${Dates.fullDate(entry.date)}",
                            color = palette.textTertiary,
                            fontSize = 11.sp
                        )
                    }
                }

                if (entry.doubanSubtitle.isNotBlank()) {
                    Text(
                        text = entry.doubanSubtitle,
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel(text = "标记状态")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MediaStatus.entries.forEach { option ->
                            FilterPill(
                                text = option.labelFor(entry.type),
                                selected = status == option,
                                accent = accent,
                                modifier = Modifier.testTag("media-detail-status-${option.name}"),
                                onClick = {
                                    statusName = option.name
                                    if (option == MediaStatus.WISH) rating = 0
                                    error = null
                                    notice = null
                                }
                            )
                        }
                    }
                }

                GlassCard(
                    contentPadding = PaddingValues(16.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "我的评分",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RatingStars(
                                    rating = rating,
                                    accent = accent,
                                    starSize = 16.dp,
                                    onRatingChange = {
                                        rating = if (status == MediaStatus.WISH) 0 else it
                                        error = null
                                        notice = null
                                    }
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (rating > 0) "$rating.0" else "暂无评分",
                                    color = if (rating > 0) accent else palette.textTertiary,
                                    fontSize = 13.sp,
                                    fontWeight = if (rating > 0) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.testTag("media-detail-my-rating")
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "豆瓣评分",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(Modifier.height(5.dp))
                            if (doubanRating != null) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = doubanRating,
                                        color = palette.textPrimary,
                                        fontSize = 24.sp,
                                        lineHeight = 26.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "分",
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(bottom = 3.dp)
                                    )
                                }
                                val count = entry.doubanRatingCount
                                if (count != null && count > 0) {
                                    Text(
                                        text = "$count 人评价",
                                        color = palette.textTertiary,
                                        fontSize = 10.sp
                                    )
                                }
                            } else {
                                Text(
                                    text = "暂无评分",
                                    color = palette.textTertiary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.testTag("media-detail-douban-rating")
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel(text = "短评", trailing = "${review.trim().length}/1000")
                    InspoTextField(
                        value = review,
                        onValueChange = {
                            review = it
                            error = null
                            notice = null
                        },
                        modifier = Modifier.fillMaxWidth().testTag("media-detail-review-input"),
                        placeholder = "写点短评…",
                        singleLine = false,
                        minHeight = 112.dp,
                        accent = accent,
                        maxLength = 1000
                    )
                }

                if (entry.tags.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FieldLabel(text = "标签", trailing = "${entry.tags.size} 个")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            entry.tags.forEach { tag -> TagChip(text = tag) }
                        }
                    }
                }

                error?.let { message ->
                    Text(
                        text = message,
                        color = palette.danger,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.testTag("media-detail-error")
                    )
                }

                notice?.let { message ->
                    Text(
                        text = message,
                        color = accent,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("media-detail-notice")
                    )
                }

                if (canSync) {
                    val saveInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { save() },
                        enabled = !saving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(saveInteraction, pressedScale = 0.97f, enabled = !saving)
                            .testTag("media-detail-save"),
                        shape = CircleShape,
                        color = accent,
                        contentColor = palette.onAccent,
                        tonalElevation = 0.dp,
                        interactionSource = saveInteraction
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

                if (entry.doubanId.isNotBlank()) {
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onOpenDouban,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(interaction, pressedScale = 0.97f)
                            .testTag("media-detail-open-douban"),
                        shape = CircleShape,
                        color = palette.card,
                        contentColor = palette.textPrimary,
                        border = BorderStroke(1.dp, palette.border),
                        tonalElevation = 0.dp,
                        interactionSource = interaction
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 13.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowOutward,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "在豆瓣打开",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
