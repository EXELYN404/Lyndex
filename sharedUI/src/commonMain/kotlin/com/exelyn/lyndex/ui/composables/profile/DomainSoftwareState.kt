package com.exelyn.lyndex.ui.composables.profile

import com.exelyn.lyndex.domain.model.FediseaInstance
import com.exelyn.lyndex.domain.model.FediseaSoftware

data class DomainSoftwareState(
    val isLoading: Boolean = false,
    val fediSoftware: FediseaSoftware? = null,
    val fediServer: FediseaInstance? = null,
    val error: String = ""
)
