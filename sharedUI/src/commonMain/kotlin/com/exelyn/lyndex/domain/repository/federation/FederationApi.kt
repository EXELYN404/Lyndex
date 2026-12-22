package com.exelyn.lyndex.domain.repository.federation

import com.exelyn.lyndex.domain.model.FediseaInstance
import com.exelyn.lyndex.domain.model.FediseaServersResponse
import com.exelyn.lyndex.domain.model.FediseaSoftware
import com.exelyn.lyndex.domain.model.NewReply
import com.exelyn.lyndex.domain.service.federation.model.FederationAccountDto
import com.exelyn.lyndex.domain.service.federation.model.FederationChatDto
import com.exelyn.lyndex.domain.service.federation.model.FederationCollectionDto
import com.exelyn.lyndex.domain.service.federation.model.FederationConversationDto
import com.exelyn.lyndex.domain.service.federation.model.FederationDeleteCollectionResponseDto
import com.exelyn.lyndex.domain.service.federation.model.FederationDeleteMessageResponseDto
import com.exelyn.lyndex.domain.service.federation.model.FederationDirectConversationsResponseDto
import com.exelyn.lyndex.domain.service.federation.model.FederationDirectMessageItemDto
import com.exelyn.lyndex.domain.service.federation.model.FederationDirectMessagesResponseDto
import com.exelyn.lyndex.domain.service.federation.model.FederationInstanceDto
import com.exelyn.lyndex.domain.service.federation.model.FederationMediaAttachmentDto
import com.exelyn.lyndex.domain.service.federation.model.FederationNodeInfoDto
import com.exelyn.lyndex.domain.service.federation.model.FederationNotificationDto
import com.exelyn.lyndex.domain.service.federation.model.FederationPlaceDto
import com.exelyn.lyndex.domain.service.federation.model.FederationPostContextDto
import com.exelyn.lyndex.domain.service.federation.model.FederationPostDto
import com.exelyn.lyndex.domain.service.federation.model.FederationPostsForPlaceDto
import com.exelyn.lyndex.domain.service.federation.model.FederationReadConversationRequest
import com.exelyn.lyndex.domain.service.federation.model.FederationReadConversationResponseDto
import com.exelyn.lyndex.domain.service.federation.model.FederationRelatedHashtagDto
import com.exelyn.lyndex.domain.service.federation.model.FederationRelationshipDto
import com.exelyn.lyndex.domain.service.federation.model.FederationReportResponseDto
import com.exelyn.lyndex.domain.service.federation.model.FederationSearchDto
import com.exelyn.lyndex.domain.service.federation.model.FederationSendMessageRequestDto
import com.exelyn.lyndex.domain.service.federation.model.FederationSettingsDto
import com.exelyn.lyndex.domain.service.federation.model.FederationStartConversationRequestDto
import com.exelyn.lyndex.domain.service.federation.model.FederationTagDto
import com.exelyn.lyndex.domain.service.federation.model.FederationUnreadCountDto
import com.exelyn.lyndex.domain.service.federation.model.request.FederationCreateCollectionRequest
import com.exelyn.lyndex.domain.service.federation.model.request.FederationNewPostRequest
import com.exelyn.lyndex.domain.service.federation.model.request.FederationNewReportRequest
import com.exelyn.lyndex.domain.service.federation.model.request.FederationUpdateUserRequest
import de.jensklingenberg.ktorfit.Call
import de.jensklingenberg.ktorfit.http.Body
import de.jensklingenberg.ktorfit.http.DELETE
import de.jensklingenberg.ktorfit.http.Field
import de.jensklingenberg.ktorfit.http.FormUrlEncoded
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Headers
import de.jensklingenberg.ktorfit.http.POST
import de.jensklingenberg.ktorfit.http.PUT
import de.jensklingenberg.ktorfit.http.Path
import de.jensklingenberg.ktorfit.http.Query
import de.jensklingenberg.ktorfit.http.Url
import io.ktor.client.request.forms.MultiPartFormDataContent

interface FederationApi {
    companion object {
        const val HASHTAG_TIMELINE_POSTS_LIMIT = 20
        const val HOME_TIMELINE_POSTS_LIMIT = 20
        const val LOCAL_TIMELINE_POSTS_LIMIT = 20
        const val GLOBAL_TIMELINE_POSTS_LIMIT = 20
        const val NOTIFICATIONS_LIMIT = 40
        const val LIKED_POSTS_LIMIT = 40
        const val PROFILE_POSTS_LIMIT = 18
        const val LIKED_BY_LIMIT = 40
        const val FOLLOWERS_LIMIT = 40
        const val BOOKMARKED_LIMIT = 18
    }

    // Discover
    @GET("api/v1.1/discover/posts/trending")
    suspend fun getTrendingPosts(@Query("range") range: String): List<FederationPostDto>

    @GET("api/v1.1/discover/posts/hashtags?_pe=1")
    suspend fun getTrendingHashtags(): List<FederationTagDto>

    @GET("api/v1.1/discover/accounts/popular")
    suspend fun getTrendingAccounts(): List<FederationAccountDto>


    // Timelines
    @GET("api/v1/timelines/tag/{tag}?_pe=1")
    suspend fun getHashtagTimeline(
        @Path("tag") tag: String,
        @Query("max_id") maxPostId: String? = null,
        @Query("limit") limit: Int
    ): List<FederationPostDto>

    @GET("api/v1/timelines/public?local=true&_pe=1")
    suspend fun getLocalTimeline(
        @Query("max_id") maxPostId: String? = null,
        @Query("limit") limit: Int = LOCAL_TIMELINE_POSTS_LIMIT
    ): List<FederationPostDto>

    @GET("api/v1/timelines/public?remote=true&_pe=1")
    suspend fun getGlobalTimeline(
        @Query("max_id") maxPostId: String? = null,
        @Query("limit") limit: Int = GLOBAL_TIMELINE_POSTS_LIMIT
    ): List<FederationPostDto>

    @GET("api/v1/timelines/home?_pe=1")
    suspend fun getHomeTimeline(
        @Query("max_id") maxPostId: String? = null,
        @Query("include_reblogs") includeReblogs: Boolean = false,
        @Query("limit") limit: Int = HOME_TIMELINE_POSTS_LIMIT
    ): List<FederationPostDto>

    // Favourites
    @GET("api/v1/favourites")
    fun getLikedPosts(
        @Query("max_id") maxId: String? = null,
        @Query("limit") limit: Int = LIKED_POSTS_LIMIT
    ): Call<List<FederationPostDto>>

    @GET("api/v1/statuses/{postId}/favourited_by?_pe=1")
    suspend fun getAccountsWhoLikedPost(
        @Path("postId") postId: String,
        @Query("limit") limit: Int = LIKED_BY_LIMIT
    ): List<FederationAccountDto>


    // Notifications
    @GET("api/v1/notifications")
    suspend fun getNotifications(
        @Query("max_id") maxNotificationId: String? = null,
        @Query("limit") limit: Int = NOTIFICATIONS_LIMIT
    ): List<FederationNotificationDto>

    @GET("api/v1/follow_requests")
    suspend fun getFollowRequests(
    ): List<FederationAccountDto>

    @POST("api/v1/follow_requests/{id}/authorize")
    suspend fun approveFollowRequest(
        @Path("id") accountId: String
    ): FederationRelationshipDto

    @POST("api/v1/follow_requests/{id}/reject")
    suspend fun denyFollowRequest(
        @Path("id") accountId: String
    ): FederationRelationshipDto

    // Accounts
    @GET("api/lyndex/v1/accounts/{accountid}")
    suspend fun getAccount(
        @Path("accountid") accountId: String
    ): FederationAccountDto

    @GET("api/v1.1/accounts/username/{username}?_pe=1")
    suspend fun getAccountByUsername(
        @Path("username") username: String
    ): FederationAccountDto

    @Headers("Content-Type: application/json")
    @POST("api/v1/accounts/update_credentials?_pe=1")
    suspend fun updateAccount(
        @Body body: FederationUpdateUserRequest
    ): FederationAccountDto

    @POST("api/v1/accounts/update_credentials?_pe=1")
    suspend fun updateAvatar(
        @Body body: MultiPartFormDataContent
    ): FederationAccountDto

    @GET("api/v1/accounts/{accountid}/statuses?pe=1")
    suspend fun getPostsByAccountId(
        @Path("accountid") accountId: String,
        @Query("max_id") maxId: String? = null,
        @Query("limit") limit: Int,
        @Query("pinned") pinned: Boolean = false
    ): List<FederationPostDto>

    @GET("api/v1/accounts/relationships")
    suspend fun getRelationships(
        @Query("id[]") userId: List<String>
    ): List<FederationRelationshipDto>

    @GET("api/v1.1/accounts/mutuals/{id}")
    suspend fun getMutalFollowers(
        @Path("id") userId: String
    ): List<FederationAccountDto>

    @POST("api/v1/accounts/{id}/follow")
    suspend fun followAccount(
        @Path("id") userId: String
    ): FederationRelationshipDto

    @POST("api/v1/accounts/{id}/unfollow")
    suspend fun unfollowAccount(
        @Path("id") userId: String
    ): FederationRelationshipDto

    @POST("api/v1/accounts/{id}/mute")
    suspend fun muteAccount(
        @Path("id") userId: String
    ): FederationRelationshipDto

    @POST("api/v1/accounts/{id}/unmute")
    suspend fun unmuteAccount(
        @Path("id") userId: String
    ): FederationRelationshipDto

    @POST("api/v1/accounts/{id}/block")
    suspend fun blockAccount(
        @Path("id") userId: String
    ): FederationRelationshipDto

    @POST("api/v1/accounts/{id}/unblock")
    suspend fun unblockAccount(
        @Path("id") userId: String
    ): FederationRelationshipDto

    @GET("api/v1/accounts/{id}/followers")
    suspend fun getAccountsFollowers(
        @Path("id") userId: String,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = FOLLOWERS_LIMIT
    ): Call<List<FederationAccountDto>>

    @GET("api/v1/accounts/{id}/following")
    suspend fun getAccountsFollowing(
        @Path("id") userId: String,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = FOLLOWERS_LIMIT
    ): Call<List<FederationAccountDto>>

    // Statuses
    @GET("api/v1/statuses/{postid}?_pe=1")
    suspend fun getPostById(
        @Path("postid") postId: String
    ): FederationPostDto

    @POST("api/v1/statuses/{id}/favourite")
    suspend fun likePost(@Path("id") userId: String): FederationPostDto

    @POST("api/v1/statuses/{id}/unfavourite")
    suspend fun unlikePost(
        @Path("id") userId: String
    ): FederationPostDto

    @POST("api/v1/statuses/{id}/reblog")
    suspend fun reblogPost(@Path("id") userId: String): FederationPostDto

    @POST("api/v1/statuses/{id}/unreblog")
    suspend fun unreblogPost(
        @Path("id") userId: String
    ): FederationPostDto

    @POST("api/v1/statuses/{id}/bookmark")
    suspend fun bookmarkPost(
        @Path("id") userId: String
    ): FederationPostDto

    @POST("api/v1/statuses/{id}/unbookmark")
    suspend fun unbookmarkPost(
        @Path("id") userId: String
    ): FederationPostDto


    // Collections
    @GET("api/v1.1/collections/accounts/{userId}")
    suspend fun getCollectionsByUserId(
        @Path("userId") userId: String, @Query("page") page: Int
    ): List<FederationCollectionDto>

    @GET("api/v1.1/collections/view/{collectionid}")
    suspend fun getCollection(
        @Path("collectionid") collectionId: String
    ): FederationCollectionDto

    @GET("api/v1.1/collections/items/{collectionid}")
    suspend fun getPostsOfCollection(
        @Path("collectionid") collectionId: String,
        @Query("page") page: Int,
    ): List<FederationPostDto>

    @POST("api/v1.1/collections/remove")
    suspend fun removePostOfCollection(
        @Query("collection_id") collectionId: String, @Query("post_id") postId: String
    ): String

    @POST("api/v1.1/collections/add")
    suspend fun addPostOfCollection(
        @Query("collection_id") collectionId: String, @Query("post_id") postId: String
    ): String

    @FormUrlEncoded
    @POST("api/v1.1/collections/update/{collectionId}")
    suspend fun updateCollection(
        @Path("collectionId") collectionId: String,
        @Field("title") title: String,
        @Field("description") description: String,
        @Field("visibility") visibility: String
    ): FederationCollectionDto

    @Headers("Content-Type: application/json")
    @POST("api/v1.2/collections")
    suspend fun createCollection(
        @Body createCollection: FederationCreateCollectionRequest
    ): FederationCollectionDto

    @DELETE("api/v1.2/collections/{id}")
    suspend fun deleteCollection(
        @Path("id") collectionId: String
    ): FederationDeleteCollectionResponseDto

    // Tags
    @POST("api/v1/tags/{id}/follow")
    suspend fun followHashtag(
        @Path("id") tagId: String
    ): FederationTagDto

    @POST("api/v1/tags/{id}/unfollow")
    suspend fun unfollowHashtag(
        @Path("id") tagId: String
    ): FederationTagDto

    @GET("api/v1/followed_tags?_pe=1")
    suspend fun getFollowedHashtags(): List<FederationTagDto>

    @GET("api/v1/tags/{tag}?_pe=1")
    suspend fun getHashtag(@Path("tag") tag: String): FederationTagDto

    @GET("api/v1/tags/{tag}/related")
    suspend fun getRelatedHashtags(@Path("tag") tag: String): List<FederationRelatedHashtagDto>


    // Direct Messages
    @GET("api/v1.1/direct/conversations")
    suspend fun getConversations(
        @Query("filter") filter: String? = "primary",
        @Query("limit") limit: Int = 20,
        @Query("cursor") cursor: String? = null
    ): FederationDirectConversationsResponseDto

    @GET("api/v1.1/direct/unread_count")
    suspend fun getUnreadCount(): FederationUnreadCountDto

    @GET("api/v1.1/direct/conversations/{id}")
    suspend fun getConversation(
        @Path("id") conversationId: String
    ): FederationConversationDto

    @Headers("Content-Type: application/json")
    @POST("api/v1.1/direct/conversations")
    suspend fun startConversation(
        @Body request: FederationStartConversationRequestDto
    ): FederationConversationDto

    @GET("api/v1.2/direct/conversations/{id}/messages")
    suspend fun getChatMessages(
        @Path("id") conversationId: String,
        @Query("limit") limit: Int = 20,
        @Query("max_id") maxId: String? = null,
        @Query("min_id") minId: String? = null
    ): FederationDirectMessagesResponseDto

    /** For servers that don't have the v1.2 endpoint yet, its messages contain no likes. */
    @GET("api/v1.1/direct/conversations/{id}/messages")
    suspend fun getChatMessagesLegacy(
        @Path("id") conversationId: String,
        @Query("limit") limit: Int = 20,
        @Query("max_id") maxId: String? = null,
        @Query("min_id") minId: String? = null
    ): FederationDirectMessagesResponseDto

    @Headers("Content-Type: application/json")
    @POST("api/v1.1/direct/conversations/{id}/read")
    suspend fun markConversationAsRead(
        @Path("id") conversationId: String,
        @Body request: FederationReadConversationRequest? = null
    ): FederationReadConversationResponseDto

    @POST("api/v1.1/direct/conversations/{id}/accept")
    suspend fun acceptConversationRequest(
        @Path("id") conversationId: String
    ): FederationReadConversationResponseDto

    @POST("api/v1.1/direct/conversations/{id}/hide")
    suspend fun hideConversation(
        @Path("id") conversationId: String
    ): FederationReadConversationResponseDto

    @POST("api/v1.1/direct/conversations/{id}/unhide")
    suspend fun unhideConversation(
        @Path("id") conversationId: String
    ): FederationReadConversationResponseDto

    @POST("api/v1.1/direct/conversations/{id}/mute")
    suspend fun muteConversation(
        @Path("id") conversationId: String
    ): FederationReadConversationResponseDto

    @POST("api/v1.1/direct/conversations/{id}/unmute")
    suspend fun unmuteConversation(
        @Path("id") conversationId: String
    ): FederationReadConversationResponseDto

    @GET("api/v1.1/direct/thread")
    suspend fun getChat(
        @Query("pid") accountId: String,
        @Query("max_id") maxId: String? = null
    ): FederationChatDto

    @Headers("Content-Type: application/json")
    @POST("api/v1.1/direct/conversations/{id}/messages")
    suspend fun sendMessage(
        @Path("id") conversationId: String,
        @Body request: FederationSendMessageRequestDto
    ): FederationDirectMessageItemDto

    @POST("api/v1.2/direct/conversations/{id}/messages/{messageId}/like")
    suspend fun likeMessage(
        @Path("id") conversationId: String,
        @Path("messageId") messageId: String
    )

    @DELETE("api/v1.2/direct/conversations/{id}/messages/{messageId}/like")
    suspend fun unlikeMessage(
        @Path("id") conversationId: String,
        @Path("messageId") messageId: String
    )

    @DELETE("api/v1.1/direct/conversations/{id}/messages/{messageId}")
    suspend fun deleteMessage(
        @Path("id") conversationId: String,
        @Path("messageId") messageId: String
    ): FederationDeleteMessageResponseDto
    // Other

    @GET("api/v1/bookmarks?_pe=1")
    suspend fun getBookmarkedPosts(
        @Query("limit") limit: Int = BOOKMARKED_LIMIT,
        @Query("cursor") cursor: String?
    ): Call<List<FederationPostDto>>

    @GET("api/v1/statuses/{postid}/context?_pe=1")
    suspend fun getReplies(
        @Path("postid") postid: String
    ): FederationPostContextDto

    @GET("api/v1/instance")
    suspend fun getInstance(): FederationInstanceDto

    @GET("api/v1/mutes")
    suspend fun getMutedAccounts(): List<FederationAccountDto>

    @GET("api/v1/blocks")
    suspend fun getBlockedAccounts(): List<FederationAccountDto>

    @GET("api/v2/search?_pe=1")
    suspend fun getSearch(
        @Query("q") searchText: String,
        @Query("type") type: String?,
        @Query("limit") limit: Int,
        @Query("resolve") resolve: Boolean = true
    ): FederationSearchDto

    @GET("api/v1.1/compose/search/location?limit=5")
    suspend fun searchLocations(
        @Query("q") searchText: String
    ): List<FederationPlaceDto>

    @GET("api/v1.1/places/posts/{id}/{slug}")
    suspend fun getPostsForPlace(
        @Path("id") id: String,
        @Path("slug") slug: String,
    ): FederationPostsForPlaceDto

    @POST("api/v2/media")
    suspend fun uploadMedia(
        @Body body: MultiPartFormDataContent
    ): FederationMediaAttachmentDto

    @FormUrlEncoded
    @PUT("api/v1/media/{id}")
    suspend fun updateMedia(
        @Path("id") mediaAttachmentid: String,
        @Field("description") description: String,
    )

    @Headers("Content-Type: application/json")
    @POST("api/v1/statuses")
    suspend fun createPost(
        @Body createPost: FederationNewPostRequest
    ): FederationPostDto

    @Headers("Content-Type: application/json")
    @POST("api/v1/statuses")
    suspend fun createReply(
        @Body createReply: NewReply
    ): FederationPostDto

    @Headers("Content-Type: application/json")
    @PUT("api/v1/statuses/{id}")
    suspend fun updatePost(
        @Path("id") postId: String, @Body updatePost: FederationNewPostRequest
    )

    @DELETE("api/v1/statuses/{id}")
    suspend fun deletePost(
        @Path("id") postid: String
    )

    @Headers("Content-Type: application/json")
    @POST("api/v1.1/report")
    suspend fun reportPost(
        @Body reportPostBody: FederationNewReportRequest
    ): FederationReportResponseDto

    @POST("api/v1/statuses/{postId}/pin")
    suspend fun pinPost(
        @Path postId: String
    ): FederationPostDto

    @POST("api/v1/statuses/{postId}/unpin")
    suspend fun unpinPost(
        @Path postId: String
    ): FederationPostDto

    @GET("api/lyndex/v1/web/settings")
    suspend fun getSettings(): FederationSettingsDto

    @GET
    suspend fun getNodeInfo(@Url domain: String): FederationNodeInfoDto

    @GET("https://api.fedisea.surf/v1/software/{slug}")
    suspend fun getSoftwareFromFedisea(
        @Path("slug") slug: String
    ): FediseaSoftware

    @GET("https://api.fedisea.surf/v1/instances/{slug}")
    suspend fun getServerFromFedisea(
        @Path("slug") domain: String
    ): FediseaInstance

    @GET("https://api.fedisea.surf/v1/instances")
    suspend fun getOpenServers(
        @Query("search") search: String,
        @Query("size") size: Int = 10,
        @Query("software") software: String = "federation",
        @Query("sort") sort: String = "activeUsersMonth",
        @Query("order") order: String = "desc"
    ): FediseaServersResponse
}