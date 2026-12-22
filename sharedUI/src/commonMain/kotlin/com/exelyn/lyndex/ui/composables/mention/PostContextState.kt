package com.exelyn.lyndex.ui.composables.mention

import com.exelyn.lyndex.domain.model.PostContext

data class PostContextState (
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val postContext: PostContext? = null,
    val error: String = ""
)