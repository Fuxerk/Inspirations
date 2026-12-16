package com.inspirations.app.util

import com.inspirations.app.data.DiaryEntry

object TagUsage {
    /** 按日记展示顺序（日期倒序、同日创建时间倒序）收集标签，最近使用的标签排在前面。 */
    fun orderedDiaryTags(diaries: List<DiaryEntry>): List<String> {
        val ordered = LinkedHashSet<String>()
        diaries
            .sortedWith(compareByDescending<DiaryEntry> { it.date }.thenByDescending { it.createdAt })
            .forEach { entry ->
                entry.tags.forEach { raw ->
                    val tag = raw.trim()
                    if (tag.isNotEmpty()) ordered.add(tag)
                }
            }
        return ordered.toList()
    }
}
