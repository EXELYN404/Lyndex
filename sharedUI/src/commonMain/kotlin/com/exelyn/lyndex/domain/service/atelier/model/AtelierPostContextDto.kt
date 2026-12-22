package com.exelyn.lyndex.domain.service.atelier.model

import com.exelyn.lyndex.domain.model.PostContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtelierPostContextDto(
    @SerialName("ancestors") val ancestors: List<AtelierPostDto> = emptyList(),
    @SerialName("descendants") val descendants: List<AtelierPostDto> = emptyList()
)

fun AtelierPostContextDto.toDomain(): PostContext {
    return PostContext(
        ancestors = this.ancestors.map { it.toDomain() },
        descendants = this.descendants.map { it.toDomain() }
    )
}