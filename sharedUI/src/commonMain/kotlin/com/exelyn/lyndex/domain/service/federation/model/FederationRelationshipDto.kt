package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Relationship
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationRelationshipDto(
    @SerialName("id") val id: String,
    @SerialName("following") val following: Boolean,
    @SerialName("followed_by") val followedBy: Boolean,
    @SerialName("muting") val muting: Boolean,
    @SerialName("blocking") val blocking: Boolean,
    @SerialName("requested") val requested: Boolean
)

fun FederationRelationshipDto.toDomain(): Relationship {
    return Relationship(
        id = this.id,
        following = this.following,
        followedBy = this.followedBy,
        muted = this.muting,
        blocked = this.blocking,
        requested = this.requested,
        requestedBy = false
    )
}