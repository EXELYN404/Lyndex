package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Country
import com.exelyn.lyndex.domain.model.Place
import com.exelyn.lyndex.utils.toCoordinateOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationPlaceDto(
    @SerialName("id") val id: String,
    @SerialName("slug") val slug: String?,
    @SerialName("name") val name: String?,
    @SerialName("country") val country: String?,
    @SerialName("url") val url: String?,
    @SerialName("lat") val lat: String?,
    @SerialName("long") val long: String?
)

fun FederationPlaceDto.toDomain(): Place {
    return Place(
        id = this.id,
        name = this.name,
        latitude = this.lat.toCoordinateOrNull()?.takeIf { it in -90.0..90.0 },
        longitude = this.long.toCoordinateOrNull()?.takeIf { it in -180.0..180.0 },
        country = this.country?.let { Country(id = null, name = it, code = null) },
        slug = this.slug
    )
}