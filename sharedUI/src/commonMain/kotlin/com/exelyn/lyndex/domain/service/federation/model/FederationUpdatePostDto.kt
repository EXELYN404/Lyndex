package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.UpdatePost
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationUpdatePostDto(
    @SerialName("status") val status: String,
    @SerialName("media_ids") val mediaIds: List<String>?,
    @SerialName("sensitive") val sensitive: Boolean?,
    @SerialName("spoiler_text") val spoilerText: String?,
    @SerialName("location") val location: FederationPlaceDto?
)

// --- MAPPING EXTENSIONS ---

// Convert API responses to Domain models if needed
fun FederationUpdatePostDto.toDomain(): UpdatePost {
    return UpdatePost(
        status = this.status,
        mediaIds = this.mediaIds,
        sensitive = this.sensitive,
        spoilerText = this.spoilerText,
        place = this.location?.toDomain()
    )
}
