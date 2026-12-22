package com.exelyn.lyndex.ui.composables.post_editor

import com.exelyn.lyndex.domain.model.MediaAttachment

data class MediaUploadState(
    val isLoading: Boolean = false,
    val mediaAttachments: List<MediaAttachment> = emptyList(),
    val error: String = ""
)
