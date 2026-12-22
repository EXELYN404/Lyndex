package com.exelyn.lyndex.ui.composables.edit_profile

import com.exelyn.lyndex.domain.model.Account

data class EditProfileState(
    val isLoading: Boolean = false,
    val account: Account? = null,
    val error: String = ""
)
