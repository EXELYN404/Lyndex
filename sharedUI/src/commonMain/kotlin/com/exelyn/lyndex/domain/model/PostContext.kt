package com.exelyn.lyndex.domain.model

data class PostContext(
    val ancestors: List<Post>,
    val descendants: List<Post>
)