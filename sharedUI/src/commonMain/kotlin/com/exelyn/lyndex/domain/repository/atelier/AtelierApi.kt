package com.exelyn.lyndex.domain.repository.atelier

import com.exelyn.lyndex.domain.service.federation.model.FederationNodeInfoDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierAccountDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierBlockedAccountDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierCameraDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierCategory
import com.exelyn.lyndex.domain.service.atelier.model.AtelierConversationDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierCountryDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierDirectMessageDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierFilmDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierInstanceDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierLensDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierLicenseDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierLocationDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierMutedAccountDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierNewPostRequest
import com.exelyn.lyndex.domain.service.atelier.model.AtelierNotificationDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierPagePaginatedResponse
import com.exelyn.lyndex.domain.service.atelier.model.AtelierPaginatedResponse
import com.exelyn.lyndex.domain.service.atelier.model.AtelierPostContextDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierPostDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierPushSubscriptionDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierRelationshipDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierSearchDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierTagDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierUnreadNotificationsCountDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierUploadedAttachment
import com.exelyn.lyndex.domain.service.atelier.model.AtelierVisibilityDto
import com.exelyn.lyndex.domain.service.atelier.model.request.SubscribePushNotificationRequest
import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierMediaAttachmentMetadataRequest
import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierMuteDirectMessageRequestDto
import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierReadDirectMessagesRequestDto
import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierReblogRequest
import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierSendMessageRequestDto
import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierUpdateUserRequest
import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierUserBlockRequest
import com.exelyn.lyndex.domain.service.atelier.model.request.AtelierUserMuteRequest
import de.jensklingenberg.ktorfit.http.Body
import de.jensklingenberg.ktorfit.http.DELETE
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Header
import de.jensklingenberg.ktorfit.http.Headers
import de.jensklingenberg.ktorfit.http.POST
import de.jensklingenberg.ktorfit.http.PUT
import de.jensklingenberg.ktorfit.http.Path
import de.jensklingenberg.ktorfit.http.Query
import de.jensklingenberg.ktorfit.http.Url
import io.ktor.client.request.forms.MultiPartFormDataContent

interface AtelierApi {
    companion object {
        const val HASHTAG_TIMELINE_POSTS_LIMIT = 20
        const val HOME_TIMELINE_POSTS_LIMIT = 20
        const val LOCAL_TIMELINE_POSTS_LIMIT = 20
        const val GLOBAL_TIMELINE_POSTS_LIMIT = 20
        const val TRENDING_TIMELINE_POSTS_LIMIT = 20
        const val NOTIFICATIONS_LIMIT = 40
        const val LIKED_POSTS_LIMIT = 40
        const val PROFILE_POSTS_LIMIT = 18
        const val LIKED_BY_LIMIT = 40
        const val FOLLOWERS_LIMIT = 40
        const val BOOKMARKED_LIMIT = 18
    }

    @GET("api/v1/timelines/home")
    suspend fun getHomeTimeline(
        @Query("maxId") maxPostId: String? = null,
        @Query("limit") limit: Int = HOME_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    // Timelines
    @GET("api/v1/timelines/hashtag/{tag}")
    suspend fun getHashtagTimeline(
        @Path("tag") tag: String,
        @Query("maxId") maxPostId: String? = null,
        @Query("limit") limit: Int = HASHTAG_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/timelines/category/{category}")
    suspend fun getCategoryTimeline(
        @Path("category") category: String,
        @Query("maxId") maxPostId: String? = null,
        @Query("limit") limit: Int = HASHTAG_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/timelines/camera/{camera}")
    suspend fun getCameraTimeline(
        @Path("camera", encoded = true) camera: String,
        @Query("maxId") maxPostId: String? = null,
        @Query("limit") limit: Int = HASHTAG_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/timelines/lens/{lens}")
    suspend fun getLensTimeline(
        @Path("lens", encoded = true) lens: String,
        @Query("maxId") maxPostId: String? = null,
        @Query("limit") limit: Int = HASHTAG_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/timelines/film/{film}")
    suspend fun getFilmTimeline(
        @Path("film", encoded = true) film: String,
        @Query("maxId") maxPostId: String? = null,
        @Query("limit") limit: Int = HASHTAG_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/timelines/public?onlyLocal=true")
    suspend fun getLocalTimeline(
        @Query("maxId") maxPostId: String? = null,
        @Query("limit") limit: Int = LOCAL_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/timelines/public?onlyLocal=false")
    suspend fun getGlobalTimeline(
        @Query("maxId") maxPostId: String? = null,
        @Query("limit") limit: Int = GLOBAL_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/trending/statuses")
    suspend fun getTrendingPosts(
        @Query("period") period: String,
        @Query("maxId") maxId: String? = null,
        @Query("limit") limit: Int = TRENDING_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/trending/users")
    suspend fun getTrendingUsers(
        @Query("period") period: String,
        @Query("maxId") maxId: String? = null,
        @Query("limit") limit: Int = TRENDING_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierAccountDto>

    @GET("api/v1/trending/hashtags")
    suspend fun getTrendingHashtags(
        @Query("period") period: String,
        @Query("maxId") maxId: String? = null,
        @Query("limit") limit: Int = TRENDING_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierTagDto>

    @GET("api/v1/timelines/featured-statuses")
    suspend fun getEditorsChoicePosts(
        @Query("maxId") maxId: String? = null,
        @Query("limit") limit: Int = TRENDING_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/timelines/featured-users")
    suspend fun getEditorsChoiceAccounts(
        @Query("maxId") maxId: String? = null,
        @Query("limit") limit: Int = TRENDING_TIMELINE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierAccountDto>

    @GET("api/v1/cameras")
    suspend fun getCameras(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = TRENDING_TIMELINE_POSTS_LIMIT
    ): AtelierPagePaginatedResponse<AtelierCameraDto>

    @GET("api/v1/lenses")
    suspend fun getLenses(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = TRENDING_TIMELINE_POSTS_LIMIT
    ): AtelierPagePaginatedResponse<AtelierLensDto>

    @GET("api/v1/films")
    suspend fun getFilms(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = TRENDING_TIMELINE_POSTS_LIMIT
    ): AtelierPagePaginatedResponse<AtelierFilmDto>

    @GET("api/v1/statuses/{id}")
    suspend fun getPostById(
        @Path("id") postId: String
    ): AtelierPostDto

    @GET("api/v1/statuses/{postId}/context")
    suspend fun getReplies(
        @Path("postId") postId: String
    ): AtelierPostContextDto

    @GET("api/v1/favourites")
    suspend fun getLikedPosts(
        @Query("maxId") maxId: String? = null, @Query("limit") limit: Int = LIKED_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/bookmarks")
    suspend fun getBookmarkedPosts(
        @Query("maxId") maxId: String? = null, @Query("limit") limit: Int = BOOKMARKED_LIMIT
    ): AtelierPaginatedResponse<AtelierPostDto>

    @POST("api/v1/statuses/{id}/favourite")
    suspend fun likePost(@Path("id") userId: String): AtelierPostDto

    @POST("api/v1/statuses/{id}/unfavourite")
    suspend fun unlikePost(
        @Path("id") userId: String
    ): AtelierPostDto

    @POST("api/v1/statuses/{id}/bookmark")
    suspend fun bookmarkPost(
        @Path("id") userId: String
    ): AtelierPostDto

    @POST("api/v1/statuses/{id}/unbookmark")
    suspend fun unbookmarkPost(
        @Path("id") userId: String
    ): AtelierPostDto

    @POST("api/v1/statuses/{id}/pin")
    suspend fun pinPost(
        @Path("id") postId: String
    ): AtelierPostDto

    @POST("api/v1/statuses/{id}/unpin")
    suspend fun unpinPost(
        @Path("id") postId: String
    ): AtelierPostDto

    @Headers("Content-Type: application/json")
    @POST("api/v1/statuses/{id}/reblog")
    suspend fun reblogPost(
        @Path("id") userId: String,
        @Body relogRequest: AtelierReblogRequest = AtelierReblogRequest(
            AtelierVisibilityDto.PUBLIC
        )
    ): AtelierPostDto

    @POST("api/v1/statuses/{id}/unreblog")
    suspend fun unreblogPost(
        @Path("id") userId: String
    ): AtelierPostDto

    @GET("api/v1/users/{userName}/statuses")
    suspend fun getPostsByAccount(
        @Path("userName") userName: String,
        @Query("maxId") maxPostId: String? = null,
        @Query("limit") limit: Int = PROFILE_POSTS_LIMIT,
        @Query("onlyPinned") onlyPinned: Boolean = false
    ): AtelierPaginatedResponse<AtelierPostDto>

    @GET("api/v1/statuses/{id}/favourited")
    suspend fun getFavourited(
        @Path("id") postId: String,
        @Query("maxId") maxPostId: String? = null,
        @Query("limit") limit: Int = PROFILE_POSTS_LIMIT
    ): AtelierPaginatedResponse<AtelierAccountDto>

    @Headers("Content-Type: application/json")
    @POST("api/v1/statuses")
    suspend fun createReply(
        @Body createReply: String
    ): AtelierPostDto

    @GET("api/v1/users/{userName}/followers")
    suspend fun getAccountsFollowers(
        @Path("userName") userName: String,
        @Query("maxId") maxId: String? = null,
        @Query("limit") limit: Int = FOLLOWERS_LIMIT
    ): AtelierPaginatedResponse<AtelierAccountDto>

    @GET("api/v1/users/{userName}/following")
    suspend fun getAccountsFollowing(
        @Path("userName") userName: String,
        @Query("maxId") maxId: String? = null,
        @Query("limit") limit: Int = FOLLOWERS_LIMIT
    ): AtelierPaginatedResponse<AtelierAccountDto>

    @GET("api/v1/users/{username}")
    suspend fun getUser(
        @Path("username") username: String
    ): AtelierAccountDto

    @Headers("Content-Type: application/json")
    @PUT("api/v1/users/{username}")
    suspend fun updateAccount(
        @Path("username") username: String, @Body body: AtelierUpdateUserRequest
    ): AtelierAccountDto


    @POST("api/v1/avatars/{username}")
    suspend fun updateAvatar(
        @Path("username") username: String, @Body body: MultiPartFormDataContent
    )

    @POST("api/v1/headers/{username}")
    suspend fun updateHeader(
        @Path("username") username: String, @Body body: MultiPartFormDataContent
    )
    @POST("api/v1/users/{username}/follow")
    suspend fun followUser(
        @Path("username") username: String
    ): AtelierRelationshipDto

    @POST("api/v1/users/{username}/unfollow")
    suspend fun unfollowUser(
        @Path("username") username: String
    ): AtelierRelationshipDto

    @Headers("Content-Type: application/json")
    @POST("api/v1/users/{username}/mute")
    suspend fun muteUser(
        @Path("username") username: String, @Body muteRequest: AtelierUserMuteRequest
    ): AtelierRelationshipDto


    @Headers("Content-Type: application/json")
    @POST("api/v1/users/{username}/unmute")
    suspend fun unmuteUser(
        @Path("username") username: String
    ): AtelierRelationshipDto

    @Headers("Content-Type: application/json")
    @POST("api/v1/users/{username}/block")
    suspend fun blockUser(
        @Path("username") username: String, @Body muteRequest: AtelierUserBlockRequest
    ): AtelierRelationshipDto

    @POST("api/v1/users/{username}/unblock")
    suspend fun unblockUser(
        @Path("username") username: String
    ): AtelierRelationshipDto

    @GET("api/v1/relationships")
    suspend fun getRelationships(
        @Query("id[]") userId: List<String>
    ): List<AtelierRelationshipDto>

    @GET("/api/v1/hashtags/followed")
    suspend fun getFollowedHashtags(
        @Query("limit") limit: Int = FOLLOWERS_LIMIT
    ): List<AtelierTagDto>

    @POST("/api/v1/hashtags/{tag}/follow")
    suspend fun followHashtag(
        @Path("tag") tag: String
    ): AtelierTagDto

    @POST("/api/v1/hashtags/{tag}/unfollow")
    suspend fun unfollowHashtag(
        @Path("tag") tag: String
    )

    @GET("api/v1/notifications")
    suspend fun getNotifications(
        @Query("maxId") maxId: String? = null, @Query("limit") limit: Int = NOTIFICATIONS_LIMIT
    ): AtelierPaginatedResponse<AtelierNotificationDto>

    @GET("api/v1/notifications/count")
    suspend fun unreadNotificationsCount(): AtelierUnreadNotificationsCountDto

    @POST("api/v1/notifications/marker/{id}")
    suspend fun markNotifications(
        @Path("id") notificationId: String
    )

    @POST("api/v1/follow-requests/{userId}/approve")
    suspend fun approveFollowRequest(
        @Path("userId") accountId: String
    ): AtelierRelationshipDto

    @POST("api/v1/follow-requests/{userId}/reject")
    suspend fun denyFollowRequest(
        @Path("userId") accountId: String
    ): AtelierRelationshipDto

    @GET("api/v1/search")
    suspend fun getSearch(
        @Query("query") searchText: String, @Query("type") type: String?
    ): AtelierSearchDto

    @GET("api/v1/instance")
    suspend fun getInstance(): AtelierInstanceDto

    @GET("api/v1/user-blocked-users")
    suspend fun getBlockedAccounts(): AtelierPagePaginatedResponse<AtelierBlockedAccountDto>

    @GET("api/v1/user-mutes")
    suspend fun getMutedAccounts(): AtelierPagePaginatedResponse<AtelierMutedAccountDto>

    @POST("api/v1/attachments")
    suspend fun uploadMedia(
        @Body body: MultiPartFormDataContent
    ): AtelierUploadedAttachment

    @Headers("Content-Type: application/json")
    @PUT("api/v1/attachments/{attachmentId}")
    suspend fun updateMedia(
        @Path("attachmentId") attachmentId: String, @Body mediaAttachmentMetadata: AtelierMediaAttachmentMetadataRequest
    )

    @Headers("Content-Type: application/json")
    @POST("api/v1/statuses")
    suspend fun createPost(
        @Body createPost: AtelierNewPostRequest
    ): AtelierPostDto

    @Headers("Content-Type: application/json")
    @PUT("api/v1/statuses/{id}")
    suspend fun updatePost(
        @Path("id") postId: String, @Body updatePost: AtelierNewPostRequest
    )

    @DELETE("api/v1/statuses/{id}")
    suspend fun deletePost(
        @Path("id") postid: String
    )

    @GET("api/v1/countries")
    suspend fun getCountries(): List<AtelierCountryDto>

    @GET("api/v1/locations")
    suspend fun getLocations(
        @Query("code") countryCode: String?,
        @Query("query") query: String
    ): List<AtelierLocationDto>

    @GET("api/v1/categories/all")
    suspend fun getAllCategories(
        @Query("onlyUsed") onlyUsed: Boolean = false
    ): List<AtelierCategory>

    @GET("api/v1/licenses?page=1&size=100")
    suspend fun getAllLicenses(): AtelierPagePaginatedResponse<AtelierLicenseDto>

    @Headers("Content-Type: application/json")
    @POST
    suspend fun subscribePushNotifications(
        @Url url: String,
        @Header("Authorization") authorization: String,
        @Body subscribeDto: SubscribePushNotificationRequest
    ): AtelierPushSubscriptionDto

    @Headers("Content-Type: application/json")
    @DELETE
    suspend fun deletePushSubscription(
        @Url url: String,
        @Header("Authorization") authorization: String
    )

    @GET
    suspend fun getNodeInfo(@Url domain: String): FederationNodeInfoDto

    // Direct Messages
    @GET("api/v1/direct-messages")
    suspend fun getConversations(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): AtelierPagePaginatedResponse<AtelierConversationDto>

    @GET("api/v1/direct-messages/{conversationId}")
    suspend fun getConversation(
        @Path("conversationId") conversationId: String
    ): AtelierConversationDto

    @GET("api/v1/direct-messages/{conversationId}/statuses")
    suspend fun getChat(
        @Path("conversationId") conversationId: String,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 40
    ): AtelierPagePaginatedResponse<AtelierDirectMessageDto>

    @Headers("Content-Type: application/json")
    @POST("api/v1/direct-messages")
    suspend fun startDirectMessage(
        @Body body: AtelierSendMessageRequestDto
    ): AtelierDirectMessageDto

    @Headers("Content-Type: application/json")
    @POST("api/v1/direct-messages/{conversationId}/statuses")
    suspend fun sendMessage(
        @Path("conversationId") conversationId: String,
        @Body body: AtelierSendMessageRequestDto
    ): AtelierDirectMessageDto

    @Headers("Content-Type: application/json")
    @POST("api/v1/direct-messages/{conversationId}/read")
    suspend fun markDirectMessagesAsRead(
        @Path("conversationId") conversationId: String,
        @Body body: AtelierReadDirectMessagesRequestDto
    )

    @Headers("Content-Type: application/json")
    @PUT("api/v1/direct-messages/{conversationId}/mute")
    suspend fun muteDirectMessage(
        @Path("conversationId") conversationId: String,
        @Body body: AtelierMuteDirectMessageRequestDto
    )
}