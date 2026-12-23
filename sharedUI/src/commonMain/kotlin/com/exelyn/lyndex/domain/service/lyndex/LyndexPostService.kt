package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.NewReport
import com.exelyn.lyndex.domain.model.PaginatedResponse
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.model.PostContext
import com.exelyn.lyndex.domain.model.ReportResponse
import com.exelyn.lyndex.domain.service.general.PostService
import com.exelyn.lyndex.domain.service.general.ReplyChildrenState
import com.exelyn.lyndex.domain.service.general.ReplyNode
import com.exelyn.lyndex.domain.service.utils.Resource
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

@Inject
@SingleIn(AppScope::class)
class LyndexPostService(
    private val api: LyndexApi
) : PostService {

    override fun getPostById(postId: String): Flow<Resource<Post>> = flowResult {
        val element = api.rpc("get_post", buildJsonObject { put("p_post_id", postId) })
        val dto = api.json.decodeFromJsonElement<LyndexPostDto?>(element)
            ?: error("Post not found")
        api.enrichPosts(listOf(dto.toPost())).first()
    }

    override fun getOwnPosts(
        maxPostId: String?, limit: Int
    ): Flow<Resource<PaginatedResponse<Post>>> = postsOf(api.currentUsername(), limit)

    override fun getPostsOfAccount(
        accountId: String, username: String, maxPostId: String?, limit: Int
    ): Flow<Resource<PaginatedResponse<Post>>> = postsOf(username.ifBlank { accountId }, limit)

    override fun getLikedPosts(maxId: String?): Flow<Resource<PaginatedResponse<Post>>> =
        postsForReactionTable("likes")

    override fun createReply(postId: String, content: String): Flow<Resource<Post>> =
        createReplyInternal(postId, null, content)

    override fun createReplyTo(
        postId: String, parentReplyId: String, content: String
    ): Flow<Resource<Post>> = createReplyInternal(postId, parentReplyId, content)

    override fun toggleCommentLike(commentId: String): Flow<Resource<Int>> = flowResult {
        val element = api.rpc(
            "toggle_comment_like",
            buildJsonObject { put("p_comment", commentId) }
        )
        api.json.decodeFromJsonElement<Int>(element)
    }

    private fun createReplyInternal(
        postId: String, parentReplyId: String?, content: String
    ): Flow<Resource<Post>> = flowResult {
        val flags = api.get<List<LyndexPostFlags>>(
            "/posts",
            mapOf("select" to "comments_disabled", "id" to "eq.$postId")
        ).firstOrNull()
        if (flags?.commentsDisabled == true) error("Comments are disabled for this post")
        // The insert response has author_id, not the embedded author that LyndexCommentDto needs.
        api.post<List<JsonElementHolder>>(
            path = "/comments",
            body = buildJsonObject {
                put("post_id", postId)
                put("author_id", api.currentUserId())
                put("body", content)
                if (parentReplyId != null) put("parent_id", parentReplyId)
            },
            prefer = "return=representation"
        )
        val element = api.rpc("get_post", buildJsonObject { put("p_post_id", postId) })
        val created = api.json.decodeFromJsonElement<LyndexPostDto?>(element)?.toPost()
            ?: error("Post not found")
        api.enrichPosts(listOf(created)).first()
    }

    override fun getReplies(postId: String): Flow<Resource<List<ReplyNode>>> = flowResult {
        val comments = comments(postId)
        val byParent = comments.groupBy { it.parentId }
        fun childrenOf(parentId: String?): List<ReplyNode> =
            byParent[parentId].orEmpty().sortedBy { it.createdAt }.map { comment ->
                val children = childrenOf(comment.id)
                ReplyNode(
                    post = comment.toPost(),
                    knownReplyCount = comment.replyCount,
                    childrenState = if (children.isEmpty()) {
                        ReplyChildrenState.NotLoaded
                    } else {
                        ReplyChildrenState.Loaded(children)
                    }
                )
            }
        childrenOf(null)
    }

    override fun postContext(postId: String): Flow<Resource<PostContext>> = flowResult {
        PostContext(
            ancestors = emptyList(),
            descendants = comments(postId).map { it.toPost() }
        )
    }

    override fun likePost(postId: String): Flow<Resource<Post>> = flowResult {
        runCatching {
            api.post<List<JsonElementHolder>>(
                path = "/likes",
                body = buildJsonObject {
                    put("post_id", postId)
                    put("user_id", api.currentUserId())
                },
                prefer = "return=representation"
            )
        }
        engagedPost(postId)
    }

    override fun unlikePost(postId: String): Flow<Resource<Post>> = flowResult {
        api.delete(
            "/likes",
            mapOf("post_id" to "eq.$postId", "user_id" to "eq.${api.currentUserId()}")
        )
        engagedPost(postId)
    }

    override fun reblogPost(postId: String): Flow<Resource<Post>> =
        flowOfError("Reposts are not part of Lyndex")

    override fun unreblogPost(postId: String): Flow<Resource<Post>> =
        flowOfError("Reposts are not part of Lyndex")

    override fun bookmarkPost(postId: String): Flow<Resource<Post>> = flowResult {
        runCatching {
            api.post<List<JsonElementHolder>>(
                path = "/bookmarks",
                body = buildJsonObject {
                    put("post_id", postId)
                    put("user_id", api.currentUserId())
                },
                prefer = "return=representation"
            )
        }
        engagedPost(postId)
    }

    override fun unBookmarkPost(postId: String): Flow<Resource<Post>> = flowResult {
        api.delete(
            "/bookmarks",
            mapOf("post_id" to "eq.$postId", "user_id" to "eq.${api.currentUserId()}")
        )
        engagedPost(postId)
    }

    override fun getBookmarkedPosts(cursor: String?): Flow<Resource<PaginatedResponse<Post>>> =
        postsForReactionTable("bookmarks")

    override fun reportPost(reportBody: NewReport): Flow<Resource<ReportResponse>> =
        flowOfError("Reports are not available yet")

    override fun pinPost(postId: String): Flow<Resource<Post>> =
        flowOfError("Pinning is not part of Lyndex")

    override fun unpinPost(postId: String): Flow<Resource<Post>> =
        flowOfError("Pinning is not part of Lyndex")

    override fun getLikedBy(postId: String): Flow<Resource<PaginatedResponse<Account>>> = flowResult {
        val rows = api.get<List<LyndexLikeRow>>(
            "/likes",
            mapOf(
                "select" to "user:profiles!likes_user_id_fkey(id,username,display_name,avatar_url)",
                "post_id" to "eq.$postId"
            )
        )
        PaginatedResponse(rows.mapNotNull { it.user?.toAccount() })
    }

    private fun postsOf(username: String, limit: Int): Flow<Resource<PaginatedResponse<Post>>> =
        flowResult {
            val element = api.rpc(
                "get_profile_posts",
                buildJsonObject {
                    put("p_username", username)
                    put("p_limit", limit)
                }
            )
            val posts = api.json.decodeFromJsonElement<List<LyndexPostDto>>(element)
            PaginatedResponse(api.enrichPosts(posts.map { it.toPost() }))
        }

    private fun postsForReactionTable(
        table: String
    ): Flow<Resource<PaginatedResponse<Post>>> = flowResult {
        val rows = api.get<List<LyndexReactionPostRow>>(
            "/$table",
            mapOf(
                "select" to "post:posts!${table}_post_id_fkey(" +
                    "*,author:profiles!posts_author_id_fkey(id,username,display_name,avatar_url)," +
                    "media:post_media(id,url,alt_text,width,height,position))",
                "user_id" to "eq.${api.currentUserId()}",
                "order" to "created_at.desc",
                "limit" to "50"
            )
        )
        PaginatedResponse(api.enrichPosts(rows.mapNotNull { it.post?.toPost() }))
    }

    private suspend fun comments(postId: String): List<LyndexCommentDto> {
        val element = api.rpc("get_comments", buildJsonObject { put("p_post", postId) })
        return api.json.decodeFromJsonElement(element)
    }

    private suspend fun engagedPost(postId: String): Post =
        api.enrichPosts(listOf(getPost(postId))).first()

    private suspend fun getPost(postId: String): Post {
        val element = api.rpc("get_post", buildJsonObject { put("p_post_id", postId) })
        return api.json.decodeFromJsonElement<LyndexPostDto?>(element)?.toPost()
            ?: error("Post not found")
    }

    private fun <T> flowResult(block: suspend () -> T): Flow<Resource<T>> = flow {
        emit(Resource.Loading())
        try {
            emit(Resource.Success(block()))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Lyndex request failed"))
        }
    }

    private fun <T> flowOfSuccess(value: T): Flow<Resource<T>> = flow {
        emit(Resource.Success(value))
    }

    private fun <T> flowOfError(message: String): Flow<Resource<T>> = flow {
        emit(Resource.Error(message))
    }

    @kotlinx.serialization.Serializable
    private data class JsonElementHolder(val ok: Boolean = true)

    @kotlinx.serialization.Serializable
    private data class LyndexPostIdRow(
        @kotlinx.serialization.SerialName("post_id") val postId: String
    )
}


@kotlinx.serialization.Serializable
private data class LyndexPostFlags(
    @kotlinx.serialization.SerialName("comments_disabled") val commentsDisabled: Boolean = false
)
