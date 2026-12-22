package com.exelyn.lyndex.ui.composables.notifications

import com.exelyn.lyndex.domain.model.Relationship

data class FollowRequestState (
    val isLoading: Boolean = false,
    val error: String? = null,
    val relationship: Relationship? = null,
    val isAccepting: Boolean = true
)