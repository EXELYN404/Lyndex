package com.exelyn.lyndex.ui.composables.settings.blocked_accounts

import com.exelyn.lyndex.domain.model.Account

data class BlockedAccountsState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val blockedAccounts: List<Account> = emptyList(),
    val error: String = ""
)
