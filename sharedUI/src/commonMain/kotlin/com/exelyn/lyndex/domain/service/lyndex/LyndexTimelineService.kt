package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.PaginatedResponse
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.service.general.TimelineService
import com.exelyn.lyndex.domain.service.utils.Resource
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.decodeFromJsonElement

@Inject
@SingleIn(AppScope::class)
class LyndexTimelineService(
    private val api: LyndexApi
) : TimelineService {

    override fun getHomeTimeline(
        maxPostId: String?, enableReblogs: Boolean
    ): Flow<Resource<PaginatedResponse<Post>>> = flowResult {
        val element = api.rpc(
            "get_feed",
            buildJsonObject {
                put("p_limit", 30)
            }
        )
        val posts = api.json.decodeFromJsonElement<List<LyndexPostDto>>(element)
        PaginatedResponse(api.enrichPosts(posts.map { it.toPost() }), next = null)
    }

    override fun getLocalTimeline(maxPostId: String?): Flow<Resource<PaginatedResponse<Post>>> =
        explore(0)

    override fun getGlobalTimeline(maxPostId: String?): Flow<Resource<PaginatedResponse<Post>>> =
        flowResult {
            val posts = api.get<List<LyndexPostDto>>(
                "/posts",
                mapOf(
                    "select" to "id,caption,visibility,like_count,comment_count,sensitive,comments_disabled,created_at," +
                        "author:profiles!posts_author_id_fkey(id,username,display_name,avatar_url)," +
                        "media:post_media(id,url,alt_text,width,height,position)",
                    "visibility" to "eq.public",
                    "order" to "like_count.desc,created_at.desc",
                    "limit" to "30"
                )
            )
            PaginatedResponse(api.enrichPosts(posts.map { it.toPost() }), next = null)
        }

    override fun getHashtagTimeline(
        hashtag: String, maxId: String?, limit: Int
    ): Flow<Resource<PaginatedResponse<Post>>> = explore(0)

    override fun getCategoryTimeline(
        category: String, maxId: String?, limit: Int
    ): Flow<Resource<PaginatedResponse<Post>>> = explore(0)

    override fun getCameraTimeline(
        camera: String, maxId: String?, limit: Int
    ): Flow<Resource<PaginatedResponse<Post>>> = explore(0)

    override fun getLensTimeline(
        lens: String, maxId: String?, limit: Int
    ): Flow<Resource<PaginatedResponse<Post>>> = explore(0)

    override fun getFilmTimeline(
        film: String, maxId: String?, limit: Int
    ): Flow<Resource<PaginatedResponse<Post>>> = explore(0)

    private fun explore(offset: Int): Flow<Resource<PaginatedResponse<Post>>> = flowResult {
        val element = api.rpc(
            "get_explore",
            buildJsonObject {
                put("p_limit", 30)
                put("p_offset", offset)
            }
        )
        val posts = api.json.decodeFromJsonElement<List<LyndexPostDto>>(element)
        PaginatedResponse(api.enrichPosts(posts.map { it.toPost() }), next = null)
    }

    private fun <T> flowResult(block: suspend () -> T): Flow<Resource<T>> = flow {
        emit(Resource.Loading())
        try {
            emit(Resource.Success(block()))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Lyndex request failed"))
        }
    }
}
