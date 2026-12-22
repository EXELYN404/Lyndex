package com.exelyn.lyndex.ui.composables.settings.about_instance

import com.exelyn.lyndex.domain.model.Instance

data class InstanceState(
    val isLoading: Boolean = false,
    val instance: Instance? = null,
    val error: String = ""
)
