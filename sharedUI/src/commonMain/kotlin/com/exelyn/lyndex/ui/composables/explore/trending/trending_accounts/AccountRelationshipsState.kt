package com.exelyn.lyndex.ui.composables.explore.trending.trending_accounts

import com.exelyn.lyndex.domain.model.Relationship

data class AccountRelationshipsState(
    val isLoading: Boolean = false,
    val accountRelationships: List<Relationship> = emptyList(),
    val error: String = ""
)
