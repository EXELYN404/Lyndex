package com.exelyn.lyndex.ui.composables.profile

import com.exelyn.lyndex.domain.model.Relationship

data class RelationshipState(
    val isLoading: Boolean = false,
    val accountRelationship: Relationship? = null,
    val error: String = ""
)
