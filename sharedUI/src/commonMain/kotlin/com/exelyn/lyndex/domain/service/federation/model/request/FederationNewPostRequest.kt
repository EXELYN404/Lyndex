package com.exelyn.lyndex.domain.service.federation.model.request

import com.exelyn.lyndex.domain.service.federation.model.FederationVisibilityDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationNewPostRequest(
    @SerialName("status") val status: String,
    @SerialName("media_ids") val mediaIds: List<String>,
    @SerialName("sensitive") val sensitive: Boolean?,
    @SerialName("visibility") val visibility: FederationVisibilityDto?,
    @SerialName("spoiler_text") val spoilerText: String?,
    @SerialName("place_id") val placeId: String?,
    @SerialName("comments_disabled") val commentsDisabled: Boolean?
)