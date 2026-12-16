package com.inspirations.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InsertChart
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.AppData
import com.inspirations.app.data.MediaDisplay
import com.inspirations.app.data.MediaType
import com.inspirations.app.ui.components.AppIconTile
import com.inspirations.app.ui.components.CircleIconButton
import com.inspirations.app.ui.components.GlassCard
import com.inspirations.app.ui.components.GradientCard
import com.inspirations.app.ui.components.MetaPill
import com.inspirations.app.ui.components.ProgressBar
import com.inspirations.app.ui.components.ScreenHeader
import com.inspirations.app.ui.components.SectionTitle
import com.inspirations.app.ui.components.mediaAccentKey
import com.inspirations.app.ui.components.mediaIcon
import com.inspirations.app.ui.theme.InspoPalette
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.ui.theme.Motion
import com.inspirations.app.util.Dates
import com.inspirations.app.util.DayActivity
import com.inspirations.app.util.DayDetailItem
import com.inspirations.app.util.HeatmapWeek
import com.inspirations.app.util.MemoryItem
import com.inspirations.app.util.MemoryKind
import com.inspirations.app.util.MonthSummary
import com.inspirations.app.util.OnThisDayYear
import com.inspirations.app.util.StatsCalc
import com.inspirations.app.util.StatsTotals
import com.inspirations.app.util.TotalSummary
import com.inspirations.app.util.YearOverview
import com.inspirations.app.util.YearSummary
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private val walkLaunchSeed = Random.nextLong()

@Composable
fun StatsScreen(
    data: AppData,
    listState: LazyListState,
    onSearch: () -> Unit = {},
    onOpenMemory: (MemoryItem) -> Unit = {},
    onAddComment: (String, String) -> Unit = { _, _ -> },
    onDeleteComment: (String, String) -> Unit = { _, _ -> }
) {
    val palette = LocalInspoPalette.current
    val today = remember { Dates.today() }
    val currentMonth = remember(today) { YearMonth.from(today) }

    val activity = remember(data) { StatsCalc.activityMap(data) }
    val onThisDay = remember(data, today) { StatsCalc.onThisDay(data, today) }
    val memories = remember(data) { StatsCalc.allMemories(data) }

    // 总览（年度 / 月度 / 总计可切换）
    var overviewModeName by rememberSaveable { mutableStateOf(OverviewMode.YEAR.name) }
    val overviewMode = remember(overviewModeName) {
        runCatching { OverviewMode.valueOf(overviewModeName) }.getOrDefault(OverviewMode.YEAR)
    }
    var selectedYear by rememberSaveable { mutableIntStateOf(today.year) }
    val minYear = remember(data) { StatsCalc.earliestYear(data) }

    // 月度选择（顶部月度总览）
    var selectedMonthValue by rememberSaveable { mutableStateOf(currentMonth.toString()) }
    val selectedMonth = remember(selectedMonthValue) {
        runCatching { YearMonth.parse(selectedMonthValue) }.getOrDefault(currentMonth)
    }
    val minMonth = remember(data, currentMonth) {
        minOf(StatsCalc.earliestMonth(data), currentMonth.minusMonths(24))
    }

    // 热力图
    var selectedHeatIso by rememberSaveable { mutableStateOf(Dates.iso(today)) }
    val selectedHeatDate = remember(selectedHeatIso) { Dates.parseOrToday(selectedHeatIso) }
    val selectedDayDetails = remember(data, selectedHeatDate) { StatsCalc.dayDetails(data, selectedHeatDate) }
    val weeks = remember(today) { StatsCalc.heatmapWeeks(today, 53) }
    val heatScroll = rememberScrollState()
    LaunchedEffect(weeks) {
        snapshotFlow { heatScroll.maxValue }.filter { it > 0 }.first()
        heatScroll.scrollTo(heatScroll.maxValue)
    }


    // 随机漫步：每次启动应用或在应用回到前台时重新洗牌
    var walkRound by remember { mutableIntStateOf(0) }
    var walkStep by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        var seenResume = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (seenResume) {
                    walkRound += 1
                    walkStep = 0
                } else {
                    seenResume = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val walkPool = remember(memories, walkRound) {
        memories.shuffled(Random(walkLaunchSeed + walkRound * 7919L + 17L))
    }
    val walkCurrent = if (walkPool.isEmpty()) null else walkPool[walkStep.coerceAtLeast(0) % walkPool.size]
    var walkCommentTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    val walkCommentTarget = walkCommentTargetId?.let { id -> data.diaries.firstOrNull { it.id == id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("stats-list"),
        state = listState,
        contentPadding = PaddingValues(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "stats-header") {
            ScreenHeader(
                title = "统计",
                onSearch = onSearch
            )
        }

        item(key = "stats-overview") {
            val stats = remember(data, overviewMode, selectedYear, selectedMonth, today) {
                when (overviewMode) {
                    OverviewMode.YEAR -> yearOverviewStats(
                        overview = StatsCalc.yearOverview(data, selectedYear, today),
                        totals = StatsCalc.totals(data, selectedYear),
                        summary = StatsCalc.yearSummary(data, selectedYear, today),
                        today = today
                    )
                    OverviewMode.MONTH -> monthOverviewStats(
                        summary = StatsCalc.monthSummary(data, selectedMonth, today),
                        totals = StatsCalc.totalsForMonth(data, selectedMonth),
                        today = today
                    )
                    OverviewMode.ALL -> totalOverviewStats(
                        summary = StatsCalc.totalSummary(data, today),
                        totals = StatsCalc.totals(data),
                        today = today
                    )
                }
            }
            OverviewCard(
                stats = stats,
                onModeChange = { overviewModeName = it.name },
                canGoPrev = when (overviewMode) {
                    OverviewMode.YEAR -> selectedYear > minYear
                    OverviewMode.MONTH -> selectedMonth.isAfter(minMonth)
                    OverviewMode.ALL -> false
                },
                canGoNext = when (overviewMode) {
                    OverviewMode.YEAR -> selectedYear < today.year
                    OverviewMode.MONTH -> selectedMonth.isBefore(currentMonth)
                    OverviewMode.ALL -> false
                },
                onPrev = {
                    when (overviewMode) {
                        OverviewMode.YEAR -> selectedYear -= 1
                        OverviewMode.MONTH -> selectedMonthValue = selectedMonth.minusMonths(1).toString()
                        OverviewMode.ALL -> Unit
                    }
                },
                onNext = {
                    when (overviewMode) {
                        OverviewMode.YEAR -> selectedYear += 1
                        OverviewMode.MONTH -> selectedMonthValue = selectedMonth.plusMonths(1).toString()
                        OverviewMode.ALL -> Unit
                    }
                },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        item(key = "stats-heatmap") {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                SectionTitle(
                    title = "记录热力图",
                    subtitle = "过去一年"
                )
                Spacer(Modifier.height(10.dp))
                HeatmapCard(
                    weeks = weeks,
                    activity = activity,
                    selectedDate = selectedHeatDate,
                    onSelectDate = { selectedHeatIso = Dates.iso(it) },
                    today = today,
                    details = selectedDayDetails,
                    scrollState = heatScroll,
                    onOpen = { detail ->
                        onOpenMemory(
                            MemoryItem(
                                id = detail.id,
                                kind = detail.kind,
                                date = Dates.iso(selectedHeatDate),
                                title = detail.title,
                                subtitle = detail.subtitle,
                                body = ""
                            )
                        )
                    }
                )
            }
        }

        item(key = "stats-onthisday") {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                SectionTitle(
                    title = "那年今天",
                    subtitle = Dates.monthDay(today)
                )
                Spacer(Modifier.height(10.dp))
                OnThisDayCard(years = onThisDay, today = today, onOpen = onOpenMemory)
            }
        }

        item(key = "stats-walk") {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                SectionTitle(
                    title = "随机漫步"
                )
                Spacer(Modifier.height(10.dp))
                val walkDiary = walkCurrent
                    ?.takeIf { it.kind == MemoryKind.DIARY }
                    ?.let { item -> data.diaries.firstOrNull { "diary-${it.id}" == item.id } }
                RandomWalkCard(
                    current = walkCurrent,
                    poolSize = walkPool.size,
                    step = if (walkPool.isEmpty()) 0 else walkStep % walkPool.size,
                    commentCount = walkDiary?.comments?.size,
                    onCommentClick = { walkDiary?.let { walkCommentTargetId = it.id } },
                    onNext = {
                        if (walkPool.isNotEmpty()) {
                            if (walkStep + 1 >= walkPool.size) {
                                walkRound += 1
                                walkStep = 0
                            } else {
                                walkStep += 1
                            }
                        }
                    },
                    onOpen = { walkCurrent?.let(onOpenMemory) }
                )
            }
        }

        item(key = "stats-footer") {
            Text(
                text = "本地存储",
                color = palette.textTertiary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 2.dp)
            )
        }
    }

    if (walkCommentTarget != null) {
        DiaryCommentsSheet(
            entry = walkCommentTarget,
            onDismiss = { walkCommentTargetId = null },
            onAddComment = { text -> onAddComment(walkCommentTarget.id, text) },
            onDeleteComment = { commentId -> onDeleteComment(walkCommentTarget.id, commentId) }
        )
    }
}

private fun memoryAccent(palette: InspoPalette, item: MemoryItem): Color = when (item.kind) {
    MemoryKind.DIARY -> palette.accent
    MemoryKind.MEDIA -> palette.accent(mediaAccentKey(item.mediaType ?: MediaType.BOOK))
    MemoryKind.TODO -> palette.accent
    MemoryKind.COUNTER -> palette.accent
}

private fun memoryIcon(item: MemoryItem): ImageVector = when (item.kind) {
    MemoryKind.DIARY -> Icons.Rounded.AutoStories
    MemoryKind.MEDIA -> mediaIcon(item.mediaType ?: MediaType.BOOK)
    MemoryKind.TODO -> Icons.Rounded.CheckCircle
    MemoryKind.COUNTER -> Icons.Rounded.Numbers
}

// ---------- 总览（年度 / 月度） ----------

private enum class OverviewMode { YEAR, MONTH, ALL }

private data class OverviewStats(
    val mode: OverviewMode,
    val label: String,
    val title: String,
    val totalEvents: Int,
    val activeDays: Int,
    val longestStreak: Int,
    val currentStreak: Int,
    val diaries: Int,
    val media: Int,
    val todosDone: Int,
    val counterCheckIns: Int,
    val totals: StatsTotals,
    val chartTitle: String,
    val chartCounts: List<Int>,
    val chartLabels: List<String>,
    val bestIndex: Int?,
    val currentIndex: Int?,
    val bestSummary: String?,
    val mediaTypeCounts: Map<MediaType, Int>
)

private fun yearOverviewStats(
    overview: YearOverview,
    totals: StatsTotals,
    summary: YearSummary,
    today: LocalDate
): OverviewStats {
    val bestIndex = summary.bestMonth?.minus(1)
    return OverviewStats(
        mode = OverviewMode.YEAR,
        label = if (overview.year == today.year) "THIS YEAR · ${overview.year}" else "YEAR · ${overview.year}",
        title = "${overview.year}，你在 ${overview.activeDays} 天留下了",
        totalEvents = overview.totalEvents,
        activeDays = overview.activeDays,
        longestStreak = overview.longestStreak,
        currentStreak = overview.currentStreak,
        diaries = overview.diaries,
        media = overview.media,
        todosDone = overview.todosDone,
        counterCheckIns = overview.counterCheckIns,
        totals = totals,
        chartTitle = "月度分布",
        chartCounts = summary.monthlyCounts,
        chartLabels = (1..12).map { "${it}月" },
        bestIndex = bestIndex,
        currentIndex = if (overview.year == today.year) today.monthValue - 1 else null,
        bestSummary = bestIndex?.let { "最充实的是 ${it + 1} 月，留下 ${summary.monthlyCounts[it]} 条记录" },
        mediaTypeCounts = summary.mediaTypeCounts
    )
}

private fun monthOverviewStats(summary: MonthSummary, totals: StatsTotals, today: LocalDate): OverviewStats {
    val month = summary.month
    val currentMonth = YearMonth.from(today)
    val counts = summary.dailyCounts
    val lastDay = counts.size
    val bestIndex = counts.withIndex().maxByOrNull { it.value }?.takeIf { it.value > 0 }?.index
    val monthCode = "${month.year}.${month.monthValue.toString().padStart(2, '0')}"
    return OverviewStats(
        mode = OverviewMode.MONTH,
        label = if (month == currentMonth) "THIS MONTH · $monthCode" else "MONTH · $monthCode",
        title = "${Dates.monthTitle(month)}，你在 ${summary.activeDays} 天留下了",
        totalEvents = summary.totalEvents,
        activeDays = summary.activeDays,
        longestStreak = summary.longestStreak,
        currentStreak = summary.currentStreak,
        diaries = summary.diaryCount,
        media = summary.mediaCount,
        todosDone = summary.todoDoneCount,
        counterCheckIns = summary.counterCheckIns,
        totals = totals,
        chartTitle = "每日分布",
        chartCounts = counts,
        chartLabels = (1..lastDay).map { day ->
            if (day == 1 || day == 10 || day == 20 || day == lastDay) "${day}日" else ""
        },
        bestIndex = bestIndex,
        currentIndex = if (month == currentMonth) today.dayOfMonth - 1 else null,
        bestSummary = bestIndex?.let { "最充实的是 ${it + 1} 日，留下 ${counts[it]} 条记录" },
        mediaTypeCounts = summary.mediaTypeCounts
    )
}

private fun totalOverviewStats(
    summary: TotalSummary,
    totals: StatsTotals,
    today: LocalDate
): OverviewStats {
    val bestIndex = summary.bestYear?.let { year -> summary.years.indexOf(year).takeIf { index -> index >= 0 } }
    return OverviewStats(
        mode = OverviewMode.ALL,
        label = "ALL TIME",
        title = "全部时光，你在 ${summary.activeDays} 天留下了",
        totalEvents = summary.totalEvents,
        activeDays = summary.activeDays,
        longestStreak = summary.longestStreak,
        currentStreak = summary.currentStreak,
        diaries = summary.diaryCount,
        media = summary.mediaCount,
        todosDone = summary.todoDoneCount,
        counterCheckIns = summary.counterCheckIns,
        totals = totals,
        chartTitle = "年度分布",
        chartCounts = summary.yearlyCounts,
        chartLabels = summary.years.map { "${it}年" },
        bestIndex = bestIndex,
        currentIndex = summary.years.indexOf(today.year).takeIf { it >= 0 },
        bestSummary = bestIndex?.let { "最充实的是 ${summary.years[it]} 年，留下 ${summary.yearlyCounts[it]} 条记录" },
        mediaTypeCounts = summary.mediaTypeCounts
    )
}

@Composable
private fun OverviewCard(
    stats: OverviewStats,
    onModeChange: (OverviewMode) -> Unit,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(3.dp)
    val palette = LocalInspoPalette.current
    val isYear = stats.mode == OverviewMode.YEAR
    val numberSpec = tween<Int>(durationMillis = 420, easing = Motion.EaseOut)
    val animatedTotal by animateIntAsState(stats.totalEvents, numberSpec, label = "overviewTotalEvents")
    val animatedDiaries by animateIntAsState(stats.diaries, numberSpec, label = "overviewDiaries")
    val animatedWords by animateIntAsState(stats.totals.totalWords, numberSpec, label = "overviewWords")
    val animatedMediaTotal by animateIntAsState(stats.totals.totalMedia, numberSpec, label = "overviewMediaTotal")
    val animatedComments by animateIntAsState(stats.totals.totalComments, numberSpec, label = "overviewComments")
    val animatedMedia by animateIntAsState(stats.media, numberSpec, label = "overviewMedia")
    val animatedTodos by animateIntAsState(stats.todosDone, numberSpec, label = "overviewTodos")
    val animatedCheckIns by animateIntAsState(stats.counterCheckIns, numberSpec, label = "overviewCheckIns")
    GradientCard(
        colors = listOf(
            lerp(palette.card, palette.accent, if (palette.dark) 0.13f else 0.10f),
            palette.card,
            palette.card
        ),
        modifier = modifier.testTag("stats-overview"),
        borderColor = palette.accent.copy(alpha = 0.16f),
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OverviewModeSwitch(mode = stats.mode, onModeChange = onModeChange)
            Spacer(Modifier.weight(1f))
            if (stats.mode != OverviewMode.ALL) {
                CircleIconButton(
                    icon = Icons.Rounded.KeyboardArrowLeft,
                    contentDescription = if (isYear) "上一年" else "上个月",
                    onClick = onPrev,
                    enabled = canGoPrev,
                    size = 28.dp,
                    iconSize = 16.dp,
                    background = palette.inset,
                    border = palette.border,
                    tint = if (canGoPrev) palette.textPrimary else palette.textTertiary.copy(alpha = 0.4f),
                    modifier = Modifier.testTag("overview-prev")
                )
                Spacer(Modifier.width(6.dp))
                CircleIconButton(
                    icon = Icons.Rounded.KeyboardArrowRight,
                    contentDescription = if (isYear) "下一年" else "下个月",
                    onClick = onNext,
                    enabled = canGoNext,
                    size = 28.dp,
                    iconSize = 16.dp,
                    background = palette.inset,
                    border = palette.border,
                    tint = if (canGoNext) palette.textPrimary else palette.textTertiary.copy(alpha = 0.4f),
                    modifier = Modifier.testTag("overview-next")
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        AnimatedContent(
            targetState = stats,
            transitionSpec = {
                (fadeIn(tween(durationMillis = 220)) + slideInVertically(tween(durationMillis = 260, easing = FastOutSlowInEasing)) { height -> height / 20 }) togetherWith
                    (fadeOut(tween(durationMillis = 140)) + slideOutVertically(tween(durationMillis = 160)) { height -> -height / 28 })
            },
            label = "overviewContent"
        ) { current ->
            val isMonth = current.mode == OverviewMode.MONTH
            val mediaTerm = remember(current.mediaTypeCounts) { MediaDisplay.mediaTerm(current.mediaTypeCounts) }
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = current.label,
                            color = palette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = current.title,
                            color = palette.textSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = animatedTotal.toString(),
                                color = palette.textPrimary,
                                fontSize = 46.sp,
                                lineHeight = 50.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.8).sp
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "条生活记录",
                                color = palette.textSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetaPill(
                        text = "活跃 ${current.activeDays} 天",
                        accent = palette.accent,
                        icon = Icons.Rounded.CalendarMonth,
                        modifier = Modifier.testTag("overview-active-days")
                    )
                    MetaPill(
                        text = "最长连续 ${current.longestStreak} 天",
                        accent = palette.accent,
                        icon = Icons.Rounded.LocalFireDepartment,
                        modifier = Modifier.testTag("overview-longest-streak")
                    )
                    MetaPill(
                        text = "当前连续 ${current.currentStreak} 天",
                        accent = palette.accent,
                        icon = Icons.Rounded.LocalFireDepartment,
                        modifier = Modifier.testTag("overview-current-streak")
                    )
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.border)
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.inset)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MetricMini("日记", animatedDiaries, "篇", palette.accent, Icons.Rounded.AutoStories, Modifier.weight(1f))
                        MetricMini("总字数", animatedWords, "字", palette.accent, Icons.Rounded.TextFields, Modifier.weight(1f))
                        MetricMini("总媒体", animatedMediaTotal, "个", palette.accent, Icons.Rounded.PhotoLibrary, Modifier.weight(1f))
                        MetricMini("总评论", animatedComments, "条", palette.accent, Icons.Rounded.ChatBubbleOutline, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.border)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MetricMini(mediaTerm, animatedMedia, "部", palette.accent, Icons.Rounded.MovieFilter, Modifier.weight(1f))
                        MetricMini("完成待办", animatedTodos, "项", palette.accent, Icons.Rounded.CheckCircle, Modifier.weight(1f))
                        MetricMini("计数打卡", animatedCheckIns, "次", palette.accent, Icons.Rounded.Numbers, Modifier.weight(1f))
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
                    text = current.chartTitle,
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                Spacer(Modifier.height(10.dp))
                val maxCount = (current.chartCounts.maxOrNull() ?: 1).coerceAtLeast(1)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(116.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(if (isMonth) 2.dp else 5.dp)
                ) {
                    current.chartCounts.forEachIndexed { index, count ->
                        val fraction = count.toFloat() / maxCount.toFloat()
                        val isBest = current.bestIndex == index
                        val isCurrent = current.currentIndex == index
                        val highlighted = (isBest || isCurrent) && count > 0
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            if (!isMonth) {
                                if (highlighted) {
                                    Text(
                                        text = count.toString(),
                                        color = palette.accent,
                                        fontSize = 9.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                } else {
                                    Spacer(Modifier.height(12.dp))
                                }
                                Spacer(Modifier.height(3.dp))
                            }
                            val barHeight = if (count == 0) 4.dp else (8f + 62f * fraction).dp
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(barHeight)
                                    .clip(shape)
                                    .background(
                                        when {
                                            count == 0 -> palette.inset
                                            highlighted -> palette.accent
                                            else -> palette.accent.copy(alpha = 0.34f + 0.40f * fraction)
                                        }
                                    )
                            )
                            if (!isMonth) {
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = current.chartLabels[index],
                                    color = if (isCurrent) palette.textPrimary else palette.textTertiary,
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                if (isMonth) {
                    val lastLabel = "${current.chartCounts.size}日"
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("1日", "10日", "20日", lastLabel).forEachIndexed { labelIndex, label ->
                            Text(
                                text = label,
                                color = palette.textTertiary,
                                fontSize = 10.sp,
                                textAlign = when (labelIndex) {
                                    0 -> TextAlign.Start
                                    3 -> TextAlign.End
                                    else -> TextAlign.Center
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                val bestSummary = current.bestSummary
                if (bestSummary != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = bestSummary,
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
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "${mediaTerm}构成",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                Spacer(Modifier.height(9.dp))
                val totalMedia = current.mediaTypeCounts.values.sum().coerceAtLeast(1)
                MediaType.entries.forEach { type ->
                    val count = current.mediaTypeCounts[type] ?: 0
                    val typeAccent = palette.accent(mediaAccentKey(type))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(typeAccent)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = type.label,
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.width(30.dp)
                        )
                        ProgressBar(
                            progress = count.toFloat() / totalMedia.toFloat(),
                            accent = typeAccent,
                            height = 5.dp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = count.toString(),
                            color = if (count > 0) palette.textPrimary else palette.textTertiary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .widthIn(min = 28.dp)
                                .testTag("media-type-count-${type.name}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewModeSwitch(
    mode: OverviewMode,
    onModeChange: (OverviewMode) -> Unit
) {
    val palette = LocalInspoPalette.current
    val tabWidth = 54.dp
    val targetIndex = when (mode) {
        OverviewMode.ALL -> 0
        OverviewMode.YEAR -> 1
        OverviewMode.MONTH -> 2
    }
    val indicatorOffset by animateDpAsState(
        targetValue = tabWidth * targetIndex,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "overviewModeIndicator"
    )
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.inset)
            .border(1.dp, palette.border, CircleShape)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .height(28.dp)
                .clip(CircleShape)
                .background(palette.accent)
                .testTag("overview-mode-indicator")
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OverviewModeTab(
                label = "总计",
                selected = mode == OverviewMode.ALL,
                onClick = { onModeChange(OverviewMode.ALL) },
                modifier = Modifier.testTag("overview-mode-all")
            )
            OverviewModeTab(
                label = "年度",
                selected = mode == OverviewMode.YEAR,
                onClick = { onModeChange(OverviewMode.YEAR) },
                modifier = Modifier.testTag("overview-mode-year")
            )
            OverviewModeTab(
                label = "月度",
                selected = mode == OverviewMode.MONTH,
                onClick = { onModeChange(OverviewMode.MONTH) },
                modifier = Modifier.testTag("overview-mode-month")
            )
        }
    }
}

@Composable
private fun OverviewModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    val interaction = remember { MutableInteractionSource() }
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.onAccent else palette.textSecondary,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "overviewModeTabColor"
    )
    Box(
        modifier = modifier
            .size(width = 54.dp, height = 28.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun MetricMini(
    label: String,
    value: Int,
    unit: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = palette.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false
            )
        }
        Spacer(Modifier.height(5.dp))
        val valueText = value.toString()
        val numberSize = when (valueText.length) {
            in 0..4 -> 22.sp
            5 -> 18.sp
            6 -> 16.sp
            7 -> 14.sp
            else -> 12.sp
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = valueText,
                color = palette.textPrimary,
                fontSize = numberSize,
                lineHeight = (numberSize.value * 1.18f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).testTag("metric-$label")
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = unit,
                color = palette.textTertiary,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
    }
}

// ---------- 热力图 ----------

@Composable
private fun HeatmapCard(
    weeks: List<HeatmapWeek>,
    activity: Map<LocalDate, DayActivity>,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    today: LocalDate,
    details: List<DayDetailItem>,
    scrollState: ScrollState,
    onOpen: (DayDetailItem) -> Unit
) {
    val palette = LocalInspoPalette.current
    val accent = palette.accent
    val monthLabels = remember(weeks) {
        val labels = MutableList(weeks.size) { "" }
        var lastLabeled = -10
        weeks.forEachIndexed { index, week ->
            val previous = weeks.getOrNull(index - 1)
            if (index == 0 || previous == null || week.start.monthValue != previous.start.monthValue) {
                if (index - lastLabeled >= 3) {
                    labels[index] = "${week.start.monthValue}月"
                    lastLabeled = index
                }
            }
        }
        labels
    }
    val heatColor: (Int) -> Color = { level ->
        when (level) {
            0 -> palette.inset
            1 -> lerp(palette.card, accent, 0.30f)
            2 -> lerp(palette.card, accent, 0.54f)
            3 -> lerp(palette.card, accent, 0.78f)
            else -> accent
        }
    }
    val selectedActivity = activity[selectedDate] ?: DayActivity()
    val cellShape = RoundedCornerShape(4.dp)
    var detailExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(selectedDate) { detailExpanded = false }

    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            // 星期轴
            Column(modifier = Modifier.width(18.dp)) {
                Spacer(Modifier.height(18.dp))
                repeat(7) { row ->
                    Box(modifier = Modifier.height(17.dp), contentAlignment = Alignment.CenterStart) {
                        if (row == 1 || row == 3 || row == 5) {
                            Text(
                                text = when (row) {
                                    1 -> "一"
                                    3 -> "三"
                                    else -> "五"
                                },
                                color = palette.textTertiary,
                                fontSize = 9.sp,
                                lineHeight = 11.sp
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState)
            ) {
                val cellStep = 17.dp
                val gridWidth = cellStep * weeks.size - 3.dp
                Box(modifier = Modifier.width(gridWidth).height(14.dp)) {
                    weeks.forEachIndexed { index, _ ->
                        val label = monthLabels[index]
                        if (label.isNotEmpty()) {
                            // 标签不放在 14dp 的单元格里，否则 10月 / 11月 / 12月 会被裁切
                            val rawX = cellStep * index
                            val maxX = (gridWidth - 32.dp).coerceAtLeast(0.dp)
                            val labelX = if (rawX > maxX) maxX else rawX
                            Text(
                                text = label,
                                color = palette.textTertiary,
                                fontSize = 9.sp,
                                lineHeight = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .offset(x = labelX)
                                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                                    .testTag("heatmap-month-label")
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    weeks.forEach { week ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            week.days.forEach { date ->
                                if (date == null) {
                                    Spacer(Modifier.size(14.dp))
                                } else {
                                    val day = activity[date]
                                    val level = StatsCalc.levelForScore(day?.score ?: 0)
                                    val selected = date == selectedDate
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(cellShape)
                                            .background(heatColor(level))
                                            .then(
                                                when {
                                                    selected -> Modifier.border(1.5.dp, palette.textPrimary, cellShape)
                                                    level == 0 -> Modifier.border(1.dp, palette.border, cellShape)
                                                    else -> Modifier
                                                }
                                            )
                                            .clickable { onSelectDate(date) }
                                    )
                                }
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
            Text(text = "少", color = palette.textTertiary, fontSize = 10.sp)
            Spacer(Modifier.width(6.dp))
            for (level in 0..4) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(heatColor(level))
                        .then(if (level == 0) Modifier.border(1.dp, palette.border, RoundedCornerShape(3.dp)) else Modifier)
                )
                Spacer(Modifier.width(4.dp))
            }
            Spacer(Modifier.width(2.dp))
            Text(text = "多", color = palette.textTertiary, fontSize = 10.sp)
        }

        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.inset)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("heatmap-detail")
                    .clickable(enabled = details.isNotEmpty()) { detailExpanded = !detailExpanded }
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildString {
                            append(Dates.fullDate(selectedDate))
                            append(" · ")
                            append(Dates.weekdayShort(selectedDate))
                            if (selectedDate == today) append(" · 今天")
                        },
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = selectedActivity.summary,
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
                if (!selectedActivity.isEmpty) {
                    Spacer(Modifier.width(8.dp))
                    MetaPill(text = "${selectedActivity.events} 条", accent = accent)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (detailExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (detailExpanded) "收起当天明细" else "查看当天明细",
                        tint = palette.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (detailExpanded && details.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.border)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heatmap-detail-list")
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    details.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .testTag("heatmap-detail-item-${item.id}")
                                .clickable { onOpen(item) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.12f),
                                contentColor = accent,
                                tonalElevation = 0.dp,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
                            ) {
                                Text(
                                    text = item.kind.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = palette.textPrimary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.subtitle.isNotBlank()) {
                                    Text(
                                        text = item.subtitle,
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "查看详情",
                                tint = palette.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------- 那年今天 ----------

@Composable
private fun OnThisDayCard(
    years: List<OnThisDayYear>,
    today: LocalDate,
    onOpen: (MemoryItem) -> Unit
) {
    val palette = LocalInspoPalette.current
    GlassCard(contentPadding = PaddingValues(16.dp)) {
        if (years.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconTile(
                    icon = Icons.Rounded.History,
                    accent = palette.accent,
                    size = 42.dp,
                    iconSize = 21.dp
                )
                Spacer(Modifier.width(13.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "过去的今天还没有记录",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            return@GlassCard
        }

        years.forEachIndexed { yearIndex, group ->
            if (yearIndex > 0) {
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.border)
                )
                Spacer(Modifier.height(16.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = group.year.toString(),
                    color = palette.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${today.year - group.year} 年前",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${group.items.size} 条记录",
                    color = palette.textTertiary,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(12.dp))
            group.items.forEachIndexed { itemIndex, item ->
                if (itemIndex > 0) Spacer(Modifier.height(12.dp))
                val accent = memoryAccent(palette, item)
                val showTitle = item.hasTitle && item.title.isNotBlank()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .testTag("on-this-day-item-${item.id}")
                        .clickable { onOpen(item) },
                    verticalAlignment = Alignment.Top
                ) {
                    AppIconTile(
                        icon = memoryIcon(item),
                        accent = accent,
                        size = 36.dp,
                        iconSize = 18.dp
                    )
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.subtitle,
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.3.sp
                        )
                        if (showTitle) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.title,
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("on-this-day-title-${item.id}")
                            )
                        }
                        if (item.body.isNotBlank()) {
                            Spacer(Modifier.height(if (showTitle) 3.dp else 4.dp))
                            Text(
                                text = item.body.replace("\n", " "),
                                color = if (showTitle) palette.textSecondary else palette.textPrimary,
                                fontSize = if (showTitle) 12.sp else 14.sp,
                                lineHeight = if (showTitle) 18.sp else 21.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("on-this-day-body-${item.id}")
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "查看详情",
                        tint = palette.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ---------- 年度总结 ----------

// ---------- 累计数据 ----------

// ---------- 随机漫步 ----------

@Composable
private fun RandomWalkCard(
    current: MemoryItem?,
    poolSize: Int,
    step: Int,
    commentCount: Int?,
    onCommentClick: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit
) {
    val palette = LocalInspoPalette.current
    GlassCard(contentPadding = PaddingValues(16.dp)) {
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                (slideInHorizontally(tween(320)) { width -> width / 3 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(220)) { width -> -width / 3 } + fadeOut(tween(160)))
            },
            label = "randomWalkCard"
        ) { item ->
            if (item == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconTile(
                        icon = Icons.Rounded.Shuffle,
                        accent = palette.accent,
                        size = 42.dp,
                        iconSize = 21.dp
                    )
                    Spacer(Modifier.width(13.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "还没有可以漫步的记录",
                            color = palette.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                val accent = memoryAccent(palette, item)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("random-walk-card")
                        .clip(RoundedCornerShape(20.dp))
                        .background(accent.copy(alpha = if (palette.dark) 0.10f else 0.07f))
                        .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpen)
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIconTile(
                            icon = memoryIcon(item),
                            accent = accent,
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.subtitle,
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.3.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = Dates.fullDate(item.date),
                                color = palette.textTertiary,
                                fontSize = 11.sp
                            )
                        }
                        if (item.rating > 0) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${item.rating}.0",
                                color = palette.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "查看详情",
                            tint = palette.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    val showTitle = item.hasTitle && item.title.isNotBlank()
                    if (showTitle) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = item.title,
                            color = palette.textPrimary,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("random-walk-title")
                        )
                    }
                    if (item.body.isNotBlank()) {
                        Spacer(Modifier.height(if (showTitle) 8.dp else 12.dp))
                        Text(
                            text = item.body,
                            color = if (showTitle) palette.textSecondary else palette.textPrimary,
                            fontSize = if (showTitle) 14.sp else 15.sp,
                            lineHeight = if (showTitle) 22.sp else 23.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("random-walk-body")
                        )
                    }
                    if (commentCount != null) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            DiaryCardCommentButton(
                                commentCount = commentCount,
                                accent = accent,
                                onClick = onCommentClick,
                                tag = "random-walk-comment-button"
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (poolSize > 0) "第 ${step + 1} / $poolSize 段" else "暂时没有可以漫步的记录",
                color = palette.textTertiary,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = onNext,
                enabled = poolSize > 0,
                shape = CircleShape,
                color = if (poolSize > 0) palette.textPrimary else palette.cardElevated,
                contentColor = if (poolSize > 0) palette.background else palette.textTertiary,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "再走一步",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
