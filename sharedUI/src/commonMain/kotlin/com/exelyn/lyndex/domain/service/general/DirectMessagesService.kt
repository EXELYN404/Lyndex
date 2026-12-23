package com.exelyn.lyndex.domain.service.general

import androidx.compose.ui.graphics.ImageBitmap
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Chat
import com.exelyn.lyndex.domain.model.Conversation
import com.exelyn.lyndex.domain.model.MediaAttachment
import com.exelyn.lyndex.domain.model.Message
import com.exelyn.lyndex.domain.model.MessageDeliveryState
import com.exelyn.lyndex.domain.model.NewMessage
import com.exelyn.lyndex.domain.model.PagePaginatedResponse
import com.exelyn.lyndex.domain.service.lyndex.LyndexDirectMessagesService
import com.exelyn.lyndex.domain.service.federation.FederationDirectMessagesService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.service.atelier.AtelierDirectMessagesService
import com.exelyn.lyndex.utils.KmpUri
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

enum class ConversationFilter(val apiValue: String) {
    PRIMARY("primary"),
    REQUESTS("requests"),
    HIDDEN("hidden")
}

interface DirectMessagesService {
    fun getConversations(
        page: Int = 1,
        size: Int = 20,
        filter: ConversationFilter = ConversationFilter.PRIMARY
    ): Flow<Resource<PagePaginatedResponse<Conversation>>>

    fun getConversation(conversationId: String): Flow<Resource<Conversation>>

    fun startConversation(recipientIds: List<String>): Flow<Resource<Conversation>>

    fun getUnreadCount(): Flow<Resource<Int>>

    fun getChatMessages(conversationId: String, maxId: String? = null, page: Int = 1): Flow<Resource<Chat>>

    /** Uploads an image, whose id can then be sent in [NewMessage.mediaIds]. */
    fun uploadImage(uri: KmpUri): Flow<Resource<MediaAttachment>>

    fun sendMessage(newMessage: NewMessage): Flow<Resource<Message>>

    fun setMessageLiked(conversationId: String, messageId: String, liked: Boolean): Flow<Resource<Unit>>

    fun reactToMessage(
        conversationId: String, messageId: String, emoji: String
    ): Flow<Resource<Unit>> = setMessageLiked(conversationId, messageId, true)

    fun getLikedBy(message: Message): Flow<Resource<List<Account>>>

    fun deleteMessage(conversationId: String, messageId: String): Flow<Resource<Boolean>>

    fun markConversationAsRead(conversationId: String, messageId: String? = null): Flow<Resource<Unit>>

    fun acceptConversationRequest(conversationId: String): Flow<Resource<Unit>>

    fun hideConversation(conversationId: String): Flow<Resource<Unit>>

    fun unhideConversation(conversationId: String): Flow<Resource<Unit>>

    fun muteConversation(conversationId: String): Flow<Resource<Unit>>

    fun unmuteConversation(conversationId: String): Flow<Resource<Unit>>

    fun createGroupConversation(
        title: String, memberIds: List<String>
    ): Flow<Resource<Conversation>> = unsupported("Groups are not available on this backend")

    fun addGroupMembers(
        conversationId: String, memberIds: List<String>
    ): Flow<Resource<Unit>> = unsupported("Groups are not available on this backend")

    fun removeGroupMember(
        conversationId: String, memberId: String
    ): Flow<Resource<Unit>> = unsupported("Groups are not available on this backend")

    fun leaveGroup(conversationId: String): Flow<Resource<Unit>> =
        unsupported("Groups are not available on this backend")

    fun declineGroupRequest(conversationId: String): Flow<Resource<Unit>> =
        unsupported("Groups are not available on this backend")

    fun updateGroup(
        conversationId: String, title: String?, avatarUrl: String?
    ): Flow<Resource<Unit>> = unsupported("Groups are not available on this backend")

    fun updateGroupAvatar(
        conversationId: String, avatar: ImageBitmap?
    ): Flow<Resource<Unit>> = unsupported("Groups are not available on this backend")

    fun getGroupCandidates(): Flow<Resource<List<Account>>> =
        unsupported("Groups are not available on this backend")

    fun getTypingUsers(conversationId: String): Flow<Resource<List<Account>>> =
        unsupported("Typing indicators are not available on this backend")

    fun setTyping(conversationId: String, typing: Boolean): Flow<Resource<Unit>> =
        unsupported("Typing indicators are not available on this backend")

    private fun <T> unsupported(message: String): Flow<Resource<T>> = flow {
        emit(Resource.Error(message))
    }
}

@Inject
@SingleIn(AppScope::class)
class DirectMessagesServiceDelegate(
    private val session: Session,
    private val federation: FederationDirectMessagesService,
    private val atelier: AtelierDirectMessagesService,
    private val lyndex: LyndexDirectMessagesService,
    private val readTracker: DirectMessagesReadTracker
) : DirectMessagesService {

    private val current: DirectMessagesService
        get() = when (session.backendType.value) {
            BackendType.LYNDEX -> lyndex
            BackendType.ATELIER -> atelier
            else -> federation
        }

    override fun getConversations(
        page: Int,
        size: Int,
        filter: ConversationFilter
    ): Flow<Resource<PagePaginatedResponse<Conversation>>> = current.getConversations(page, size, filter)

    override fun getConversation(conversationId: String): Flow<Resource<Conversation>> = current.getConversation(conversationId)

    override fun startConversation(recipientIds: List<String>): Flow<Resource<Conversation>> =
        current.startConversation(recipientIds)

    override fun getUnreadCount(): Flow<Resource<Int>> = current.getUnreadCount()

    override fun getChatMessages(
        conversationId: String,
        maxId: String?,
        page: Int
    ): Flow<Resource<Chat>> = current.getChatMessages(conversationId, maxId, page)

    override fun uploadImage(uri: KmpUri): Flow<Resource<MediaAttachment>> = current.uploadImage(uri)

    override fun sendMessage(newMessage: NewMessage): Flow<Resource<Message>> = flow {
        var success = false
        var queued = false
        current.sendMessage(newMessage).collect { res ->
            if (res is Resource.Success) {
                success = true
                queued = res.data.deliveryState == MessageDeliveryState.PENDING
            }
            emit(res)
        }
        if (success && !queued) {
            readTracker.markAccepted(newMessage.conversationId)
        }
    }

    override fun setMessageLiked(conversationId: String, messageId: String, liked: Boolean): Flow<Resource<Unit>> =
        current.setMessageLiked(conversationId, messageId, liked)

    override fun reactToMessage(
        conversationId: String, messageId: String, emoji: String
    ): Flow<Resource<Unit>> = current.reactToMessage(conversationId, messageId, emoji)

    override fun getLikedBy(message: Message): Flow<Resource<List<Account>>> = current.getLikedBy(message)

    override fun deleteMessage(conversationId: String, messageId: String): Flow<Resource<Boolean>> =
        current.deleteMessage(conversationId, messageId)

    override fun markConversationAsRead(
        conversationId: String,
        messageId: String?
    ): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        var success = false
        current.markConversationAsRead(conversationId, messageId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markRead(conversationId)
        }
    }

    override fun acceptConversationRequest(conversationId: String): Flow<Resource<Unit>> = flow {
        var success = false
        current.acceptConversationRequest(conversationId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markAccepted(conversationId)
        }
    }

    override fun hideConversation(conversationId: String): Flow<Resource<Unit>> = flow {
        var success = false
        current.hideConversation(conversationId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markHidden(conversationId)
        }
    }

    override fun unhideConversation(conversationId: String): Flow<Resource<Unit>> = flow {
        var success = false
        current.unhideConversation(conversationId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markUnhidden(conversationId)
        }
    }

    override fun muteConversation(conversationId: String): Flow<Resource<Unit>> = flow {
        var success = false
        current.muteConversation(conversationId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markMuted(conversationId, isMuted = true)
        }
    }

    override fun unmuteConversation(conversationId: String): Flow<Resource<Unit>> = flow {
        var success = false
        current.unmuteConversation(conversationId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markMuted(conversationId, isMuted = false)
        }
    }

    override fun createGroupConversation(
        title: String, memberIds: List<String>
    ): Flow<Resource<Conversation>> = current.createGroupConversation(title, memberIds)

    override fun addGroupMembers(
        conversationId: String, memberIds: List<String>
    ): Flow<Resource<Unit>> = current.addGroupMembers(conversationId, memberIds)

    override fun removeGroupMember(
        conversationId: String, memberId: String
    ): Flow<Resource<Unit>> = current.removeGroupMember(conversationId, memberId)

    override fun leaveGroup(conversationId: String): Flow<Resource<Unit>> =
        current.leaveGroup(conversationId)

    override fun declineGroupRequest(conversationId: String): Flow<Resource<Unit>> =
        current.declineGroupRequest(conversationId)

    override fun updateGroup(
        conversationId: String, title: String?, avatarUrl: String?
    ): Flow<Resource<Unit>> = current.updateGroup(conversationId, title, avatarUrl)

    override fun updateGroupAvatar(
        conversationId: String, avatar: ImageBitmap?
    ): Flow<Resource<Unit>> = current.updateGroupAvatar(conversationId, avatar)

    override fun getGroupCandidates(): Flow<Resource<List<Account>>> =
        current.getGroupCandidates()

    override fun getTypingUsers(conversationId: String): Flow<Resource<List<Account>>> =
        current.getTypingUsers(conversationId)

    override fun setTyping(conversationId: String, typing: Boolean): Flow<Resource<Unit>> =
        current.setTyping(conversationId, typing)
}
