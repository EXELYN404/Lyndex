package com.exelyn.lyndex.utils

import com.exelyn.lyndex.domain.model.Credentials
import com.exelyn.lyndex.domain.service.general.PushSubscriptionService
import com.exelyn.lyndex.domain.service.general.toCapabilities

expect suspend fun registerPushNotifications(
    context: Any?,
    pushSubscriptionService: PushSubscriptionService,
    credentials: Credentials,
    distributorPreference: String,
    setDistributorPreference: (distributor: String) -> Unit
)

suspend fun registerPushNotificationsForSessions(
    context: Any?,
    pushSubscriptionService: PushSubscriptionService,
    sessions: Collection<Credentials>,
    distributorPreference: String,
    setDistributorPreference: (distributor: String) -> Unit
) {
    for (sessionCreds in sessions) {
        if (!sessionCreds.backendType.toCapabilities().general.supportsPushNotifications) {
            continue
        }
        registerPushNotifications(
            context = context,
            pushSubscriptionService = pushSubscriptionService,
            credentials = sessionCreds,
            distributorPreference = distributorPreference,
            setDistributorPreference = setDistributorPreference
        )
    }
}
