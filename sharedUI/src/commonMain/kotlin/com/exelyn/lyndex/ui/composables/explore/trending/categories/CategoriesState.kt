package com.exelyn.lyndex.ui.composables.explore.trending.categories

import com.exelyn.lyndex.domain.model.Category

data class CategoriesState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val categories: List<Category> = emptyList(),
    val error: String = "",
)
