package com.exelyn.lyndex.domain.service.general

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Notification
import com.exelyn.lyndex.domain.model.PaginatedResponse
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.service.lyndex.LyndexWidgetService
import com.exelyn.lyndex.domain.service.federation.FederationWidgetService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.service.atelier.AtelierWidgetService
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

interface WidgetService {
    fun getNotifications(maxNotificationId: String? = null): Flow<Resource<PaginatedResponse<Notification>>>

    fun getLatestImage(): Flow<Resource<Post>>
}

@Inject
@SingleIn(AppScope::class)
class WidgetServiceDelegate(
    private val session: Session,
    private val federation: FederationWidgetService,
    private val atelier: AtelierWidgetService,
    private val lyndex: LyndexWidgetService
) : WidgetService {

    private val current: WidgetService
        get() = when (session.backendType.value) {
            BackendType.LYNDEX -> lyndex
            BackendType.ATELIER -> atelier
            else -> federation
        }

    override fun getNotifications(maxNotificationId: String?): Flow<Resource<PaginatedResponse<Notification>>> =
        current.getNotifications(maxNotificationId)

    override fun getLatestImage(): Flow<Resource<Post>> = current.getLatestImage()

}