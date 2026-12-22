package com.exelyn.lyndex.domain.service.federation

import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.repository.federation.FederationApi
import com.exelyn.lyndex.domain.service.general.TimelineService
import com.exelyn.lyndex.domain.service.federation.model.toDomain
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.domain.service.utils.loadPaginatedListResources
import dev.zacsweers.metro.Inject

@Inject
class FederationTimelineService(
    private val api: FederationApi,
    private val prefs: UserPreferences
): TimelineService {

    override fun getHomeTimeline(maxPostId: String?, enableReblogs: Boolean) =
        loadPaginatedListResources {
            api.getHomeTimeline(maxPostId, enableReblogs).map { it.toDomain() }
        }.filterSensitive(prefs.hideSensitiveContent)

    override fun getLocalTimeline(maxPostId: String?) = loadPaginatedListResources {
        api.getLocalTimeline(maxPostId).map { it.toDomain() }
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getGlobalTimeline(maxPostId: String?) = loadPaginatedListResources {
        api.getGlobalTimeline(maxPostId).map { it.toDomain() }
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getHashtagTimeline(
        hashtag: String,
        maxId: String?,
        limit: Int
    ) = loadPaginatedListResources {
        api.getHashtagTimeline(hashtag, maxId, limit).map { it.toDomain() }
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getCategoryTimeline(
        category: String,
        maxId: String?,
        limit: Int
    ) = loadPaginatedListResources<Post> {
        emptyList()
    }

    override fun getCameraTimeline(
        camera: String,
        maxId: String?,
        limit: Int
    ) = loadPaginatedListResources<Post> {
        emptyList()
    }

    override fun getFilmTimeline(
        film: String,
        maxId: String?,
        limit: Int
    ) = loadPaginatedListResources<Post> {
        emptyList()
    }

    override fun getLensTimeline(
        lens: String,
        maxId: String?,
        limit: Int
    ) = loadPaginatedListResources<Post> {
        emptyList()
    }
}