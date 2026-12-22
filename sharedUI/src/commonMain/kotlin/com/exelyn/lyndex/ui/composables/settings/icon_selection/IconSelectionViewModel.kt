package com.exelyn.lyndex.ui.composables.settings.icon_selection

import androidx.lifecycle.ViewModel
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.service.general.AppIconService
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import org.jetbrains.compose.resources.DrawableResource

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
class IconSelectionViewModel(
    val appIconService: AppIconService
) : ViewModel() {
    val icons = appIconService.icons
    val selectedIcon = appIconService.currentIcon

    fun changeIcon(icon: DrawableResource) {
        appIconService.selectIcon(icon)
    }
}
