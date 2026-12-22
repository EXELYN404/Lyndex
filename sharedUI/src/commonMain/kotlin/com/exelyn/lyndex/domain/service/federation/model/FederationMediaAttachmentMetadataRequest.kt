package com.exelyn.lyndex.domain.service.federation.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationMediaAttachmentMetadataRequest(
    @SerialName("description") val description: String
)
