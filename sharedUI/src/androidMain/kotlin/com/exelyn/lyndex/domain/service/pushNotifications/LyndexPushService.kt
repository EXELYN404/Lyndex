package com.exelyn.lyndex.domain.service.pushNotifications

import co.touchlab.kermit.Logger
import com.exelyn.lyndex.MyApplication.Companion.appComponent
import com.exelyn.lyndex.domain.model.PushNotification
import com.exelyn.lyndex.domain.service.general.BackendType
import com.exelyn.lyndex.domain.service.general.PushSubscriptionService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.service.vernissage.model.VernissagePushPayloadDto
import com.exelyn.lyndex.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import com.exelyn.lyndex.utils.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.unifiedpush.android.connector.FailedReason
import org.unifiedpush.android.connector.PushService
import org.unifiedpush.android.connector.data.PushEndpoint
import org.unifiedpush.android.connector.data.PushMessage
import org.unifiedpush.android.connector.keys.DefaultKeyManager


class LyndexPushService : PushService() {
    private val context = this

    private val pushSubscriptionRepository: PushSubscriptionService
        get() = appComponent.pushSubscriptionService

    override fun onNewEndpoint(endpoint: PushEndpoint, instance: String) {
        Logger.d(tag="LyndexPush") { "new endpoint" + endpoint.url }
        val keyManager = DefaultKeyManager(context)
        val publicKeySet = keyManager.getPublicKeySet(instance) ?: return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                Logger.d(tag = "LyndexPush") { "About to subscribe for $instance" }
                val availableSessions = appComponent.authService.getAvailableSessions()
                val targetCreds = availableSessions.sessions.values.firstOrNull {
                    it.key() == instance
                }
                if (targetCreds == null || targetCreds.backendType != BackendType.VERNISSAGE) {
                    Logger.d(tag = "LyndexPush") { "Skipping subscribe: no Vernissage session for $instance" }
                    return@launch
                }

                pushSubscriptionRepository.subscribe(
                    SubscribePushNotificationRequest(
                        endpoint = endpoint.url,
                        userAgentPublicKey = publicKeySet.pubKey,
                        auth = publicKeySet.auth
                    ),
                    credentials = targetCreds
                ).collect { resource ->
                    when (resource) {
                        is Resource.Loading -> Logger.d(tag = "LyndexPush") { "Subscribe: loading" }
                        is Resource.Success -> Logger.d(tag = "LyndexPush") { "Subscribe: success" }
                        is Resource.Error -> Logger.e(tag = "LyndexPush") { "Subscribe: error - ${resource.message}" }
                    }
                }
            } catch (e: Exception) {
                Logger.e(tag = "LyndexPush", throwable = e) { "Subscribe threw" }
            }
        }
    }

    override fun onMessage(message: PushMessage, instance: String) {
        if (!message.decrypted) {
            Logger.w(tag = "LyndexPush") { "Received undecrypted push message for $instance" }
            return
        }
        val payloadText = message.content.toString(Charsets.UTF_8)
        Logger.d(tag = "LyndexPush") { "message" }
        Logger.d(tag = "LyndexPush") { payloadText }
        appComponent.pushNotificationIntentHandler.onPushActivity()
        val notification = decodeMessage(payloadText)
        if (notification != null) {
            Notifier(context).showNotification(notification, accountId = instance)
        }
    }

    override fun onRegistrationFailed(
        reason: FailedReason,
        instance: String
    ) {
        Logger.d(tag="LyndexPush") {
            "registration failed: " + reason.name
        }
    }

    override fun onUnregistered(instance: String) {
    }

    private fun decodeMessage(message: String): PushNotification? {
        val payload = try {
            Json.decodeFromString<VernissagePushPayloadDto>(message)
        } catch (e: Exception) {
            Logger.e(tag = "LyndexPush", throwable = e) { "Failed to parse push payload" }
            return null
        }
        return payload.toDomain()
    }
}