package com.exelyn.lyndex.domain.model.request

import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierUserBlockRequest

data class UserBlockRequest(
    val reason: String
)

fun UserBlockRequest.toAtelier(): AtelierUserBlockRequest {
    return AtelierUserBlockRequest(
        reason = this.reason
    )
}