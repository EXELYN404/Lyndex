package com.exelyn.lyndex.domain.service.atelier.model

import com.exelyn.lyndex.domain.model.Tag
import com.exelyn.lyndex.domain.repository.serializers.TagNameSerializer
import com.exelyn.lyndex.domain.service.general.DtoMappable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtelierTagDto(
    @Serializable(with = TagNameSerializer::class)
    @SerialName("name") val name: String,
    @SerialName("url") val url: String,
    @SerialName("amount") val amount: Int?
): DtoMappable<Tag> {
    override fun toDomain(): Tag {
        return Tag(
            name = this.name,
            url = this.url,
            following = false,
            postsCount = this.amount,
            hashtag = "",
            id = ""
        )
    }
}