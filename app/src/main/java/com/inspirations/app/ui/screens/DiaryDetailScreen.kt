package com.inspirations.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.ui.components.DiaryMediaViewer
import com.inspirations.app.ui.components.DiaryRichMedia
import com.inspirations.app.ui.components.EditorTopBar
import com.inspirations.app.ui.components.InspoBackground
import com.inspirations.app.ui.components.TagChip
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.util.Dates

@Composable
fun DiaryDetailScreen(
    entry: DiaryEntry,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    val palette = LocalInspoPalette.current
    val accent = palette.accent
    var viewerMedia by remember(entry.id) { mutableStateOf<String?>(null) }
    val date = Dates.parseOrToday(entry.date)
    val dateLabel = buildString {
        if (date.year != Dates.today().year) append("${date.year}年")
        append(Dates.monthDay(date))
        append(" · ")
        append(Dates.weekdayShort(date))
        append(" · ")
        append(Dates.timeLabel(entry.createdAt))
    }

    InspoBackground(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            EditorTopBar(
                title = "日记详情",
                onBack = onBack,
                actionLabel = "编辑",
                onAction = onEdit,
                actionModifier = Modifier.testTag("diary-detail-edit")
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                            modifier = Modifier.testTag("diary-detail-time")
                        )
                    }
                    if (entry.title.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = entry.title,
                            color = palette.textPrimary,
                            fontSize = 24.sp,
                            lineHeight = 31.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            modifier = Modifier.testTag("diary-detail-title")
                        )
                    }
                    if (entry.content.isNotBlank()) {
                        Spacer(Modifier.height(if (entry.title.isNotBlank()) 10.dp else 12.dp))
                        Text(
                            text = entry.content,
                            color = palette.textPrimary,
                            fontSize = 16.sp,
                            lineHeight = 27.sp,
                            modifier = Modifier.testTag("diary-detail-content")
                        )
                    }
                }

                if (entry.images.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diary-detail-media"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        entry.images.forEach { name ->
                            DiaryRichMedia(
                                name = name,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { viewerMedia = name }
                            )
                        }
                    }
                }

                if (entry.tags.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "标签",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            entry.tags.forEach { tag ->
                                TagChip(text = tag, accent = accent)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.padding(end = 6.dp).height(14.dp).width(14.dp)
                        )
                        Text(
                            text = "评论",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (entry.comments.isEmpty()) "还没有评论" else "${entry.comments.size} 条",
                            color = palette.textTertiary,
                            fontSize = 11.sp
                        )
                    }
                    if (entry.comments.isNotEmpty()) {
                        entry.comments.forEach { comment ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = palette.card,
                                border = BorderStroke(1.dp, palette.border),
                                tonalElevation = 0.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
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
                            }
                        }
                    }
                }

                Text(
                    text = "创建于 ${Dates.fullDate(entry.date)} ${Dates.timeLabel(entry.createdAt)} · 最后修改 ${Dates.timeLabel(entry.updatedAt)}",
                    color = palette.textTertiary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
    viewerMedia?.let { name ->
        DiaryMediaViewer(name = name, onDismiss = { viewerMedia = null })
    }
}