package com.exelyn.lyndex.domain.service.federation.model.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationNewReportRequest (
    @SerialName("report_type") val reportType: String,
    @SerialName("object_id") val objectId: String,
    @SerialName("object_type") val objectType: FederationReportObjectType
)

@Serializable
enum class FederationReportObjectType {
    @SerialName("post") POST, @SerialName("user") USER
}