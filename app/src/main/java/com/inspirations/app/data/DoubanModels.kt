package com.inspirations.app.data

import kotlinx.serialization.Serializable

@Serializable
data class DoubanSession(
    val uid: String,
    val name: String,
    val avatar: String = "",
    val cookies: String,
    val loggedInAt: Long = System.currentTimeMillis()
)

data class DoubanSearchResult(
    val id: String,
    val type: MediaType,
    val title: String,
    val subtitle: String,
    val creator: String,
    val coverUrl: String,
    val rating: Double?,
    val ratingCount: Int?,
    val year: String = ""
)

data class DoubanInterest(
    val doubanId: String,
    val type: MediaType,
    val title: String,
    val creator: String,
    val subtitle: String,
    val coverUrl: String,
    val doubanRating: Double?,
    val doubanRatingCount: Int?,
    val status: MediaStatus,
    val myRating: Int,
    val comment: String,
    val tags: List<String>,
    val date: String
)

data class DoubanInterestsPage(
    val total: Int?,
    val interests: List<DoubanInterest>
)
