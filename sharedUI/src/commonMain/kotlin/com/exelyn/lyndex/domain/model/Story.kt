package com.exelyn.lyndex.domain.model

data class Story(
    val id: String,
    val author: Account,
    val mediaUrl: String,
    val mediaType: String = "image",
    val caption: String = "",
    val visibility: String = "followers",
    val createdAt: String = "",
    val expiresAt: String = "",
    val seen: Boolean = false,
    val viewCount: Int = 0
)

data class StoryGroup(
    val author: Account,
    val stories: List<Story>
) {
    val allSeen: Boolean get() = stories.all { it.seen }
}
