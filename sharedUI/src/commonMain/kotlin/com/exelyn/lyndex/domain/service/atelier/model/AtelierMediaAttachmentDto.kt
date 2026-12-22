package com.exelyn.lyndex.domain.service.atelier.model

import com.exelyn.lyndex.domain.model.Country
import com.exelyn.lyndex.domain.model.License
import com.exelyn.lyndex.domain.model.MediaAttachment
import com.exelyn.lyndex.domain.model.MediaMetadata
import com.exelyn.lyndex.domain.model.Place
import com.exelyn.lyndex.utils.toCoordinateOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
data class AtelierUploadedAttachment(
    @SerialName("id") val id: String,
    @SerialName("url") val url: String,
    @SerialName("previewUrl") val previewUrl: String? = null,
    @SerialName("blurhash") val blurHash: String? = null,
    @SerialName("description") val description: String? = null,
)

@Serializable
data class AtelierMediaAttachmentDto(
    @SerialName("id") val id: String,
    @SerialName("smallFile") val smallFile: AtelierFileDto,
    @SerialName("originalFile") val originalFile: AtelierFileDto,
    @SerialName("metadata") val metadata: AtelierMetaDto?,
    @SerialName("blurhash") val blurHash: String?,
    @SerialName("description") val description: String?,
    @SerialName("license") val license: AtelierLicenseDto?,
    @SerialName("location") val location: AtelierLocationDto?
)

@Serializable
data class AtelierLicenseDto(
    @SerialName("name") val name: String?,
    @SerialName("code") val code: String?,
    @SerialName("id") val id: String?,
    @SerialName("url") val url: String?
)

@Serializable
data class AtelierLocationDto(
    @SerialName("country") val country: AtelierCountryDto?,
    @SerialName("id") val id: String,
    @SerialName("name") val name: String?,
    @SerialName("latitude") val lat: String?,
    @SerialName("longitude") val long: String?,
)

@Serializable
data class AtelierCountryDto(
    @SerialName("name") val name: String,
    @SerialName("code") val code: String,
    @SerialName("id") val id: String
)

@Serializable
data class AtelierFileDto(
    @SerialName("aspect") val aspect: Double,
    @SerialName("url") val url: String
)

@Serializable
data class AtelierMetaDto(
    @SerialName("exif") val exif: AtelierExifDto? = null
)

@Serializable
data class AtelierExifDto(
    @SerialName("createDate") val createDate: String? = null,
    @SerialName("exposureTime") val exposureTime: String? = null,
    @SerialName("fNumber") val fNumber: String? = null,
    @SerialName("flash") val flash: String? = null,
    @SerialName("focalLenIn35mmFilm") val focalLenIn35mmFilm: String? = null,
    @SerialName("focalLength") val focalLength: String? = null,
    @SerialName("lens") val lens: String? = null,
    @SerialName("make") val make: String? = null,
    @SerialName("model") val model: String? = null,
    @SerialName("photographicSensitivity") val photographicSensitivity: String? = null,
    @SerialName("software") val software: String? = null,
    @SerialName("film") val film: String? = null,
    @SerialName("chemistry") val chemistry: String? = null,
    @SerialName("scanner") val scanner: String? = null,
    @SerialName("longitude") val longitude: String? = null,
    @SerialName("latitude") val latitude: String? = null
)

fun AtelierUploadedAttachment.toDomain(): MediaAttachment {
    return MediaAttachment(
        id = this.id,
        url = this.url,
        previewUrl = this.previewUrl,
        thumbnail = this.previewUrl,
        blurHash = this.blurHash,
        description = this.description,
        metadata = null,
        type = null,
        place = null,
        license = null,
        aspectRatio = null
    )
}

fun AtelierMediaAttachmentDto.toDomain(): MediaAttachment {
    return MediaAttachment(
        id = this.id,
        url = this.originalFile.url,
        previewUrl = this.smallFile.url,
        thumbnail = this.smallFile.url,
        metadata = this.metadata?.toDomain(),
        blurHash = this.blurHash,
        type = "",
        description = this.description,
        license = this.license?.toDomain(),
        aspectRatio = this.smallFile.aspect,
        place = this.location?.toDomain()
    )
}

fun AtelierLicenseDto.toDomain(): License {
    return License(
        code = this.code,
        id = this.id,
        name = this.name,
        url = this.url,
    )
}

fun AtelierLocationDto.toDomain(): Place {
    return Place(
        id = this.id,
        name = this.name,
        latitude = this.lat.toCoordinateOrNull()?.takeIf { it in -90.0..90.0 },
        longitude = this.long.toCoordinateOrNull()?.takeIf { it in -180.0..180.0 },
        country = this.country?.toDomain()
    )
}

fun AtelierCountryDto.toDomain(): Country {
    return Country(
        id = this.id,
        name = this.name,
        code = this.code
    )
}

fun AtelierMetaDto.toDomain(): MediaMetadata {
    return MediaMetadata(
        createDate = this.exif?.createDate,
        exposureTime = this.exif?.exposureTime,
        fNumber = this.exif?.fNumber,
        flash = this.exif?.flash,
        focalLenIn35mmFilm = this.exif?.focalLenIn35mmFilm,
        lens = this.exif?.lens,
        make = this.exif?.make,
        model = this.exif?.model,
        photographicSensitivity = this.exif?.photographicSensitivity,
        software = this.exif?.software,
        focalLength = this.exif?.focalLength,
        film = this.exif?.film,
        chemistry = this.exif?.chemistry,
        scanner = this.exif?.scanner,
        latitude = this.exif?.latitude,
        longitude = this.exif?.longitude
    )
}