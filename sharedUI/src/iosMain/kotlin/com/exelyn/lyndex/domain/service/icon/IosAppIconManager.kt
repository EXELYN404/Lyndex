package com.exelyn.lyndex.domain.service.icon

import com.exelyn.lyndex.domain.service.general.AppIconManager
import org.jetbrains.compose.resources.DrawableResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.app_icon_02
import platform.UIKit.UIApplication
import platform.UIKit.alternateIconName
import platform.UIKit.setAlternateIconName

class IosAppIconManager : AppIconManager {
    private val iconIds = mapOf(
        Res.drawable.app_icon_02 to "AppIcon",
    )

    override fun getCurrentIcon(): DrawableResource {
        val currentId = UIApplication.sharedApplication.alternateIconName
        for ((res, id) in iconIds.entries) {
            if (currentId == id) {
                return res
            }
        }
        return Res.drawable.app_icon_02
    }

    override fun setCustomIcon(icon: DrawableResource) {
        UIApplication.sharedApplication.setAlternateIconName(null, null)
    }
}