package com.exelyn.lyndex.ui.composables.explore

import com.exelyn.lyndex.domain.model.Search

data class SearchState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val searchResult: Search? = null,
    val error: String = ""
)
