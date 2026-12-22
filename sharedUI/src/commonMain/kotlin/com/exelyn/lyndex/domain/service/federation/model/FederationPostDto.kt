package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.repository.serializers.HtmlAsTextSerializer
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class FederationPostDto(
    @SerialName("id") val id: String = "",
    @SerialName("account") val account: FederationAccountDto?,
    @Serializable(with = HtmlAsTextSerializer::class) @SerialName("content") val content: String?,
    @SerialName("content_text") val contentText: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("favourited") val favourited: Boolean = false,
    @SerialName("favourites_count") val favouritesCount: Int = 0,
    @SerialName("in_reply_to_id") val inReplyToId: String?,
    @SerialName("liked_by") val likedBy: FederationLikedByDto?,
    @SerialName("media_attachments") val mediaAttachments: List<FederationMediaAttachmentDto> = emptyList(),
    @SerialName("mentions") val mentions: List<FederationAccountDto> = emptyList(),
    @SerialName("place") val place: FederationPlaceDto?,
    @SerialName("reblog") val reblog: FederationPostDto?,
    @SerialName("reblogged") val reblogged: Boolean = false,
    @SerialName("reblogs_count") val reblogCount: Int = 0,

    // @JsonNames allows fallback matching during parsing.
    // This completely removes the need for PostDtoTransformingSerializer!
    @JsonNames("replies_count", "reply_count") val replyCount: Int = 0,

    @SerialName("sensitive") val sensitive: Boolean = false,
    @SerialName("spoiler_text") val spoilerText: String = "",
    @SerialName("tags") val tags: List<FederationTagDto> = emptyList(),
    @SerialName("url") val url: String = "",
    @SerialName("visibility") val visibility: FederationVisibilityDto,
    @SerialName("bookmarked") val bookmarked: Boolean = false,
    @SerialName("emojis") val emojis: List<FederationEmojiDto> = emptyList(),
    @SerialName("comments_disabled") val commentsDisabled: Boolean = false,
    @SerialName("pinned") val pinned: Boolean?
)

fun FederationPostDto.toDomain(): Post {
    val activePost = this.reblog ?: this

    return Post(
        // Handle flattened structural changes if this was a share/boost
        id = this.id,
        reblogId = this.reblog?.id,
        rebloggedBy = if (this.reblog != null) this.account?.toDomain() else null,

        // Dynamic fallback matching for string fields
        content = activePost.content ?: activePost.contentText,

        // Pass map downstream to children models
        account = activePost.account?.toDomain() ?: Account.unknown(),
        mediaAttachments = activePost.mediaAttachments.map { it.toDomain() },
        tags = activePost.tags.map { it.toDomain() },
        mentions = activePost.mentions.map { it.toDomain() },
        emojis = activePost.emojis.map { it.toDomain() },

        // Primitive values mapped cleanly
        favouritesCount = activePost.favouritesCount,
        replyCount = activePost.replyCount,
        createdAt = activePost.createdAt,
        url = activePost.url,
        sensitive = activePost.sensitive,
        spoilerText = activePost.spoilerText,
        favourited = activePost.favourited,
        reblogged = activePost.reblogged,
        bookmarked = activePost.bookmarked,
        reblogCount = activePost.reblogCount,
        inReplyToId = activePost.inReplyToId,

        place = activePost.place?.toDomain(),
        likedBy = activePost.likedBy?.toDomain(),
        visibility = activePost.visibility.toDomain(),
        commentsDisabled = activePost.commentsDisabled,
        category = null,
        pinned = activePost.pinned ?: false
    )
}