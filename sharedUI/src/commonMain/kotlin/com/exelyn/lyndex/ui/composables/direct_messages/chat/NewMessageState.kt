package com.exelyn.lyndex.ui.composables.direct_messages.chat

import com.exelyn.lyndex.domain.model.Message

data class NewMessageState (
    val isLoading: Boolean = false,
    val message: Message? = null,
    val error: String = ""
)
