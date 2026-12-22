package com.exelyn.lyndex.ui.composables.collection

import com.exelyn.lyndex.domain.model.Collection

data class CollectionState(
    val isLoading: Boolean = false,
    val id: String? = null,
    val collection: Collection? = null,
    val error: String = ""
)