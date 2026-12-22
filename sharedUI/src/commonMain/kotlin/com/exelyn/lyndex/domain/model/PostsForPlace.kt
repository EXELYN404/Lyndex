package com.exelyn.lyndex.domain.model

data class PostsForPlace(
    val place: Place,
    val posts: List<Post>
)