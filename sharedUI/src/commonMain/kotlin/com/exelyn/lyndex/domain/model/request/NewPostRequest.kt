package com.exelyn.lyndex.domain.model.request

import com.exelyn.lyndex.domain.model.Visibility
import com.exelyn.lyndex.domain.model.toPixelfed
import com.exelyn.lyndex.domain.model.toVernissage
import com.exelyn.lyndex.domain.service.pixelfed.model.request.PixelfedNewPostRequest
import com.exelyn.lyndex.domain.service.vernissage.model.VernissageNewPostRequest

data class NewPostRequest(
    val note: String,
    val mediaIds: List<String> = emptyList(),
    val sensitive: Boolean,
    val contentWarning: String?,
    val visibility: Visibility,
    val placeId: String?,
    val commentsDisabled: Boolean,
    val categoryId: String?
)

fun NewPostRequest.toPixelfed(): PixelfedNewPostRequest {
    return PixelfedNewPostRequest(
        status = this.note,
        mediaIds = this.mediaIds,
        sensitive = this.sensitive,
        visibility = this.visibility.toPixelfed(),
        spoilerText = this.contentWarning,
        placeId = this.placeId,
        commentsDisabled = this.commentsDisabled
    )
}

fun NewPostRequest.toVernissage(): VernissageNewPostRequest {
    return VernissageNewPostRequest(
        note = this.note,
        mediaIds = this.mediaIds,
        sensitive = this.sensitive,
        contentWarning = this.contentWarning,
        visibility = this.visibility.toVernissage(),
        commentsDisabled = this.commentsDisabled,
        categoryId = this.categoryId
    )
}