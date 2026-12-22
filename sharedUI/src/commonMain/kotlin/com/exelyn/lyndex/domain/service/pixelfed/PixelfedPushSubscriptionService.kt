package com.exelyn.lyndex.domain.service.pixelfed

import com.exelyn.lyndex.domain.model.Credentials
import com.exelyn.lyndex.domain.service.general.PushSubscriptionService
import com.exelyn.lyndex.domain.service.utils.loadResource
import com.exelyn.lyndex.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import dev.zacsweers.metro.Inject

@Inject
class PixelfedPushSubscriptionService : PushSubscriptionService {
    override fun subscribe(
        subscriptionDto: SubscribePushNotificationRequest,
        credentials: Credentials
    ) = loadResource {
    }

    override suspend fun unsubscribe(credentials: Credentials) {
    }
}