package com.exelyn.lyndex.ui.composables.settings.about_instance

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.service.general.AuthService
import com.exelyn.lyndex.domain.service.general.BackendType
import com.exelyn.lyndex.domain.service.general.InstanceService
import com.exelyn.lyndex.domain.service.general.Session
import com.exelyn.lyndex.domain.service.platform.Platform
import com.exelyn.lyndex.domain.service.utils.Resource
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
@Inject
class AboutInstanceViewModel(
    private val instanceService: InstanceService,
    authService: AuthService,
    private val platform: Platform,
    session: Session
) : ViewModel() {
    val backendType: BackendType = session.backendType.value
    var instanceState by mutableStateOf(InstanceState())

    var ownInstanceDomain by mutableStateOf("")

    init {
        getInstance()
        ownInstanceDomain = authService.getCurrentSession()?.serverUrl.orEmpty()
    }

    private fun getInstance() {
        instanceService.getInstance().onEach { result ->
            instanceState = when (result) {
                is Resource.Success -> {
                    InstanceState(instance = result.data)
                }

                is Resource.Error -> {
                    InstanceState(error = result.message)
                }

                is Resource.Loading -> {
                    InstanceState(isLoading = true)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun openUrl(url: String) {
        platform.openUrl(url)
    }

}