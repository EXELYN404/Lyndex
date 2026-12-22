package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.PostContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationPostContextDto(
    @SerialName("ancestors") val ancestors: List<FederationPostDto> = emptyList(),
    @SerialName("descendants") val descendants: List<FederationPostDto> = emptyList()
)

fun FederationPostContextDto.toDomain(): PostContext {
    return PostContext(
        ancestors = this.ancestors.map { it.toDomain() },
        descendants = this.descendants.map { it.toDomain() }
    )
}