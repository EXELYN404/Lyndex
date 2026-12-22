package com.exelyn.lyndex.domain.service.federation.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationUnreadCountDto(
    @SerialName("primary") val primary: Int = 0,
    @SerialName("requests") val requests: Int = 0
) {
    val total: Int get() = primary + requests
}
