package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Link
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationLinkDto(
    @SerialName("href") val href: String,
    @SerialName("rel") val rel: String
)

fun FederationLinkDto.toDomain(): Link {
    return Link(
        href = this.href,
        rel = this.rel
    )
}

fun Link.toDto(): FederationLinkDto {
    return FederationLinkDto(
        href = this.href,
        rel = this.rel
    )
}