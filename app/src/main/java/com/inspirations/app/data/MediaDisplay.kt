package com.inspirations.app.data

object MediaDisplay {
    fun sort(entries: List<MediaEntry>): List<MediaEntry> =
        entries.sortedWith(compareByDescending<MediaEntry> { it.date })

    fun filter(entries: List<MediaEntry>, status: MediaStatus?, type: MediaType?): List<MediaEntry> =
        entries.filter { entry ->
            (status == null || entry.status == status) &&
                (type == null || entry.type == type)
        }

    fun scopedByStatus(entries: List<MediaEntry>, status: MediaStatus?): List<MediaEntry> =
        if (status == null) entries else entries.filter { it.status == status }

    fun scopedByType(entries: List<MediaEntry>, type: MediaType?): List<MediaEntry> =
        if (type == null) entries else entries.filter { it.type == type }

    fun typeCounts(entries: List<MediaEntry>, status: MediaStatus?): Map<MediaType, Int> {
        val scoped = scopedByStatus(entries, status)
        return MediaType.entries.associateWith { type -> scoped.count { it.type == type } }
    }

    fun orderedTypes(entries: List<MediaEntry>, status: MediaStatus?): List<MediaType> {
        val counts = typeCounts(entries, status)
        return MediaType.entries.sortedWith(
            compareByDescending<MediaType> { counts[it] ?: 0 }.thenBy { it.ordinal }
        )
    }

    fun mediaTerm(entries: List<MediaEntry>): String = mediaTerm(typeCounts(entries, null))

    fun mediaTerm(counts: Map<MediaType, Int>): String {
        val ordered = MediaType.entries.sortedWith(
            compareByDescending<MediaType> { counts[it] ?: 0 }.thenBy { it.ordinal }
        )
        return ordered.joinToString("") { type ->
            when (type) {
                MediaType.BOOK -> "书"
                MediaType.MOVIE -> "影"
                MediaType.MUSIC -> "音"
                MediaType.GAME -> "游"
            }
        }
    }

    fun statusCounts(entries: List<MediaEntry>, type: MediaType?): Map<MediaStatus, Int> {
        val scoped = scopedByType(entries, type)
        return MediaStatus.entries.associateWith { status -> scoped.count { it.status == status } }
    }
}
