package com.exelyn.lyndex.domain.service.atelier.model.request

import com.exelyn.lyndex.domain.service.atelier.model.AtelierVisibilityDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtelierReblogRequest(
    @SerialName("visibility") val visibility: AtelierVisibilityDto
)