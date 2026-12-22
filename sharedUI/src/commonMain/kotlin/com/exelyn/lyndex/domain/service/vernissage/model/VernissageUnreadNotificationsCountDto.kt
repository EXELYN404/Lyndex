package com.exelyn.lyndex.domain.service.vernissage.model

import com.exelyn.lyndex.domain.service.general.DtoMappable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VernissageUnreadNotificationsCountDto(
    @SerialName("amount") val count: Int
): DtoMappable<Int> {
    override fun toDomain(): Int {
        return this.count
    }
}
