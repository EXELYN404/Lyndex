package com.exelyn.lyndex.ui.composables.post_editor

import com.exelyn.lyndex.domain.model.request.MediaAttachmentMetadataRequest
import com.exelyn.lyndex.utils.EmptyKmpUri
import com.exelyn.lyndex.utils.KmpUri

data class AddMediaError(
    val type: AddMediaErrorType = AddMediaErrorType.NONE,
    val title: String = "",
    val description: String = "",
    val uri: KmpUri = EmptyKmpUri,
    val metadata: MediaAttachmentMetadataRequest? = null
)

enum class AddMediaErrorType {
    TOO_BIG_MEDIA,
    ERROR,
    NONE
}