package com.exelyn.lyndex.ui.composables.post.reply

import com.exelyn.lyndex.domain.model.Post

data class OwnReplyState(
    val isLoading: Boolean = false,
    val reply: Post? = null,
    val error: String = ""
)
