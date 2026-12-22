package com.exelyn.lyndex.domain.service.vernissage.model

import com.exelyn.lyndex.domain.model.Search
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VernissageSearchDto(
    @SerialName("users") val users: List<VernissageAccountDto> = emptyList(),
    @SerialName("statuses") val posts: List<VernissagePostDto> = emptyList(),
    @SerialName("hashtags") val tags: List<VernissageTagDto> = emptyList()
)

fun VernissageSearchDto.toDomain(): Search {
    return Search(
        accounts = this.users.map { it.toDomain() },
        posts = this.posts.map { it.toDomain() },
        tags = this.tags.map { it.toDomain() }
    )
}