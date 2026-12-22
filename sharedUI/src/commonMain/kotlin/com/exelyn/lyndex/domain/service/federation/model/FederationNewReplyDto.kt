package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.NewReply
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationNewReplyDto(
    @SerialName("status") val status: String,
    @SerialName("in_reply_to_id") val toId: String
)

fun FederationNewReplyDto.toDomain(): NewReply {
    return NewReply(
        status = this.status,
        toId = this.toId
    )
}

fun NewReply.toDto(): FederationNewReplyDto {
    return FederationNewReplyDto(
        status = this.status,
        toId = this.toId
    )
}