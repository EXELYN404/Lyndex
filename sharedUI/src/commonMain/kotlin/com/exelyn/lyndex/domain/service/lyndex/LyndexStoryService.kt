package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Story
import com.exelyn.lyndex.domain.service.general.PostEditorService
import com.exelyn.lyndex.domain.service.general.StoryService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.KmpUri
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.last
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

@Inject
@SingleIn(AppScope::class)
class LyndexStoryService(
    private val api: LyndexApi,
    private val postEditorService: PostEditorService
) : StoryService {

    override fun getStories(): Flow<Resource<List<Story>>> = flowResult {
        val element = api.rpc("get_stories")
        api.json.decodeFromJsonElement<List<LyndexStoryDto>>(element).map { it.toStory() }
    }

    override fun publishStory(
        uri: KmpUri, caption: String, visibility: String
    ): Flow<Resource<Story>> = flowResult {
        val upload = postEditorService.uploadMedia(uri).last()
        val media = when (upload) {
            is Resource.Success -> upload.data
            is Resource.Error -> error(upload.message ?: "Could not upload story")
            is Resource.Loading -> error("Story upload did not finish")
        }
        val rows = api.post<List<LyndexCreatedStory>>(
            path = "/stories",
            body = buildJsonObject {
                put("author_id", api.currentUserId())
                put("media_url", media.url)
                put("media_type", if (media.type == "video") "video" else "image")
                put("caption", caption.take(500))
                put("visibility", if (visibility == "public") "public" else "followers")
            },
            prefer = "return=representation"
        )
        val storyId = rows.firstOrNull()?.id ?: error("Story was not created")
        val stories = api.json.decodeFromJsonElement<List<LyndexStoryDto>>(
            api.rpc("get_stories")
        )
        stories.firstOrNull { it.id == storyId }?.toStory()
            ?: error("Story was created but could not be loaded")
    }

    override fun markViewed(storyId: String): Flow<Resource<Unit>> = flowResult {
        api.rpc("mark_story_view", buildJsonObject { put("p_story", storyId) })
        Unit
    }

    override fun deleteStory(storyId: String): Flow<Resource<Unit>> = flowResult {
        api.delete(
            "/stories",
            mapOf("id" to "eq.$storyId", "author_id" to "eq.${api.currentUserId()}")
        )
        Unit
    }

    @kotlinx.serialization.Serializable
    private data class LyndexCreatedStory(val id: String)

    private fun <T> flowResult(block: suspend () -> T): Flow<Resource<T>> = flow {
        emit(Resource.Loading())
        try {
            emit(Resource.Success(block()))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Lyndex request failed"))
        }
    }
}
