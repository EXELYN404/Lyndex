package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.RelatedHashtag
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationRelatedHashtagDto(
    @SerialName("name") val name: String,
    @SerialName("related_count") val relatedCount: Int
)

fun FederationRelatedHashtagDto.toDomain(): RelatedHashtag {
    return RelatedHashtag(
        name = this.name,
        relatedCount = this.relatedCount
    )
}