package com.exelyn.lyndex.domain.model

import com.exelyn.lyndex.domain.service.federation.model.request.FederationNewReportRequest
import com.exelyn.lyndex.domain.service.federation.model.request.FederationReportObjectType

data class NewReport(
    val reportType: String,
    val objectId: String,
    val objectType: ReportObjectType
)

fun NewReport.toFederation(): FederationNewReportRequest {
    return FederationNewReportRequest(
        reportType = reportType,
        objectId = objectId,
        objectType = objectType.toFederation()
    )
}

enum class ReportObjectType {
    POST, USER
}

fun ReportObjectType.toFederation(): FederationReportObjectType = when (this) {
    ReportObjectType.POST -> FederationReportObjectType.POST
    ReportObjectType.USER -> FederationReportObjectType.USER
}