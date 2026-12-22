package com.exelyn.lyndex.domain.service.federation

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.service.general.AppIconManager
import com.exelyn.lyndex.domain.service.general.AppIconService
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.DrawableResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.app_icon_02

@SingleIn(AppScope::class)
@Inject
class FederationAppIconService(
    private val iconManager: AppIconManager
) : AppIconService {
    override val icons = listOf(
        Res.drawable.app_icon_02,
    )

    private val currentIconFlow = MutableStateFlow(iconManager.getCurrentIcon())
    override val currentIcon: StateFlow<DrawableResource> = currentIconFlow

    override fun selectIcon(icon: DrawableResource) {
        iconManager.setCustomIcon(icon)
        currentIconFlow.value = icon
    }
}

