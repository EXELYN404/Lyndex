package com.exelyn.lyndex.domain.service.general

import co.touchlab.kermit.Logger
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Credentials
import com.exelyn.lyndex.domain.service.capabilities.Capabilities
import com.exelyn.lyndex.domain.service.capabilities.LyndexCapabilities
import com.exelyn.lyndex.domain.service.capabilities.NoCapabilities
import com.exelyn.lyndex.domain.service.capabilities.PixelfedCapabilities
import com.exelyn.lyndex.domain.service.capabilities.VernissageCapabilities
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Inject
@SingleIn(AppScope::class)
class Session {
    private val credentialsState = MutableStateFlow<Credentials?>(null)
    val credentials: StateFlow<Credentials?> = credentialsState.asStateFlow()

    private val backendTypeState = MutableStateFlow(BackendType.LYNDEX)
    val backendType: StateFlow<BackendType> = backendTypeState.asStateFlow()

    private val capabilitiesSate = MutableStateFlow(NoCapabilities)
    val capabilities: StateFlow<Capabilities> = capabilitiesSate.asStateFlow()

    fun setCredentials(credentials: Credentials?) {
        credentialsState.value = credentials
        Logger.d(tag="navigate") {
            credentials.toString()
        }
        if (credentials != null) {
            setBackendType(credentials.backendType)
        }
    }

    fun setBackendType(backendType: BackendType) {
        backendTypeState.value = backendType
        capabilitiesSate.value = backendType.toCapabilities()
    }
}

enum class BackendType {
    LYNDEX,
    PIXELFED,
    VERNISSAGE
}

fun BackendType.toCapabilities(): Capabilities = when (this) {
    BackendType.LYNDEX     -> LyndexCapabilities
    BackendType.PIXELFED   -> PixelfedCapabilities
    BackendType.VERNISSAGE -> VernissageCapabilities
}
