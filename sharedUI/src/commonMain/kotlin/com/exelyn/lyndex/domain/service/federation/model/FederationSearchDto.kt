package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Search
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationSearchDto(
    @SerialName("accounts") val accounts: List<FederationAccountDto> = emptyList(),
    @SerialName("statuses") val posts: List<FederationPostDto> = emptyList(),
    @SerialName("hashtags") val tags: List<FederationTagDto> = emptyList()
)

fun FederationSearchDto.toDomain(): Search {
    return Search(
        accounts = this.accounts.map { it.toDomain() },
        posts = this.posts.map { it.toDomain() },
        tags = this.tags.map { it.toDomain() }
    )
}