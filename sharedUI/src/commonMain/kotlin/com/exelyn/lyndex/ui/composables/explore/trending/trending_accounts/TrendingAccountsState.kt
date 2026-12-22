package com.exelyn.lyndex.ui.composables.explore.trending.trending_accounts

import com.exelyn.lyndex.domain.model.Account

data class TrendingAccountsState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val trendingAccounts: List<Account> = emptyList(),
    val error: String = "",
    val nextId: String? = null,
    val endReached: Boolean = false
)
