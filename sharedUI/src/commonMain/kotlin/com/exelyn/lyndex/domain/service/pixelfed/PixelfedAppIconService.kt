package com.exelyn.lyndex.domain.service.pixelfed

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.service.general.AppIconManager
import com.exelyn.lyndex.domain.service.general.AppIconService
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.DrawableResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.app_icon_00
import lyndex.app.generated.resources.app_icon_01
import lyndex.app.generated.resources.app_icon_02
import lyndex.app.generated.resources.app_icon_03
import lyndex.app.generated.resources.app_icon_05
import lyndex.app.generated.resources.app_icon_06
import lyndex.app.generated.resources.app_icon_07
import lyndex.app.generated.resources.app_icon_08
import lyndex.app.generated.resources.app_icon_09

@SingleIn(AppScope::class)
@Inject
class PixelfedAppIconService(
    private val iconManager: AppIconManager
) : AppIconService {
    override val icons = listOf(
        Res.drawable.app_icon_00,
        Res.drawable.app_icon_01,
        Res.drawable.app_icon_02,
        Res.drawable.app_icon_03,
        Res.drawable.app_icon_05,
        Res.drawable.app_icon_06,
        Res.drawable.app_icon_07,
        Res.drawable.app_icon_08,
        Res.drawable.app_icon_09,
    )

    private val currentIconFlow = MutableStateFlow(iconManager.getCurrentIcon())
    override val currentIcon: StateFlow<DrawableResource> = currentIconFlow

    override fun selectIcon(icon: DrawableResource) {
        iconManager.setCustomIcon(icon)
        currentIconFlow.value = icon
    }
}

