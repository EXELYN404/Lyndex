package com.exelyn.lyndex.domain.service.atelier.model

import com.exelyn.lyndex.domain.model.Visibility
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
enum class AtelierVisibilityDto {
    @SerialName("public") PUBLIC,
    @SerialName("quietPublic") QUIETPUBLIC,
    @SerialName("followers") FOLLOWERS,
    @SerialName("mentioned") MENTIONED
}

fun AtelierVisibilityDto.toDomain(): Visibility = when (this) {
    AtelierVisibilityDto.PUBLIC   -> Visibility.PUBLIC
    AtelierVisibilityDto.QUIETPUBLIC -> Visibility.UNLISTED
    AtelierVisibilityDto.FOLLOWERS  -> Visibility.PRIVATE
    AtelierVisibilityDto.MENTIONED   -> Visibility.DIRECT
}
