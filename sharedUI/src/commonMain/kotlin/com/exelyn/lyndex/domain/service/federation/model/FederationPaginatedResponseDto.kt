package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.PaginatedResponse
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationPaginatedResponseDto<T>(
    @SerialName("data") val data: List<T>,
    @SerialName("next") val next: String? = null
)


inline fun <T, R> FederationPaginatedResponseDto<T>.toDomain(transform: (T) -> R): PaginatedResponse<R> {
    return PaginatedResponse(
        data = this.data.map(transform),
        next = this.next
    )
}


inline fun <T, R> PaginatedResponse<T>.toDto(transform: (T) -> R): FederationPaginatedResponseDto<R> {
    return FederationPaginatedResponseDto(
        data = this.data.map(transform),
        next = this.next
    )
}