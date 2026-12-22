package com.exelyn.lyndex.domain.service.atelier.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtelierNewPostRequest(
    @SerialName("note") val note: String,
    @SerialName("attachmentIds") val mediaIds: List<String>,
    @SerialName("sensitive") val sensitive: Boolean = false,
    @SerialName("contentWarning") val contentWarning: String?,
    @SerialName("visibility") val visibility: AtelierVisibilityDto,
    @SerialName("commentsDisabled") val commentsDisabled: Boolean = false,
    @SerialName("categoryId") val categoryId: String?
)
