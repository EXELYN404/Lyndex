package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.NewMessage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationNewMessageDto(
    @SerialName("to_id") val toId: String,
    @SerialName("message") val message: String,
    @SerialName("type") val type: String
)


fun FederationNewMessageDto.toDomain(): NewMessage {
    return NewMessage(
        conversationId = this.toId,
        message = this.message,
        type = this.type
    )
}

fun NewMessage.toDto(): FederationNewMessageDto {
    return FederationNewMessageDto(
        toId = this.conversationId,
        message = this.message.orEmpty(),
        type = this.type
    )
}