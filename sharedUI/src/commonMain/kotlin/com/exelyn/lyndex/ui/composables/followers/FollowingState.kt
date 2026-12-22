package com.exelyn.lyndex.ui.composables.followers

import com.exelyn.lyndex.domain.model.Account

data class FollowingState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val endReached: Boolean = false,
    val following: List<Account> = emptyList(),
    val cursor: String = "",
    val error: String = ""
)
