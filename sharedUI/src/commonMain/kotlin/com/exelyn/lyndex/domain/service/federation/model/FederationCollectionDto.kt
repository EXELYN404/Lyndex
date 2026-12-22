package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Collection
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationCollectionDto(
    @SerialName("id") val id: String,
    @SerialName("visibility") val visibility: String = "public",
    @SerialName("title") val title: String = "",
    @SerialName("description") val description: String = "",
    @SerialName("thumb") val thumb: String? = null,
    @SerialName("thumbnail") val thumbnailObject: FederationCollectionThumbnailDto? = null,
    @SerialName("post_count") val postCount: Int = 0,
    @SerialName("username") val username: String? = null,
    @SerialName("account") val account: FederationAccountDto? = null,
    @SerialName("url") val url: String = "",
    @SerialName("sort") val sort: String? = null,
    @SerialName("sensitive") val sensitive: Boolean? = null,
    @SerialName("rejected") val rejected: List<FederationCollectionRejectedItemDto>? = null
)

@Serializable
data class FederationCollectionThumbnailDto(
    @SerialName("status_id") val statusId: String? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("url") val url: String? = null,
    @SerialName("preview_url") val previewUrl: String? = null,
    @SerialName("blurhash") val blurhash: String? = null
)

@Serializable
data class FederationCollectionRejectedItemDto(
    @SerialName("status_id") val statusId: String? = null,
    @SerialName("error") val error: String? = null
)

@Serializable
data class FederationDeleteCollectionResponseDto(
    @SerialName("id") val id: String,
    @SerialName("deleted") val deleted: Boolean
)

fun FederationCollectionDto.toDomain(): Collection {
    return Collection(
        id = this.id,
        visibility = this.visibility,
        title = this.title,
        description = this.description,
        thumbnail = this.thumb ?: this.thumbnailObject?.previewUrl ?: this.thumbnailObject?.url ?: "",
        postCount = this.postCount,
        username = this.username ?: this.account?.username ?: "",
        url = this.url
    )
}
