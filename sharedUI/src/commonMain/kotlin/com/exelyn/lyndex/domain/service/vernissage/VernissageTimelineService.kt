package com.exelyn.lyndex.domain.service.vernissage

import com.exelyn.lyndex.domain.repository.vernissage.VernissageApi
import com.exelyn.lyndex.domain.service.general.TimelineService
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.domain.service.utils.loadVernissagePaginatedListResources
import dev.zacsweers.metro.Inject
import io.ktor.http.encodeURLPath

@Inject
class VernissageTimelineService(
    private val api: VernissageApi,
    private val prefs: UserPreferences
) : TimelineService {

    override fun getHomeTimeline(maxPostId: String?, enableReblogs: Boolean) =
        loadVernissagePaginatedListResources {
            api.getHomeTimeline(maxPostId)
        }.filterSensitive(prefs.hideSensitiveContent)

    override fun getLocalTimeline(maxPostId: String?) = loadVernissagePaginatedListResources {
        api.getLocalTimeline(maxPostId)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getGlobalTimeline(maxPostId: String?) = loadVernissagePaginatedListResources {
        api.getGlobalTimeline(maxPostId)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getHashtagTimeline(
        hashtag: String,
        maxId: String?,
        limit: Int
    ) = loadVernissagePaginatedListResources {
        api.getHashtagTimeline(hashtag, maxId, limit)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getCategoryTimeline(
        category: String,
        maxId: String?,
        limit: Int
    ) = loadVernissagePaginatedListResources {
        api.getCategoryTimeline(category, maxId, limit)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getCameraTimeline(
        camera: String,
        maxId: String?,
        limit: Int
    ) = loadVernissagePaginatedListResources {
        api.getCameraTimeline(camera.encodeURLPath(encodeSlash = true), maxId, limit)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getLensTimeline(
        lens: String,
        maxId: String?,
        limit: Int
    ) = loadVernissagePaginatedListResources {

        api.getLensTimeline(lens.encodeURLPath(encodeSlash = true), maxId, limit)
    }.filterSensitive(prefs.hideSensitiveContent)

    override fun getFilmTimeline(
        film: String,
        maxId: String?,
        limit: Int
    ) = loadVernissagePaginatedListResources {
        api.getFilmTimeline(film.encodeURLPath(encodeSlash = true), maxId, limit)
    }.filterSensitive(prefs.hideSensitiveContent)
}