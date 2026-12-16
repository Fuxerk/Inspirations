package com.inspirations.app

import com.inspirations.app.data.MediaDisplay
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaDisplayTest {

    private fun entry(
        id: String,
        type: MediaType,
        status: MediaStatus,
        date: String,
        rating: Double? = null,
        count: Int? = null
    ) = MediaEntry(
        id = id,
        type = type,
        title = id,
        status = status,
        date = date,
        doubanRating = rating,
        doubanRatingCount = count
    )

    private val sample = listOf(
        entry("book-wish-1", MediaType.BOOK, MediaStatus.WISH, "2026-12-01", 8.8, 1200),
        entry("movie-done-1", MediaType.MOVIE, MediaStatus.DONE, "2026-12-10", 9.1, 50000),
        entry("music-done-1", MediaType.MUSIC, MediaStatus.DONE, "2026-12-15", 9.0, 300),
        entry("movie-wish-1", MediaType.MOVIE, MediaStatus.WISH, "2026-12-12", 7.5, 800),
        entry("game-done-null-count", MediaType.GAME, MediaStatus.DONE, "2026-12-20", 9.5, null)
    )

    @Test
    fun sort_ordersByDateDescending() {
        val sorted = MediaDisplay.sort(sample)
        assertEquals(
            listOf("game-done-null-count", "music-done-1", "movie-wish-1", "movie-done-1", "book-wish-1"),
            sorted.map { it.id }
        )
    }

    @Test
    fun sort_keepsInputOrderWhenDatesTie() {
        val entries = listOf(
            entry("old", MediaType.BOOK, MediaStatus.DONE, "2026-01-01"),
            entry("same-1", MediaType.BOOK, MediaStatus.DONE, "2026-12-05"),
            entry("new", MediaType.BOOK, MediaStatus.DONE, "2026-12-10"),
            entry("same-2", MediaType.BOOK, MediaStatus.DONE, "2026-12-05")
        )
        val sorted = MediaDisplay.sort(entries)
        assertEquals(listOf("new", "same-1", "same-2", "old"), sorted.map { it.id })
    }

    @Test
    fun orderedTypes_sortsByScopedCountDescendingThenTypeOrder() {
        assertEquals(
            listOf(MediaType.MOVIE, MediaType.BOOK, MediaType.MUSIC, MediaType.GAME),
            MediaDisplay.orderedTypes(sample, null)
        )
        assertEquals(
            listOf(MediaType.BOOK, MediaType.MOVIE, MediaType.MUSIC, MediaType.GAME),
            MediaDisplay.orderedTypes(sample, MediaStatus.WISH)
        )
        assertEquals(
            listOf(MediaType.MOVIE, MediaType.MUSIC, MediaType.GAME, MediaType.BOOK),
            MediaDisplay.orderedTypes(sample, MediaStatus.DONE)
        )
    }

    @Test
    fun orderedTypes_handlesEmptyList() {
        assertEquals(
            MediaType.entries.toList(),
            MediaDisplay.orderedTypes(emptyList(), null)
        )
    }

    @Test
    fun typeCounts_respectSelectedStatus() {
        val all = MediaDisplay.typeCounts(sample, null)
        assertEquals(1, all[MediaType.BOOK])
        assertEquals(2, all[MediaType.MOVIE])
        assertEquals(1, all[MediaType.MUSIC])
        assertEquals(1, all[MediaType.GAME])

        val wish = MediaDisplay.typeCounts(sample, MediaStatus.WISH)
        assertEquals(1, wish[MediaType.BOOK])
        assertEquals(1, wish[MediaType.MOVIE])
        assertEquals(0, wish[MediaType.MUSIC])
        assertEquals(0, wish[MediaType.GAME])
        assertEquals(2, MediaDisplay.scopedByStatus(sample, MediaStatus.WISH).size)
    }

    @Test
    fun statusCounts_respectSelectedType() {
        val movie = MediaDisplay.statusCounts(sample, MediaType.MOVIE)
        assertEquals(1, movie[MediaStatus.WISH])
        assertEquals(0, movie[MediaStatus.DOING])
        assertEquals(1, movie[MediaStatus.DONE])
        assertEquals(2, MediaDisplay.scopedByType(sample, MediaType.MOVIE).size)

        val all = MediaDisplay.statusCounts(sample, null)
        assertEquals(2, all[MediaStatus.WISH])
        assertEquals(0, all[MediaStatus.DOING])
        assertEquals(3, all[MediaStatus.DONE])
    }

    @Test
    fun filter_combinesTypeAndStatusAndKeepsSortOrder() {
        val sorted = MediaDisplay.sort(sample)
        val movieDone = MediaDisplay.filter(sorted, MediaStatus.DONE, MediaType.MOVIE)
        assertEquals(listOf("movie-done-1"), movieDone.map { it.id })

        val allDone = MediaDisplay.filter(sorted, MediaStatus.DONE, null)
        assertEquals(listOf("game-done-null-count", "music-done-1", "movie-done-1"), allDone.map { it.id })
    }
    @Test
    fun mediaTerm_ordersCharactersByCountDescending() {
        val counts = mapOf(
            MediaType.BOOK to 40,
            MediaType.MOVIE to 100,
            MediaType.MUSIC to 30,
            MediaType.GAME to 60
        )
        assertEquals("影游书音", MediaDisplay.mediaTerm(counts))
        assertEquals("影书音游", MediaDisplay.mediaTerm(MediaDisplay.sort(sample)))
    }

    @Test
    fun mediaTerm_defaultsToFixedOrderWhenEmptyOrTied() {
        assertEquals("书影音游", MediaDisplay.mediaTerm(emptyMap()))
        assertEquals(
            "书影音游",
            MediaDisplay.mediaTerm(MediaType.entries.associateWith { 5 })
        )
    }
}
