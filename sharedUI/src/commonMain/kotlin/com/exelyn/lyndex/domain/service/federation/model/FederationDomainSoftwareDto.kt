package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.DomainSoftware
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationDomainSoftwareDto(
    @SerialName("name") val name: String,
    @SerialName("version") val version: String?
)

fun FederationDomainSoftwareDto.toDomain(): DomainSoftware {
    return DomainSoftware(
        name = this.name,
        version = this.version
    )
}

fun DomainSoftware.toDto(): FederationDomainSoftwareDto {
    return FederationDomainSoftwareDto(
        name = this.name,
        version = this.version
    )
}