package com.exelyn.lyndex.ui.composables.explore.trending.trending_accounts

import com.exelyn.lyndex.domain.model.Post

data class TrendingAccountPostsState (
    val isLoading: Boolean = false,
    val posts: List<Post> = emptyList(),
    val error: String = ""
)