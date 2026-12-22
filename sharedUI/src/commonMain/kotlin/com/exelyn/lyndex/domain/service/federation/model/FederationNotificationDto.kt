package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Notification
import com.exelyn.lyndex.domain.model.NotificationType
import com.exelyn.lyndex.domain.service.general.DtoMappable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationNotificationDto(
    @SerialName("account") val account: FederationAccountDto = FederationAccountDto(),
    @SerialName("id") val id: String,
    @SerialName("type") val type: FederationNotificationType,
    @SerialName("status") val post: FederationPostDto?,
    @SerialName("created_at") val createdAt: String
): DtoMappable<Notification> {
    override fun toDomain(): Notification {
        return Notification(
            account = this.account.toDomain(),
            id = this.id,
            type = this.type.toDomain(),
            post = this.post?.toDomain(),
            createdAt = this.createdAt
        )
    }
}

@Serializable
enum class FederationNotificationType {
    @SerialName("mention") MENTION,
    @SerialName("direct") DIRECT_MESSAGE,
    @SerialName("reblog") REBLOG,
    @SerialName("follow") FOLLOW,
    @SerialName("favourite") FAVOURITE,
    UNDEFINED;

    fun toDomain(): NotificationType {
        return when (this) {
            MENTION -> NotificationType.MENTION
            DIRECT_MESSAGE -> NotificationType.DIRECT_MESSAGE
            REBLOG -> NotificationType.REBLOG
            FOLLOW -> NotificationType.FOLLOW
            FAVOURITE -> NotificationType.FAVOURITE
            UNDEFINED -> NotificationType.UNDEFINED
        }
    }
}