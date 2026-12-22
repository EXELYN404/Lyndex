package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.ReportResponse
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationReportResponseDto(
    @SerialName("msg") val message: String,
    @SerialName("code") val code: Int
)

fun FederationReportResponseDto.toDomain(): ReportResponse {
    return ReportResponse(
        message = this.message,
        code = this.code
    )
}