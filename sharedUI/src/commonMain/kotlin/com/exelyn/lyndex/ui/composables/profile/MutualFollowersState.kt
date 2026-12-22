package com.exelyn.lyndex.ui.composables.profile

import com.exelyn.lyndex.domain.model.Account

data class MutualFollowersState(
    val isLoading: Boolean = false,
    val mutualFollowers: List<Account> = emptyList(),
    val error: String = ""
)
