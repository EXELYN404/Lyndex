package com.exelyn.lyndex.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class PendingMessage(
    val localId: String,
    val conversationId: String,
    val accountId: String,
    val text: String,
    val createdAt: String,
    val attempts: Int = 0,
    val kind: String = "text",
    val audioUrl: String? = null,
    val audioDurationMs: Long? = null,
    val imageUrl: String? = null,
    val replyToId: String? = null,
    val replyPreview: String? = null
)
