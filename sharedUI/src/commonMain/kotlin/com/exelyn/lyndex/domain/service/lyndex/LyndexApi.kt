package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.di.AppComponent.LyndexClient
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Chat
import com.exelyn.lyndex.domain.model.Conversation
import com.exelyn.lyndex.domain.model.MediaAttachment
import com.exelyn.lyndex.domain.model.Message
import com.exelyn.lyndex.domain.model.MessageDeliveryState
import com.exelyn.lyndex.domain.model.MessageReaction
import com.exelyn.lyndex.domain.model.MessageReply
import com.exelyn.lyndex.domain.model.Notification
import com.exelyn.lyndex.domain.model.NotificationType
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.model.Tag
import com.exelyn.lyndex.domain.model.Visibility
import com.exelyn.lyndex.lyn.LynCodec
import com.exelyn.lyndex.utils.LyndexBackend
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Clock

@Serializable
data class LyndexAuthorDto(
    val id: String,
    val username: String,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Serializable
data class LyndexMediaDto(
    val id: String,
    val url: String,
    @SerialName("alt_text") val altText: String = "",
    val width: Int? = null,
    val height: Int? = null,
    val position: Int = 0
)

@Serializable
data class LyndexPostDto(
    val id: String,
    val caption: String = "",
    val visibility: String = "public",
    @SerialName("like_count") val likeCount: Int = 0,
    @SerialName("comment_count") val commentCount: Int = 0,
    @SerialName("created_at") val createdAt: String = "",
    val author: LyndexAuthorDto,
    val media: List<LyndexMediaDto> = emptyList(),
    val liked: Boolean = false,
    val bookmarked: Boolean = false,
    val sensitive: Boolean = false,
    @SerialName("comments_disabled") val commentsDisabled: Boolean = false
)

@Serializable
data class LyndexCountDto(val count: Int = 0)

@Serializable
data class LyndexProfileDto(
    val id: String,
    val username: String,
    @SerialName("display_name") val displayName: String? = null,
    val bio: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("banner_url") val bannerUrl: String? = null,
    val website: String? = null,
    @SerialName("is_private") val isPrivate: Boolean = false,
    @SerialName("follower_count") val followerCount: Int = 0,
    @SerialName("following_count") val followingCount: Int = 0,
    @SerialName("post_count") val postCount: List<LyndexCountDto> = emptyList(),
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class LyndexLastMessageDto(
    val id: String,
    val body: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("delivered_at") val deliveredAt: String? = null,
    @SerialName("read_at") val readAt: String? = null,
    val kind: String = "text",
    @SerialName("audio_duration_ms") val audioDurationMs: Long? = null
)

@Serializable
data class LyndexConversationDto(
    val id: String,
    val kind: String = "direct",
    val title: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("current_user_role") val currentUserRole: String? = null,
    @SerialName("member_count") val memberCount: Int = 0,
    val members: List<LyndexAuthorDto> = emptyList(),
    @SerialName("is_request") val isRequest: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = "",
    val other: LyndexAuthorDto? = null,
    @SerialName("last_message") val lastMessage: LyndexLastMessageDto? = null,
    @SerialName("unread_count") val unreadCount: Int = 0
)

@Serializable
data class LyndexMessageReplyDto(
    val id: String,
    val body: String = "",
    val kind: String = "text",
    val username: String = "",
    @SerialName("display_name") val displayName: String = ""
)

@Serializable
data class LyndexMessageReactionDto(
    val emoji: String,
    val count: Int = 0
)

@Serializable
data class LyndexMessageDto(
    val id: String,
    val body: String,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("client_message_id") val clientMessageId: String? = null,
    @SerialName("delivered_at") val deliveredAt: String? = null,
    @SerialName("read_at") val readAt: String? = null,
    val kind: String = "text",
    @SerialName("audio_url") val audioUrl: String? = null,
    @SerialName("audio_duration_ms") val audioDurationMs: Long? = null,
    @SerialName("like_count") val likeCount: Int = 0,
    val liked: Boolean = false,
    val reactions: List<LyndexMessageReactionDto> = emptyList(),
    @SerialName("reply_to") val replyTo: LyndexMessageReplyDto? = null,
    val sender: LyndexAuthorDto
)

@Serializable
data class LyndexNotificationDto(
    val id: String,
    val type: String,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("conversation_id") val conversationId: String? = null,
    val actor: LyndexAuthorDto? = null,
    val post: LyndexPostDto? = null
)

@Serializable
data class LyndexCommentDto(
    val id: String,
    val body: String,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("like_count") val likeCount: Int = 0,
    val liked: Boolean = false,
    @SerialName("reply_count") val replyCount: Int = 0,
    val author: LyndexAuthorDto
)

@Serializable
data class LyndexStoryDto(
    val id: String,
    @SerialName("media_url") val mediaUrl: String,
    @SerialName("media_type") val mediaType: String = "image",
    val caption: String = "",
    val visibility: String = "followers",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("expires_at") val expiresAt: String = "",
    val seen: Boolean = false,
    @SerialName("view_count") val viewCount: Int = 0,
    val author: LyndexAuthorDto
)

fun LyndexStoryDto.toStory(): com.exelyn.lyndex.domain.model.Story =
    com.exelyn.lyndex.domain.model.Story(
        id = id,
        author = author.toAccount(),
        mediaUrl = mediaUrl,
        mediaType = mediaType,
        caption = caption,
        visibility = visibility,
        createdAt = createdAt,
        expiresAt = expiresAt,
        seen = seen,
        viewCount = viewCount
    )

@Serializable
data class LyndexFollowRow(
    @SerialName("following_id") val followingId: String = "",
    @SerialName("follower_id") val followerId: String = ""
)

@Serializable
data class LyndexBlockRow(
    val blocked: LyndexAuthorDto? = null
)

@Serializable
data class LyndexLikeRow(
    val user: LyndexAuthorDto? = null
)

@Serializable
data class LyndexMessageReactionUserRow(
    val user: LyndexAuthorDto? = null
)

@Serializable
data class LyndexFollowProfileRow(
    val follower: LyndexAuthorDto? = null,
    val following: LyndexAuthorDto? = null
)

@Serializable
data class LyndexCreatedPost(val id: String)

@Serializable
data class LyndexEngagementRow(@SerialName("post_id") val postId: String)

@Serializable
data class LyndexReactionPostRow(val post: LyndexPostDto? = null)

fun LyndexAuthorDto.toAccount(): Account = Account(
    id = id,
    username = username,
    shortUsername = username,
    acct = username,
    displayname = displayName ?: username,
    avatar = avatarUrl,
    url = ""
)

fun LyndexProfileDto.toAccount(): Account = Account(
    id = id,
    username = username,
    shortUsername = username,
    acct = username,
    displayname = displayName ?: username,
    avatar = avatarUrl,
    followersCount = followerCount,
    followingCount = followingCount,
    postsCount = postCount.firstOrNull()?.count ?: 0,
    website = website.orEmpty(),
    note = bio,
    url = "",
    locked = isPrivate,
    createdAt = createdAt,
    headerUrl = bannerUrl
)

fun LyndexMediaDto.toMediaAttachment(): MediaAttachment = MediaAttachment(
    id = id,
    url = url,
    previewUrl = url,
    thumbnail = url,
    aspectRatio = if (width != null && height != null && height > 0) {
        width.toDouble() / height.toDouble()
    } else {
        null
    },
    metadata = null,
    blurHash = null,
    type = "image",
    description = altText,
    license = null,
    place = null
)

fun LyndexPostDto.toPost(): Post = Post(
    id = id,
    mediaAttachments = media.map { it.toMediaAttachment() },
    account = author.toAccount(),
    tags = LynCodec.extractHashtags(caption).map { tag ->
        Tag(
            id = "tag:$tag",
            name = tag,
            url = "",
            following = false,
            postsCount = null,
            hashtag = tag
        )
    },
    favouritesCount = likeCount,
    content = caption,
    replyCount = commentCount,
    createdAt = createdAt,
    url = "",
    sensitive = sensitive,
    spoilerText = "",
    favourited = liked,
    reblogged = false,
    bookmarked = bookmarked,
    mentions = LynCodec.extractMentions(caption).map { handle ->
        Account(
            id = "mention:$handle",
            username = handle.substringBefore('@'),
            shortUsername = handle.substringBefore('@'),
            acct = handle,
            displayname = handle
        )
    },
    place = null,
    likedBy = null,
    visibility = when (visibility) {
        "public" -> Visibility.PUBLIC
        "followers" -> Visibility.PRIVATE
        else -> Visibility.PRIVATE
    },
    inReplyToId = null,
    reblogCount = 0,
    emojis = emptyList(),
    commentsDisabled = commentsDisabled,
    category = null
)

fun LyndexCommentDto.toPost(): Post = Post(
    id = id,
    mediaAttachments = emptyList(),
    account = author.toAccount(),
    tags = emptyList(),
    favouritesCount = likeCount,
    content = body,
    replyCount = replyCount,
    createdAt = createdAt,
    url = "",
    sensitive = false,
    spoilerText = "",
    favourited = liked,
    reblogged = false,
    bookmarked = false,
    mentions = emptyList(),
    place = null,
    likedBy = null,
    visibility = Visibility.PUBLIC,
    inReplyToId = parentId,
    reblogCount = 0,
    emojis = emptyList(),
    commentsDisabled = false,
    category = null
)

fun LyndexConversationDto.toConversation(): Conversation = Conversation(
    id = id,
    unread = unreadCount > 0,
    unreadCount = unreadCount,
    accounts = if (kind == "group") members.map { it.toAccount() }
    else listOfNotNull(other?.toAccount()),
    lastMessageText = when {
        lastMessage?.kind == "voice" -> "Voice note"
        else -> lastMessage?.body
    },
    lastMessageId = lastMessage?.id,
    lastMessageSenderId = lastMessage?.senderId,
    lastMessageKind = lastMessage?.kind,
    lastMessageDeliveredAt = lastMessage?.deliveredAt,
    lastMessageReadAt = lastMessage?.readAt,
    lastActivityAt = lastMessage?.createdAt ?: updatedAt,
    isRequest = isRequest,
    isGroup = kind == "group",
    title = title,
    avatarUrl = avatarUrl,
    createdById = createdBy,
    currentUserRole = currentUserRole,
    memberCount = if (memberCount > 0) memberCount else members.size
)

fun LyndexMessageDto.toMessage(currentUserId: String): Message = Message(
    hidden = false,
    id = id,
    isAuthor = sender.id == currentUserId,
    reportId = "",
    seen = true,
    text = body,
    timeAgo = createdAt,
    type = "text",
    media = null,
    senderId = sender.id,
    senderName = sender.displayName ?: sender.username,
    senderUsername = sender.username,
    senderAvatar = sender.avatarUrl,
    clientMessageId = clientMessageId,
    timestamp = createdAt,
    deliveryState = when {
        readAt != null -> MessageDeliveryState.READ
        deliveredAt != null -> MessageDeliveryState.DELIVERED
        else -> MessageDeliveryState.SENT
    },
    kind = kind,
    audioUrl = audioUrl,
    audioDurationMs = audioDurationMs,
    replyTo = replyTo?.let {
        MessageReply(
            id = it.id,
            body = it.body,
            kind = it.kind,
            username = it.username,
            displayName = it.displayName.ifBlank { it.username }
        )
    },
    reactions = reactions.map { MessageReaction(it.emoji, it.count) },
    likesCount = likeCount,
    liked = liked
)

fun LyndexMessageDto.toChat(conversation: LyndexConversationDto, currentUserId: String): Chat = Chat(
    avatar = if (conversation.kind == "group") conversation.avatarUrl.orEmpty()
    else conversation.other?.avatarUrl.orEmpty(),
    id = conversation.id,
    isLocal = true,
    messages = listOf(toMessage(currentUserId)),
    muted = false,
    name = if (conversation.kind == "group") conversation.title.orEmpty()
    else conversation.other?.displayName ?: conversation.other?.username.orEmpty(),
    timeAgo = createdAt,
    url = "",
    username = if (conversation.kind == "group") "group"
    else conversation.other?.username.orEmpty(),
    participantId = conversation.other?.id,
    accounts = if (conversation.kind == "group") conversation.members.map { it.toAccount() }
    else listOfNotNull(conversation.other?.toAccount()),
    isGroup = conversation.kind == "group",
    memberCount = if (conversation.memberCount > 0) conversation.memberCount else conversation.members.size,
    currentUserRole = conversation.currentUserRole
)

fun LyndexNotificationDto.toNotification(): Notification = Notification(
    account = actor?.toAccount() ?: Account.unknown(),
    id = id,
    type = when (type) {
        "like" -> NotificationType.FAVOURITE
        "comment" -> NotificationType.NEW_COMMENT
        "reply" -> NotificationType.COMMENT_REPLY
        "comment_like" -> NotificationType.COMMENT_LIKE
        "follow" -> NotificationType.FOLLOW
        "message" -> NotificationType.DIRECT_MESSAGE
        "mention" -> NotificationType.MENTION
        else -> NotificationType.UNDEFINED
    },
    post = post?.toPost(),
    createdAt = createdAt,
    conversationId = conversationId,
    isRead = isRead
)

@Inject
@SingleIn(AppScope::class)
class LyndexApi(
    @LyndexClient @PublishedApi internal val client: HttpClient,
    @PublishedApi internal val auth: LyndexAuthService,
    @PublishedApi internal val json: Json
) {

    suspend inline fun <reified T> get(
        path: String,
        params: Map<String, String> = emptyMap()
    ): T {
        val token = auth.ensureFreshToken() ?: error("Not signed in")
        val response = client.get("${LyndexBackend.REST_URL}$path") {
            authHeaders(token)
            params.forEach { (key, value) -> parameter(key, value) }
        }
        return decode(response)
    }

    suspend fun enrichPosts(posts: List<Post>): List<Post> {
        if (posts.isEmpty()) return posts
        val userId = currentUserId()
        val ids = posts.map { it.id }.distinct()
        val liked = engagementIds("likes", userId, ids)
        val bookmarked = engagementIds("bookmarks", userId, ids)
        return posts.map {
            it.copy(favourited = it.id in liked, bookmarked = it.id in bookmarked)
        }
    }

    private suspend fun engagementIds(
        table: String, userId: String, postIds: List<String>
    ): Set<String> = buildSet {
        postIds.chunked(100).forEach { chunk ->
            get<List<LyndexEngagementRow>>(
                "/$table",
                mapOf(
                    "select" to "post_id",
                    "user_id" to "eq.$userId",
                    "post_id" to "in.(${chunk.joinToString(",")})"
                )
            ).forEach { add(it.postId) }
        }
    }

    suspend inline fun <reified T> post(
        path: String,
        body: JsonElement = buildJsonObject { },
        prefer: String? = null
    ): T {
        val token = auth.ensureFreshToken() ?: error("Not signed in")
        val response = client.post("${LyndexBackend.REST_URL}$path") {
            authHeaders(token)
            contentType(ContentType.Application.Json)
            if (prefer != null) header("Prefer", prefer)
            setBody(body)
        }
        return decode(response)
    }

    suspend inline fun <reified T> patch(
        path: String,
        body: JsonElement,
        params: Map<String, String> = emptyMap()
    ): T {
        val token = auth.ensureFreshToken() ?: error("Not signed in")
        val response = client.patch("${LyndexBackend.REST_URL}$path") {
            authHeaders(token)
            contentType(ContentType.Application.Json)
            params.forEach { (key, value) -> parameter(key, value) }
            setBody(body)
        }
        return decode(response)
    }

    suspend fun delete(path: String, params: Map<String, String> = emptyMap()) {
        val token = auth.ensureFreshToken() ?: error("Not signed in")
        val response = client.delete("${LyndexBackend.REST_URL}$path") {
            authHeaders(token)
            params.forEach { (key, value) -> parameter(key, value) }
        }
        ensureSuccess(response)
    }

    suspend fun patchUnit(
        path: String,
        body: JsonElement,
        params: Map<String, String> = emptyMap()
    ) {
        val token = auth.ensureFreshToken() ?: error("Not signed in")
        val response = client.patch("${LyndexBackend.REST_URL}$path") {
            authHeaders(token)
            contentType(ContentType.Application.Json)
            header("Prefer", "return=minimal")
            params.forEach { (key, value) -> parameter(key, value) }
            setBody(body)
        }
        ensureSuccess(response)
    }

    fun currentUserId(): String = auth.getCurrentSession()?.accountId ?: error("Not signed in")

    fun currentUsername(): String = auth.getCurrentSession()?.username ?: error("Not signed in")

    suspend fun rpc(name: String, body: JsonObject = buildJsonObject { }): JsonElement {
        val token = auth.ensureFreshToken() ?: error("Not signed in")
        val response = client.post("${LyndexBackend.REST_URL}/rpc/$name") {
            authHeaders(token)
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        return decode(response)
    }

    suspend fun uploadObject(path: String, bytes: ByteArray, mimeType: String): String {
        val token = auth.ensureFreshToken() ?: error("Not signed in")
        val response = client.put("${LyndexBackend.SUPABASE_URL}/storage/v1/object/${LyndexBackend.MEDIA_BUCKET}/$path") {
            authHeaders(token)
            contentType(ContentType.parse(mimeType))
            header("x-upsert", "true")
            setBody(bytes)
        }
        ensureSuccess(response)
        return "${LyndexBackend.SUPABASE_URL}/storage/v1/object/public/${LyndexBackend.MEDIA_BUCKET}/$path"
    }

    suspend fun markConversationRead(conversationId: String, userId: String) {
        try {
            rpc(
                "mark_conversation_read",
                buildJsonObject { put("p_conversation", conversationId) }
            )
        } catch (_: Exception) {
            // Older deployments do not expose the RPC yet.
            patchUnit(
                path = "/conversation_members",
                body = buildJsonObject { put("last_read_at", Clock.System.now().toString()) },
                params = mapOf(
                    "conversation_id" to "eq.$conversationId",
                    "user_id" to "eq.$userId"
                )
            )
        }
    }

    suspend fun markConversationDelivered() {
        rpc("mark_conversation_delivered")
    }

    @PublishedApi
    internal fun HttpRequestBuilder.authHeaders(token: String) {
        header("apikey", LyndexBackend.SUPABASE_PUBLISHABLE_KEY)
        header(HttpHeaders.Authorization, "Bearer $token")
    }

    @PublishedApi
    internal suspend inline fun <reified T> decode(response: HttpResponse): T {
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) error(errorMessage(text))
        return json.decodeFromString(text)
    }

    @PublishedApi
    internal suspend fun ensureSuccess(response: HttpResponse) {
        if (!response.status.isSuccess()) {
            error(errorMessage(response.bodyAsText()))
        }
    }

    @PublishedApi
    internal fun errorMessage(text: String): String {
        if (text.isBlank()) return "Lyndex request failed"
        return runCatching {
            val element = json.parseToJsonElement(text)
            element.jsonObject["message"]?.jsonPrimitive?.contentOrNull
                ?: element.jsonObject["msg"]?.jsonPrimitive?.contentOrNull
                ?: text
        }.getOrDefault(text)
    }
}
