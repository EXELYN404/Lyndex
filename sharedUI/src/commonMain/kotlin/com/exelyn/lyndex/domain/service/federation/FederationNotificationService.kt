package com.exelyn.lyndex.domain.service.federation

import com.exelyn.lyndex.domain.model.Notification
import com.exelyn.lyndex.domain.model.NotificationType
import com.exelyn.lyndex.domain.repository.federation.FederationApi
import com.exelyn.lyndex.domain.service.general.NotificationService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.service.utils.loadPaginatedListResources
import com.exelyn.lyndex.domain.service.utils.loadResource
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow

@Inject
class FederationNotificationService(
    private val api: FederationApi
) : NotificationService {
    override fun getNotifications(maxNotificationId: String?) = loadPaginatedListResources {
        if (maxNotificationId == null) {
            coroutineScope {
                val notificationsDeferred = async {api.getNotifications()}
                val followRequestsDeferred = async {api.getFollowRequests()}

                val notifications = notificationsDeferred.await()
                val followRequests = followRequestsDeferred.await()

                val notificationsList = notifications.map { it.toDomain() }.toMutableList()
                val followRequestsNotifications = followRequests.map {
                    Notification(
                        account = it.toDomain(),
                        createdAt = "",
                        id = it.id,
                        post = null,
                        type = NotificationType.FOLLOW_REQUEST
                    )
                }
                notificationsList.addAll(0, followRequestsNotifications)
                notificationsList
            }
        } else {
            api.getNotifications(maxNotificationId).map { it.toDomain() }
        }
    }

    override fun getUnreadCount(): Flow<Resource<Int>> = loadResource {
        0
    }

    override fun markNotifications(notificationId: String): Flow<Resource<Unit>> = loadResource {
    }
}