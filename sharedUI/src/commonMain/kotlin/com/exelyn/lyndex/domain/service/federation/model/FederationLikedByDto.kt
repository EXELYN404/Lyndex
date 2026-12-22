package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.LikedBy
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationLikedByDto(
    @SerialName("id") val id: String?,
    @SerialName("username") val username: String?,
    @SerialName("others") val others: Boolean,
    @SerialName("total_count") val totalCount: Int = 0
)

fun FederationLikedByDto.toDomain(): LikedBy {
    return LikedBy(
        id = this.id,
        username = this.username,
        others = this.others,
        totalCount = this.totalCount
    )
}