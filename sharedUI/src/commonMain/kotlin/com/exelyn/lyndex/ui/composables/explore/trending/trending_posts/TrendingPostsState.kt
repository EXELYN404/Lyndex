package com.exelyn.lyndex.ui.composables.explore.trending.trending_posts

import com.exelyn.lyndex.domain.model.Post

data class TrendingPostsState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val trendingPosts: List<Post> = emptyList(),
    val error: String = "",
    val nextId: String? = null,
    val endReached: Boolean = false
)
