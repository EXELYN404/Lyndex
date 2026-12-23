package com.exelyn.lyndex.domain.service.lyndex

import androidx.compose.ui.graphics.ImageBitmap
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.EMBEDDED_IMAGE_PREFIX
import com.exelyn.lyndex.domain.model.Chat
import com.exelyn.lyndex.domain.model.Conversation
import com.exelyn.lyndex.domain.model.MediaAttachment
import com.exelyn.lyndex.domain.model.Message
import com.exelyn.lyndex.domain.model.MessageDeliveryState
import com.exelyn.lyndex.domain.model.MessageReply
import com.exelyn.lyndex.domain.model.NewMessage
import com.exelyn.lyndex.domain.model.PagePaginatedResponse
import com.exelyn.lyndex.domain.model.PendingMessage
import com.exelyn.lyndex.domain.service.general.ConversationFilter
import com.exelyn.lyndex.domain.service.file.FileService
import com.exelyn.lyndex.domain.service.general.DirectMessagesService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.KmpUri
import com.exelyn.lyndex.utils.encodeToPngBytes
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.vinceglb.filekit.ImageFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
class LyndexDirectMessagesService(
    private val api: LyndexApi,
    private val outbox: DirectMessageOutbox,
    private val fileService: FileService,
    private val postEditorService: LyndexPostEditorService
) : DirectMessagesService {
    private var lastOutboxFlush = 0L
    private val sendLock = Mutex()
    private val inFlightSends = mutableSetOf<String>()

    override fun getConversations(
        page: Int, size: Int, filter: ConversationFilter
    ): Flow<Resource<PagePaginatedResponse<Conversation>>> = flowResult {
        if (filter != ConversationFilter.PRIMARY) {
            return@flowResult PagePaginatedResponse(
                data = emptyList(),
                currentPage = page,
                size = size,
                total = 0
            )
        }
        val items = conversations()
            .distinctBy { it.id }
            .map { it.toConversation() }
            .sortedByDescending { sortableTime(it.lastActivityAt) }
        PagePaginatedResponse(
            data = items,
            currentPage = page,
            size = size,
            total = items.size
        )
    }

    override fun getConversation(conversationId: String): Flow<Resource<Conversation>> =
        flowResult {
            conversations().firstOrNull { it.id == conversationId }?.toConversation()
                ?: error("Conversation not found")
        }

    override fun startConversation(
        recipientIds: List<String>
    ): Flow<Resource<Conversation>> = flowResult {
        val recipient = recipientIds.firstOrNull() ?: error("Choose someone to message")
        val element = api.rpc(
            "create_direct_conversation",
            buildJsonObject { put("p_other_user", recipient) }
        )
        val conversationId = api.json.decodeFromJsonElement<String>(element)
        conversations().firstOrNull { it.id == conversationId }?.toConversation()
            ?: error("Conversation not found")
    }

    override fun getUnreadCount(): Flow<Resource<Int>> = flowResult {
        conversations().distinctBy { it.id }.sumOf { it.unreadCount }
    }

    override fun getChatMessages(
        conversationId: String, maxId: String?, page: Int
    ): Flow<Resource<Chat>> = flowResult {
        flushOutbox(conversationId)
        val conversation = conversations().firstOrNull { it.id == conversationId }
            ?: error("Conversation not found")
        val element = api.rpc(
            "get_messages",
            buildJsonObject {
                put("p_conversation", conversationId)
                put("p_limit", 51)
                if (maxId != null) put("p_before", maxId)
            }
        )
        val page = api.json.decodeFromJsonElement<List<LyndexMessageDto>>(element)
        val hasMore = page.size > 50
        val messages = page.take(50)
        val accountId = api.currentUserId()
        val pending = outbox.pendingFor(accountId, conversationId).map { it.toMessage() }
        val isGroup = conversation.kind == "group"
        Chat(
            avatar = if (isGroup) conversation.avatarUrl.orEmpty()
            else conversation.other?.avatarUrl.orEmpty(),
            id = conversation.id,
            isLocal = true,
            messages = (messages.map { it.toMessage(accountId) } + pending)
                .distinctBy { it.clientMessageId ?: it.id }
                .sortedBy { messageTime(it.timestamp) },
            muted = false,
            name = if (isGroup) conversation.title.orEmpty()
            else conversation.other?.displayName ?: conversation.other?.username.orEmpty(),
            timeAgo = conversation.updatedAt,
            url = "",
            username = if (isGroup) "group" else conversation.other?.username.orEmpty(),
            hasMore = hasMore,
            participantId = conversation.other?.id,
            accounts = if (isGroup) conversation.members.map { it.toAccount() }
            else listOfNotNull(conversation.other?.toAccount()),
            isGroup = isGroup,
            memberCount = if (conversation.memberCount > 0) conversation.memberCount else conversation.members.size,
            currentUserRole = conversation.currentUserRole
        )
    }

    override fun uploadImage(uri: KmpUri): Flow<Resource<MediaAttachment>> =
        postEditorService.uploadMedia(uri)

    override fun sendMessage(newMessage: NewMessage): Flow<Resource<Message>> = flowResult {
        val accountId = api.currentUserId()
        val kind = when {
            newMessage.imageUrl != null || newMessage.type == "image" -> "image"
            newMessage.audioUrl != null || newMessage.type == "voice" -> "voice"
            else -> "text"
        }
        val pending = PendingMessage(
            localId = "local-${Clock.System.now().toEpochMilliseconds()}-${Random.nextInt(100_000)}",
            conversationId = newMessage.conversationId,
            accountId = accountId,
            text = newMessage.message.orEmpty(),
            createdAt = Clock.System.now().toString(),
            kind = kind,
            audioUrl = newMessage.audioUrl,
            audioDurationMs = newMessage.audioDurationMs,
            imageUrl = newMessage.imageUrl,
            replyToId = newMessage.inReplyToId,
            replyPreview = newMessage.replyPreview
        )
        outbox.add(pending)
        sendOnce(pending) ?: pending.toMessage()
    }

    override fun setMessageLiked(
        conversationId: String, messageId: String, liked: Boolean
    ): Flow<Resource<Unit>> = flowResult {
        if (liked) {
            runCatching {
                api.post<List<ReactionRow>>(
                    path = "/message_reactions",
                    body = buildJsonObject {
                        put("message_id", messageId)
                        put("user_id", api.currentUserId())
                        put("emoji", "❤️")
                    },
                    prefer = "return=representation,resolution=merge-duplicates"
                )
            }
        } else {
            api.delete(
                "/message_reactions",
                mapOf(
                    "message_id" to "eq.$messageId",
                    "user_id" to "eq.${api.currentUserId()}"
                )
            )
        }
        Unit
    }

    override fun reactToMessage(
        conversationId: String, messageId: String, emoji: String
    ): Flow<Resource<Unit>> = flowResult {
        api.rpc(
            "toggle_message_reaction",
            buildJsonObject {
                put("p_message", messageId)
                put("p_emoji", emoji)
            }
        )
        Unit
    }

    override fun getLikedBy(message: Message): Flow<Resource<List<Account>>> = flowResult {
        val rows = api.get<List<LyndexMessageReactionUserRow>>(
            "/message_reactions",
            mapOf(
                "select" to "user:profiles!message_reactions_user_id_fkey(id,username,display_name,avatar_url)",
                "message_id" to "eq.${message.id}"
            )
        )
        rows.mapNotNull { it.user?.toAccount() }
    }

    override fun deleteMessage(
        conversationId: String, messageId: String
    ): Flow<Resource<Boolean>> = flowResult {
        api.delete(
            "/messages",
            mapOf(
                "id" to "eq.$messageId",
                "sender_id" to "eq.${api.currentUserId()}"
            )
        )
        true
    }

    override fun markConversationAsRead(
        conversationId: String, messageId: String?
    ): Flow<Resource<Unit>> = flowResult {
        api.markConversationRead(conversationId, api.currentUserId())
        Unit
    }

    override fun acceptConversationRequest(conversationId: String): Flow<Resource<Unit>> = flowResult {
        api.rpc(
            "accept_conversation_request",
            buildJsonObject { put("p_conversation", conversationId) }
        )
        Unit
    }

    override fun createGroupConversation(
        title: String, memberIds: List<String>
    ): Flow<Resource<Conversation>> = flowResult {
        val element = api.rpc(
            "create_group_conversation",
            buildJsonObject {
                put("p_title", title)
                put("p_member_ids", buildJsonArray { memberIds.forEach { add(JsonPrimitive(it)) } })
            }
        )
        val conversationId = api.json.decodeFromJsonElement<String>(element)
        conversations().firstOrNull { it.id == conversationId }?.toConversation()
            ?: error("Conversation not found")
    }

    override fun addGroupMembers(
        conversationId: String, memberIds: List<String>
    ): Flow<Resource<Unit>> = flowResult {
        if (memberIds.isNotEmpty()) {
            api.rpc(
                "add_group_members",
                buildJsonObject {
                    put("p_conversation", conversationId)
                    put("p_member_ids", buildJsonArray { memberIds.forEach { add(JsonPrimitive(it)) } })
                }
            )
        }
        Unit
    }

    override fun removeGroupMember(
        conversationId: String, memberId: String
    ): Flow<Resource<Unit>> = flowResult {
        api.rpc(
            "remove_group_member",
            buildJsonObject {
                put("p_conversation", conversationId)
                put("p_member", memberId)
            }
        )
        Unit
    }

    override fun leaveGroup(conversationId: String): Flow<Resource<Unit>> = flowResult {
        api.rpc(
            "leave_group",
            buildJsonObject { put("p_conversation", conversationId) }
        )
        Unit
    }

    override fun declineGroupRequest(conversationId: String): Flow<Resource<Unit>> = flowResult {
        api.rpc(
            "decline_conversation_request",
            buildJsonObject { put("p_conversation", conversationId) }
        )
        Unit
    }

    override fun updateGroup(
        conversationId: String, title: String?, avatarUrl: String?
    ): Flow<Resource<Unit>> = flowResult {
        api.rpc(
            "update_group_conversation",
            buildJsonObject {
                put("p_conversation", conversationId)
                if (title != null) put("p_title", title)
                if (avatarUrl != null) put("p_avatar_url", avatarUrl)
            }
        )
        Unit
    }

    override fun updateGroupAvatar(
        conversationId: String, avatar: ImageBitmap?
    ): Flow<Resource<Unit>> = flowResult {
        if (avatar == null) return@flowResult
        val raw = withContext(Dispatchers.Default) { avatar.encodeToPngBytes(90) }
            ?: error("Could not read the selected image")
        val compressed = fileService.compressImage(
            bytes = raw,
            quality = 85,
            maxWidth = 1000,
            maxHeight = 1000,
            imageFormat = ImageFormat.PNG,
        )
        val path = "${api.currentUserId()}/group-$conversationId-" +
            "${Clock.System.now().toEpochMilliseconds()}.png"
        val url = api.uploadObject(path, compressed, "image/png")
        api.rpc(
            "update_group_conversation",
            buildJsonObject {
                put("p_conversation", conversationId)
                put("p_avatar_url", url)
            }
        )
        Unit
    }

    override fun getGroupCandidates(): Flow<Resource<List<Account>>> = flowResult {
        val element = api.rpc("get_group_candidates")
        api.json.decodeFromJsonElement<List<LyndexAuthorDto>>(element).map { it.toAccount() }
    }

    override fun getTypingUsers(conversationId: String): Flow<Resource<List<Account>>> = flowResult {
        val element = api.rpc(
            "get_typing_users",
            buildJsonObject { put("p_conversation", conversationId) }
        )
        api.json.decodeFromJsonElement<List<LyndexAuthorDto>>(element).map { it.toAccount() }
    }

    override fun setTyping(
        conversationId: String, typing: Boolean
    ): Flow<Resource<Unit>> = flowResult {
        api.rpc(
            "set_conversation_typing",
            buildJsonObject {
                put("p_conversation", conversationId)
                put("p_typing", typing)
            }
        )
        Unit
    }

    override fun hideConversation(conversationId: String): Flow<Resource<Unit>> =
        flowOfSuccess(Unit)

    override fun unhideConversation(conversationId: String): Flow<Resource<Unit>> =
        flowOfSuccess(Unit)

    override fun muteConversation(conversationId: String): Flow<Resource<Unit>> =
        flowOfSuccess(Unit)

    override fun unmuteConversation(conversationId: String): Flow<Resource<Unit>> =
        flowOfSuccess(Unit)

    private suspend fun conversations(): List<LyndexConversationDto> {
        runCatching { api.markConversationDelivered() }
        val element = api.rpc("get_conversations")
        return api.json.decodeFromJsonElement(element)
    }

    /** Sends queued messages when the network returns; a failed attempt stays queued. */
    private suspend fun flushOutbox(conversationId: String) {
        val now = Clock.System.now().toEpochMilliseconds()
        if (now - lastOutboxFlush < 10_000L) return
        lastOutboxFlush = now
        outbox.pendingFor(api.currentUserId(), conversationId).forEach { sendOnce(it) }
    }

    /** Claims a local id so the send button and the outbox flush cannot insert it twice. */
    private suspend fun sendOnce(pending: PendingMessage): Message? {
        val claimed = sendLock.withLock {
            if (pending.localId in inFlightSends) false
            else {
                inFlightSends.add(pending.localId)
                true
            }
        }
        if (!claimed) return null
        return try {
            trySend(pending) ?: if (pending.imageUrl != null) {
                trySend(
                    pending.copy(
                        kind = "text",
                        text = EMBEDDED_IMAGE_PREFIX + pending.imageUrl,
                        imageUrl = null,
                    )
                )
            } else {
                null
            }
        } finally {
            sendLock.withLock { inFlightSends.remove(pending.localId) }
        }
    }

    private suspend fun trySend(pending: PendingMessage): Message? {
        val row = try {
            val element = api.rpc(
                "send_direct_message",
                buildJsonObject {
                    put("p_conversation", pending.conversationId)
                    put("p_body", pending.text)
                    put("p_kind", pending.kind)
                    put("p_client_message_id", pending.localId)
                    if (pending.audioUrl != null) put("p_audio_url", pending.audioUrl)
                    if (pending.audioDurationMs != null) {
                        put("p_audio_duration_ms", pending.audioDurationMs)
                    }
                    if (pending.imageUrl != null) put("p_image_url", pending.imageUrl)
                    if (pending.replyToId != null) put("p_reply_to_id", pending.replyToId)
                }
            )
            api.json.decodeFromJsonElement<InsertedMessage>(element)
        } catch (_: Exception) {
            outbox.markAttempt(pending.localId)
            return null
        }
        outbox.remove(pending.localId)
        val author = runCatching { currentAuthor() }.getOrElse {
            LyndexAuthorDto(
                id = pending.accountId,
                username = api.currentUsername()
            )
        }
        return LyndexMessageDto(
            id = row.id,
            body = row.body,
            createdAt = row.createdAt,
            kind = row.kind,
            audioUrl = row.audioUrl,
            audioDurationMs = row.audioDurationMs,
            imageUrl = row.imageUrl,
            replyTo = pending.replyToId?.let {
                LyndexMessageReplyDto(
                    id = it,
                    body = pending.replyPreview.orEmpty(),
                    kind = if (pending.replyPreview == "Voice note") "voice" else "text"
                )
            },
            sender = author
        ).toMessage(pending.accountId)
    }

    private fun PendingMessage.toMessage(): Message = Message(
        hidden = false,
        id = localId,
        isAuthor = true,
        reportId = "",
        seen = false,
        text = text,
        timeAgo = createdAt,
        type = kind,
        media = null,
        senderId = accountId,
        clientMessageId = localId,
        timestamp = createdAt,
        deliveryState = MessageDeliveryState.PENDING,
        kind = kind,
        audioUrl = audioUrl,
        audioDurationMs = audioDurationMs,
        imageUrl = imageUrl,
        replyTo = replyToId?.let {
            MessageReply(
                id = it,
                body = replyPreview.orEmpty(),
                kind = if (replyPreview == "Voice note") "voice" else "text"
            )
        }
    )

    private suspend fun currentAuthor(): LyndexAuthorDto {
        val profile = api.get<List<LyndexProfileDto>>(
            "/profiles",
            mapOf("select" to "id,username,display_name,avatar_url", "id" to "eq.${api.currentUserId()}")
        ).firstOrNull() ?: error("Profile not found")
        return LyndexAuthorDto(
            id = profile.id,
            username = profile.username,
            displayName = profile.displayName,
            avatarUrl = profile.avatarUrl
        )
    }

    private fun <T> flowResult(block: suspend () -> T): Flow<Resource<T>> = flow {
        emit(Resource.Loading())
        try {
            emit(Resource.Success(block()))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Lyndex request failed"))
        }
    }

    private fun <T> flowOfSuccess(value: T): Flow<Resource<T>> = flow {
        emit(Resource.Success(value))
    }

    private fun <T> flowOfError(message: String): Flow<Resource<T>> = flow {
        emit(Resource.Error(message))
    }

    /** Epoch millis for sorting; missing or malformed server timestamps sort last. */
    private fun sortableTime(iso: String?): Long =
        iso?.takeIf { it.isNotBlank() }
            ?.let { runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull() }
            ?: 0L

    private fun messageTime(iso: String?): Long =
        sortableTime(iso).takeIf { it > 0L } ?: Long.MAX_VALUE

    @Serializable
    private data class InsertedMessage(
        val id: String,
        val body: String,
        @SerialName("created_at") val createdAt: String = "",
        val kind: String = "text",
        @SerialName("audio_url") val audioUrl: String? = null,
        @SerialName("audio_duration_ms") val audioDurationMs: Long? = null,
        @SerialName("image_url") val imageUrl: String? = null
    )

    @Serializable
    private data class ReactionRow(val message_id: String = "")
}
