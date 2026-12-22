package com.exelyn.lyndex.ui.composables.single_post

import com.exelyn.lyndex.domain.model.Post

data class SinglePostState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val post: Post? = null,
    val error: String = ""
)
