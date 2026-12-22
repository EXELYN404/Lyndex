package com.exelyn.lyndex.domain.service.vernissage

import com.exelyn.lyndex.domain.repository.vernissage.VernissageApi
import com.exelyn.lyndex.domain.service.general.WidgetService
import com.exelyn.lyndex.domain.service.utils.loadResource
import com.exelyn.lyndex.domain.service.utils.loadVernissagePaginatedListResources
import dev.zacsweers.metro.Inject

@Inject
class VernissageWidgetService(
    private val api: VernissageApi
) : WidgetService {
    override fun getNotifications(maxNotificationId: String?) = loadVernissagePaginatedListResources {
        api.getNotifications(maxNotificationId)
    }

    override fun getLatestImage() = loadResource {
        api.getHomeTimeline(limit = 5).data.first().toDomain()
    }
}