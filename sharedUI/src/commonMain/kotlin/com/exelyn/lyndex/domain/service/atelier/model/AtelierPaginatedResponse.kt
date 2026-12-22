package com.exelyn.lyndex.domain.service.atelier.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtelierPaginatedResponse<T>(
    @SerialName("data") val data: List<T>,
    @SerialName("maxId") val maxId: String?
)

@Serializable
data class AtelierPagePaginatedResponse<T>(
    @SerialName("data") val data: List<T>,
    @SerialName("page") val page: Int,
    @SerialName("size") val size: Int,
    @SerialName("total") val total: Int,
)