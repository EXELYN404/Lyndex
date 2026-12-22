package com.exelyn.lyndex.ui.composables.post_editor

import com.exelyn.lyndex.domain.model.Post

data class PostSubmissionState(
    val isLoading: Boolean = false,
    val post: Post? = null,
    val error: String = ""
)
