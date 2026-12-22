package com.exelyn.lyndex.domain.service.federation.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationDeleteMessageResponseDto(
    @SerialName("deleted") val deleted: Boolean = false
)
