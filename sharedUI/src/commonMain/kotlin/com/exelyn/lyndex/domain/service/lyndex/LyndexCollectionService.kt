package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Collection
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.service.general.CollectionService
import com.exelyn.lyndex.domain.service.utils.Resource
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow

@Inject
@SingleIn(AppScope::class)
class LyndexCollectionService : CollectionService {

    override val collectionRefreshSignal: MutableSharedFlow<Unit> =
        MutableSharedFlow(extraBufferCapacity = 1)

    override fun getCollections(userId: String, page: Int): Flow<Resource<List<Collection>>> =
        flowOfSuccess(emptyList())

    override fun getCollection(collectionId: String): Flow<Resource<Collection>> =
        flowOfError("Collections are not part of Lyndex")

    override fun getPostsOfCollection(
        collectionId: String, page: Int
    ): Flow<Resource<List<Post>>> = flowOfSuccess(emptyList())

    override fun removePostOfCollection(
        collectionId: String, postId: String
    ): Flow<Resource<String>> = flowOfError("Collections are not part of Lyndex")

    override fun addPostOfCollection(
        collectionId: String, postId: String
    ): Flow<Resource<String>> = flowOfError("Collections are not part of Lyndex")

    override fun updateCollection(
        collectionId: String, title: String, description: String, visibility: String
    ): Flow<Resource<Collection>> = flowOfError("Collections are not part of Lyndex")

    override fun createCollection(
        title: String,
        description: String?,
        visibility: String?,
        sort: String?,
        sensitive: Boolean?,
        statusIds: List<String>?
    ): Flow<Resource<Collection>> = flowOfError("Collections are not part of Lyndex")

    override fun deleteCollection(collectionId: String): Flow<Resource<Boolean>> =
        flowOfError("Collections are not part of Lyndex")

    private fun <T> flowOfSuccess(value: T): Flow<Resource<T>> = flow {
        emit(Resource.Success(value))
    }

    private fun <T> flowOfError(message: String): Flow<Resource<T>> = flow {
        emit(Resource.Error(message))
    }
}
