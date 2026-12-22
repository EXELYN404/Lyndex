package com.exelyn.lyndex.domain.service.atelier.model.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtelierMuteDirectMessageRequestDto(
    @SerialName("isMuted") val isMuted: Boolean
)
