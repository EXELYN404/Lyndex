package com.exelyn.lyndex.domain.service.federation

import com.exelyn.lyndex.domain.repository.federation.FederationApi
import com.exelyn.lyndex.domain.service.general.WidgetService
import com.exelyn.lyndex.domain.service.federation.model.toDomain
import com.exelyn.lyndex.domain.service.utils.loadPaginatedListResources
import com.exelyn.lyndex.domain.service.utils.loadResource
import dev.zacsweers.metro.Inject

@Inject
class FederationWidgetService(
    private val api: FederationApi
) : WidgetService {
    override fun getNotifications(maxNotificationId: String?) = loadPaginatedListResources {
        api.getNotifications(maxNotificationId).map { it.toDomain() }
    }

    override fun getLatestImage() = loadResource {
        api.getHomeTimeline(limit = 5).first { post -> post.mediaAttachments[0].type == "image" }.toDomain()
    }
}