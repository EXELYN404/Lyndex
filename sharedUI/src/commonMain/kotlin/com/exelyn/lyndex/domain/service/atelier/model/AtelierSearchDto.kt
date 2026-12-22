package com.exelyn.lyndex.domain.service.atelier.model

import com.exelyn.lyndex.domain.model.Search
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtelierSearchDto(
    @SerialName("users") val users: List<AtelierAccountDto> = emptyList(),
    @SerialName("statuses") val posts: List<AtelierPostDto> = emptyList(),
    @SerialName("hashtags") val tags: List<AtelierTagDto> = emptyList()
)

fun AtelierSearchDto.toDomain(): Search {
    return Search(
        accounts = this.users.map { it.toDomain() },
        posts = this.posts.map { it.toDomain() },
        tags = this.tags.map { it.toDomain() }
    )
}