package com.exelyn.lyndex.domain.service.atelier

import com.exelyn.lyndex.domain.repository.atelier.AtelierApi
import com.exelyn.lyndex.domain.service.general.NotificationService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.service.utils.loadResource
import com.exelyn.lyndex.domain.service.utils.loadAtelierPaginatedListResources
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
class AtelierNotificationService(
    private val api: AtelierApi
) : NotificationService {
    override fun getNotifications(maxNotificationId: String?) = loadAtelierPaginatedListResources {
        api.getNotifications(maxNotificationId)
    }

    override fun getUnreadCount(): Flow<Resource<Int>> = loadResource {
        api.unreadNotificationsCount().toDomain()
    }

    override fun markNotifications(notificationId: String): Flow<Resource<Unit>> = loadResource {
        api.markNotifications(notificationId)
    }
}