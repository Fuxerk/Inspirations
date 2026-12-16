package com.inspirations.app

import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.util.TagUsage
import org.junit.Assert.assertEquals
import org.junit.Test

class TagUsageTest {

    @Test
    fun ordersTagsByMostRecentDiaryUse() {
        val diaries = listOf(
            DiaryEntry(id = "old", date = "2025-01-01", title = "旧", content = "旧", tags = listOf("阅读", "旅行")),
            DiaryEntry(id = "mid", date = "2025-02-01", title = "中", content = "中", tags = listOf("阅读", "日常")),
            DiaryEntry(id = "new", date = "2025-03-01", title = "新", content = "新", tags = listOf("旅行", "灵感"))
        )
        assertEquals(listOf("旅行", "灵感", "阅读", "日常"), TagUsage.orderedDiaryTags(diaries))
    }

    @Test
    fun ordersSameDayDiariesByCreatedAtAndSkipsBlankTags() {
        val diaries = listOf(
            DiaryEntry(id = "a", date = "2025-03-01", createdAt = 100L, title = "早", content = "早", tags = listOf("  ", "早期")),
            DiaryEntry(id = "b", date = "2025-03-01", createdAt = 200L, title = "晚", content = "晚", tags = listOf("近期", "早期"))
        )
        assertEquals(listOf("近期", "早期"), TagUsage.orderedDiaryTags(diaries))
    }
}
