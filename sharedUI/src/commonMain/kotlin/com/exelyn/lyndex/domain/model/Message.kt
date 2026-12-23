package com.exelyn.lyndex.domain.model

data class Message(
    val hidden: Boolean,
    val id: String,
    val isAuthor: Boolean,
    val reportId: String,
    val seen: Boolean,
    val text: String = "",
    val timeAgo: String,
    val type: String,
    val media: String?,
    val senderId: String? = null,
    val senderName: String? = null,
    val senderUsername: String? = null,
    val senderAvatar: String? = null,
    val clientMessageId: String? = null,
    val timestamp: String = "",
    val isDeleted: Boolean = false,
    val likesCount: Int = 0,
    /** Whether the current user likes this message. */
    val liked: Boolean = false,
    /** Only filled if the server sends the likers along with the message. */
    val likedByIds: List<String> = emptyList(),
    val deliveryState: MessageDeliveryState = MessageDeliveryState.SENT,
    val kind: String = "text",
    val audioUrl: String? = null,
    val audioDurationMs: Long? = null,
    val imageUrl: String? = null,
    val replyTo: MessageReply? = null,
    val reactions: List<MessageReaction> = emptyList()
) {
    /** Falls back to the text marker used until the image column is deployed. */
    val imageSource: String?
        get() = imageUrl ?: text
            .takeIf { it.startsWith(EMBEDDED_IMAGE_PREFIX) }
            ?.removePrefix(EMBEDDED_IMAGE_PREFIX)

    val displayText: String
        get() = if (imageSource != null) "Photo" else text
}

const val EMBEDDED_IMAGE_PREFIX = "lyndex-image:"

data class MessageReply(
    val id: String,
    val body: String,
    val kind: String = "text",
    val username: String = "",
    val displayName: String = ""
) {
    val preview: String
        get() = when {
            kind == "voice" -> "Voice note"
            kind == "image" -> "Photo"
            body.startsWith(EMBEDDED_IMAGE_PREFIX) -> "Photo"
            body.isBlank() -> "Message"
            body.length > 90 -> body.take(87) + "…"
            else -> body
        }
}

data class MessageReaction(
    val emoji: String,
    val count: Int
)

enum class MessageDeliveryState {
    PENDING,
    SENT,
    DELIVERED,
    READ,
    FAILED
}