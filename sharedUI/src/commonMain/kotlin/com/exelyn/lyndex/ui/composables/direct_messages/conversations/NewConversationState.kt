package com.exelyn.lyndex.ui.composables.direct_messages.conversations

import com.exelyn.lyndex.domain.model.Account

data class NewConversationState(
    val isLoading: Boolean = false,
    val error: String = "",
    val suggestions: List<Account> = emptyList()
)
