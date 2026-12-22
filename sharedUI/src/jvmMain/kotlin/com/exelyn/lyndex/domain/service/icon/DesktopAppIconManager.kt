package com.exelyn.lyndex.domain.service.icon

import com.exelyn.lyndex.domain.service.general.AppIconManager
import org.jetbrains.compose.resources.DrawableResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.app_icon_02

class DesktopAppIconManager : AppIconManager {

    override fun getCurrentIcon(): DrawableResource {
        return Res.drawable.app_icon_02
    }

    override fun setCustomIcon(icon: DrawableResource) {}
}