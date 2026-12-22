package com.exelyn.lyndex.ui.composables.settings.about_lyndex

import androidx.lifecycle.ViewModel
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.service.general.AppIconService
import com.exelyn.lyndex.domain.service.platform.Platform
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
@Inject
class AboutLyndexViewModel(
    private val platform: Platform,
    appIconService: AppIconService
) : ViewModel() {
    val appIcon = appIconService.currentIcon

    fun openUrl(url: String) {
        platform.openUrl(url)
    }
}
