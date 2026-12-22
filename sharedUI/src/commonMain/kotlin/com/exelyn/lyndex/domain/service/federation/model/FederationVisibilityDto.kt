package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Visibility
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class FederationVisibilityDto {
    @SerialName("public") PUBLIC,
    @SerialName("unlisted") UNLISTED,
    @SerialName("private") PRIVATE,
    @SerialName("direct") DIRECT
}

fun FederationVisibilityDto.toDomain(): Visibility = when (this) {
    FederationVisibilityDto.PUBLIC   -> Visibility.PUBLIC
    FederationVisibilityDto.UNLISTED -> Visibility.UNLISTED
    FederationVisibilityDto.PRIVATE  -> Visibility.PRIVATE
    FederationVisibilityDto.DIRECT   -> Visibility.DIRECT
}
