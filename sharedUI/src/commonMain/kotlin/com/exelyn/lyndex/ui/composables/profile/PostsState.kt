package com.exelyn.lyndex.ui.composables.profile

import com.exelyn.lyndex.domain.model.Post

data class PostsState(
    val isLoading: Boolean = false,
    val refreshing: Boolean = false,
    val endReached: Boolean = false,
    val posts: List<Post> = emptyList(),
    val error: String = "",
    val nextId: String? = null
)
