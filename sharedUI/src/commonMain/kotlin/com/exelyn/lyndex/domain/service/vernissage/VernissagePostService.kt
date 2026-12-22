package com.exelyn.lyndex.domain.service.vernissage

import com.exelyn.lyndex.domain.model.NewReport
import com.exelyn.lyndex.domain.model.PaginatedResponse
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.model.PostContext
import com.exelyn.lyndex.domain.model.ReportResponse
import com.exelyn.lyndex.domain.repository.vernissage.VernissageApi
import com.exelyn.lyndex.domain.service.general.AuthService
import com.exelyn.lyndex.domain.service.general.PostService
import com.exelyn.lyndex.domain.service.general.ReplyChildrenState
import com.exelyn.lyndex.domain.service.general.ReplyNode
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.service.utils.loadResource
import com.exelyn.lyndex.domain.service.utils.loadVernissagePaginatedListResources
import com.exelyn.lyndex.domain.service.vernissage.model.VernissageNewReplyDto
import com.exelyn.lyndex.domain.service.vernissage.model.toDomain
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json

@Inject
class VernissagePostService(
    private val api: VernissageApi,
    private val prefs: UserPreferences,
    private val authService: AuthService,
    private val json: Json
) : PostService {
    override fun getPostById(postId: String) = loadResource {
        api.getPostById(postId).toDomain()
    }

    override fun getOwnPosts(
        maxPostId: String?, limit: Int
    ): Flow<Resource<PaginatedResponse<Post>>> {
        val current = authService.getCurrentSession()
        return if (current == null) {
            flowOf(Resource.Error("No account found"))
        } else {
            getPostsByAccountId(current.username, maxPostId, limit)
        }
    }

    override fun getPostsOfAccount(
        accountId: String, username: String, maxPostId: String?, limit: Int
    ) = getPostsByAccountId(username, maxPostId, limit).filterSensitive(prefs.hideSensitiveContent)

    private fun getPostsByAccountId(
        identifier: String, maxPostId: String?, limit: Int
    ) = loadVernissagePaginatedListResources {
        if (maxPostId == null) {

            coroutineScope {
                val onlyPinnedDeferred = async { api.getPostsByAccount(identifier, null, limit, true) }
                val notPinnedDeferred = async { api.getPostsByAccount(identifier, null, limit, false) }

                val onlyPinned = onlyPinnedDeferred.await()
                val notPinned = notPinnedDeferred.await()

                val allPosts = notPinned.copy(data = onlyPinned.data + notPinned.data)
                allPosts
            }
        } else {
            api.getPostsByAccount(identifier, maxPostId, limit)
        }
    }

    override fun getLikedPosts(maxId: String?) = loadVernissagePaginatedListResources {
        api.getLikedPosts(maxId)
    }

    override fun createReply(postId: String, content: String) = loadResource {
        val dto = VernissageNewReplyDto(note = content, replyToStatusId = postId)
        api.createReply(json.encodeToString(dto)).toDomain()
    }

    override fun getReplies(postId: String) = loadResource {
        val context = api.getReplies(postId).toDomain()
        val result = buildTree(context.descendants, rootId = postId)
        result
    }

    private fun buildTree(descendants: List<Post>, rootId: String): List<ReplyNode> {
        val byParent = descendants.groupBy { it.inReplyToId ?: rootId }

        fun buildNode(post: Post): ReplyNode = ReplyNode(
            post = post,
            knownReplyCount = post.replyCount,
            childrenState = ReplyChildrenState.Loaded(
                (byParent[post.id] ?: emptyList())
                    .sortedBy { it.createdAt }
                    .map { buildNode(it) }
            )
        )

        return (byParent[rootId] ?: emptyList())
            .sortedBy { it.createdAt }
            .map { buildNode(it) }
    }

    override fun postContext(postId: String): Flow<Resource<PostContext>> = loadResource {
        api.getReplies(postId).toDomain()
    }

    override fun likePost(postId: String) = loadResource {
        api.likePost(postId).toDomain()
    }

    override fun unlikePost(postId: String) = loadResource {
        api.unlikePost(postId).toDomain()
    }

    override fun reblogPost(postId: String) = loadResource {
        api.reblogPost(postId).toDomain()
    }

    override fun unreblogPost(postId: String) = loadResource {
        api.unreblogPost(postId).toDomain()
    }

    override fun bookmarkPost(postId: String) = loadResource {
        api.bookmarkPost(postId).toDomain()
    }

    override fun unBookmarkPost(postId: String) = loadResource {
        api.unbookmarkPost(postId).toDomain()
    }

    override fun getBookmarkedPosts(cursor: String?) = loadVernissagePaginatedListResources {
        api.getBookmarkedPosts(cursor)
    }

    //TODO: implement reporting
    override fun reportPost(reportBody: NewReport) = loadResource {
        ReportResponse("", 0)
        // api.reportPost(json.encodeToString(reportBody)).toDomain()
    }

    override fun pinPost(postId: String): Flow<Resource<Post>> = loadResource {
        api.pinPost(postId).toDomain()
    }

    override fun unpinPost(postId: String): Flow<Resource<Post>> = loadResource {
        api.unpinPost(postId).toDomain()
    }

    override fun getLikedBy(postId: String) = loadVernissagePaginatedListResources {
        api.getFavourited(postId)
    }
}