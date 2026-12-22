package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.License
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationLicenseDto(
    @SerialName("id") val id: Int,
    @SerialName("title") val title: String,
    @SerialName("url") val url: String
)

fun FederationLicenseDto.toDomain(): License {
    return License(
        id = this.id.toString(),
        name = this.title,
        code = null,
        url = this.url
    )
}