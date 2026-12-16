package com.inspirations.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertChart
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.AppData
import com.inspirations.app.data.ThemeMode
import com.inspirations.app.ui.components.AppIconTile
import com.inspirations.app.ui.components.CircleIconButton
import com.inspirations.app.ui.components.ConfirmDialog
import com.inspirations.app.ui.components.GlassCard
import com.inspirations.app.ui.components.InspoBackground
import com.inspirations.app.ui.components.SectionTitle
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.util.Dates
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.inspirations.app.R

private data class Notice(val text: String, val ok: Boolean)

@Composable
fun SettingsScreen(
    data: AppData,
    currentDark: Boolean,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAutoDiaryOnLaunch: (Boolean) -> Unit,
    onExport: suspend (Uri) -> Result<Unit>,
    onReadBackup: suspend (Uri) -> Result<AppData>,
    onApplyImport: (AppData) -> Unit,
    onDiscardImport: () -> Unit = {},
    onClearAll: () -> Unit,
    onOpenTrash: () -> Unit = {}
) {
    val palette = LocalInspoPalette.current
    val scope = rememberCoroutineScope()
    var notice by remember { mutableStateOf<Notice?>(null) }
    var busy by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<AppData?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                val result = onExport(uri)
                busy = false
                notice = result.fold(
                    onSuccess = {
                        Notice(
                            "备份已导出：${data.diaries.size} 篇日记、${data.media.size} 条书影音、${data.todos.size} 项待办、${data.counters.size} 个计数、回收站 ${data.trash.size} 项，包含日记图片 / GIF / 视频原文件。",
                            true
                        )
                    },
                    onFailure = { Notice("导出失败：${it.message ?: "无法写入所选文件"}", false) }
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            busy = true
            notice = Notice("正在读取备份文件，请稍候…", true)
            scope.launch {
                val result = onReadBackup(uri)
                busy = false
                result.fold(
                    onSuccess = { pendingImport = it },
                    onFailure = { notice = Notice("导入失败：${it.message ?: "文件格式不正确"}", false) }
                )
            }
        }
    }

    InspoBackground(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings-list")
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings-header") {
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
                            text = "设置",
                            color = palette.textPrimary,
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.7).sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "版本 1.0.0",
                            color = palette.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            notice?.let { current ->
                item(key = "settings-notice") {
                    val accent = if (current.ok) palette.accent else palette.danger
                    val shape = RoundedCornerShape(18.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(shape)
                            .background(accent.copy(alpha = if (palette.dark) 0.13f else 0.09f))
                            .border(1.dp, accent.copy(alpha = 0.28f), shape)
                            .padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (current.ok) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = current.text,
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.weight(1f)
                        )
                        CircleIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "关闭提示",
                            onClick = { notice = null },
                            size = 28.dp,
                            iconSize = 14.dp,
                            background = Color.Transparent,
                            border = null,
                            tint = palette.textSecondary
                        )
                    }
                }
            }

            item(key = "settings-appearance-title") {
                SectionTitle(
                    title = "外观",
                    modifier = Modifier.padding(horizontal = 20.dp).padding(top = 4.dp)
                )
            }

            item(key = "settings-appearance") {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.BrightnessAuto,
                            label = "跟随系统",
                            selected = data.themeMode == ThemeMode.SYSTEM,
                            accent = palette.accent,
                            onClick = { onSetThemeMode(ThemeMode.SYSTEM) }
                        )
                        ThemeTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.LightMode,
                            label = "浅色",
                            selected = data.themeMode == ThemeMode.LIGHT,
                            accent = palette.accent,
                            onClick = { onSetThemeMode(ThemeMode.LIGHT) }
                        )
                        ThemeTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.DarkMode,
                            label = "深色",
                            selected = data.themeMode == ThemeMode.DARK,
                            accent = palette.accent,
                            onClick = { onSetThemeMode(ThemeMode.DARK) }
                        )
                    }
                    Spacer(Modifier.height(13.dp))
                    Text(
                        text = if (currentDark) "当前正在使用深色外观" else "当前正在使用浅色外观",
                        color = palette.textTertiary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            item(key = "settings-diary-title") {
                SectionTitle(
                    title = "日记",
                    modifier = Modifier.padding(horizontal = 20.dp).padding(top = 6.dp)
                )
            }

            item(key = "settings-diary") {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    SettingSwitchRow(
                        icon = Icons.Rounded.AutoStories,
                        accent = palette.accent,
                        title = "启动时自动写日记",
                        subtitle = if (data.autoDiaryOnLaunch) {
                            "已开启：每次启动应用会自动打开新建日记面板"
                        } else {
                            "已关闭：启动应用时不自动新建日记"
                        },
                        checked = data.autoDiaryOnLaunch,
                        enabled = !busy,
                        testTag = "settings-auto-diary-switch",
                        onCheckedChange = { next ->
                            onSetAutoDiaryOnLaunch(next)
                            notice = Notice(
                                if (next) "已开启启动时自动写日记，下次启动会自动打开新建日记面板写日记。"
                                else "已关闭启动时自动写日记。",
                                true
                            )
                        }
                    )
                }
            }

            item(key = "settings-data-title") {
                SectionTitle(
                    title = "数据管理",
                    subtitle = "本机存储",
                    modifier = Modifier.padding(horizontal = 20.dp).padding(top = 6.dp)
                )
            }

            item(key = "settings-data") {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    SettingActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        accent = palette.accent,
                        title = "回收站",
                        subtitle = if (data.trash.isEmpty()) {
                            "暂无已删除记录，删除的内容会保留 30 天"
                        } else {
                            "共 ${data.trash.size} 项已删除记录，保留 30 天后自动彻底删除"
                        },
                        enabled = !busy,
                        testTag = "settings-trash-entry",
                        onClick = {
                            notice = null
                            onOpenTrash()
                        }
                    )
                    SettingDivider()
                    SettingActionRow(
                        icon = Icons.Rounded.Upload,
                        accent = palette.accent,
                        title = if (busy) "正在处理…" else "导出数据",
                        subtitle = "将全部记录与图片 / GIF / 视频打包导出为 ZIP 备份",
                        enabled = !busy,
                        onClick = {
                            notice = null
                            exportLauncher.launch("inspirations-backup-${Dates.fileStamp()}.zip")
                        }
                    )
                    SettingDivider()
                    SettingActionRow(
                        icon = Icons.Rounded.Download,
                        accent = palette.accent,
                        title = if (busy) "正在处理…" else "导入数据",
                        subtitle = "仅支持本应用导出的 ZIP 备份，导入后覆盖当前全部数据",
                        enabled = !busy,
                        onClick = {
                            notice = null
                            importLauncher.launch(arrayOf("*/*"))
                        }
                    )
                    SettingDivider()
                    SettingActionRow(
                        icon = Icons.Rounded.DeleteForever,
                        accent = palette.danger,
                        title = "清空全部数据",
                        subtitle = "移除所有记录与回收站内容",
                        enabled = !busy,
                        onClick = { confirmClear = true }
                    )
                }
            }

            item(key = "settings-about-title") {
                SectionTitle(
                    title = "关于",
                    modifier = Modifier.padding(horizontal = 20.dp).padding(top = 6.dp)
                )
            }

            item(key = "settings-about") {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.accent.copy(alpha = if (palette.dark) 0.16f else 0.12f))
                                .border(1.dp, palette.accent.copy(alpha = 0.26f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_about_logo),
                                contentDescription = "应用图标",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                                    .testTag("about-logo")
                            )
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Inspirations",
                                color = palette.textPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "版本 1.0.0",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.border)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "一款克制、安静的个人记录应用。把日常写进日记，把计划交给待办，把习惯留在计数里，也把看过的书、影、音、游标记在同一个地方。",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    AboutLine(Icons.Rounded.AutoStories, "日记、待办与计数：随手记录，按自己的节奏回顾")
                    Spacer(Modifier.height(10.dp))
                    AboutLine(Icons.Rounded.AutoAwesome, "书影音游：同步豆瓣标记，集中整理你的标记")
                    Spacer(Modifier.height(10.dp))
                    AboutLine(Icons.Rounded.InsertChart, "统计：总计 / 年度 / 月度总览，活跃与连续天数、分布柱状图、53 周热力图、那年今天与随机漫步")
                    Spacer(Modifier.height(10.dp))
                    AboutLine(Icons.Rounded.Lock, "数据与隐私：内容只保存在本机，支持 ZIP 备份与恢复")
                    Spacer(Modifier.height(10.dp))
                    AboutLine(Icons.Rounded.DeleteOutline, "回收站：删除的记录保留 30 天，可随时恢复")
                    Spacer(Modifier.height(10.dp))
                    AboutLine(Icons.Rounded.Palette, "外观：浅色 / 深色随心切换，图标与启动页跟随系统")
                }
            }

        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "清空全部数据？",
            message = "所有日记、书影音、待办与计数，以及回收站中的内容都会被永久删除，无法恢复。建议先导出备份。",
            confirmText = "清空",
            onConfirm = {
                confirmClear = false
                onClearAll()
                notice = Notice("全部记录与回收站已清空。", true)
            },
            onDismiss = { confirmClear = false },
            destructive = true,
            icon = Icons.Rounded.DeleteForever
        )
    }

    pendingImport?.let { imported ->
        ConfirmDialog(
            title = "导入这份备份？",
            message = "备份包含 ${imported.diaries.size} 篇日记、${imported.media.size} 条书影音、${imported.todos.size} 项待办、${imported.counters.size} 个计数、回收站 ${imported.trash.size} 项。备份中的日记图片 / GIF / 视频会一并恢复；导入后将覆盖当前全部数据，当前的外观与自动写日记设置会保留。",
            confirmText = "覆盖并导入",
            onConfirm = {
                pendingImport = null
                onApplyImport(imported)
                notice = Notice(
                    "导入成功：已恢复 ${imported.diaries.size} 篇日记、${imported.media.size} 条书影音、${imported.todos.size} 项待办、${imported.counters.size} 个计数与回收站 ${imported.trash.size} 项。",
                    true
                )
            },
            onDismiss = {
                pendingImport = null
                onDiscardImport()
            },
            destructive = true,
            icon = Icons.Rounded.Download
        )
    }
}

@Composable
private fun ThemeTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accent.copy(alpha = if (palette.dark) 0.17f else 0.11f) else palette.inset,
        contentColor = if (selected) accent else palette.textSecondary,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) accent.copy(alpha = 0.6f) else palette.border
        ),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 13.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else palette.textSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = label,
                color = if (selected) accent else palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val palette = LocalInspoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconTile(icon = icon, accent = accent, size = 40.dp, iconSize = 20.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (enabled) palette.textPrimary else palette.textTertiary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val palette = LocalInspoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconTile(icon = icon, accent = accent, size = 40.dp, iconSize = 20.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (enabled) palette.textPrimary else palette.textTertiary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun SettingDivider() {
    val palette = LocalInspoPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(1.dp)
            .background(palette.border)
    )
}

@Composable
private fun AboutLine(icon: ImageVector, text: String) {
    val palette = LocalInspoPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            color = palette.textSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}
