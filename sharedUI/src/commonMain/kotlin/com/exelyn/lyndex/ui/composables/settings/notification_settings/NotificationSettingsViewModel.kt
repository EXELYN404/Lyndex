package com.exelyn.lyndex.ui.composables.settings.notification_settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.service.platform.Platform
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
class NotificationSettingsViewModel(
    private val platform: Platform
): ViewModel() {
    var hasPushNotificationPermission by mutableStateOf(false)
        private set

    init {
        refreshPermissionState()
    }

    fun refreshPermissionState() {
        viewModelScope.launch {
            hasPushNotificationPermission = platform.hasPushNotificationPermission()
        }
    }

    fun openAppSettings() {
        platform.openAppSettings()
    }

    fun goToUnifiedPushWebsite() {
        platform.openUrl("https://unifiedpush.org")
    }
}