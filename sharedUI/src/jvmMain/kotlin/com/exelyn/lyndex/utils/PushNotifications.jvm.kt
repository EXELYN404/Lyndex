package com.exelyn.lyndex.utils

import com.exelyn.lyndex.domain.model.Credentials
import com.exelyn.lyndex.domain.service.general.PushSubscriptionService

actual suspend fun registerPushNotifications(
    context: Any?,
    pushSubscriptionService: PushSubscriptionService,
    credentials: Credentials,
    distributorPreference: String,
    setDistributorPreference: (distributor: String) -> Unit
) {
}
