package com.inspirations.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inspirations.app.data.AppData
import com.inspirations.app.data.CounterItem
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.data.MediaDisplay
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.MediaType
import com.inspirations.app.data.TodoItem
import com.inspirations.app.data.labelFor
import com.inspirations.app.ui.components.AppIconTile
import com.inspirations.app.ui.components.CircleIconButton
import com.inspirations.app.ui.components.EmptyState
import com.inspirations.app.ui.components.FilterPill
import com.inspirations.app.ui.components.GlassCard
import com.inspirations.app.ui.components.InspoBackground
import com.inspirations.app.ui.components.InspoTextField
import com.inspirations.app.ui.components.SectionTitle
import com.inspirations.app.ui.components.counterIcon
import com.inspirations.app.ui.components.mediaAccentKey
import com.inspirations.app.ui.components.mediaIcon
import com.inspirations.app.ui.theme.InspoPalette
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.util.Dates
import com.inspirations.app.util.StatsCalc
import kotlinx.coroutines.delay
import java.time.LocalDate
import androidx.compose.ui.platform.testTag

enum class SearchFilter(val label: String) {
    ALL("全部"),
    DIARY("日记"),
    MEDIA("书影音游"),
    TODO("待办"),
    COUNTER("计数")
}

private data class SearchRow(
    val key: String,
    val filter: SearchFilter,
    val kindLabel: String,
    val date: String,
    val title: String,
    val snippet: String,
    val rating: Int = 0,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun SearchScreen(
    data: AppData,
    query: String,
    onQueryChange: (String) -> Unit,
    filter: SearchFilter,
    onFilterChange: (SearchFilter) -> Unit,
    onBack: () -> Unit,
    onOpenDiary: (DiaryEntry) -> Unit,
    onOpenMedia: (MediaEntry) -> Unit,
    onEditTodo: (TodoItem) -> Unit,
    onEditCounter: (CounterItem) -> Unit
) {
    val palette = LocalInspoPalette.current
    val today = remember { Dates.today() }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val q = query.trim()
    val mediaTerm = remember(data.media) { MediaDisplay.mediaTerm(data.media) }

    fun filterLabel(filterType: SearchFilter): String =
        if (filterType == SearchFilter.MEDIA) mediaTerm else filterType.label

    LaunchedEffect(Unit) {
        delay(220)
        runCatching { focusRequester.requestFocus() }
    }

    fun accentFor(filterType: SearchFilter): Color = when (filterType) {
        SearchFilter.ALL -> palette.accent
        SearchFilter.DIARY -> palette.accent
        SearchFilter.MEDIA -> palette.accent
        SearchFilter.TODO -> palette.accent
        SearchFilter.COUNTER -> palette.accent
    }

    fun matches(text: String): Boolean = q.isNotEmpty() && text.contains(q, ignoreCase = true)

    fun diaryRow(entry: DiaryEntry): SearchRow {
        val snippet = entry.content.replace("\n", " ").trim().ifBlank {
            entry.tags.joinToString(" · ").ifBlank { "无正文" }
        }
        return SearchRow(
            key = "diary-${entry.id}",
            filter = SearchFilter.DIARY,
            kindLabel = "日记",
            date = entry.date,
            title = entry.title.ifBlank {
                entry.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(30) ?: "无标题日记"
            },
            snippet = snippet,
            icon = Icons.Rounded.AutoStories,
            accent = palette.accent,
            onClick = { onOpenDiary(entry) }
        )
    }

    fun mediaRow(entry: MediaEntry): SearchRow = SearchRow(
        key = "media-${entry.id}",
        filter = SearchFilter.MEDIA,
        kindLabel = "${entry.type.label} · ${entry.status.labelFor(entry.type)}",
        date = entry.date,
        title = entry.title,
        snippet = entry.review.replace("\n", " ").trim().ifBlank {
            entry.creator.ifBlank { "一条关于${entry.type.label}的标记" }
        },
        rating = entry.rating,
        icon = mediaIcon(entry.type),
        accent = palette.accent,
        onClick = { onOpenMedia(entry) }
    )

    fun todoRow(todo: TodoItem): SearchRow {
        val createdIso = Dates.iso(StatsCalc.dateOfTimestamp(todo.createdAt))
        val snippet = todo.note.replace("\n", " ").trim().ifBlank {
            buildList {
                add(if (todo.done) "已完成" else "待完成")
                add(todo.priority.label)
                todo.dueDate?.let { add("截止 ${Dates.relativeDay(it, today)}") }
            }.joinToString(" · ")
        }
        return SearchRow(
            key = "todo-${todo.id}",
            filter = SearchFilter.TODO,
            kindLabel = if (todo.done) "待办 · 已完成" else "待办 · 未完成",
            date = todo.completedDate ?: createdIso,
            title = todo.title,
            snippet = snippet,
            icon = Icons.Rounded.CheckCircle,
            accent = palette.accent,
            onClick = { onEditTodo(todo) }
        )
    }

    fun counterRow(counter: CounterItem): SearchRow {
        val lastDate = counter.checkIns.maxByOrNull { it.timestamp }?.date
        val date = lastDate ?: Dates.iso(StatsCalc.dateOfTimestamp(counter.createdAt))
        return SearchRow(
            key = "counter-${counter.id}",
            filter = SearchFilter.COUNTER,
            kindLabel = "计数",
            date = date,
            title = counter.name,
            snippet = buildString {
                append("累计 ${counter.total} ${counter.unit} · 每次 +${counter.step} ${counter.unit}")
                counter.goal?.let { append(" · 目标 $it ${counter.unit}") }
            },
            icon = counterIcon(counter.icon),
            accent = palette.accent(counter.colorKey),
            onClick = { onEditCounter(counter) }
        )
    }

    fun diaryMatches(entry: DiaryEntry): Boolean = matches(
        listOf(
            entry.title,
            entry.content,
            entry.tags.joinToString(" "),
            entry.comments.joinToString(" ") { it.text }
        ).joinToString(" ")
    )

    fun mediaMatches(entry: MediaEntry): Boolean = matches(
        listOf(
            entry.title,
            entry.creator,
            entry.type.label,
            entry.status.labelFor(entry.type),
            entry.review,
            entry.tags.joinToString(" ")
        ).joinToString(" ")
    )

    fun todoMatches(todo: TodoItem): Boolean = matches(
        listOf(todo.title, todo.note, todo.priority.label, todo.tags.joinToString(" ")).joinToString(" ")
    )

    fun counterMatches(counter: CounterItem): Boolean = matches(
        listOf(counter.name, counter.unit).joinToString(" ")
    )

    val diaryRows = if (q.isEmpty()) emptyList() else data.diaries.filter(::diaryMatches)
        .sortedWith(compareByDescending<DiaryEntry> { it.date }.thenByDescending { it.createdAt }).map(::diaryRow)
    val mediaRows = if (q.isEmpty()) emptyList() else data.media.filter(::mediaMatches)
        .sortedByDescending { it.date }.map(::mediaRow)
    val todoRows = if (q.isEmpty()) emptyList() else data.todos.filter(::todoMatches)
        .sortedWith(compareBy<TodoItem> { it.done }.thenByDescending { it.createdAt }).map(::todoRow)
    val counterRows = if (q.isEmpty()) emptyList() else data.counters.filter(::counterMatches).map(::counterRow)

    val allRows = diaryRows + mediaRows + todoRows + counterRows
    val visibleGroups: List<Pair<SearchFilter, List<SearchRow>>> = listOf(
        SearchFilter.DIARY to diaryRows,
        SearchFilter.MEDIA to mediaRows,
        SearchFilter.TODO to todoRows,
        SearchFilter.COUNTER to counterRows
    ).filter { (groupFilter, rows) ->
        rows.isNotEmpty() && (filter == SearchFilter.ALL || filter == groupFilter)
    }
    val visibleCount = if (filter == SearchFilter.ALL) {
        allRows.size
    } else {
        allRows.count { it.filter == filter }
    }

    val counts = mapOf(
        SearchFilter.DIARY to diaryRows.size,
        SearchFilter.MEDIA to mediaRows.size,
        SearchFilter.TODO to todoRows.size,
        SearchFilter.COUNTER to counterRows.size
    )

    val recentRows = buildList {
        // 最近内容按日期排序，最多展示四条，并遵循当前搜索范围
        val candidateDates = mutableListOf<Pair<String, () -> SearchRow>>()
        if (filter == SearchFilter.ALL || filter == SearchFilter.DIARY) {
            data.diaries.forEach { entry ->
                candidateDates.add(entry.date to { diaryRow(entry) })
            }
        }
        if (filter == SearchFilter.ALL || filter == SearchFilter.MEDIA) {
            data.media.forEach { entry ->
                candidateDates.add(entry.date to { mediaRow(entry) })
            }
        }
        if (filter == SearchFilter.ALL || filter == SearchFilter.TODO) {
            data.todos.forEach { todo ->
                val createdIso = Dates.iso(StatsCalc.dateOfTimestamp(todo.createdAt))
                candidateDates.add((todo.completedDate ?: createdIso) to { todoRow(todo) })
            }
        }
        if (filter == SearchFilter.ALL || filter == SearchFilter.COUNTER) {
            data.counters.forEach { counter ->
                val lastDate = counter.checkIns.maxByOrNull { it.timestamp }?.date
                    ?: Dates.iso(StatsCalc.dateOfTimestamp(counter.createdAt))
                candidateDates.add(lastDate to { counterRow(counter) })
            }
        }
        candidateDates.sortedByDescending { it.first }.take(4).forEach { add(it.second()) }
    }

    val suggestions = remember(data) {
        val tagCounts = (data.diaries.flatMap { it.tags } + data.media.flatMap { it.tags })
            .groupingBy { it }
            .eachCount()
            .toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
            .map { it.first }
        buildList {
            addAll(tagCounts.take(4))
            addAll(data.counters.take(2).map { it.name })
            add("今天")
            add("灵感")
        }.distinct().take(8)
    }

    InspoBackground(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("search-list")
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "search-bar") {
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
                    Spacer(Modifier.width(10.dp))
                    InspoTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        placeholder = "搜索日记、$mediaTerm、待办与计数",
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        accent = palette.accent,
                        leadingIcon = Icons.Rounded.Search,
                        imeAction = ImeAction.Search,
                        onImeAction = { focusManager.clearFocus() },
                        minHeight = 50.dp,
                        trailing = {
                            if (query.isNotEmpty()) {
                                CircleIconButton(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = "清空搜索",
                                    onClick = { onQueryChange("") },
                                    size = 28.dp,
                                    iconSize = 14.dp,
                                    background = palette.cardElevated,
                                    border = null,
                                    tint = palette.textSecondary
                                )
                            }
                        }
                    )
                }
            }

            item(key = "search-filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SearchFilter.entries.forEach { item ->
                        val term = filterLabel(item)
                        val label = if (q.isEmpty() || item == SearchFilter.ALL) {
                            term
                        } else {
                            "$term ${counts[item] ?: 0}"
                        }
                        FilterPill(
                            text = if (item == SearchFilter.ALL && q.isNotEmpty()) "${item.label} ${allRows.size}" else label,
                            selected = filter == item,
                            accent = accentFor(item),
                            onClick = { onFilterChange(item) }
                        )
                    }
                }
            }

            if (q.isEmpty()) {
                item(key = "search-scope") {
                    GlassCard(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Text(
                            text = "搜索范围",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ScopeTile(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.AutoStories,
                                accent = palette.accent,
                                count = data.diaries.size,
                                label = "日记"
                            )
                            ScopeTile(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.MovieFilter,
                                accent = palette.accent,
                                count = data.media.size,
                                label = mediaTerm
                            )
                            ScopeTile(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.CheckCircle,
                                accent = palette.accent,
                                count = data.todos.size,
                                label = "待办"
                            )
                            ScopeTile(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Numbers,
                                accent = palette.accent,
                                count = data.counters.size,
                                label = "计数"
                            )
                        }
                    }
                }

                if (suggestions.isNotEmpty()) {
                    item(key = "search-suggestions") {
                        Column(modifier = Modifier.padding(horizontal = 20.dp).padding(top = 4.dp)) {
                            Text(
                                text = "试试搜索",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                suggestions.forEach { suggestion ->
                                    FilterPill(
                                        text = "#$suggestion",
                                        selected = false,
                                        accent = palette.textSecondary,
                                        onClick = { onQueryChange(suggestion) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (recentRows.isNotEmpty()) {
                    item(key = "search-recent-header") {
                        SectionTitle(
                            title = "最近内容",
                            modifier = Modifier.padding(horizontal = 20.dp).padding(top = 6.dp)
                        )
                    }
                    items(items = recentRows, key = { "recent-${it.key}" }) { row ->
                        SearchResultCard(
                            row = row,
                            query = "",
                            highlight = accentFor(row.filter),
                            modifier = Modifier.animateItem().padding(horizontal = 20.dp)
                        )
                    }
                }
            } else if (visibleCount == 0) {
                item(key = "search-empty") {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "没有找到相关内容",
                        accent = palette.accent,
                        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 24.dp)
                    )
                }
            } else {
                item(key = "search-result-count") {
                    Text(
                        text = if (filter == SearchFilter.ALL) {
                            "找到 $visibleCount 条与「$q」相关的内容"
                        } else {
                            "在${filterLabel(filter)}中找到 $visibleCount 条与「$q」相关的内容"
                        },
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 4.dp)
                    )
                }
                visibleGroups.forEach { (groupFilter, rows) ->
                    item(key = "search-group-${groupFilter.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = filterLabel(groupFilter),
                                color = accentFor(groupFilter),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${rows.size} 条",
                                color = palette.textTertiary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    items(items = rows, key = { it.key }) { row ->
                        SearchResultCard(
                            row = row,
                            query = q,
                            highlight = accentFor(row.filter),
                            modifier = Modifier.animateItem().padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeTile(
    icon: ImageVector,
    accent: Color,
    count: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AppIconTile(icon = icon, accent = accent, size = 38.dp, iconSize = 19.dp)
        Spacer(Modifier.height(7.dp))
        Text(
            text = count.toString(),
            color = palette.textPrimary,
            fontSize = 17.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 11.sp,
            lineHeight = 14.sp
        )
    }
}

@Composable
private fun SearchResultCard(
    row: SearchRow,
    query: String,
    highlight: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(14.dp),
        onClick = row.onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconTile(icon = row.icon, accent = row.accent, size = 38.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = row.kindLabel,
                        color = row.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = runCatching {
                            val date = Dates.parseOrToday(row.date)
                            if (date.year == LocalDate.now().year) Dates.shortDate(row.date) else Dates.fullDate(row.date)
                        }.getOrDefault(row.date),
                        color = palette.textTertiary,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(3.dp))
                HighlightedText(
                    text = row.title,
                    query = query,
                    color = palette.textPrimary,
                    highlight = highlight,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                if (row.snippet.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    HighlightedText(
                        text = row.snippet,
                        query = query,
                        color = palette.textSecondary,
                        highlight = highlight,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightedText(
    text: String,
    query: String,
    color: Color,
    highlight: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    fontWeight: FontWeight,
    maxLines: Int
) {
    val annotated: AnnotatedString = remember(text, query, highlight) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            AnnotatedString(text)
        } else {
            buildAnnotatedString {
                val lowerText = text.lowercase()
                val lowerNeedle = needle.lowercase()
                var start = 0
                while (start < text.length) {
                    val index = lowerText.indexOf(lowerNeedle, start)
                    if (index < 0) {
                        append(text.substring(start))
                        break
                    }
                    if (index > start) append(text.substring(start, index))
                    withStyle(SpanStyle(color = highlight, fontWeight = FontWeight.Bold)) {
                        append(text.substring(index, (index + needle.length).coerceAtMost(text.length)))
                    }
                    start = (index + needle.length).coerceAtLeast(start + 1)
                }
            }
        }
    }
    Text(
        text = annotated,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}
