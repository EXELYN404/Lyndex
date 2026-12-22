package com.exelyn.lyndex.domain.service.atelier

import com.exelyn.lyndex.domain.repository.atelier.AtelierApi
import com.exelyn.lyndex.domain.service.general.TimelineService
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.domain.service.utils.loadAtelierPaginatedListResources
import dev.zacsweers.metro.Inject
import io.ktor.http.encodeURLPath

@Inject
class AtelierTimelineService(
    private val api: AtelierApi,
    private val prefs: UserPreferences
) : TimelineService {

    override fun getHomeTimeline(maxPostId: String?, enableReblogs: Boolean) =
        loadAtelierPaginatedListResources {
            api.getHomeTimeline(maxPostId)
        }.filterSensitive(prefs.hideSensitiveContent)

    override fun getLocalTimeline(maxPostId: String?) = loadAtelierPaginatedListResources {
        api.getLocalTimeline(maxPostId)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getGlobalTimeline(maxPostId: String?) = loadAtelierPaginatedListResources {
        api.getGlobalTimeline(maxPostId)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getHashtagTimeline(
        hashtag: String,
        maxId: String?,
        limit: Int
    ) = loadAtelierPaginatedListResources {
        api.getHashtagTimeline(hashtag, maxId, limit)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getCategoryTimeline(
        category: String,
        maxId: String?,
        limit: Int
    ) = loadAtelierPaginatedListResources {
        api.getCategoryTimeline(category, maxId, limit)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getCameraTimeline(
        camera: String,
        maxId: String?,
        limit: Int
    ) = loadAtelierPaginatedListResources {
        api.getCameraTimeline(camera.encodeURLPath(encodeSlash = true), maxId, limit)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getLensTimeline(
        lens: String,
        maxId: String?,
        limit: Int
    ) = loadAtelierPaginatedListResources {

        api.getLensTimeline(lens.encodeURLPath(encodeSlash = true), maxId, limit)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getFilmTimeline(
        film: String,
        maxId: String?,
        limit: Int
    ) = loadAtelierPaginatedListResources {
        api.getFilmTimeline(film.encodeURLPath(encodeSlash = true), maxId, limit)
    }.filterSensitive(prefs.hideSensitiveContent)
}