package com.exelyn.lyndex.domain.service.federation

import com.exelyn.lyndex.domain.repository.federation.FederationApi
import com.exelyn.lyndex.domain.service.general.CollectionService
import com.exelyn.lyndex.domain.service.federation.model.request.FederationCreateCollectionRequest
import com.exelyn.lyndex.domain.service.federation.model.toDomain
import com.exelyn.lyndex.domain.service.utils.loadListResources
import com.exelyn.lyndex.domain.service.utils.loadResource
import dev.zacsweers.metro.Inject
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.MutableSharedFlow

@Inject
class FederationCollectionService(
    private val api: FederationApi
): CollectionService {

    override val collectionRefreshSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun getCollections(userId: String, page: Int) = loadListResources {
        api.getCollectionsByUserId(userId, page).map { it.toDomain() }
    }

    override fun getCollection(collectionId: String) = loadResource {
        api.getCollection(collectionId).toDomain()
    }

    override fun getPostsOfCollection(collectionId: String, page: Int) = loadListResources {
        api.getPostsOfCollection(collectionId, page).map { it.toDomain() }
    }

    override fun removePostOfCollection(collectionId: String, postId: String) = loadResource {
        api.removePostOfCollection(collectionId, postId)
    }

    override fun addPostOfCollection(collectionId: String, postId: String) = loadResource {
        api.addPostOfCollection(collectionId, postId)
    }

    override fun updateCollection(
        collectionId: String,
        title: String,
        description: String,
        visibility: String
    ) = loadResource {
        api.updateCollection(collectionId, title, description, visibility).toDomain()
    }

    override fun createCollection(
        title: String,
        description: String?,
        visibility: String?,
        sort: String?,
        sensitive: Boolean?,
        statusIds: List<String>?
    ) = loadResource {
        try {
            val res = api.createCollection(
                FederationCreateCollectionRequest(
                    title = title,
                    description = description,
                    visibility = visibility,
                    sort = sort,
                    sensitive = sensitive,
                    statusIds = statusIds
                )
            ).toDomain()
            collectionRefreshSignal.tryEmit(Unit)
            res
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.NotFound) {
                throw Exception("Creating collections is not supported on this server")
            } else {
                throw e
            }
        }
    }

    override fun deleteCollection(collectionId: String) = loadResource {
        try {
            val response = api.deleteCollection(collectionId)
            collectionRefreshSignal.tryEmit(Unit)
            response.deleted
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.NotFound) {
                throw Exception("Deleting collections is not supported on this server.")
            } else {
                throw e
            }
        }
    }
}