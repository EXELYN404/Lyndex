package com.exelyn.lyndex.domain.service.general

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Story
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.KmpUri
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

interface StoryService {
    fun getStories(): Flow<Resource<List<Story>>>

    fun publishStory(
        uri: KmpUri, caption: String, visibility: String = "followers"
    ): Flow<Resource<Story>>

    fun markViewed(storyId: String): Flow<Resource<Unit>>

    fun deleteStory(storyId: String): Flow<Resource<Unit>>

    fun unpublished(): Flow<Resource<List<Story>>> = flow {
        emit(Resource.Error("Stories are not available on this backend"))
    }
}

@Inject
@SingleIn(AppScope::class)
class StoryServiceDelegate(
    private val session: Session,
    private val lyndex: com.exelyn.lyndex.domain.service.lyndex.LyndexStoryService
) : StoryService {
    private val current: StoryService
        get() = if (session.backendType.value == BackendType.LYNDEX) lyndex else object : StoryService {
            override fun getStories(): Flow<Resource<List<Story>>> = unpublished()
            override fun publishStory(
                uri: KmpUri, caption: String, visibility: String
            ): Flow<Resource<Story>> = flow {
                emit(Resource.Error("Stories are not available on this backend"))
            }
            override fun markViewed(storyId: String): Flow<Resource<Unit>> = flow {
                emit(Resource.Error("Stories are not available on this backend"))
            }
            override fun deleteStory(storyId: String): Flow<Resource<Unit>> = flow {
                emit(Resource.Error("Stories are not available on this backend"))
            }
        }

    override fun getStories(): Flow<Resource<List<Story>>> = current.getStories()
    override fun publishStory(uri: KmpUri, caption: String, visibility: String) =
        current.publishStory(uri, caption, visibility)
    override fun markViewed(storyId: String): Flow<Resource<Unit>> = current.markViewed(storyId)
    override fun deleteStory(storyId: String): Flow<Resource<Unit>> = current.deleteStory(storyId)
}
