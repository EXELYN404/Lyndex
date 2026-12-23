package com.exelyn.lyndex.domain.service.platform

import com.exelyn.lyndex.domain.service.general.BackendType
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.utils.KmpContext
import com.exelyn.lyndex.utils.KmpUri
import com.exelyn.lyndex.utils.toKmpUri
import dev.zacsweers.metro.Inject
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.delay

@Inject
actual class Platform actual constructor(
    private val context: KmpContext,
    private val prefs: UserPreferences
) {
    // Kept so the app can close the OAuth tab after receiving the callback.
    private var authPopup: JsAny? = null

    actual fun toSafeUri(platformFile: PlatformFile): KmpUri = platformFile.toKmpUri()

    actual fun prepareAuthBrowser(host: String, backendType: BackendType): Boolean {
        clearPreparedAuthData()
        clearAuthRedirect()
        val launcherUrl = buildLauncherUrl(host, backendType.name.lowercase(), redirectUrl)
        authPopup = openInNewTab(launcherUrl)
        return authPopup != null && !isWindowClosed(authPopup)
    }

    actual suspend fun consumePreparedAuthData(): PreparedAuthData? {
        repeat(AUTH_PREPARATION_ATTEMPTS) {
            takePreparedAuthData()?.let {
                clearPreparedAuthData()
                return it
            }
            delay(AUTH_PREPARATION_POLL_MS)
        }
        error("Timed out while preparing the OAuth login page")
    }

    actual fun openUrl(url: String) {
        authPopup = openInNewTab(url)
    }

    actual fun dismissBrowser() {
        closeWindow(authPopup)
        authPopup = null
    }

    actual fun shareText(text: String) {}

    actual fun pinWidget() {}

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

private fun buildLauncherUrl(host: String, backendType: String, redirectUrl: String): String = js(
    """{
        var params = new URLSearchParams({
            host: host,
            backend: backendType,
            redirect_uri: redirectUrl
        });
        return window.location.origin + '/oauth-launcher.html?' + params.toString();
    }"""
)

private fun openInNewTab(url: String): JsAny? = js("window.open(url, '_blank')")

private fun isWindowClosed(win: JsAny?): Boolean =
    js("win == null || win.closed")

private fun clearPreparedAuthData(): Unit = js(
    """{
        window.localStorage.removeItem('lyndex-oauth-client-id');
        window.localStorage.removeItem('lyndex-oauth-client-secret');
    }"""
)

private fun clearAuthRedirect(): Unit =
    js("{ window.localStorage.removeItem('lyndex-oauth-redirect'); }")

private fun takePreparedAuthData(): PreparedAuthData? {
    val clientId = readLocalStorage("lyndex-oauth-client-id") ?: return null
    return PreparedAuthData(clientId, readLocalStorage("lyndex-oauth-client-secret"))
}

private fun readLocalStorage(key: String): String? =
    js("window.localStorage.getItem(key)")

private const val AUTH_PREPARATION_ATTEMPTS = 120
private const val AUTH_PREPARATION_POLL_MS = 250L

// The callback stores the redirect for the main tab to consume, even after it was suspended.
internal actual val Platform.redirectUrl: String
    get() = "${windowOrigin()}/oauth-callback.html"

private fun windowOrigin(): String = js("window.location.origin")

private fun closeWindow(win: JsAny?): Unit =
    js("{ if (win) { try { win.close(); } catch (e) {} } }")