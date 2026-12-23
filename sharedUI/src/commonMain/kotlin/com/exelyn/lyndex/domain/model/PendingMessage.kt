package com.exelyn.lyndex.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class PendingMessage(
    val localId: String,
    val conversationId: String,
    val accountId: String,
    val text: String,
    val createdAt: String,
    val attempts: Int = 0
)
