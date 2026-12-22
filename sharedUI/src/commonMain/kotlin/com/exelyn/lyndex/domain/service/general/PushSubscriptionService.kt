package com.exelyn.lyndex.domain.service.general

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Credentials
import com.exelyn.lyndex.domain.service.federation.FederationPushSubscriptionService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.service.atelier.AtelierPushSubscriptionService
import com.exelyn.lyndex.domain.service.atelier.model.request.SubscribePushNotificationRequest
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

interface PushSubscriptionService {
    fun subscribe(
        subscriptionDto: SubscribePushNotificationRequest,
        credentials: Credentials
    ): Flow<Resource<Unit>>

    suspend fun unsubscribe(credentials: Credentials)
}

@Inject
@SingleIn(AppScope::class)
class PushSubscriptionServiceDelegate(
    private val federation: FederationPushSubscriptionService,
    private val atelier: AtelierPushSubscriptionService
) : PushSubscriptionService {

    override fun subscribe(
        subscriptionDto: SubscribePushNotificationRequest,
        credentials: Credentials
    ) = when (credentials.backendType) {
        BackendType.ATELIER -> atelier.subscribe(subscriptionDto, credentials)
        BackendType.FEDERATION -> federation.subscribe(subscriptionDto, credentials)
        BackendType.LYNDEX -> kotlinx.coroutines.flow.flowOf(com.exelyn.lyndex.domain.service.utils.Resource.Success(Unit))
    }

    override suspend fun unsubscribe(credentials: Credentials) = when (credentials.backendType) {
        BackendType.ATELIER -> atelier.unsubscribe(credentials)
        BackendType.FEDERATION -> federation.unsubscribe(credentials)
        BackendType.LYNDEX -> Unit
    }
}
