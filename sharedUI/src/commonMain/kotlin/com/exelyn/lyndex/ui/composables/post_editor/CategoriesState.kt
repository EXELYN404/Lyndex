package com.exelyn.lyndex.ui.composables.post_editor

import com.exelyn.lyndex.domain.model.Category

data class CategoriesState(
    var isLoading: Boolean = false,
    var error: String = "",
    var selectedCategory: Category? = null,
    var categories: List<Category> = emptyList()
)
