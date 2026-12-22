package com.exelyn.lyndex.ui.composables.profile

import com.exelyn.lyndex.domain.model.Account

data class AccountState(
    val isLoading: Boolean = false,
    val refreshing: Boolean = false,
    val account: Account? = null,
    val error: String = ""
)