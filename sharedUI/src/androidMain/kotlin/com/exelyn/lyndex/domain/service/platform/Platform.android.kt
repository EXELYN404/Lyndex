package com.exelyn.lyndex.domain.service.platform

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import co.touchlab.kermit.Logger
import com.exelyn.lyndex.MyApplication
import com.exelyn.lyndex.domain.service.general.BackendType
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.utils.KmpContext
import com.exelyn.lyndex.utils.KmpUri
import com.exelyn.lyndex.utils.toKmpUri
import com.exelyn.lyndex.widget.notifications.NotificationWidgetReceiver
import dev.zacsweers.metro.Inject
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.unifiedpush.android.connector.UnifiedPush
import java.io.File
import java.io.RandomAccessFile

@Inject
actual class Platform actual constructor(
    private val context: KmpContext,
    private val prefs: UserPreferences
) {
    @Volatile
    private var audioRecord: AudioRecord? = null
    private var audioThread: Thread? = null
    private var recordingStartedAt: Long = 0L
    private var recordingFile: File? = null

    actual fun toSafeUri(platformFile: PlatformFile): KmpUri = platformFile.toKmpUri()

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
        cancelVoiceRecording()
        val file = File(context.cacheDir, "lyndex_voice_${System.currentTimeMillis()}.wav")
        val sampleRate = 44_100
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuffer <= 0) return false
        val bufferSize = maxOf(minBuffer, 8_192)
        return runCatching {
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                .build()
            val record = AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize)
                .build()
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                error("AudioRecord is not initialized")
            }
            record.startRecording()
            if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                record.release()
                error("Microphone is not recording")
            }
            audioRecord = record
            recordingFile = file
            recordingStartedAt = SystemClock.elapsedRealtime()
            audioThread = Thread {
                val raf = runCatching { RandomAccessFile(file, "rw") }.getOrNull() ?: return@Thread
                try {
                    raf.setLength(0)
                    raf.write(ByteArray(44))
                    val buffer = ByteArray(bufferSize)
                    var dataSize = 0L
                    while (audioRecord === record) {
                        val read = runCatching { record.read(buffer, 0, buffer.size) }
                            .getOrDefault(-1)
                        if (read > 0) {
                            raf.write(buffer, 0, read)
                            dataSize += read
                        } else if (read < 0) {
                            break
                        }
                    }
                    writeWavHeader(raf, dataSize, sampleRate)
                } catch (_: Throwable) {
                    // Cancelling deletes the file while the reader is still winding down.
                } finally {
                    runCatching { raf.close() }
                }
            }.apply {
                isDaemon = true
                start()
            }
            true
        }.getOrElse {
            Logger.e(it) { "Could not start voice recording" }
            cancelVoiceRecording()
            false
        }
    }

    actual suspend fun stopVoiceRecording(): VoiceRecording? = withContext(Dispatchers.IO) {
        val active = audioRecord ?: return@withContext null
        val duration = (SystemClock.elapsedRealtime() - recordingStartedAt).coerceAtLeast(0L)
        audioRecord = null
        runCatching { active.stop() }
        runCatching { active.release() }
        val thread = audioThread
        audioThread = null
        runCatching { thread?.join(2_000) }
        val file = recordingFile
        recordingFile = null
        if (file != null && file.exists() && file.length() > 44L) {
            VoiceRecording(Uri.fromFile(file), duration)
        } else {
            file?.delete()
            null
        }
    }

    actual fun cancelVoiceRecording() {
        val active = audioRecord
        audioRecord = null
        active?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        audioThread?.interrupt()
        audioThread = null
        recordingFile?.delete()
        recordingFile = null
        recordingStartedAt = 0L
    }

    private fun writeWavHeader(file: RandomAccessFile, dataSize: Long, sampleRate: Int) {
        val channels = 1
        val bits = 16
        val byteRate = sampleRate * channels * bits / 8
        file.seek(0)
        file.writeBytes("RIFF")
        file.writeLeInt((36 + dataSize).toInt())
        file.writeBytes("WAVE")
        file.writeBytes("fmt ")
        file.writeLeInt(16)
        file.writeLeShort(1)
        file.writeLeShort(channels)
        file.writeLeInt(sampleRate)
        file.writeLeInt(byteRate)
        file.writeLeShort(channels * bits / 8)
        file.writeLeShort(bits)
        file.writeBytes("data")
        file.writeLeInt(dataSize.toInt())
    }

    private fun RandomAccessFile.writeLeInt(value: Int) {
        write(value and 0xFF)
        write(value shr 8 and 0xFF)
        write(value shr 16 and 0xFF)
        write(value shr 24 and 0xFF)
    }

    private fun RandomAccessFile.writeLeShort(value: Int) {
        write(value and 0xFF)
        write(value shr 8 and 0xFF)
    }

    private companion object {
        const val VOICE_PERMISSION_REQUEST = 4417
    }
}
