package com.exelyn.lyndex.domain.service.atelier

import com.exelyn.lyndex.domain.repository.atelier.AtelierApi
import com.exelyn.lyndex.domain.service.general.WidgetService
import com.exelyn.lyndex.domain.service.utils.loadResource
import com.exelyn.lyndex.domain.service.utils.loadAtelierPaginatedListResources
import dev.zacsweers.metro.Inject

@Inject
class AtelierWidgetService(
    private val api: AtelierApi
) : WidgetService {
    override fun getNotifications(maxNotificationId: String?) = loadAtelierPaginatedListResources {
        api.getNotifications(maxNotificationId)
    }

    override fun getLatestImage() = loadResource {
        api.getHomeTimeline(limit = 5).data.first().toDomain()
    }
}