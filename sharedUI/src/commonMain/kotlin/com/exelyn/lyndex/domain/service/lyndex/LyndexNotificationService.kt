package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Notification
import com.exelyn.lyndex.domain.model.PaginatedResponse
import com.exelyn.lyndex.domain.service.general.NotificationService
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
class LyndexNotificationService(
    private val api: LyndexApi
) : NotificationService {

    override fun getNotifications(
        maxNotificationId: String?
    ): Flow<Resource<PaginatedResponse<Notification>>> = flowResult {
        val rows = api.get<List<LyndexNotificationDto>>(
            "/notifications",
            mapOf(
                "select" to "id,type,is_read,created_at,conversation_id," +
                    "actor:profiles!notifications_actor_id_fkey(id,username,display_name,avatar_url)," +
                    "post:posts!notifications_post_id_fkey(id,caption,visibility,like_count,comment_count,sensitive,comments_disabled,created_at," +
                    "author:profiles!posts_author_id_fkey(id,username,display_name,avatar_url)," +
                    "media:post_media(id,url,alt_text,width,height,position))",
                "user_id" to "eq.${api.currentUserId()}",
                "type" to "neq.message",
                "order" to "created_at.desc",
                "limit" to "50"
            )
        )
        PaginatedResponse(
            rows.filter { it.type != "message" }.map { it.toNotification() }
        )
    }

    override fun getUnreadCount(): Flow<Resource<Int>> = flowResult {
        api.get<List<LyndexNotificationDto>>(
            "/notifications",
            mapOf(
                "select" to "id,type,is_read,created_at",
                "user_id" to "eq.${api.currentUserId()}",
                "type" to "neq.message",
                "is_read" to "eq.false"
            )
        ).count { it.type != "message" }
    }

    override fun markNotifications(notificationId: String): Flow<Resource<Unit>> = flowResult {
        api.patchUnit(
            path = "/notifications",
            body = buildJsonObject { put("is_read", true) },
            params = mapOf("id" to "eq.$notificationId")
        )
        Unit
    }

    override fun markAllNotifications(): Flow<Resource<Unit>> = flowResult {
        api.rpc("mark_notifications_read", buildJsonObject {})
        Unit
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
