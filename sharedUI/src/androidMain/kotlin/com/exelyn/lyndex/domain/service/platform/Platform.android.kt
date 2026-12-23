package com.exelyn.lyndex.domain.service.platform

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import co.touchlab.kermit.Logger
import com.exelyn.lyndex.MyApplication
import com.exelyn.lyndex.domain.service.general.BackendType
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.utils.KmpContext
import com.exelyn.lyndex.utils.KmpUri
import com.exelyn.lyndex.widget.notifications.NotificationWidgetReceiver
import dev.zacsweers.metro.Inject
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.path
import org.unifiedpush.android.connector.UnifiedPush
import java.io.File

@Inject
actual class Platform actual constructor(
    private val context: KmpContext,
    private val prefs: UserPreferences
) {
    private var recorder: MediaRecorder? = null
    private var recordingStartedAt: Long = 0L
    private var recordingFile: File? = null

    actual fun toSafeUri(platformFile: PlatformFile): KmpUri {
        val file = File(platformFile.path)

        val authority = "${context.packageName}.fileprovider"

        val contentUri = FileProvider.getUriForFile(
            context,
            authority,
            file
        )

        return contentUri
    }

    actual fun prepareAuthBrowser(host: String, backendType: BackendType): Boolean = true

    actual suspend fun consumePreparedAuthData(): PreparedAuthData? = null

    actual fun openUrl(url: String) {
        val activity = MyApplication.currentActivity?.get()
        if (activity != null) {
            if (prefs.useInAppBrowser) {
                val intent = CustomTabsIntent.Builder().build()
                intent.launchUrl(activity, Uri.parse(url))
            } else {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                activity.startActivity(intent)
            }
        } else {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    actual fun shareText(text: String) {
        val activity = MyApplication.currentActivity?.get()
        if (activity != null) {
            val sendIntent: Intent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, text)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, null)
            activity.startActivity(shareIntent)
        }
    }

    actual fun dismissBrowser() {}

    actual fun pinWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val myProvider = ComponentName(context, NotificationWidgetReceiver::class.java)

        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(myProvider, null, null)
        }
    }

    actual suspend fun hasPushNotificationPermission(): Boolean {
        val test = NotificationManagerCompat.from(context).areNotificationsEnabled()
        Logger.d(tag = "notificationSettings") {
            "permission: $test"
        }
        return test
    }

    actual fun openAppSettings() {
        val intent =
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
                .apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }

        context.startActivity(intent)
    }

    actual fun clearDeliveredNotifications(accountId: String?) {
        val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager ?: return
        if (accountId.isNullOrEmpty()) {
            nm.cancelAll()
            return
        }
        val activeNotifications = nm.activeNotifications ?: return
        for (sbn in activeNotifications) {
            val extras = sbn.notification?.extras
            val notifAccountId = extras?.getString("account_id") ?: sbn.tag
            if (notifAccountId == accountId) {
                nm.cancel(sbn.tag, sbn.id)
            }
        }
    }

    actual fun unregisterPushNotifications(accountKey: String) {
        UnifiedPush.unregister(context, accountKey)
    }

    actual fun requestVoicePermission(): Boolean {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return true
        }
        val activity = MyApplication.currentActivity?.get() ?: return false
        ActivityCompat.requestPermissions(
            activity,
            arrayOf(Manifest.permission.RECORD_AUDIO),
            VOICE_PERMISSION_REQUEST
        )
        return false
    }

    actual fun startVoiceRecording(): Boolean {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        stopRecorderQuietly()
        val file = File(context.cacheDir, "lyndex_voice_${System.currentTimeMillis()}.m4a")
        return runCatching {
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mediaRecorder.setAudioSamplingRate(44_100)
            mediaRecorder.setAudioEncodingBitRate(96_000)
            mediaRecorder.setOutputFile(file.absolutePath)
            mediaRecorder.prepare()
            mediaRecorder.start()
            recorder = mediaRecorder
            recordingStartedAt = SystemClock.elapsedRealtime()
            recordingFile = file
            true
        }.getOrElse {
            Logger.e(it) { "Could not start voice recording" }
            stopRecorderQuietly()
            false
        }
    }

    actual suspend fun stopVoiceRecording(): VoiceRecording? {
        val active = recorder ?: return null
        val duration = (SystemClock.elapsedRealtime() - recordingStartedAt).coerceAtLeast(0L)
        val file = recordingFile
        recorder = null
        recordingFile = null
        return runCatching {
            active.stop()
            active.release()
            if (file != null && file.exists() && file.length() > 0) {
                VoiceRecording(Uri.fromFile(file), duration)
            } else {
                null
            }
        }.getOrElse {
            runCatching { active.release() }
            file?.delete()
            null
        }
    }

    private fun stopRecorderQuietly() {
        recorder?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        recorder = null
        recordingFile?.delete()
        recordingFile = null
    }

    private companion object {
        const val VOICE_PERMISSION_REQUEST = 4417
    }
}
