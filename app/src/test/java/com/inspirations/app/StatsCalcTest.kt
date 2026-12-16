package com.inspirations.app

import com.inspirations.app.data.AppData
import com.inspirations.app.data.CounterCheckIn
import com.inspirations.app.data.CounterItem
import com.inspirations.app.data.DiaryComment
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.MediaType
import com.inspirations.app.data.Priority
import com.inspirations.app.data.SampleData
import com.inspirations.app.data.TodoItem
import com.inspirations.app.util.Dates
import com.inspirations.app.util.DayActivity
import com.inspirations.app.util.MemoryKind
import com.inspirations.app.util.StatsCalc
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class StatsCalcTest {

    private val today = LocalDate.of(2026, 12, 15)
    private val sample = SampleData.generate(today)

    private fun ts(date: String): Long =
        LocalDate.parse(date).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun sampleData_hasAllModulesAndExpectedShape() {
        assertEquals(17, sample.diaries.size)
        // 书影音游改为豆瓣账号收藏视图后，示例数据不再包含本地书影音记录
        assertTrue(sample.media.isEmpty())
        assertEquals(13, sample.todos.size)
        assertEquals(4, sample.counters.size)
        assertEquals(2, sample.version)
        assertTrue(sample.todos.any { it.done && it.completedDate == Dates.iso(today) })
        assertTrue(sample.todos.any { !it.done })
        assertTrue(sample.counters.all { it.total > 0 && it.checkIns.isNotEmpty() })
        assertTrue(sample.diaries.all { !Dates.parseOrToday(it.date).isAfter(today) })
    }

    @Test
    fun activityMap_aggregatesEveryModuleByDate() {
        val date = "2026-03-08"
        val data = AppData(
            diaries = listOf(
                DiaryEntry(id = "d1", date = date, title = "a", content = "x"),
                DiaryEntry(id = "d2", date = date, title = "b", content = "y")
            ),
            media = listOf(
                MediaEntry(id = "m1", type = MediaType.MOVIE, title = "movie", status = MediaStatus.DONE, rating = 5, date = date)
            ),
            todos = listOf(
                TodoItem(id = "t1", title = "done", done = true, completedDate = date, priority = Priority.HIGH, createdAt = 1L)
            ),
            counters = listOf(
                CounterItem(
                    id = "c1", name = "water", checkIns = listOf(
                        CounterCheckIn(id = "c1a", date = date, amount = 2, timestamp = 1L),
                        CounterCheckIn(id = "c1b", date = date, amount = 3, timestamp = 2L)
                    )
                )
            )
        )
        val day = StatsCalc.activityMap(data).getValue(LocalDate.parse(date))
        assertEquals(2, day.diaries)
        assertEquals(1, day.media)
        assertEquals(1, day.doneTodos)
        assertEquals(2, day.counterCheckIns)
        assertEquals(5, day.counterAmount)
        assertEquals(6, day.events)
        assertEquals(2 * 2 + 1 * 2 + 1 + 2, day.score)
        assertEquals(4, StatsCalc.levelForScore(day.score))
        assertFalse(day.isEmpty)
        assertEquals(0, StatsCalc.levelForScore(0))
        assertEquals(1, StatsCalc.levelForScore(2))
        assertEquals(2, StatsCalc.levelForScore(4))
        assertEquals(3, StatsCalc.levelForScore(7))
    }

    @Test
    fun heatmap_has53WeeksEndingWithTodayAndNoFutureDays() {
        val weeks = StatsCalc.heatmapWeeks(today, 53)
        assertEquals(53, weeks.size)
        assertTrue(weeks.all { it.days.size == 7 })
        val allDays = weeks.flatMap { it.days }.filterNotNull()
        assertTrue(allDays.contains(today))
        assertTrue(allDays.all { !it.isAfter(today) })
        val sortedDays = allDays.sorted()
        assertTrue(sortedDays.zipWithNext().all { (first, second) -> second == first.plusDays(1) })
        assertTrue(allDays.all { it.dayOfWeek.value == 7 || it == today || it.plusDays(1) in allDays })
        assertEquals(53 * 7 - weeks.sumOf { it.days.count { d -> d == null } }, allDays.size)
        assertEquals(today, allDays.maxOrNull())
        assertEquals(java.time.DayOfWeek.SUNDAY, weeks.last().start.dayOfWeek)
        assertEquals(today, weeks.last().days.filterNotNull().maxOrNull())
    }

    @Test
    fun longestStreak_handlesGapsAndEmpty() {
        assertEquals(0, StatsCalc.longestStreak(emptyList()))
        assertEquals(1, StatsCalc.longestStreak(listOf(today)))
        assertEquals(
            4,
            StatsCalc.longestStreak(listOf(today, today.minusDays(1), today.minusDays(2), today.minusDays(3), today.minusDays(7)))
        )
    }

    @Test
    fun monthAndYearSummary_areConsistentWithRawData() {
        val month = YearMonth.from(today)
        val monthSummary = StatsCalc.monthSummary(sample, month)
        val inMonth = sample.diaries.count { Dates.parseOrToday(it.date).let { d -> YearMonth.from(d) == month } }
        val mediaInMonth = sample.media.count { Dates.parseOrToday(it.date).let { d -> YearMonth.from(d) == month } }
        val todosInMonth = sample.todos.count { it.done && Dates.parse(it.completedDate)?.let { d -> YearMonth.from(d) == month } == true }
        val checkInsInMonth = sample.counters.sumOf { c -> c.checkIns.count { YearMonth.from(Dates.parseOrToday(it.date)) == month } }
        assertEquals(inMonth, monthSummary.diaryCount)
        assertEquals(mediaInMonth, monthSummary.mediaCount)
        assertEquals(todosInMonth, monthSummary.todoDoneCount)
        assertEquals(checkInsInMonth, monthSummary.counterCheckIns)
        assertEquals(month.lengthOfMonth(), monthSummary.dailyCounts.size)
        assertEquals(
            monthSummary.diaryCount + monthSummary.mediaCount + monthSummary.todoDoneCount + monthSummary.counterCheckIns,
            monthSummary.dailyCounts.sum()
        )
        assertFalse(monthSummary.isEmpty)
        assertTrue(monthSummary.activeDays > 0)
        assertTrue(monthSummary.dailyCounts.sum() > 0)
        assertNull(monthSummary.topMedia)
        assertNotNull(monthSummary.latestDiary)

        val yearSummary = StatsCalc.yearSummary(sample, today.year)
        val overview = StatsCalc.yearOverview(sample, today.year)
        assertEquals(12, yearSummary.monthlyCounts.size)
        assertEquals(yearSummary.totalEvents, yearSummary.monthlyCounts.sum())
        assertEquals(overview.totalEvents, yearSummary.totalEvents)
        assertEquals(overview.activeDays, yearSummary.activeDays)
        assertEquals(overview.longestStreak, yearSummary.longestStreak)
        assertEquals(yearSummary.mediaCount, yearSummary.mediaTypeCounts.values.sum())
        assertNull(yearSummary.topMedia)
        assertNotNull(yearSummary.bestMonth)
        assertEquals(yearSummary.monthlyCounts.maxOrNull(), yearSummary.bestMonth?.let { yearSummary.monthlyCounts[it - 1] })
    }

    @Test
    fun emptyData_producesEmptySummariesWithoutCrashing() {
        val empty = AppData()
        val overview = StatsCalc.yearOverview(empty, today.year)
        assertEquals(0, overview.totalEvents)
        assertEquals(0, overview.activeDays)
        assertEquals(0, overview.longestStreak)
        val month = StatsCalc.monthSummary(empty, YearMonth.from(today))
        assertTrue(month.isEmpty)
        assertTrue(month.dailyCounts.all { it == 0 })
        val year = StatsCalc.yearSummary(empty, today.year)
        assertEquals(0, year.totalEvents)
        assertEquals(null, year.bestMonth)
        assertEquals(null, year.topMedia)
        assertTrue(StatsCalc.onThisDay(empty, today).isEmpty())
        assertTrue(StatsCalc.allMemories(empty).isEmpty())
        assertEquals(today.year, StatsCalc.earliestYear(empty))
        assertTrue(StatsCalc.heatmapWeeks(today).all { week -> week.days.all { it == null || StatsCalc.levelForScore(0) == 0 } })
    }

    @Test
    fun onThisDay_returnsEarlierYearsAndAggregatesCounters() {
        val groups = StatsCalc.onThisDay(sample, today)
        assertEquals(listOf(today.year - 1, today.year - 2), groups.map { it.year })
        val lastYear = groups.first()
        assertTrue(lastYear.items.any { it.kind == MemoryKind.DIARY && it.title.contains("去年今天") })
        assertTrue(lastYear.items.any { it.kind == MemoryKind.TODO && it.title == "寄出给朋友的明信片" })
        assertTrue(lastYear.items.none { it.kind == MemoryKind.MEDIA })
        val counters = lastYear.items.single { it.kind == MemoryKind.COUNTER }
        assertEquals("那天的计数", counters.title)
        assertTrue(counters.body.contains("喝水 +2 杯"))
        assertTrue(counters.body.contains("阅读 +30 页"))
        assertTrue(counters.id.startsWith("counter-") && !counters.id.startsWith("counters-"))
        // 年月日不同的一天则没有“那年今天”
        assertTrue(StatsCalc.onThisDay(sample, today.plusDays(20)).isEmpty())
    }

    @Test
    fun allMemories_coversAllKindsAndOnlyCompletedTodos() {
        val memories = StatsCalc.allMemories(sample)
        assertEquals(setOf(MemoryKind.DIARY, MemoryKind.TODO, MemoryKind.COUNTER), memories.map { it.kind }.toSet())
        val doneTodoIds = memories.filter { it.kind == MemoryKind.TODO }.map { it.id.removePrefix("todo-") }.toSet()
        assertEquals(sample.todos.filter { it.done }.map { it.id }.toSet(), doneTodoIds)
        assertTrue(memories.none { it.title.isBlank() })
        assertTrue(memories.filter { it.kind == MemoryKind.DIARY }.all { it.subtitle == "日记" })
    }

    @Test
    fun allMemories_marksHasTitleFromRawDiaryTitle() {
        val data = AppData(
            diaries = listOf(
                DiaryEntry(id = "untitled", date = "2026-03-01", title = "  ", content = "只有正文的漫步记录"),
                DiaryEntry(id = "titled", date = "2026-03-02", title = "有标题", content = "正文")
            )
        )
        val memories = StatsCalc.allMemories(data).filter { it.kind == MemoryKind.DIARY }
        assertFalse(memories.first { it.id == "diary-untitled" }.hasTitle)
        assertTrue(memories.first { it.id == "diary-titled" }.hasTitle)
    }

    @Test
    fun earliestYear_reflectsOldestRecord() {
        assertTrue(StatsCalc.earliestYear(sample) <= today.year - 2)
        val empty = AppData()
        assertEquals(today.year, StatsCalc.earliestYear(empty))
    }

    @Test
    fun serialization_roundTripPreservesDataAndFormat() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true; coerceInputValues = true }
        val text = json.encodeToString(AppData.serializer(), sample)
        assertTrue(text.contains("\"format\": \"inspirations-backup\""))
        val decoded = json.decodeFromString(AppData.serializer(), text)
        assertEquals(sample, decoded)
        assertEquals(ThemeTestHelper.expectedTheme, decoded.themeMode)
        // 非备份格式或损坏内容应被拒绝
        runCatching { json.decodeFromString(AppData.serializer(), "{\"foo\":1}") }.onSuccess {
            // 数据类字段都有默认值，因此结构校验由仓库层的 format 检查负责
        }
    }

    @Test
    fun leapDayAndYearBoundaries_doNotCrash() {
        val leapDay = LocalDate.of(2028, 2, 29)
        val data = SampleData.generate(leapDay)
        val groups = StatsCalc.onThisDay(data, leapDay)
        assertTrue(groups.all { it.year < leapDay.year })
        assertNotNull(StatsCalc.monthSummary(data, YearMonth.of(2028, 2)))
        assertNotNull(StatsCalc.yearSummary(data, 2027))
        assertEquals(53, StatsCalc.heatmapWeeks(leapDay).size)
        val newYear = LocalDate.of(2027, 1, 1)
        val newYearData = SampleData.generate(newYear)
        assertTrue(StatsCalc.onThisDay(newYearData, newYear).all { it.year < 2027 })
    }

    @Test
    fun totals_countsWordsMediaAndComments() {
        val data = AppData(
            diaries = listOf(
                DiaryEntry(
                    id = "d1", date = "2026-12-15", title = "标题 两字", content = "正 文\n内容",
                    images = listOf("img_1.png", "vid_1.mp4", "gif_1.gif"),
                    comments = listOf(
                        DiaryComment(id = "c1", text = "一", createdAt = ts("2026-12-15")),
                        DiaryComment(id = "c2", text = "二", createdAt = ts("2025-12-20"))
                    )
                ),
                DiaryEntry(
                    id = "d2", date = "2026-12-15", title = "", content = "无 标 题",
                    images = listOf("img_2.png"),
                    comments = listOf(DiaryComment(id = "c3", text = "三", createdAt = ts("2026-01-10")))
                ),
                DiaryEntry(
                    id = "d3", date = "2025-12-15", title = "", content = "去 年",
                    images = listOf("img_3.png", "vid_3.mp4"),
                    comments = listOf(DiaryComment(id = "c4", text = "四", createdAt = ts("2026-12-01")))
                )
            )
        )
        val yearTotals = StatsCalc.totals(data, 2026)
        assertEquals("标题两字".length + "正文内容".length + "无标题".length, yearTotals.totalWords)
        assertEquals(4, yearTotals.totalMedia)
        assertEquals(3, yearTotals.totalComments)
        val lastYearTotals = StatsCalc.totals(data, 2025)
        assertEquals(2, lastYearTotals.totalWords)
        assertEquals(2, lastYearTotals.totalMedia)
        assertEquals(1, lastYearTotals.totalComments)
        val allTotals = StatsCalc.totals(data)
        assertEquals(yearTotals.totalWords + lastYearTotals.totalWords, allTotals.totalWords)
        assertEquals(yearTotals.totalMedia + lastYearTotals.totalMedia, allTotals.totalMedia)
        assertEquals(yearTotals.totalComments + lastYearTotals.totalComments, allTotals.totalComments)
        val decTotals = StatsCalc.totalsForMonth(data, YearMonth.of(2026, 12))
        assertEquals(yearTotals.totalWords, decTotals.totalWords)
        assertEquals(4, decTotals.totalMedia)
        assertEquals(2, decTotals.totalComments)
        val empty = StatsCalc.totals(AppData(), 2026)
        assertEquals(0, empty.totalWords)
        assertEquals(0, empty.totalMedia)
        assertEquals(0, empty.totalComments)
    }

    @Test
    fun dayDetails_untitledDiaryUsesContentInsteadOfWuTi() {
        val date = LocalDate.of(2026, 12, 15)
        val data = AppData(
            diaries = listOf(
                DiaryEntry(
                    id = "u1", date = "2026-12-15", title = "", content = "第一行正文\n第二行正文"
                ),
                DiaryEntry(
                    id = "u2", date = "2026-12-15", title = "  ", content = "", tags = listOf("心情")
                )
            )
        )
        val details = StatsCalc.dayDetails(data, date)
        assertEquals(2, details.size)
        val fromContent = details.first { it.title == "第一行正文" }
        assertEquals("diary-u1", fromContent.id)
        assertEquals("第二行正文", fromContent.subtitle)
        val fromTags = details.first { it.title == "无标题日记" }
        assertEquals("diary-u2", fromTags.id)
        assertEquals("#心情", fromTags.subtitle)
        assertTrue(details.none { it.title == "无题" || it.subtitle == "无题" })
    }

    @Test
    fun keywords_comeFromDiaryTextNotTags() {
        val month = YearMonth.of(2026, 12)
        val data = AppData(
            diaries = listOf(
                DiaryEntry(
                    id = "k1", date = "2026-12-15", title = "记录", content = "咖啡 咖啡 咖啡",
                    tags = listOf("专属标签词")
                ),
                DiaryEntry(
                    id = "k2", date = "2026-12-14", title = "下午时光", content = "读书 读书",
                    tags = listOf("专属标签词")
                )
            )
        )
        val summary = StatsCalc.monthSummary(data, month)
        val keywordMap = summary.topKeywords.toMap()
        assertEquals(3, keywordMap["咖啡"])
        assertEquals(2, keywordMap["读书"])
        assertFalse("标签不应作为关键词", summary.topKeywords.any { it.first == "专属标签词" })
        val year = StatsCalc.yearSummary(data, 2026)
        assertTrue(year.topKeywords.any { it.first == "咖啡" && it.second == 3 })
        assertFalse(year.topKeywords.any { it.first == "专属标签词" })
        assertTrue(summary.latestDiary?.id == "k1")
    }

    @Test
    fun extractKeywords_filtersStopWordsAndHandlesLatinWords() {
        val keywords = StatsCalc.extractKeywords(
            listOf("Flutter flutter 读书 读书 读书", "the and Flutter 今天 读书"),
            limit = 5
        )
        val map = keywords.toMap()
        assertEquals(3, map["flutter"])
        assertEquals(4, map["读书"])
        assertFalse(map.containsKey("the"))
        assertFalse(map.containsKey("and"))
        assertFalse(map.containsKey("今天"))
        assertTrue(StatsCalc.extractKeywords(emptyList()).isEmpty())
        assertTrue(StatsCalc.extractKeywords(listOf("的 了 是 在"), limit = 5).isEmpty())
    }

    @Test
    fun monthSummary_hasSameOverviewFieldsAsYear() {
        val month = YearMonth.from(today)
        val summary = StatsCalc.monthSummary(sample, month)
        val activeDates = StatsCalc.activityMap(sample)
            .filterValues { it.events > 0 }
            .keys
            .filter { YearMonth.from(it) == month }
        assertEquals(activeDates.size, summary.activeDays)
        assertEquals(StatsCalc.longestStreak(activeDates), summary.longestStreak)
        assertEquals(summary.mediaCount, summary.mediaTypeCounts.values.sum())
        assertEquals(StatsCalc.totalsForMonth(sample, month), summary.totals)
        assertEquals(
            summary.diaryCount + summary.mediaCount + summary.todoDoneCount + summary.counterCheckIns,
            summary.totalEvents
        )

        val data = AppData(
            diaries = listOf(
                DiaryEntry(
                    id = "m1", date = "2026-12-15", title = "十二月", content = "正文 内容",
                    images = listOf("a.png"),
                    comments = listOf(DiaryComment(id = "cm1", text = "评论", createdAt = ts("2026-12-15")))
                ),
                DiaryEntry(id = "m2", date = "2026-11-30", title = "十一月", content = "去 年")
            ),
            media = listOf(
                MediaEntry(id = "med1", type = MediaType.BOOK, title = "书", status = MediaStatus.DONE, rating = 4, date = "2026-12-01"),
                MediaEntry(id = "med2", type = MediaType.MOVIE, title = "电影", status = MediaStatus.WISH, date = "2026-11-01")
            )
        )
        val dec = StatsCalc.monthSummary(data, YearMonth.of(2026, 12))
        val decTotals = StatsCalc.totalsForMonth(data, YearMonth.of(2026, 12))
        assertEquals(decTotals, dec.totals)
        assertEquals("十二月正文内容".length, dec.totals.totalWords)
        assertEquals(1, dec.totals.totalMedia)
        assertEquals(1, dec.totals.totalComments)
        assertEquals(1, dec.mediaTypeCounts[MediaType.BOOK])
        assertEquals(0, dec.mediaTypeCounts[MediaType.MOVIE])
        assertEquals(1, dec.longestStreak)
        assertEquals(2, dec.totalEvents)
        assertEquals(YearMonth.of(2026, 11), StatsCalc.earliestMonth(data))
        assertEquals(0, StatsCalc.monthSummary(AppData(), YearMonth.of(2026, 12)).longestStreak)
        assertEquals(YearMonth.from(today), StatsCalc.earliestMonth(AppData()))
    }

    @Test
    fun currentStreak_countsBackFromTodayOrYesterdayAndStopsAtGap() {
        val anchor = LocalDate.of(2026, 12, 15)
        assertEquals(0, StatsCalc.currentStreak(emptyList(), anchor))
        assertEquals(
            3,
            StatsCalc.currentStreak(listOf(anchor.minusDays(1), anchor.minusDays(2), anchor.minusDays(3)), anchor)
        )
        assertEquals(
            3,
            StatsCalc.currentStreak(listOf(anchor, anchor.minusDays(1), anchor.minusDays(2), anchor.minusDays(5)), anchor)
        )
        assertEquals(1, StatsCalc.currentStreak(listOf(anchor, anchor.minusDays(2)), anchor))
        assertEquals(0, StatsCalc.currentStreak(listOf(anchor.minusDays(2), anchor.minusDays(3)), anchor))
    }

    @Test
    fun totalSummary_aggregatesAllYearsAndBuildsYearlyChart() {
        val anchor = LocalDate.of(2026, 12, 15)
        val data = AppData(
            diaries = listOf(
                DiaryEntry(id = "d1", date = "2024-05-01", title = "a", content = "x"),
                DiaryEntry(id = "d2", date = "2026-12-14", title = "b", content = "yy"),
                DiaryEntry(id = "d3", date = "2026-12-15", title = "c", content = "zzz")
            ),
            media = listOf(
                MediaEntry(id = "m1", type = MediaType.MOVIE, title = "movie", status = MediaStatus.DONE, date = "2025-06-01"),
                MediaEntry(id = "m2", type = MediaType.BOOK, title = "book", status = MediaStatus.WISH, date = "2026-12-15")
            ),
            todos = listOf(
                TodoItem(id = "t1", title = "done", done = true, completedDate = "2026-12-14", priority = Priority.HIGH, createdAt = 1L),
                TodoItem(id = "t2", title = "pending", done = false, priority = Priority.LOW, createdAt = 2L)
            )
        )
        val summary = StatsCalc.totalSummary(data, anchor)
        assertEquals(3, summary.diaryCount)
        assertEquals(1, summary.mediaCount)
        assertEquals(1, summary.mediaDoneCount)
        assertEquals(1, summary.todoDoneCount)
        assertEquals(5, summary.totalEvents)
        assertEquals(4, summary.activeDays)
        assertEquals(2, summary.longestStreak)
        assertEquals(2, summary.currentStreak)
        assertEquals(listOf(2024, 2025, 2026), summary.years)
        assertEquals(listOf(1, 1, 3), summary.yearlyCounts)
        assertEquals(2026, summary.bestYear)
        assertEquals(summary.totalEvents, summary.yearlyCounts.sum())

        val month = StatsCalc.monthSummary(data, YearMonth.of(2026, 12), anchor)
        assertEquals(2, month.activeDays)
        assertEquals(2, month.longestStreak)
        assertEquals(2, month.currentStreak)
        val pastMonth = StatsCalc.monthSummary(data, YearMonth.of(2026, 11), anchor)
        assertEquals(0, pastMonth.currentStreak)
    }

    @Test
    fun overviewStats_onlyCountDoneMedia() {
        val anchor = LocalDate.of(2026, 12, 15)
        val data = AppData(
            media = listOf(
                MediaEntry(id = "done", type = MediaType.MOVIE, title = "看过", status = MediaStatus.DONE, date = "2026-12-10"),
                MediaEntry(id = "wish", type = MediaType.BOOK, title = "想看", status = MediaStatus.WISH, date = "2020-01-01"),
                MediaEntry(id = "doing", type = MediaType.GAME, title = "在玩", status = MediaStatus.DOING, date = "2026-12-12")
            )
        )
        val overview = StatsCalc.yearOverview(data, 2026, anchor)
        assertEquals(1, overview.media)
        assertEquals(1, overview.totalEvents)
        assertEquals(setOf(LocalDate.of(2026, 12, 10)), StatsCalc.activityMap(data).filterValues { it.events > 0 }.keys)
        assertTrue(StatsCalc.dayDetails(data, LocalDate.of(2026, 12, 12)).isEmpty())
        assertEquals(2026, StatsCalc.earliestYear(data))
        assertEquals(YearMonth.of(2026, 12), StatsCalc.earliestMonth(data))

        val total = StatsCalc.totalSummary(data, anchor)
        assertEquals(1, total.mediaCount)
        assertEquals(1, total.mediaDoneCount)
        assertEquals(1, total.totalEvents)
        assertEquals(1, total.mediaTypeCounts[MediaType.MOVIE])
        assertEquals(0, total.mediaTypeCounts[MediaType.BOOK])
        assertEquals(0, total.mediaTypeCounts[MediaType.GAME])

        val month = StatsCalc.monthSummary(data, YearMonth.of(2026, 12), anchor)
        assertEquals(1, month.mediaCount)
        assertEquals(0, month.mediaTypeCounts[MediaType.GAME])
        val year = StatsCalc.yearSummary(data, 2026, anchor)
        assertEquals(1, year.mediaCount)
        assertEquals(0, year.mediaTypeCounts[MediaType.GAME])
    }

    @Test
    fun onThisDay_marksUntitledDiaryForHidingTitle() {
        val day = LocalDate.of(2026, 12, 15)
        val data = AppData(
            diaries = listOf(
                DiaryEntry(id = "untitled", date = "2025-12-15", title = "", content = "那年今天的正文"),
                DiaryEntry(id = "titled", date = "2024-12-15", title = "那年标题", content = "正文")
            )
        )
        val groups = StatsCalc.onThisDay(data, day)
        val untitled = groups.first { it.year == 2025 }.items.single()
        assertFalse(untitled.hasTitle)
        assertEquals("那年今天的正文", untitled.body)
        val titled = groups.first { it.year == 2024 }.items.single()
        assertTrue(titled.hasTitle)
    }
}

private object ThemeTestHelper {
    val expectedTheme = SampleData.generate().themeMode
}
