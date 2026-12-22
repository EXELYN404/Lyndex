package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Emoji
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationEmojiDto(
    @SerialName("shortcode") val shortcode: String,
    @SerialName("url") val url: String,
    @SerialName("static_url") val staticUrl: String
)

fun FederationEmojiDto.toDomain(): Emoji {
    return Emoji(
        shortcode = this.shortcode,
        url = this.url,
        staticUrl = this.staticUrl
    )
}