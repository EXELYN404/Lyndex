package com.exelyn.lyndex.ui.composables.post.reply

import com.exelyn.lyndex.domain.service.general.ReplyNode

data class RepliesState(
    val isLoading: Boolean = false,
    val replies: List<ReplyNode> = emptyList(),
    val error: String = ""
)
