package com.exelyn.lyndex.domain.service.federation.model.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationCreateCollectionRequest(
    @SerialName("title") val title: String,
    @SerialName("description") val description: String? = null,
    @SerialName("visibility") val visibility: String? = null,
    @SerialName("sort") val sort: String? = null,
    @SerialName("sensitive") val sensitive: Boolean? = null,
    @SerialName("status_ids") val statusIds: List<String>? = null
)
