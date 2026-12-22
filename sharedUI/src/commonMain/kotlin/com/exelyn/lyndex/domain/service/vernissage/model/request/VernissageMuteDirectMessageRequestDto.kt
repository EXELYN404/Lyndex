package com.exelyn.lyndex.domain.service.vernissage.model.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VernissageMuteDirectMessageRequestDto(
    @SerialName("isMuted") val isMuted: Boolean
)
