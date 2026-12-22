package com.exelyn.lyndex.domain.service.atelier.model

import com.exelyn.lyndex.domain.service.general.DtoMappable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtelierUnreadNotificationsCountDto(
    @SerialName("amount") val count: Int
): DtoMappable<Int> {
    override fun toDomain(): Int {
        return this.count
    }
}
