package com.exelyn.lyndex.domain.service.federation.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationStartConversationRequestDto(
    @SerialName("recipient_ids") val recipientIds: List<String>
)
