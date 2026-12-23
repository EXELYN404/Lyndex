package com.exelyn.lyndex.domain.service.general

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Notification
import com.exelyn.lyndex.domain.model.PaginatedResponse
import com.exelyn.lyndex.domain.service.lyndex.LyndexNotificationService
import com.exelyn.lyndex.domain.service.federation.FederationNotificationService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.service.atelier.AtelierNotificationService
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface NotificationService {
    fun getNotifications(maxNotificationId: String? = null): Flow<Resource<PaginatedResponse<Notification>>>
    fun getUnreadCount(): Flow<Resource<Int>>
    fun markNotifications(notificationId: String): Flow<Resource<Unit>>

    fun markAllNotifications(): Flow<Resource<Unit>> = flowOf(Resource.Success(Unit))
}

@Inject
@SingleIn(AppScope::class)
class NotificationServiceDelegate(
    private val session: Session,
    private val federation: FederationNotificationService,
    private val atelier: AtelierNotificationService,
    private val lyndex: LyndexNotificationService
) : NotificationService {

    private val current: NotificationService
        get() = when (session.backendType.value) {
            BackendType.LYNDEX -> lyndex
            BackendType.ATELIER -> atelier
            else -> federation
        }

    override fun getNotifications(maxNotificationId: String?): Flow<Resource<PaginatedResponse<Notification>>> =
        current.getNotifications(maxNotificationId)

    override fun getUnreadCount(): Flow<Resource<Int>> = current.getUnreadCount()
    override fun markNotifications(notificationId: String): Flow<Resource<Unit>> = current.markNotifications(notificationId)

    override fun markAllNotifications(): Flow<Resource<Unit>> = current.markAllNotifications()

}