package com.inspirations.app

import android.app.Application
import android.net.Uri
import android.webkit.CookieManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.inspirations.app.data.AppBackupArchive
import com.inspirations.app.data.AppData
import com.inspirations.app.data.AppRepository
import com.inspirations.app.data.CounterCheckIn
import com.inspirations.app.data.CounterItem
import com.inspirations.app.data.DiaryComment
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.data.DiaryImageStore
import com.inspirations.app.data.DoubanApi
import com.inspirations.app.data.DoubanApiException
import com.inspirations.app.data.DoubanSearchResult
import com.inspirations.app.data.DoubanSession
import com.inspirations.app.data.DoubanSessionStore
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.MediaType
import com.inspirations.app.data.Priority
import com.inspirations.app.data.ThemeMode
import com.inspirations.app.data.TodoItem
import com.inspirations.app.data.TrashBin
import com.inspirations.app.data.TrashEntry
import com.inspirations.app.data.TrashKind
import com.inspirations.app.data.newId
import com.inspirations.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val diaryImages = DiaryImageStore(application)
    private val doubanStore = DoubanSessionStore(application)
    private val doubanApi = DoubanApi()
    private val pendingSaves = Channel<AppData>(Channel.CONFLATED)

    var data: AppData by mutableStateOf(repository.load())
        private set

    var doubanSession: DoubanSession? by mutableStateOf(doubanStore.load())
        private set

    private var lastDoubanSyncUid: String? = null
    private var lastDoubanSyncAt: Long = 0L
    private var autoDiaryPromptPending = data.autoDiaryOnLaunch

    init {
        // 书影音游改为豆瓣账号收藏视图后，清理旧版本遗留的本地书影音记录（保留带豆瓣 ID 的缓存）
        if (data.version < 2 || data.media.any { it.doubanId.isBlank() }) {
            update { current ->
                current.copy(version = 2, media = current.media.filter { it.doubanId.isNotBlank() })
            }
        }
        purgeExpiredTrash()
        viewModelScope.launch(Dispatchers.IO) {
            for (snapshot in pendingSaves) {
                runCatching { repository.save(snapshot) }
            }
        }
        // 启动时若已开启自动写日记，由界面消费该标记并自动打开新建日记面板
        cleanupDiaryImages()
    }

    private fun update(transform: (AppData) -> AppData) {
        val now = System.currentTimeMillis()
        val before = data
        val beforePurged = before.trash.filterNot { TrashBin.isExpired(it, now) }
        val base = if (beforePurged.size != before.trash.size) before.copy(trash = beforePurged) else before
        val transformed = transform(base)
        val afterPurged = transformed.trash.filterNot { TrashBin.isExpired(it, now) }
        val next = if (afterPurged.size != transformed.trash.size) {
            transformed.copy(trash = afterPurged)
        } else {
            transformed
        }
        if (next == before) return
        data = next
        pendingSaves.trySend(next)
        if (beforePurged.size != before.trash.size || afterPurged.size != transformed.trash.size) {
            cleanupDiaryImages()
        }
    }

    // ---------- 主题 ----------

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }

    fun toggleTheme(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    // ---------- 自动写日记 ----------

    /** 开启或关闭「启动时自动写日记」；开启后下次启动会自动新建一篇空白日记供输入。 */
    fun setAutoDiaryOnLaunch(enabled: Boolean) {
        update { it.copy(autoDiaryOnLaunch = enabled) }
        if (!enabled) autoDiaryPromptPending = false
    }

    /** 启动时调用一次：已开启自动写日记且尚未消费时返回 true，由界面打开新建日记面板。 */
    fun consumeAutoDiaryLaunchPrompt(): Boolean {
        if (!autoDiaryPromptPending || !data.autoDiaryOnLaunch) {
            autoDiaryPromptPending = false
            return false
        }
        autoDiaryPromptPending = false
        return true
    }

    /** 取消导入或导入失败后清理尚未被任何日记引用的媒体文件。 */
    fun discardPendingImport() {
        cleanupDiaryImages()
    }

    // ---------- 日记 ----------

    fun upsertDiary(entry: DiaryEntry) {
        update { current ->
            val exists = current.diaries.any { it.id == entry.id }
            current.copy(
                diaries = if (exists) current.diaries.map { if (it.id == entry.id) entry else it }
                else listOf(entry) + current.diaries
            )
        }
        cleanupDiaryImages()
    }

    fun deleteDiary(id: String) {
        val now = System.currentTimeMillis()
        update { current ->
            val target = current.diaries.firstOrNull { it.id == id } ?: return@update current
            current.copy(
                diaries = current.diaries.filterNot { it.id == id },
                trash = listOf(
                    TrashEntry(kind = TrashKind.DIARY, deletedAt = now, diary = target)
                ) + current.trash
            )
        }
        cleanupDiaryImages()
    }

    fun addDiaryComment(diaryId: String, text: String) {
        val clean = text.trim().take(1000)
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        update { current ->
            current.copy(
                diaries = current.diaries.map { diary ->
                    if (diary.id != diaryId) diary
                    else diary.copy(
                        comments = diary.comments + DiaryComment(
                            id = newId(),
                            text = clean,
                            createdAt = now
                        ),
                        updatedAt = now
                    )
                }
            )
        }
    }

    fun deleteDiaryComment(diaryId: String, commentId: String) {
        update { current ->
            current.copy(
                diaries = current.diaries.map { diary ->
                    if (diary.id != diaryId) diary
                    else diary.copy(
                        comments = diary.comments.filterNot { it.id == commentId },
                        updatedAt = System.currentTimeMillis()
                    )
                }
            )
        }
    }

    private fun cleanupDiaryImages() {
        val used = (
            data.diaries.flatMap { it.images } +
                data.trash.mapNotNull { it.diary }.flatMap { it.images }
        ).toSet()
        runCatching { diaryImages.deleteOrphans(used) }
    }

    // ---------- 书影音游 ----------

    fun upsertMedia(entry: MediaEntry) = update { current ->
        val exists = current.media.any { it.id == entry.id }
        current.copy(
            media = if (exists) current.media.map { if (it.id == entry.id) entry else it }
            else listOf(entry) + current.media
        )
    }

    fun deleteMedia(id: String) = update { current ->
        current.copy(media = current.media.filterNot { it.id == id })
    }

    // ---------- 待办 ----------

    fun upsertTodo(item: TodoItem) = update { current ->
        val exists = current.todos.any { it.id == item.id }
        current.copy(
            todos = if (exists) current.todos.map { if (it.id == item.id) item else it }
            else listOf(item) + current.todos
        )
    }

    fun addTodoFromComposer(title: String, note: String, priority: Priority, dueDate: String?) {
        val clean = title.trim().replace(Regex("\\s*\\n+\\s*"), " ")
        if (clean.isEmpty()) return
        upsertTodo(
            TodoItem(
                id = newId(),
                title = clean,
                note = note.trim(),
                dueDate = dueDate,
                priority = priority
            )
        )
    }

    fun addDiaryFromComposer(
        title: String,
        content: String,
        tags: List<String>,
        images: List<String> = emptyList()
    ) {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        val cleanImages = images.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanTitle.isEmpty() && cleanContent.isEmpty() && cleanImages.isEmpty()) return
        val now = System.currentTimeMillis()
        val cleanTags = tags.map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(8)
        upsertDiary(
            DiaryEntry(
                id = newId(),
                date = Dates.todayIso(),
                title = cleanTitle,
                content = cleanContent,
                tags = cleanTags,
                images = cleanImages,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    fun addCounterFromComposer(
        name: String,
        unit: String = "次",
        step: Int = 1,
        goal: Int? = null,
        icon: String = "spark"
    ) {
        val clean = name.trim().replace(Regex("\\s*\\n+\\s*"), " ").take(20)
        if (clean.isEmpty()) return
        upsertCounter(
            CounterItem(
                id = newId(),
                name = clean,
                unit = unit.trim().ifBlank { "次" }.take(6),
                step = step.coerceIn(1, 99999),
                goal = goal?.takeIf { it in 1..9_999_999 },
                icon = icon.ifBlank { "spark" },
                colorKey = "accent",
                createdAt = System.currentTimeMillis(),
                checkIns = emptyList()
            )
        )
    }

    fun toggleTodo(id: String) = update { current ->
        current.copy(
            todos = current.todos.map { todo ->
                if (todo.id != id) todo
                else if (todo.done) todo.copy(done = false, completedDate = null)
                else todo.copy(done = true, completedDate = Dates.todayIso())
            }
        )
    }

    fun deleteTodo(id: String) {
        val now = System.currentTimeMillis()
        update { current ->
            val target = current.todos.firstOrNull { it.id == id } ?: return@update current
            current.copy(
                todos = current.todos.filterNot { it.id == id },
                trash = listOf(
                    TrashEntry(kind = TrashKind.TODO, deletedAt = now, todo = target)
                ) + current.trash
            )
        }
    }

    // ---------- 计数 ----------

    fun upsertCounter(counter: CounterItem) = update { current ->
        val exists = current.counters.any { it.id == counter.id }
        current.copy(
            counters = if (exists) current.counters.map { if (it.id == counter.id) counter else it }
            else current.counters + counter
        )
    }

    fun deleteCounter(id: String) {
        val now = System.currentTimeMillis()
        update { current ->
            val target = current.counters.firstOrNull { it.id == id } ?: return@update current
            current.copy(
                counters = current.counters.filterNot { it.id == id },
                trash = listOf(
                    TrashEntry(kind = TrashKind.COUNTER, deletedAt = now, counter = target)
                ) + current.trash
            )
        }
    }

    // ---------- 回收站 ----------

    fun purgeExpiredTrash(): Int {
        val now = System.currentTimeMillis()
        val expired = data.trash.count { TrashBin.isExpired(it, now) }
        if (expired > 0) {
            update { current ->
                current.copy(trash = current.trash.filterNot { TrashBin.isExpired(it, now) })
            }
        }
        return expired
    }

    fun restoreTrash(id: String): Boolean {
        var restored = false
        update { current ->
            val item = current.trash.firstOrNull { it.id == id } ?: return@update current
            val diary = item.diary
            val todo = item.todo
            val counter = item.counter
            val next = when {
                item.kind == TrashKind.DIARY && diary != null -> {
                    val diaries = if (current.diaries.any { it.id == diary.id }) {
                        current.diaries.map { if (it.id == diary.id) diary else it }
                    } else {
                        listOf(diary) + current.diaries
                    }
                    current.copy(diaries = diaries)
                }
                item.kind == TrashKind.TODO && todo != null -> {
                    val todos = if (current.todos.any { it.id == todo.id }) {
                        current.todos.map { if (it.id == todo.id) todo else it }
                    } else {
                        listOf(todo) + current.todos
                    }
                    current.copy(todos = todos)
                }
                item.kind == TrashKind.COUNTER && counter != null -> {
                    val counters = if (current.counters.any { it.id == counter.id }) {
                        current.counters.map { if (it.id == counter.id) counter else it }
                    } else {
                        current.counters + counter
                    }
                    current.copy(counters = counters)
                }
                else -> null
            } ?: return@update current
            restored = true
            next.copy(trash = next.trash.filterNot { it.id == id })
        }
        return restored
    }

    fun deleteTrashForever(id: String) {
        update { current ->
            current.copy(trash = current.trash.filterNot { it.id == id })
        }
        cleanupDiaryImages()
    }

    fun emptyTrash() {
        update { current ->
            if (current.trash.isEmpty()) current else current.copy(trash = emptyList())
        }
        cleanupDiaryImages()
    }

    fun incrementCounter(id: String, amount: Int) = update { current ->
        val delta = amount.coerceAtLeast(1)
        current.copy(
            counters = current.counters.map { counter ->
                if (counter.id != id) counter
                else counter.copy(
                    checkIns = counter.checkIns + CounterCheckIn(
                        id = newId(),
                        date = Dates.todayIso(),
                        amount = delta
                    )
                )
            }
        )
    }

    fun undoTodayCounter(id: String) = update { current ->
        val today = Dates.todayIso()
        current.copy(
            counters = current.counters.map { counter ->
                if (counter.id != id) counter
                else {
                    val index = counter.checkIns.indexOfLast { it.date == today }
                    if (index < 0) counter
                    else counter.copy(checkIns = counter.checkIns.filterIndexed { i, _ -> i != index })
                }
            }
        )
    }

    fun clearCounterCheckIns(id: String) = update { current ->
        current.copy(
            counters = current.counters.map { counter ->
                if (counter.id == id) counter.copy(checkIns = emptyList()) else counter
            }
        )
    }

    // ---------- 豆瓣 ----------

    suspend fun searchDouban(type: MediaType, query: String): Result<List<DoubanSearchResult>> =
        runCatching { doubanApi.search(type, query, doubanSession?.cookies) }

    suspend fun loginDoubanWithCookie(rawCookie: String): Result<DoubanSession> {
        val result = runCatching {
            val session = doubanApi.verifyAndFetchSession(rawCookie)
            doubanStore.save(session)
            session
        }
        result.onSuccess {
            doubanSession = it
            lastDoubanSyncUid = null
            lastDoubanSyncAt = 0L
        }
        return result
    }

    fun logoutDouban() {
        doubanStore.clear()
        doubanSession = null
        lastDoubanSyncUid = null
        lastDoubanSyncAt = 0L
        // 退出后不再展示上一位账号的豆瓣收藏缓存
        if (data.media.isNotEmpty()) {
            update { it.copy(media = emptyList()) }
        }
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
    }

    /**
     * 拉取当前登录豆瓣账号的全部书影音游收藏并整体替换本地缓存。
     * force=false 时同一账号 2 分钟内复用缓存，避免每次滑回书影音游页都请求接口。
     */
    suspend fun refreshDoubanCollections(force: Boolean = true): Result<Int> {
        val session = doubanSession ?: return Result.failure(DoubanApiException("请先登录豆瓣"))
        val now = System.currentTimeMillis()
        if (!force && lastDoubanSyncUid == session.uid && now - lastDoubanSyncAt < DOUBAN_CACHE_TTL_MS) {
            return Result.success(data.media.size)
        }
        return runCatching {
            val interests = doubanApi.fetchAllInterests(session)
            val existingIds = data.media.associate { it.doubanId to it.id }
            val entries = interests.map { item ->
                MediaEntry(
                    id = existingIds[item.doubanId] ?: newId(),
                    type = item.type,
                    title = item.title,
                    creator = item.creator,
                    status = item.status,
                    rating = item.myRating.coerceIn(0, 5),
                    review = item.comment,
                    tags = item.tags,
                    date = item.date,
                    doubanId = item.doubanId,
                    doubanRating = item.doubanRating,
                    doubanRatingCount = item.doubanRatingCount,
                    doubanSubtitle = item.subtitle,
                    coverUrl = item.coverUrl
                )
            }
            update { it.copy(media = entries) }
            lastDoubanSyncUid = session.uid
            lastDoubanSyncAt = System.currentTimeMillis()
            entries.size
        }
    }

    /**
     * 在软件内新增想看 / 在看 / 看过：优先通过豆瓣网页条目编辑表单写入
     * （wish / do / collect，并保留原评分、短评、标签等字段），失败时回退移动端接口；
     * 成功后立即更新本地缓存，再重新拉取豆瓣记录保持同步。
     */
    suspend fun addDoubanInterest(
        type: MediaType,
        status: MediaStatus,
        item: DoubanSearchResult,
        rating: Int = 0,
        review: String = ""
    ): Result<Unit> {
        val session = doubanSession ?: return Result.failure(DoubanApiException("请先登录豆瓣"))
        val cleanReview = review.trim().take(1000)
        val effectiveRating = if (status == MediaStatus.WISH) 0 else rating.coerceIn(0, 5)
        val added = runCatching {
            doubanApi.setInterest(
                session = session,
                type = type,
                doubanId = item.id,
                status = status,
                rating = effectiveRating,
                comment = cleanReview
            )
            val existing = data.media.firstOrNull { it.doubanId == item.id }
            val entry = MediaEntry(
                id = existing?.id ?: newId(),
                type = type,
                title = item.title,
                creator = item.creator,
                status = status,
                rating = effectiveRating,
                review = cleanReview,
                tags = existing?.tags ?: emptyList(),
                date = Dates.todayIso(),
                doubanId = item.id,
                doubanRating = item.rating,
                doubanRatingCount = item.ratingCount,
                doubanSubtitle = item.subtitle,
                coverUrl = item.coverUrl
            )
            update { current ->
                val others = current.media.filterNot { it.doubanId == item.id }
                current.copy(media = listOf(entry) + others)
            }
            lastDoubanSyncAt = 0L
        }
        added.onSuccess {
            // 拉取豆瓣最新记录校准本地缓存；同步失败时仍保留刚添加的条目
            refreshDoubanCollections(force = true)
        }
        return added
    }

    /**
     * 更新已有记录的想看 / 在看 / 看过、个人评分与短评并同步到豆瓣；
     * 成功先乐观更新本地条目，再拉取豆瓣记录校准。
     */
    suspend fun updateDoubanInterest(
        entryId: String,
        status: MediaStatus,
        rating: Int,
        review: String
    ): Result<Unit> {
        val session = doubanSession ?: return Result.failure(DoubanApiException("请先登录豆瓣"))
        val existing = data.media.firstOrNull { it.id == entryId }
            ?: return Result.failure(DoubanApiException("标记不存在"))
        val doubanId = existing.doubanId.trim()
        if (doubanId.isBlank()) return Result.failure(DoubanApiException("条目缺少豆瓣 ID"))
        val cleanReview = review.trim().take(1000)
        val effectiveRating = if (status == MediaStatus.WISH) 0 else rating.coerceIn(0, 5)
        val updated = runCatching {
            doubanApi.setInterest(
                session = session,
                type = existing.type,
                doubanId = doubanId,
                status = status,
                rating = effectiveRating,
                comment = cleanReview
            )
            update { current ->
                current.copy(
                    media = current.media.map { entry ->
                        if (entry.id != entryId) entry
                        else entry.copy(
                            status = status,
                            rating = effectiveRating,
                            review = cleanReview,
                            date = if (status != entry.status) Dates.todayIso() else entry.date
                        )
                    }
                )
            }
            lastDoubanSyncAt = 0L
        }
        updated.onSuccess {
            refreshDoubanCollections(force = true)
        }
        return updated
    }

    // ---------- 备份与恢复 ----------

    suspend fun exportBackup(uri: Uri): Result<Unit> {
        val snapshot = data
        val resolver = getApplication<Application>().contentResolver
        return withContext(Dispatchers.IO) {
            runCatching {
                AppBackupArchive(repository, diaryImages).export(resolver, uri, snapshot)
            }
        }
    }

    suspend fun readBackup(uri: Uri): Result<AppData> {
        val resolver = getApplication<Application>().contentResolver
        return withContext(Dispatchers.IO) {
            runCatching {
                AppBackupArchive(repository, diaryImages).import(resolver, uri)
            }
        }
    }

    fun applyImportedData(imported: AppData) {
        update { current ->
            lastDoubanSyncUid = null
            lastDoubanSyncAt = 0L
            imported.copy(
                version = 2,
                themeMode = current.themeMode,
                autoDiaryOnLaunch = current.autoDiaryOnLaunch,
                media = imported.media.filter { it.doubanId.isNotBlank() }
            )
        }
        cleanupDiaryImages()
    }

    fun clearAll() {
        update { current ->
            AppData(themeMode = current.themeMode, autoDiaryOnLaunch = current.autoDiaryOnLaunch)
        }
        cleanupDiaryImages()
    }

    private companion object {
        const val DOUBAN_CACHE_TTL_MS = 2 * 60 * 1000L
    }
}
