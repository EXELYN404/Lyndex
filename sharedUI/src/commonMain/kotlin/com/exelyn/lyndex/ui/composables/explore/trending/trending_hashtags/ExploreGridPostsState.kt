package com.exelyn.lyndex.ui.composables.explore.trending.trending_hashtags

import com.exelyn.lyndex.domain.model.Post

data class ExploreGridPostsState(
    val isLoading: Boolean = false,
    val posts: List<Post> = emptyList(),
    val error: String = ""
)
