package com.exelyn.lyndex.domain.service.platform

import com.exelyn.lyndex.domain.service.general.BackendType
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.utils.KmpContext
import com.exelyn.lyndex.utils.KmpUri
import com.exelyn.lyndex.utils.toKmpUri
import dev.zacsweers.metro.Inject
import io.github.vinceglb.filekit.PlatformFile
import java.awt.Desktop
import java.net.URI

@Inject
actual class Platform actual constructor(
    private val context: KmpContext,
    private val prefs: UserPreferences
) {
    actual fun prepareAuthBrowser(host: String, backendType: BackendType): Boolean = true

    actual suspend fun consumePreparedAuthData(): PreparedAuthData? = null

    actual fun openUrl(url: String) {
        val os = System.getProperty("os.name").lowercase()

        if (os.contains("linux")) {
            try {
                ProcessBuilder("xdg-open", url).start()
            } catch (e: Throwable) {
                println("Failed to open URL via xdg-open: ${e.message}")
                try {
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop()
                            .isSupported(Desktop.Action.BROWSE)
                    ) {
                        Desktop.getDesktop().browse(URI(url))
                    }
                } catch (_: Throwable) {
                    // Nothing left to fall back to
                }
            }
        } else {
            try {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop()
                        .isSupported(Desktop.Action.BROWSE)
                ) {
                    Desktop.getDesktop().browse(URI(url))
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    actual fun dismissBrowser() {}

    actual fun shareText(text: String) {}

    actual fun pinWidget() {}
    actual fun toSafeUri(platformFile: PlatformFile): KmpUri {
        return platformFile.toKmpUri()
    }

    actual suspend fun hasPushNotificationPermission(): Boolean {
        return false
    }

    actual fun openAppSettings() {
    }

    actual fun clearDeliveredNotifications(accountId: String?) {
    }

    actual fun unregisterPushNotifications(accountKey: String) {
    }

    actual fun requestVoicePermission(): Boolean = false
    actual fun startVoiceRecording(): Boolean = false
    actual suspend fun stopVoiceRecording(): VoiceRecording? = null
    actual fun cancelVoiceRecording() {}

    actual suspend fun installUpdate(
        url: String,
        fileName: String,
        onProgress: (Float) -> Unit,
    ): Result<Unit> = Result.failure(IllegalStateException("In-app updates are only available on Android"))
}
