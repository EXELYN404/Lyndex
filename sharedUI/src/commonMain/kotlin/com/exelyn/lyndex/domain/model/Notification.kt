package com.exelyn.lyndex.domain.model

data class Notification(
    val account: Account = Account(),
    override val id: String,
    val type: NotificationType,
    val post: Post?,
    val createdAt: String,
    val conversationId: String? = null,
    val isRead: Boolean = false
): Identifiable

enum class NotificationType {
    MENTION,
    STATUS,
    REBLOG,
    FOLLOW,
    FOLLOW_REQUEST,
    FAVOURITE,
    UPDATE,
    NEW_COMMENT,
    COMMENT_REPLY,
    COMMENT_LIKE,
    DIRECT_MESSAGE,
    UNDEFINED
}