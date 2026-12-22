package com.exelyn.lyndex.domain.service.icon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import co.touchlab.kermit.Logger
import com.exelyn.lyndex.domain.service.general.AppIconManager
import org.jetbrains.compose.resources.DrawableResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.app_icon_02

class AndroidAppIconManager(
    private val context: Context
) : AppIconManager {
    private val iconIds = mapOf(
        Res.drawable.app_icon_02 to "com.exelyn.lyndex.Icon02",
    )

    override fun getCurrentIcon(): DrawableResource {
        for ((res, id) in iconIds.entries) {
            val i = context.packageManager.getComponentEnabledSetting(ComponentName(context, id))
            if (i == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return res
            }
        }
        return Res.drawable.app_icon_02
    }

    override fun setCustomIcon(icon: DrawableResource) {
        try {
            val pm = context.packageManager
            for ((res, id) in iconIds.entries) {
                val state =
                    if (res == icon) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED

                pm.setComponentEnabledSetting(
                    ComponentName(context, id),
                    state,
                    PackageManager.DONT_KILL_APP
                )
            }
        } catch (e: Error) {
            Logger.e("enableCustomIcon", e)
        }
    }
}