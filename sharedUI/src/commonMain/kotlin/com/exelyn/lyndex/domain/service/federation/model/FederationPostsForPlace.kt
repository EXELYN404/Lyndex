package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.PostsForPlace
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationPostsForPlaceDto(
    @SerialName("place") val place: FederationPlaceDto,
    @SerialName("posts") val posts: List<FederationPostDto> = emptyList(),
)

fun FederationPostsForPlaceDto.toDomain(): PostsForPlace {
    return PostsForPlace(
        place = this.place.toDomain(),
        posts = this.posts.map { it.toDomain() }
    )
}