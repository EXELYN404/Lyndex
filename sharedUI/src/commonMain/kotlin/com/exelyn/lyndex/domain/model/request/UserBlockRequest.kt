package com.exelyn.lyndex.domain.model.request

import com.exelyn.lyndex.domain.service.vernissage.model.request.VernissageUserBlockRequest

data class UserBlockRequest(
    val reason: String
)

fun UserBlockRequest.toVernissage(): VernissageUserBlockRequest {
    return VernissageUserBlockRequest(
        reason = this.reason
    )
}