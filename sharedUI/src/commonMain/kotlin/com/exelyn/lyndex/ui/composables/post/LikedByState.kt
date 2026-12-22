package com.exelyn.lyndex.ui.composables.post

import com.exelyn.lyndex.domain.model.Account

data class LikedByState(
    val isLoading: Boolean = false,
    val likedBy: List<Account> = emptyList(),
    val error: String = ""
)
