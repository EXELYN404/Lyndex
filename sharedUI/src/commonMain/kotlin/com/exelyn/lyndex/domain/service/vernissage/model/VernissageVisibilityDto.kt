package com.exelyn.lyndex.domain.service.vernissage.model

import com.exelyn.lyndex.domain.model.Visibility
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
enum class VernissageVisibilityDto {
    @SerialName("public") PUBLIC,
    @SerialName("quietPublic") QUIETPUBLIC,
    @SerialName("followers") FOLLOWERS,
    @SerialName("mentioned") MENTIONED
}

fun VernissageVisibilityDto.toDomain(): Visibility = when (this) {
    VernissageVisibilityDto.PUBLIC   -> Visibility.PUBLIC
    VernissageVisibilityDto.QUIETPUBLIC -> Visibility.UNLISTED
    VernissageVisibilityDto.FOLLOWERS  -> Visibility.PRIVATE
    VernissageVisibilityDto.MENTIONED   -> Visibility.DIRECT
}
