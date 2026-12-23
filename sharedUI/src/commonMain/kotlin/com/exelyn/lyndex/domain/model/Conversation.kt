package com.exelyn.lyndex.domain.model

data class Conversation(
    override val id: String,
    val unread: Boolean = false,
    val unreadCount: Int = 0,
    val accounts: List<Account> = emptyList(),
    val lastMessageText: String? = null,
    val lastMessageId: String? = null,
    val lastMessageSenderId: String? = null,
    val lastMessageKind: String? = null,
    val lastActivityAt: String? = null,
    val isMuted: Boolean = false,
    val lastPost: Post? = null,
    val isRequest: Boolean = false,
    val isHidden: Boolean = false
) : Identifiable