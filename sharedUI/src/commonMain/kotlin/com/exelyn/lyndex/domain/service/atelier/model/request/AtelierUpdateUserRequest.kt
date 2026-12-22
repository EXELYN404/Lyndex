package com.exelyn.lyndex.domain.service.atelier.model.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtelierUpdateUserRequest(
    @SerialName("name") val name: String? = null,
    @SerialName("bio") val bio: String? = null,
    @SerialName("manuallyApprovesFollowers") val manuallyApprovesFollowers: Boolean?,
    @SerialName("includeProfilePageInSearchEngines") val includeProfilePageInSearchEngines: Boolean? = null,
    @SerialName("includePublicPostsInSearchEngines") val includePublicPostsInSearchEngines: Boolean? = null,
    @SerialName("fields") val fields: List<AtelierUpdateFieldRequest> = emptyList()
)

@Serializable
data class AtelierUpdateFieldRequest(
    @SerialName("id")val id: String?,
    @SerialName("key")val key: String,
    @SerialName("value")val value: String,
    @SerialName("valueHtml") val valueHtml: String?,
    @SerialName("isVerified") val isVerified: Boolean?
)