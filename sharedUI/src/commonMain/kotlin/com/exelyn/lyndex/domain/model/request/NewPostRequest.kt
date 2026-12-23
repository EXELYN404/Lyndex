package com.exelyn.lyndex.domain.model.request

import com.exelyn.lyndex.domain.model.Visibility
import com.exelyn.lyndex.domain.model.toFederation
import com.exelyn.lyndex.domain.model.toAtelier
import com.exelyn.lyndex.domain.service.federation.model.request.FederationNewPostRequest
import com.exelyn.lyndex.domain.service.atelier.model.AtelierNewPostRequest

data class NewPostRequest(
    val note: String,
    val mediaIds: List<String> = emptyList(),
    val sensitive: Boolean,
    val contentWarning: String?,
    val visibility: Visibility,
    val placeId: String?,
    val commentsDisabled: Boolean,
    val categoryId: String?,
    val mediaAltTexts: List<String> = emptyList()
)

fun NewPostRequest.toFederation(): FederationNewPostRequest {
    return FederationNewPostRequest(
        status = this.note,
        mediaIds = this.mediaIds,
        sensitive = this.sensitive,
        visibility = this.visibility.toFederation(),
        spoilerText = this.contentWarning,
        placeId = this.placeId,
        commentsDisabled = this.commentsDisabled
    )
}

fun NewPostRequest.toAtelier(): AtelierNewPostRequest {
    return AtelierNewPostRequest(
        note = this.note,
        mediaIds = this.mediaIds,
        sensitive = this.sensitive,
        contentWarning = this.contentWarning,
        visibility = this.visibility.toAtelier(),
        commentsDisabled = this.commentsDisabled,
        categoryId = this.categoryId
    )
}