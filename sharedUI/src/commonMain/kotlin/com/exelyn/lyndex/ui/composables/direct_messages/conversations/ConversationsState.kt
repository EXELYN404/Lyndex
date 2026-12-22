package com.exelyn.lyndex.ui.composables.direct_messages.conversations

import com.exelyn.lyndex.domain.model.Conversation

data class ConversationsState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val page: Int = 1,
    val endReached: Boolean = false,
    val conversations: List<Conversation> = emptyList(),
    val error: String = ""
)
