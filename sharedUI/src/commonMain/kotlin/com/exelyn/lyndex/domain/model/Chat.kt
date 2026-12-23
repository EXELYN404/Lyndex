package com.exelyn.lyndex.domain.model

data class Chat(
    val avatar: String,
    val id: String,
    val isLocal: Boolean,
    var messages: List<Message>,
    val muted: Boolean,
    val name: String,
    val timeAgo: String,
    val url: String,
    val username: String,
    val hasMore: Boolean = false,
    val participantId: String? = null,
    val accounts: List<Account> = emptyList(),
    val isGroup: Boolean = false,
    val memberCount: Int = 0,
    val currentUserRole: String? = null
)