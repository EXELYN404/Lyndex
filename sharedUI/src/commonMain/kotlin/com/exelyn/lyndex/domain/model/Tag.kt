package com.exelyn.lyndex.domain.model

data class Tag(
    override val id: String,
    val name: String,
    val url: String,
    val following: Boolean,
    val postsCount: Int?,
    val hashtag: String?
): Identifiable