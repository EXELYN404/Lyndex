package com.exelyn.lyndex.ui.composables.profile

import com.exelyn.lyndex.domain.model.Collection


data class CollectionsState(
    val isLoading: Boolean = false,
    val collections: List<Collection> = emptyList(),
    val endReached: Boolean = false,
    val error: String = ""
)
