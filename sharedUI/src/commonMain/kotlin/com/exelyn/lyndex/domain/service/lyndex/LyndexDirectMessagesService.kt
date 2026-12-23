package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Chat
import com.exelyn.lyndex.domain.model.Conversation
import com.exelyn.lyndex.domain.model.MediaAttachment
import com.exelyn.lyndex.domain.model.Message
import com.exelyn.lyndex.domain.model.NewMessage
import com.exelyn.lyndex.domain.model.PagePaginatedResponse
import com.exelyn.lyndex.domain.service.general.ConversationFilter
import com.exelyn.lyndex.domain.service.general.DirectMessagesService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.KmpUri
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
class LyndexDirectMessagesService(
    private val api: LyndexApi
) : DirectMessagesService {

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
        val conversation = conversations().firstOrNull { it.id == conversationId }
            ?: error("Conversation not found")
        val element = api.rpc(
            "get_messages",
            buildJsonObject {
                put("p_conversation", conversationId)
                put("p_limit", 50)
            }
        )
        val messages = api.json.decodeFromJsonElement<List<LyndexMessageDto>>(element)
        Chat(
            avatar = conversation.other?.avatarUrl.orEmpty(),
            id = conversation.id,
            isLocal = true,
            messages = messages
                .distinctBy { it.id }
                .sortedBy { messageTime(it.createdAt) }
                .map { it.toMessage(api.currentUserId()) },
            muted = false,
            name = conversation.other?.displayName ?: conversation.other?.username.orEmpty(),
            timeAgo = conversation.updatedAt,
            url = "",
            username = conversation.other?.username.orEmpty(),
            hasMore = false,
            participantId = conversation.other?.id,
            accounts = listOfNotNull(conversation.other?.toAccount())
        )
    }

    override fun uploadImage(uri: KmpUri): Flow<Resource<MediaAttachment>> =
        flowOfError("Image messages are not available yet")

    override fun sendMessage(newMessage: NewMessage): Flow<Resource<Message>> = flowResult {
        val rows = api.post<List<InsertedMessage>>(
            path = "/messages",
            body = buildJsonObject {
                put("conversation_id", newMessage.conversationId)
                put("sender_id", api.currentUserId())
                put("body", newMessage.message.orEmpty())
            },
            prefer = "return=representation"
        )
        val row = rows.firstOrNull() ?: error("Message was not created")
        val author = currentAuthor()
        LyndexMessageDto(
            id = row.id,
            body = row.body,
            createdAt = row.createdAt,
            sender = author
        ).toMessage(api.currentUserId())
    }

    override fun setMessageLiked(
        conversationId: String, messageId: String, liked: Boolean
    ): Flow<Resource<Unit>> = flowOfSuccess(Unit)

    override fun getLikedBy(message: Message): Flow<Resource<List<Account>>> =
        flowOfSuccess(emptyList())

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

    override fun acceptConversationRequest(conversationId: String): Flow<Resource<Unit>> =
        flowOfSuccess(Unit)

    override fun hideConversation(conversationId: String): Flow<Resource<Unit>> =
        flowOfSuccess(Unit)

    override fun unhideConversation(conversationId: String): Flow<Resource<Unit>> =
        flowOfSuccess(Unit)

    override fun muteConversation(conversationId: String): Flow<Resource<Unit>> =
        flowOfSuccess(Unit)

    override fun unmuteConversation(conversationId: String): Flow<Resource<Unit>> =
        flowOfSuccess(Unit)

    private suspend fun conversations(): List<LyndexConversationDto> {
        val element = api.rpc("get_conversations")
        return api.json.decodeFromJsonElement(element)
    }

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
        @SerialName("created_at") val createdAt: String = ""
    )
}
