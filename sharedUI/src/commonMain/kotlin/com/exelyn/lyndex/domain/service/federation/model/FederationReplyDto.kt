package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Reply
import com.exelyn.lyndex.domain.repository.serializers.HtmlAsTextSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationReplyDto(
    @SerialName("id") val id: String,
    @Serializable(with = HtmlAsTextSerializer::class) @SerialName("content") val contentHtml: String?,
    @SerialName("content_text") val contentText: String = "",
    @SerialName("mentions") val mentions: List<FederationAccountDto> = emptyList(),
    @SerialName("account") val account: FederationAccountDto,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("reply_count") val replyCount: Int = 0,
    @SerialName("liked_by") val likedBy: FederationLikedByDto
)

fun FederationReplyDto.toDomain(): Reply {
    return Reply(
        id = this.id,
        contentHtml = this.contentHtml,
        contentText = this.contentText,
        mentions = this.mentions.map { it.toDomain() },
        account = this.account.toDomain(),
        createdAt = this.createdAt,
        replyCount = this.replyCount,
        likedBy = this.likedBy.toDomain()
    )
}