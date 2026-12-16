package com.inspirations.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Serializable
enum class MediaType(val label: String, val creatorLabel: String) {
    BOOK("书籍", "作者"),
    MOVIE("影视", "导演"),
    MUSIC("音乐", "音乐人"),
    GAME("游戏", "平台")
}

@Serializable
enum class MediaStatus(val label: String) {
    WISH("想"),
    DOING("在"),
    DONE("已")
}

fun MediaStatus.labelFor(type: MediaType): String = when (this) {
    MediaStatus.WISH -> when (type) {
        MediaType.BOOK -> "想读"
        MediaType.MOVIE -> "想看"
        MediaType.MUSIC -> "想听"
        MediaType.GAME -> "想玩"
    }
    MediaStatus.DOING -> when (type) {
        MediaType.BOOK -> "在读"
        MediaType.MOVIE -> "在看"
        MediaType.MUSIC -> "在听"
        MediaType.GAME -> "在玩"
    }
    MediaStatus.DONE -> when (type) {
        MediaType.BOOK -> "读过"
        MediaType.MOVIE -> "看过"
        MediaType.MUSIC -> "听过"
        MediaType.GAME -> "玩过"
    }
}

@Serializable
enum class Priority(val label: String) {
    HIGH("高优先级"),
    MEDIUM("中优先级"),
    LOW("低优先级")
}

@Serializable
data class DiaryComment(
    val id: String = newId(),
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class DiaryEntry(
    val id: String,
    val date: String,
    val title: String,
    val content: String,
    val tags: List<String> = emptyList(),
    val images: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val comments: List<DiaryComment> = emptyList()
)

@Serializable
data class MediaEntry(
    val id: String,
    val type: MediaType,
    val title: String,
    val creator: String = "",
    val status: MediaStatus = MediaStatus.WISH,
    val rating: Int = 0,
    val review: String = "",
    val tags: List<String> = emptyList(),
    val date: String,
    val doubanId: String = "",
    val doubanRating: Double? = null,
    val doubanRatingCount: Int? = null,
    val doubanSubtitle: String = "",
    val coverUrl: String = ""
)

@Serializable
data class TodoItem(
    val id: String,
    val title: String,
    val note: String = "",
    val dueDate: String? = null,
    val priority: Priority = Priority.MEDIUM,
    val done: Boolean = false,
    val completedDate: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val tags: List<String> = emptyList()
)

@Serializable
data class CounterCheckIn(
    val id: String,
    val date: String,
    val amount: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class CounterItem(
    val id: String,
    val name: String,
    val unit: String = "次",
    val step: Int = 1,
    val goal: Int? = null,
    val icon: String = "spark",
    val colorKey: String = "mint",
    val createdAt: Long = System.currentTimeMillis(),
    val checkIns: List<CounterCheckIn> = emptyList()
) {
    val total: Int get() = checkIns.sumOf { it.amount }
}

@Serializable
enum class TrashKind(val label: String) {
    DIARY("日记"),
    TODO("待办"),
    COUNTER("计数")
}

@Serializable
data class TrashEntry(
    val id: String = newId(),
    val kind: TrashKind,
    val deletedAt: Long = System.currentTimeMillis(),
    val diary: DiaryEntry? = null,
    val todo: TodoItem? = null,
    val counter: CounterItem? = null
) {
    val sourceId: String
        get() = when (kind) {
            TrashKind.DIARY -> diary?.id.orEmpty()
            TrashKind.TODO -> todo?.id.orEmpty()
            TrashKind.COUNTER -> counter?.id.orEmpty()
        }
}

object TrashBin {
    const val RETENTION_DAYS = 30
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    const val RETENTION_MS = RETENTION_DAYS * DAY_MS

    fun isExpired(entry: TrashEntry, now: Long = System.currentTimeMillis()): Boolean =
        now - entry.deletedAt >= RETENTION_MS

    fun remainingDays(entry: TrashEntry, now: Long = System.currentTimeMillis()): Int {
        val remaining = entry.deletedAt + RETENTION_MS - now
        if (remaining <= 0L) return 0
        return ((remaining + DAY_MS - 1L) / DAY_MS).toInt().coerceAtMost(RETENTION_DAYS)
    }
}

@Serializable
data class AppData(
    val format: String = FORMAT,
    val version: Int = 2,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoDiaryOnLaunch: Boolean = false,
    val diaries: List<DiaryEntry> = emptyList(),
    val media: List<MediaEntry> = emptyList(),
    val todos: List<TodoItem> = emptyList(),
    val counters: List<CounterItem> = emptyList(),
    val trash: List<TrashEntry> = emptyList()
) {
    companion object {
        const val FORMAT = "inspirations-backup"
    }
}
