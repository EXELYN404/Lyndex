package com.exelyn.lyndex.domain.model.request

import com.exelyn.lyndex.domain.service.federation.model.request.FederationUpdateUserRequest
import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierUpdateFieldRequest
import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierUpdateUserRequest

data class UpdateUserRequest(
    val displayName: String? = null,
    val note: String? = null,
    val website: String? = null,
    val manuallyAcceptNewFollowers: Boolean? = null,
    val includeProfilePageInSearchEngines: Boolean? = null,
    val includePublicPostsInSearchEngines: Boolean? = null,
    val locked: Boolean,
    val fields: List<UpdateFieldRequest> = emptyList()
)

data class UpdateFieldRequest(
    val id: String? = null,
    val key: String = "",
    val value: String = "",
    val valueHtml: String? = null,
    val isVerified: Boolean? = null
)

fun UpdateUserRequest.toFederation(): FederationUpdateUserRequest {
    return FederationUpdateUserRequest(
        displayName = this.displayName,
        note = this.note,
        website = this.website,
        locked = this.locked
    )
}

fun UpdateFieldRequest.toAtelier(): AtelierUpdateFieldRequest {
    return AtelierUpdateFieldRequest(
        id = this.id,
        key = this.key,
        value = this.value,
        valueHtml = this.valueHtml,
        isVerified = this.isVerified
    )
}

fun UpdateUserRequest.toAtelier(): AtelierUpdateUserRequest {
    return AtelierUpdateUserRequest(
        name = this.displayName,
        bio = this.note,
        manuallyApprovesFollowers = this.manuallyAcceptNewFollowers,
        includeProfilePageInSearchEngines = this.includeProfilePageInSearchEngines,
        includePublicPostsInSearchEngines = this.includePublicPostsInSearchEngines,
        fields = this.fields.map { it.toAtelier() }
    )
}