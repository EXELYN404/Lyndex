package com.exelyn.lyndex.domain.service.federation

import com.exelyn.lyndex.domain.model.Credentials
import com.exelyn.lyndex.domain.service.general.PushSubscriptionService
import com.exelyn.lyndex.domain.service.utils.loadResource
import com.exelyn.lyndex.domain.service.atelier.model.request.SubscribePushNotificationRequest
import dev.zacsweers.metro.Inject

@Inject
class FederationPushSubscriptionService : PushSubscriptionService {
    override fun subscribe(
        subscriptionDto: SubscribePushNotificationRequest,
        credentials: Credentials
    ) = loadResource {
    }

    override suspend fun unsubscribe(credentials: Credentials) {
    }
}