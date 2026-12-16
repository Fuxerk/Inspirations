package com.inspirations.app.util

import com.inspirations.app.data.AppData
import com.inspirations.app.data.CounterCheckIn
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.MediaType
import com.inspirations.app.data.labelFor
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class DayActivity(
    val diaries: Int = 0,
    val media: Int = 0,
    val doneTodos: Int = 0,
    val counterCheckIns: Int = 0,
    val counterAmount: Int = 0
) {
    val events: Int get() = diaries + media + doneTodos + counterCheckIns
    val score: Int get() = diaries * 2 + media * 2 + doneTodos + counterCheckIns
    val isEmpty: Boolean get() = events == 0
    val summary: String
        get() = buildList {
            if (diaries > 0) add("日记 $diaries 篇")
            if (media > 0) add("书影音游 $media 条")
            if (doneTodos > 0) add("完成待办 $doneTodos 项")
            if (counterCheckIns > 0) add("计数打卡 $counterCheckIns 次")
        }.joinToString(" · ").ifBlank { "这一天还没有记录" }
}

enum class MemoryKind(val label: String) {
    DIARY("日记"),
    MEDIA("书影音游"),
    TODO("待办"),
    COUNTER("计数")
}

data class MemoryItem(
    val id: String,
    val kind: MemoryKind,
    val date: String,
    val title: String,
    val subtitle: String,
    val body: String,
    val rating: Int = 0,
    val mediaType: MediaType? = null,
    val mediaStatus: MediaStatus? = null,
    val hasTitle: Boolean = true
)

data class DayDetailItem(
    val id: String,
    val kind: MemoryKind,
    val title: String,
    val subtitle: String
)

data class YearOverview(
    val year: Int,
    val diaries: Int,
    val media: Int,
    val todosDone: Int,
    val counterCheckIns: Int,
    val counterAmount: Int,
    val activeDays: Int,
    val longestStreak: Int,
    val currentStreak: Int
) {
    val totalEvents: Int get() = diaries + media + todosDone + counterCheckIns
}

data class MonthSummary(
    val month: YearMonth,
    val diaryCount: Int,
    val mediaCount: Int,
    val mediaDoneCount: Int,
    val todoDoneCount: Int,
    val counterCheckIns: Int,
    val counterAmount: Int,
    val activeDays: Int,
    val longestStreak: Int,
    val currentStreak: Int,
    val dailyCounts: List<Int>,
    val mediaTypeCounts: Map<MediaType, Int>,
    val totals: StatsTotals,
    val topKeywords: List<Pair<String, Int>>,
    val topMedia: MediaEntry?,
    val latestDiary: DiaryEntry?
) {
    val isEmpty: Boolean
        get() = diaryCount == 0 && mediaCount == 0 && todoDoneCount == 0 && counterCheckIns == 0

    val totalEvents: Int get() = diaryCount + mediaCount + todoDoneCount + counterCheckIns
}

data class YearSummary(
    val year: Int,
    val diaryCount: Int,
    val mediaCount: Int,
    val mediaDoneCount: Int,
    val todoDoneCount: Int,
    val counterCheckIns: Int,
    val counterAmount: Int,
    val activeDays: Int,
    val longestStreak: Int,
    val currentStreak: Int,
    val monthlyCounts: List<Int>,
    val mediaTypeCounts: Map<MediaType, Int>,
    val topKeywords: List<Pair<String, Int>>,
    val topMedia: MediaEntry?,
    val bestMonth: Int?,
    val latestDiary: DiaryEntry?
) {
    val totalEvents: Int get() = diaryCount + mediaCount + todoDoneCount + counterCheckIns
}

data class TotalSummary(
    val diaryCount: Int,
    val mediaCount: Int,
    val mediaDoneCount: Int,
    val todoDoneCount: Int,
    val counterCheckIns: Int,
    val counterAmount: Int,
    val activeDays: Int,
    val longestStreak: Int,
    val currentStreak: Int,
    val years: List<Int>,
    val yearlyCounts: List<Int>,
    val bestYear: Int?,
    val mediaTypeCounts: Map<MediaType, Int>
) {
    val totalEvents: Int get() = diaryCount + mediaCount + todoDoneCount + counterCheckIns
}

data class StatsTotals(
    val totalWords: Int,
    val totalMedia: Int,
    val totalComments: Int
)

data class OnThisDayYear(
    val year: Int,
    val items: List<MemoryItem>
)

data class HeatmapWeek(
    val start: LocalDate,
    val days: List<LocalDate?>
)

object StatsCalc {

    fun dateOfTimestamp(timestamp: Long): LocalDate =
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()

    fun diaryDate(entry: DiaryEntry): LocalDate = Dates.parseOrToday(entry.date)

    fun mediaDate(entry: MediaEntry): LocalDate = Dates.parseOrToday(entry.date)

    fun activityMap(data: AppData): Map<LocalDate, DayActivity> {
        val map = mutableMapOf<LocalDate, DayActivity>()

        fun addDiary(date: LocalDate) {
            map[date] = (map[date] ?: DayActivity()).let { it.copy(diaries = it.diaries + 1) }
        }

        fun addMedia(date: LocalDate) {
            map[date] = (map[date] ?: DayActivity()).let { it.copy(media = it.media + 1) }
        }

        fun addTodo(date: LocalDate) {
            map[date] = (map[date] ?: DayActivity()).let { it.copy(doneTodos = it.doneTodos + 1) }
        }

        fun addCheckIn(date: LocalDate, amount: Int) {
            map[date] = (map[date] ?: DayActivity()).let {
                it.copy(counterCheckIns = it.counterCheckIns + 1, counterAmount = it.counterAmount + amount)
            }
        }

        data.counters.forEach { counter ->
            counter.checkIns.forEach { checkIn ->
                Dates.parse(checkIn.date)?.let { addCheckIn(it, checkIn.amount) }
            }
        }
        data.todos.forEach { todo ->
            if (todo.done) Dates.parse(todo.completedDate)?.let { addTodo(it) }
        }
        data.media.filter { it.status == MediaStatus.DONE }.forEach { entry -> addMedia(mediaDate(entry)) }
        data.diaries.forEach { entry -> addDiary(diaryDate(entry)) }
        return map
    }

    fun levelForScore(score: Int): Int = when {
        score <= 0 -> 0
        score <= 2 -> 1
        score <= 4 -> 2
        score <= 7 -> 3
        else -> 4
    }

    fun diaryDisplayTitle(entry: DiaryEntry, maxLength: Int = 30): String {
        val title = entry.title.trim()
        if (title.isNotEmpty()) return title
        val line = entry.content.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
        return line?.take(maxLength) ?: "无标题日记"
    }

    private fun diaryDayPreview(entry: DiaryEntry): String {
        val title = entry.title.trim()
        val lines = entry.content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val remaining = if (title.isNotEmpty()) lines.filterNot { it == title } else lines.drop(1)
        val text = remaining.joinToString(" ").take(60)
        if (text.isNotEmpty()) return text
        return entry.tags.joinToString(" ") { "#$it" }
    }

    fun dayDetails(data: AppData, date: LocalDate): List<DayDetailItem> {
        val result = mutableListOf<DayDetailItem>()
        data.diaries.filter { diaryDate(it) == date }
            .sortedByDescending { it.createdAt }
            .forEach { entry ->
                result += DayDetailItem(
                    id = "diary-${entry.id}",
                    kind = MemoryKind.DIARY,
                    title = diaryDisplayTitle(entry, 30),
                    subtitle = diaryDayPreview(entry)
                )
            }
        data.media.filter { it.status == MediaStatus.DONE && mediaDate(it) == date }
            .sortedByDescending { it.date }
            .forEach { entry ->
                result += DayDetailItem(
                    id = "media-${entry.id}",
                    kind = MemoryKind.MEDIA,
                    title = entry.title,
                    subtitle = "${mediaTypeLabel(entry.type)} · ${mediaStatusLabel(entry.status)}"
                )
            }
        data.todos.filter { it.done && Dates.parse(it.completedDate) == date }
            .sortedByDescending { it.completedDate ?: "" }
            .forEach { todo ->
                result += DayDetailItem(
                    id = "todo-${todo.id}",
                    kind = MemoryKind.TODO,
                    title = todo.title,
                    subtitle = "已完成"
                )
            }
        data.counters.forEach { counter ->
            val checkIns = counter.checkIns.filter { Dates.parse(it.date) == date }
            if (checkIns.isNotEmpty()) {
                val total = checkIns.sumOf { it.amount }
                result += DayDetailItem(
                    id = "counter-${counter.id}",
                    kind = MemoryKind.COUNTER,
                    title = counter.name,
                    subtitle = "打卡 ${checkIns.size} 次 · +$total ${counter.unit}"
                )
            }
        }
        return result
    }

    private fun mediaTypeLabel(type: MediaType): String = when (type) {
        MediaType.MOVIE -> "影视"
        MediaType.BOOK -> "书籍"
        MediaType.MUSIC -> "音乐"
        MediaType.GAME -> "游戏"
    }

    private fun mediaStatusLabel(status: MediaStatus): String = when (status) {
        MediaStatus.WISH -> "想看"
        MediaStatus.DOING -> "在看"
        MediaStatus.DONE -> "看过"
    }

    fun longestStreak(dates: Collection<LocalDate>): Int {
        val sorted = dates.distinct().sorted()
        if (sorted.isEmpty()) return 0
        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            current = if (sorted[i] == sorted[i - 1].plusDays(1)) current + 1 else 1
            if (current > best) best = current
        }
        return best
    }

    fun currentStreak(dates: Collection<LocalDate>, today: LocalDate = Dates.today()): Int {
        val set = dates.toSet()
        var cursor = when {
            today in set -> today
            today.minusDays(1) in set -> today.minusDays(1)
            else -> return 0
        }
        var count = 0
        while (cursor in set) {
            count += 1
            cursor = cursor.minusDays(1)
        }
        return count
    }

    fun heatmapWeeks(endDate: LocalDate, weeks: Int = 53): List<HeatmapWeek> {
        val thisWeekStart = endDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val firstStart = thisWeekStart.minusWeeks((weeks - 1).toLong())
        return (0 until weeks).map { weekIndex ->
            val start = firstStart.plusWeeks(weekIndex.toLong())
            val days = (0..6).map { dayOffset ->
                val date = start.plusDays(dayOffset.toLong())
                if (date.isAfter(endDate)) null else date
            }
            HeatmapWeek(start, days)
        }
    }

    fun earliestMonth(data: AppData): YearMonth {
        val months = buildList {
            data.diaries.forEach { add(YearMonth.from(diaryDate(it))) }
            data.media.filter { it.status == MediaStatus.DONE }.forEach { add(YearMonth.from(mediaDate(it))) }
            data.todos.forEach { todo -> Dates.parse(todo.completedDate)?.let { add(YearMonth.from(it)) } }
            data.counters.forEach { counter -> counter.checkIns.forEach { checkIn -> Dates.parse(checkIn.date)?.let { add(YearMonth.from(it)) } } }
        }
        val current = YearMonth.from(Dates.today())
        val earliest = months.minOrNull() ?: return current
        return if (earliest.isAfter(current)) current else earliest
    }

    fun earliestYear(data: AppData): Int {
        val years = buildList {
            add(Dates.today().year)
            data.diaries.forEach { add(diaryDate(it).year) }
            data.media.filter { it.status == MediaStatus.DONE }.forEach { add(mediaDate(it).year) }
            data.todos.forEach { todo -> Dates.parse(todo.completedDate)?.let { add(it.year) } }
            data.counters.forEach { counter -> counter.checkIns.forEach { Dates.parse(it.date)?.let { d -> add(d.year) } } }
        }
        return years.minOrNull() ?: Dates.today().year
    }

    fun yearOverview(data: AppData, year: Int, today: LocalDate = Dates.today()): YearOverview {
        val start = LocalDate.of(year, 1, 1)
        val end = LocalDate.of(year, 12, 31)
        val diaries = data.diaries.count { diaryDate(it).year == year }
        val mediaEntries = data.media.filter { it.status == MediaStatus.DONE && mediaDate(it).year == year }
        val media = mediaEntries.size
        val todosDone = data.todos.count { it.done && Dates.parse(it.completedDate)?.year == year }
        var checkIns = 0
        var amount = 0
        val activeDates = mutableSetOf<LocalDate>()
        data.diaries.forEach { if (diaryDate(it).year == year) activeDates.add(diaryDate(it)) }
        mediaEntries.forEach { activeDates.add(mediaDate(it)) }
        data.todos.forEach { todo ->
            val date = Dates.parse(todo.completedDate)
            if (todo.done && date != null && date.year == year) activeDates.add(date)
        }
        data.counters.forEach { counter ->
            counter.checkIns.forEach { checkIn ->
                val date = Dates.parse(checkIn.date)
                if (date != null && !date.isBefore(start) && !date.isAfter(end)) {
                    checkIns += 1
                    amount += checkIn.amount
                    activeDates.add(date)
                }
            }
        }
        return YearOverview(
            year = year,
            diaries = diaries,
            media = media,
            todosDone = todosDone,
            counterCheckIns = checkIns,
            counterAmount = amount,
            activeDays = activeDates.size,
            longestStreak = longestStreak(activeDates),
            currentStreak = currentStreak(activeDates, today)
        )
    }

    fun totalSummary(data: AppData, today: LocalDate = Dates.today()): TotalSummary {
        val activity = activityMap(data)
        val activeDates = activity.filterValues { it.events > 0 }.keys
        val checkIns = data.counters.flatMap { it.checkIns }.filter { Dates.parse(it.date) != null }
        val doneMedia = data.media.filter { it.status == MediaStatus.DONE }
        val firstYear = activeDates.minOfOrNull { it.year } ?: today.year
        val lastYear = maxOf(activeDates.maxOfOrNull { it.year } ?: today.year, today.year)
        val years = (firstYear..lastYear).toList()
        val yearlyCounts = years.map { year ->
            activity.filterKeys { it.year == year }.values.sumOf { it.events }
        }
        val bestIndex = yearlyCounts.withIndex().maxByOrNull { it.value }?.takeIf { it.value > 0 }?.index
        return TotalSummary(
            diaryCount = data.diaries.size,
            mediaCount = doneMedia.size,
            mediaDoneCount = doneMedia.size,
            todoDoneCount = data.todos.count { it.done && Dates.parse(it.completedDate) != null },
            counterCheckIns = checkIns.size,
            counterAmount = checkIns.sumOf { it.amount },
            activeDays = activeDates.size,
            longestStreak = longestStreak(activeDates),
            currentStreak = currentStreak(activeDates, today),
            years = years,
            yearlyCounts = yearlyCounts,
            bestYear = bestIndex?.let { years[it] },
            mediaTypeCounts = MediaType.entries.associateWith { type -> doneMedia.count { it.type == type } }
        )
    }

    fun totals(data: AppData, year: Int? = null): StatsTotals {
        val diaries = if (year == null) data.diaries else data.diaries.filter { diaryDate(it).year == year }
        return totalsOf(diaries, commentsInRange(data) { date -> year == null || date.year == year })
    }

    fun totalsForMonth(data: AppData, month: YearMonth): StatsTotals {
        val diaries = data.diaries.filter { YearMonth.from(diaryDate(it)) == month }
        return totalsOf(diaries, commentsInRange(data) { date -> YearMonth.from(date) == month })
    }

    private fun commentsInRange(data: AppData, predicate: (LocalDate) -> Boolean): Int =
        data.diaries.sumOf { diary ->
            diary.comments.count { comment -> predicate(dateOfTimestamp(comment.createdAt)) }
        }

    private fun totalsOf(diaries: List<DiaryEntry>, totalComments: Int): StatsTotals = StatsTotals(
        totalWords = diaries.sumOf { diaryWordCount(it.title) + diaryWordCount(it.content) },
        totalMedia = diaries.sumOf { it.images.size },
        totalComments = totalComments
    )

    private fun diaryWordCount(text: String): Int = text.count { !it.isWhitespace() }

    private val LATIN_WORD_REGEX = Regex("[A-Za-z][A-Za-z0-9+#]{1,}")

    private val KEYWORD_STOP_PHRASES = listOf(
        "今天", "明天", "昨天", "自己", "什么", "怎么", "因为", "所以", "但是", "如果", "然后", "还是",
        "可以", "没有", "一个", "一些", "时候", "觉得", "感觉", "真的", "非常", "特别", "有点", "已经",
        "正在", "一直", "每天", "今日", "一天", "上午", "下午", "晚上", "早上", "中午", "东西", "事情",
        "时间", "地方", "大家", "这里", "那里", "这样", "那样", "我们", "你们", "他们", "她们", "它们",
        "这个", "那个", "哪个", "不是", "就是", "还有", "只是", "一下", "一点", "一起", "开始", "发现",
        "希望", "喜欢", "知道", "看到", "听到", "回来", "出去", "起来", "下来", "上去", "过去", "现在",
        "以后", "之前", "之后", "终于", "其实", "虽然", "不过", "而且", "或者", "以及", "关于", "对于",
        "由于", "为了", "有些", "很多", "许多", "第一次", "一次"
    )

    private val KEYWORD_STOP_CHARS = listOf(
        "的", "了", "是", "在", "我", "你", "他", "她", "它", "们", "有", "和", "与", "及", "也", "就",
        "都", "还", "又", "很", "把", "被", "让", "给", "对", "向", "从", "到", "为", "以", "于", "之",
        "其", "着", "过", "吗", "呢", "吧", "啊", "哦", "嗯", "呀", "嘛", "得", "地", "不", "没", "会",
        "能", "要", "可", "这", "那", "哪", "个", "些", "但", "而", "却", "只", "再", "才", "已", "将",
        "并", "或", "如", "虽", "等", "太", "最", "更"
    )

    private val KEYWORD_SPLIT_REGEX: Regex by lazy {
        val parts = (KEYWORD_STOP_PHRASES + KEYWORD_STOP_CHARS)
            .sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }
        Regex("(?:$parts|[^\\u4e00-\\u9fff])+")
    }

    private val ENGLISH_STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "have", "from", "you", "are", "was", "were", "not",
        "but", "they", "them", "then", "than", "too", "very", "just", "can", "will", "all", "any", "our",
        "out", "about", "into", "over", "after", "before", "there", "here", "what", "when", "where", "who",
        "how", "why", "your", "its", "is", "am", "be", "been", "being", "do", "does", "did",
        "of", "to", "in", "on", "at", "by", "as", "an", "or", "if", "so", "no", "up", "my", "me", "we",
        "he", "she", "his", "her", "had", "has", "one", "some", "more", "most", "other", "only", "also"
    )

    fun extractKeywords(texts: List<String>, limit: Int = 5): List<Pair<String, Int>> {
        val counts = mutableMapOf<String, Int>()
        fun add(token: String) {
            if (token.isNotEmpty()) counts[token] = (counts[token] ?: 0) + 1
        }
        for (raw in texts) {
            val text = raw.trim()
            if (text.isEmpty()) continue
            LATIN_WORD_REGEX.findAll(text).forEach { match ->
                val word = match.value.lowercase()
                if (word.length >= 2 && word !in ENGLISH_STOP_WORDS) add(word)
            }
            val cjk = LATIN_WORD_REGEX.replace(text, " ")
            KEYWORD_SPLIT_REGEX.split(cjk).forEach { chunk ->
                val token = chunk.trim()
                if (token.length in 2..6 && token !in KEYWORD_STOP_PHRASES) add(token)
            }
        }
        return counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key.length }.thenBy { it.key })
            .take(limit)
            .map { it.key to it.value }
    }

    private fun keywordsFor(diaries: List<DiaryEntry>, media: List<MediaEntry>, limit: Int): List<Pair<String, Int>> {
        val texts = buildList {
            diaries.forEach { diary ->
                add(diary.title)
                add(diary.content)
            }
            media.forEach { entry ->
                if (entry.review.isNotBlank()) add(entry.review)
            }
        }
        return extractKeywords(texts, limit)
    }

    private fun topMedia(entries: List<MediaEntry>): MediaEntry? =
        entries.filter { it.rating > 0 }
            .sortedWith(compareByDescending<MediaEntry> { it.rating }.thenByDescending { it.date })
            .firstOrNull()
            ?: entries.sortedByDescending { it.date }.firstOrNull()

    private fun latestDiary(entries: List<DiaryEntry>): DiaryEntry? =
        entries.sortedWith(compareByDescending<DiaryEntry> { it.date }.thenByDescending { it.createdAt }).firstOrNull()

    fun monthSummary(data: AppData, month: YearMonth, today: LocalDate = Dates.today()): MonthSummary {
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        fun inMonth(date: LocalDate?): Boolean = date != null && !date.isBefore(start) && !date.isAfter(end)

        val diaries = data.diaries.filter { inMonth(diaryDate(it)) }
        val media = data.media.filter { it.status == MediaStatus.DONE && inMonth(mediaDate(it)) }
        val todosDone = data.todos.filter { it.done && inMonth(Dates.parse(it.completedDate)) }
        val checkIns = data.counters.flatMap { counter ->
            counter.checkIns.filter { inMonth(Dates.parse(it.date)) }
        }
        val activity = activityMap(data)
        val dailyCounts = (1..month.lengthOfMonth()).map { day ->
            activity[start.withDayOfMonth(day)]?.events ?: 0
        }
        val activeDates = (1..month.lengthOfMonth())
            .map { day -> start.withDayOfMonth(day) }
            .filter { day -> (activity[day]?.events ?: 0) > 0 }
        return MonthSummary(
            month = month,
            diaryCount = diaries.size,
            mediaCount = media.size,
            mediaDoneCount = media.count { it.status == MediaStatus.DONE },
            todoDoneCount = todosDone.size,
            counterCheckIns = checkIns.size,
            counterAmount = checkIns.sumOf { it.amount },
            activeDays = activeDates.size,
            longestStreak = longestStreak(activeDates),
            currentStreak = currentStreak(activeDates, today),
            dailyCounts = dailyCounts,
            mediaTypeCounts = MediaType.entries.associateWith { type -> media.count { it.type == type } },
            totals = totalsForMonth(data, month),
            topKeywords = keywordsFor(diaries, media, 5),
            topMedia = topMedia(media),
            latestDiary = latestDiary(diaries)
        )
    }

    fun yearSummary(data: AppData, year: Int, today: LocalDate = Dates.today()): YearSummary {
        val start = LocalDate.of(year, 1, 1)
        val end = LocalDate.of(year, 12, 31)
        fun inYear(date: LocalDate?): Boolean = date != null && date.year == year

        val diaries = data.diaries.filter { inYear(diaryDate(it)) }
        val media = data.media.filter { it.status == MediaStatus.DONE && inYear(mediaDate(it)) }
        val todosDone = data.todos.filter { it.done && inYear(Dates.parse(it.completedDate)) }
        val checkIns = data.counters.flatMap { counter ->
            counter.checkIns.filter { checkIn ->
                val date = Dates.parse(checkIn.date)
                date != null && !date.isBefore(start) && !date.isAfter(end)
            }
        }
        val activity = activityMap(data)
        val dailyDates = activity.filterValues { it.events > 0 }.keys.filter { it.year == year }
        val monthlyCounts = (1..12).map { month ->
            val ym = YearMonth.of(year, month)
            (1..ym.lengthOfMonth()).sumOf { day ->
                activity[LocalDate.of(year, month, day)]?.events ?: 0
            }
        }
        val bestMonth = monthlyCounts.withIndex().maxByOrNull { it.value }?.takeIf { it.value > 0 }?.index?.plus(1)
        return YearSummary(
            year = year,
            diaryCount = diaries.size,
            mediaCount = media.size,
            mediaDoneCount = media.count { it.status == MediaStatus.DONE },
            todoDoneCount = todosDone.size,
            counterCheckIns = checkIns.size,
            counterAmount = checkIns.sumOf { it.amount },
            activeDays = dailyDates.size,
            longestStreak = longestStreak(dailyDates),
            currentStreak = currentStreak(dailyDates, today),
            monthlyCounts = monthlyCounts,
            mediaTypeCounts = MediaType.entries.associateWith { type -> media.count { it.type == type } },
            topKeywords = keywordsFor(diaries, media, 6),
            topMedia = topMedia(media),
            bestMonth = bestMonth,
            latestDiary = latestDiary(diaries)
        )
    }

    fun onThisDay(data: AppData, day: LocalDate): List<OnThisDayYear> {
        val targetMonth = day.monthValue
        val targetDay = day.dayOfMonth
        fun matches(date: LocalDate?): Boolean =
            date != null && date.year < day.year && date.monthValue == targetMonth && date.dayOfMonth == targetDay

        val byYear = mutableMapOf<Int, MutableList<MemoryItem>>()

        data.diaries.filter { matches(diaryDate(it)) }.forEach { diary ->
            val year = diaryDate(diary).year
            byYear.getOrPut(year) { mutableListOf() }.add(
                MemoryItem(
                    id = "diary-${diary.id}",
                    kind = MemoryKind.DIARY,
                    date = diary.date,
                    title = diaryDisplayTitle(diary, 60),
                    subtitle = "日记",
                    body = diary.content,
                    hasTitle = diary.title.isNotBlank()
                )
            )
        }

        data.media.filter { matches(mediaDate(it)) }.forEach { entry ->
            val year = mediaDate(entry).year
            byYear.getOrPut(year) { mutableListOf() }.add(
                MemoryItem(
                    id = "media-${entry.id}",
                    kind = MemoryKind.MEDIA,
                    date = entry.date,
                    title = entry.title,
                    subtitle = "${entry.type.label} · ${entry.creator.ifBlank { entry.status.labelFor(entry.type) }}",
                    body = entry.review.ifBlank { "标记为「${entry.status.labelFor(entry.type)}」" },
                    rating = entry.rating,
                    mediaType = entry.type,
                    mediaStatus = entry.status
                )
            )
        }

        data.todos.filter { it.done && matches(Dates.parse(it.completedDate)) }.forEach { todo ->
            val year = Dates.parse(todo.completedDate)!!.year
            byYear.getOrPut(year) { mutableListOf() }.add(
                MemoryItem(
                    id = "todo-${todo.id}",
                    kind = MemoryKind.TODO,
                    date = todo.completedDate.orEmpty(),
                    title = todo.title,
                    subtitle = "完成待办",
                    body = todo.note.ifBlank { "这一天，你把它从清单上划掉了。" }
                )
            )
        }

        val counterParts = mutableMapOf<Int, MutableList<String>>()
        val counterDates = mutableMapOf<Int, String>()
        val counterIds = mutableMapOf<Int, String>()
        data.counters.forEach { counter ->
            counter.checkIns.forEach { checkIn ->
                val date = Dates.parse(checkIn.date)
                if (matches(date)) {
                    val year = date!!.year
                    val parts = counterParts.getOrPut(year) { mutableListOf() }
                    if (parts.none { it.startsWith("${counter.name} +") }) {
                        val amount = counter.checkIns.filter { other ->
                            val otherDate = Dates.parse(other.date)
                            otherDate != null && otherDate.year == year &&
                                otherDate.monthValue == targetMonth && otherDate.dayOfMonth == targetDay
                        }.sumOf { it.amount }
                        parts.add("${counter.name} +$amount ${counter.unit}")
                    }
                    counterDates.putIfAbsent(year, checkIn.date)
                    counterIds.putIfAbsent(year, counter.id)
                }
            }
        }
        counterParts.forEach { (year, parts) ->
            byYear.getOrPut(year) { mutableListOf() }.add(
                MemoryItem(
                    id = "counter-${counterIds[year].orEmpty()}",
                    kind = MemoryKind.COUNTER,
                    date = counterDates[year].orEmpty(),
                    title = "那天的计数",
                    subtitle = "计数 · ${parts.size} 个计数器",
                    body = parts.joinToString(" · ")
                )
            )
        }

        return byYear.entries.sortedByDescending { it.key }.map { (year, items) ->
            val order = listOf(MemoryKind.DIARY, MemoryKind.MEDIA, MemoryKind.TODO, MemoryKind.COUNTER)
            OnThisDayYear(year, items.sortedBy { order.indexOf(it.kind) })
        }
    }

    fun allMemories(data: AppData): List<MemoryItem> {
        val list = mutableListOf<MemoryItem>()
        data.diaries.forEach { diary ->
            list.add(
                MemoryItem(
                    id = "diary-${diary.id}",
                    kind = MemoryKind.DIARY,
                    date = diary.date,
                    title = diaryDisplayTitle(diary, 60),
                    subtitle = "日记",
                    body = diary.content,
                    hasTitle = diary.title.isNotBlank()
                )
            )
        }
        data.media.forEach { entry ->
            list.add(
                MemoryItem(
                    id = "media-${entry.id}",
                    kind = MemoryKind.MEDIA,
                    date = entry.date,
                    title = entry.title,
                    subtitle = "${entry.type.label} · ${entry.status.labelFor(entry.type)}",
                    body = entry.review.ifBlank { entry.creator.ifBlank { "一条关于${entry.type.label}的标记。" } },
                    rating = entry.rating,
                    mediaType = entry.type,
                    mediaStatus = entry.status
                )
            )
        }
        data.todos.filter { it.done }.forEach { todo ->
            list.add(
                MemoryItem(
                    id = "todo-${todo.id}",
                    kind = MemoryKind.TODO,
                    date = todo.completedDate ?: Dates.iso(Dates.today()),
                    title = todo.title,
                    subtitle = "完成待办",
                    body = todo.note.ifBlank { "完成于 ${Dates.fullDate(todo.completedDate)}。" }
                )
            )
        }
        data.counters.forEach { counter ->
            val lastDate = counter.checkIns.maxByOrNull { it.timestamp }?.date
            val startDate = Dates.iso(dateOfTimestamp(counter.createdAt))
            val goalText = counter.goal?.let { goal ->
                val remaining = (goal - counter.total).coerceAtLeast(0)
                if (remaining == 0) "目标 $goal ${counter.unit} 已达成。" else "距离目标 $goal ${counter.unit} 还差 $remaining ${counter.unit}。"
            } ?: "没有设定上限，慢慢累积就好。"
            list.add(
                MemoryItem(
                    id = "counter-${counter.id}",
                    kind = MemoryKind.COUNTER,
                    date = lastDate ?: startDate,
                    title = counter.name,
                    subtitle = "累计 ${counter.total} ${counter.unit} · 打卡 ${counter.checkIns.size} 次",
                    body = "从 $startDate 开始，你为「${counter.name}」加了 ${counter.total} ${counter.unit}。$goalText"
                )
            )
        }
        return list
    }
}
