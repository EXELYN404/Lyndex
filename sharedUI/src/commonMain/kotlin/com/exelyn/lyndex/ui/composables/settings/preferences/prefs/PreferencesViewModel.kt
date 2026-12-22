package com.exelyn.lyndex.ui.composables.settings.preferences.prefs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.service.capabilities.Capabilities
import com.exelyn.lyndex.domain.service.general.AppIconService
import com.exelyn.lyndex.domain.service.general.AuthService
import com.exelyn.lyndex.domain.service.general.BackendType
import com.exelyn.lyndex.domain.service.general.Session
import com.exelyn.lyndex.domain.service.platform.Platform
import com.exelyn.lyndex.domain.service.suggestions.HashtagMentionsSuggestionsManager
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
class PreferencesViewModel(
    private val authService: AuthService,
    private val platform: Platform,
    val suggestionsManager: HashtagMentionsSuggestionsManager,
    appIconService: AppIconService,
    session: Session
) : ViewModel() {
    val capabilities: StateFlow<Capabilities> = session.capabilities
    val backendType: BackendType = session.backendType.value
    val appIcon = appIconService.currentIcon

    fun logout() {
        viewModelScope.launch {
            authService.deleteSession()
        }
    }

    fun openMoreSettingsPage() {
        val customUrl = if (backendType == BackendType.FEDERATION) "settings/home" else "account"
        authService.getCurrentSession()?.let {
            platform.openUrl(it.serverUrl + customUrl)
        }
    }

    fun openRepostSettings() {
        authService.getCurrentSession()?.let {
            platform.openUrl("${it.serverUrl}settings/timeline")
        }
    }

    fun openDeleteAccountPage() {
        val customUrl =
            if (backendType == BackendType.FEDERATION) "settings/remove/request/permanent" else "account"

        authService.getCurrentSession()?.let {
            platform.openUrl(it.serverUrl + customUrl)
        }
    }
}