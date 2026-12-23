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
    val lastMessageDeliveredAt: String? = null,
    val lastMessageReadAt: String? = null,
    val lastActivityAt: String? = null,
    val isMuted: Boolean = false,
    val lastPost: Post? = null,
    val isRequest: Boolean = false,
    val isHidden: Boolean = false,
    val isGroup: Boolean = false,
    val title: String? = null,
    val avatarUrl: String? = null,
    val createdById: String? = null,
    val currentUserRole: String? = null,
    val memberCount: Int = 0
) : Identifiable