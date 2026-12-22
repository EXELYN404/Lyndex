package com.exelyn.lyndex.domain.service.atelier.model

import com.exelyn.lyndex.domain.model.Category
import com.exelyn.lyndex.domain.service.general.DtoMappable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtelierCategoryDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String
): DtoMappable<Category> {
    override fun toDomain(): Category {
        return Category(
            id = this.id,
            name = this.name,
            isEnabled = null,
            priority = null
        )
    }

}
