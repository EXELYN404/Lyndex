package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.NewReport
import com.exelyn.lyndex.domain.model.ReportObjectType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationNewReportDto(
    @SerialName("report_type") val reportType: String,
    @SerialName("object_id") val objectId: String,
    @SerialName("object_type") val objectType: FederationReportObjectTypeDto
)

@Serializable
enum class FederationReportObjectTypeDto {
    @SerialName("post") POST,
    @SerialName("user") USER
}

// --- MAPPING EXTENSIONS ---

fun FederationNewReportDto.toDomain(): NewReport {
    return NewReport(
        reportType = this.reportType,
        objectId = this.objectId,
        objectType = this.objectType.toDomain()
    )
}

fun NewReport.toDto(): FederationNewReportDto {
    return FederationNewReportDto(
        reportType = this.reportType,
        objectId = this.objectId,
        objectType = this.objectType.toDto()
    )
}

fun FederationReportObjectTypeDto.toDomain(): ReportObjectType = when (this) {
    FederationReportObjectTypeDto.POST -> ReportObjectType.POST
    FederationReportObjectTypeDto.USER -> ReportObjectType.USER
}

fun ReportObjectType.toDto(): FederationReportObjectTypeDto = when (this) {
    ReportObjectType.POST -> FederationReportObjectTypeDto.POST
    ReportObjectType.USER -> FederationReportObjectTypeDto.USER
}