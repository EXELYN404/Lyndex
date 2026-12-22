package com.exelyn.lyndex.domain.service.pixelfed.model

import com.exelyn.lyndex.domain.model.License
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PixelfedLicenseDto(
    @SerialName("id") val id: Int,
    @SerialName("title") val title: String,
    @SerialName("url") val url: String
)

fun PixelfedLicenseDto.toDomain(): License {
    return License(
        id = this.id.toString(),
        name = this.title,
        code = null,
        url = this.url
    )
}