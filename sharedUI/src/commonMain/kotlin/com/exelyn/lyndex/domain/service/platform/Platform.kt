package com.exelyn.lyndex.domain.service.platform

import com.exelyn.lyndex.domain.service.general.BackendType
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.utils.KmpContext
import com.exelyn.lyndex.utils.KmpUri
import dev.zacsweers.metro.Inject
import io.github.vinceglb.filekit.PlatformFile

@Inject
expect class Platform(
    context: KmpContext,
    prefs: UserPreferences
) {
    fun toSafeUri(platformFile: PlatformFile): KmpUri

    /** Starts browser-side OAuth during the user gesture. Non-web platforms do nothing. */
    fun prepareAuthBrowser(host: String, backendType: BackendType): Boolean

    /** Returns data prepared by the web launcher, or null when OAuth must start in the app. */
    suspend fun consumePreparedAuthData(): PreparedAuthData?
    fun openUrl(url: String)
    fun dismissBrowser()
    fun shareText(text: String)
    fun pinWidget()
    suspend fun hasPushNotificationPermission(): Boolean
    fun openAppSettings()
    fun clearDeliveredNotifications(accountId: String? = null)
    fun unregisterPushNotifications(accountKey: String)
    fun requestVoicePermission(): Boolean
    fun startVoiceRecording(): Boolean
    suspend fun stopVoiceRecording(): VoiceRecording?
    fun cancelVoiceRecording()

    /** Downloads a release APK and opens the system installer. */
    suspend fun installUpdate(
        url: String,
        fileName: String,
        onProgress: (Float) -> Unit,
    ): Result<Unit>
}

data class VoiceRecording(
    val uri: KmpUri,
    val durationMs: Long
)

data class PreparedAuthData(
    val clientId: String,
    val clientSecret: String?
)

internal expect val Platform.redirectUrl: String
