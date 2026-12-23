package com.exelyn.lyndex.domain.service.lyndex

import androidx.compose.ui.graphics.ImageBitmap
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.MutedAccount
import com.exelyn.lyndex.domain.model.PaginatedResponse
import com.exelyn.lyndex.domain.model.Relationship
import com.exelyn.lyndex.domain.model.Settings
import com.exelyn.lyndex.domain.model.request.UpdateUserRequest
import com.exelyn.lyndex.domain.model.request.UserBlockRequest
import com.exelyn.lyndex.domain.model.request.UserMuteRequest
import com.exelyn.lyndex.domain.service.file.FileService
import com.exelyn.lyndex.domain.service.general.AccountService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.encodeToPngBytes
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.github.vinceglb.filekit.ImageFormat
import kotlin.time.Clock

private const val PROFILE_SELECT =
    "*,post_count:posts!posts_author_id_fkey(count)"

@Inject
@SingleIn(AppScope::class)
class LyndexAccountService(
    private val api: LyndexApi,
    private val fileService: FileService
) : AccountService {

    override val refreshSignal: MutableSharedFlow<Unit> = MutableSharedFlow(extraBufferCapacity = 1)

    override fun getOwnAccount(): Flow<Resource<Account>> = flowResult {
        api.get<List<LyndexProfileDto>>(
            "/profiles",
            mapOf("select" to PROFILE_SELECT, "id" to "eq.${api.currentUserId()}")
        ).firstOrNull()?.toAccount() ?: error("Profile not found")
    }

    override fun updateAccount(
        username: String, updateUserRequest: UpdateUserRequest
    ): Flow<Resource<Account>> = flowResult {
        api.patchUnit(
            path = "/profiles",
            body = buildJsonObject {
                updateUserRequest.displayName?.let { put("display_name", it) }
                updateUserRequest.note?.let { put("bio", it) }
                val site = updateUserRequest.website?.takeIf { it.isNotBlank() }
                if (site != null) put("website", site) else put("website", JsonNull)
                put("is_private", updateUserRequest.locked)
            },
            params = mapOf("id" to "eq.${api.currentUserId()}")
        )
        api.get<List<LyndexProfileDto>>(
            "/profiles",
            mapOf("select" to PROFILE_SELECT, "id" to "eq.${api.currentUserId()}")
        ).firstOrNull()?.toAccount() ?: error("Profile not found")
    }

    override fun updateAvatar(
        username: String, avatar: ImageBitmap?
    ): Flow<Resource<Unit>> = updateImage("avatar_url", "avatar", avatar, 1000, 1000)

    override fun updateHeader(
        username: String, header: ImageBitmap?
    ): Flow<Resource<Unit>> = updateImage("banner_url", "header", header, 1600, 900)

    private fun updateImage(
        column: String,
        prefix: String,
        image: ImageBitmap?,
        maxWidth: Int,
        maxHeight: Int,
    ): Flow<Resource<Unit>> = flowResult {
        if (image == null) return@flowResult
        val raw = withContext(Dispatchers.Default) { image.encodeToPngBytes(90) }
            ?: error("Could not read the selected image")
        val compressed = fileService.compressImage(
            bytes = raw,
            quality = 85,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            imageFormat = ImageFormat.PNG,
        )
        val path = "${api.currentUserId()}/$prefix-${Clock.System.now().toEpochMilliseconds()}.png"
        val url = api.uploadObject(path, compressed, "image/png")
        api.patchUnit(
            path = "/profiles",
            body = buildJsonObject { put(column, url) },
            params = mapOf("id" to "eq.${api.currentUserId()}")
        )
        refreshSignal.emit(Unit)
    }

    override fun getAccount(accountId: String, username: String): Flow<Resource<Account>> =
        flowResult {
            val query = if (accountId.isBlank()) {
                mapOf("select" to PROFILE_SELECT, "username" to "eq.$username")
            } else {
                mapOf("select" to PROFILE_SELECT, "id" to "eq.$accountId")
            }
            api.get<List<LyndexProfileDto>>("/profiles", query)
                .firstOrNull()?.toAccount() ?: error("Account not found")
        }

    override fun getAccountByUsername(username: String): Flow<Resource<Account>> = flowResult {
        api.get<List<LyndexProfileDto>>(
            "/profiles",
            mapOf("select" to PROFILE_SELECT, "username" to "eq.$username")
        ).firstOrNull()?.toAccount() ?: error("Account not found")
    }

    override fun getRelationships(userIds: List<String>): Flow<Resource<List<Relationship>>> =
        flowResult {
            if (userIds.isEmpty()) return@flowResult emptyList()
            val me = api.currentUserId()
            val idList = userIds.joinToString(",")
            val outgoing = api.get<List<LyndexFollowRow>>(
                "/follows",
                mapOf(
                    "select" to "following_id",
                    "follower_id" to "eq.$me",
                    "following_id" to "in.($idList)"
                )
            )
            val incoming = api.get<List<LyndexFollowRow>>(
                "/follows",
                mapOf(
                    "select" to "follower_id",
                    "following_id" to "eq.$me",
                    "follower_id" to "in.($idList)"
                )
            )
            val following = outgoing.map { it.followingId }.toSet()
            val followedBy = incoming.map { it.followerId }.toSet()
            userIds.map { id ->
                Relationship(
                    id = id,
                    following = id in following,
                    followedBy = id in followedBy,
                    blocked = false,
                    requested = false,
                    requestedBy = false
                )
            }
        }

    override fun getMutualFollowers(userId: String): Flow<Resource<List<Account>>> =
        flowOfSuccess(emptyList())

    override fun getAccountSettings(): Flow<Resource<Settings>> =
        flowOfSuccess(Settings(enableReblogs = false, hideCollections = null, hideGroups = null, hideStories = null))

    override fun followAccount(
        accountId: String, username: String
    ): Flow<Resource<Relationship>> = flowResult {
        api.post<List<LyndexFollowRow>>(
            path = "/follows",
            body = buildJsonObject {
                put("follower_id", api.currentUserId())
                put("following_id", accountId)
            },
            prefer = "return=representation"
        )
        relationship(accountId, following = true)
    }

    override fun unfollowAccount(
        accountId: String, username: String
    ): Flow<Resource<Relationship>> = flowResult {
        api.delete(
            "/follows",
            mapOf(
                "follower_id" to "eq.${api.currentUserId()}",
                "following_id" to "eq.$accountId"
            )
        )
        relationship(accountId, following = false)
    }

    override fun muteAccount(
        accountId: String, username: String, userMuteRequest: UserMuteRequest
    ): Flow<Resource<Relationship>> = flowOfSuccess(
        relationship(accountId, following = false).copy(muted = true)
    )

    override fun blockAccount(
        accountId: String, username: String, userBlockRequest: UserBlockRequest
    ): Flow<Resource<Relationship>> = flowResult {
        api.post<List<LyndexBlockRow>>(
            path = "/blocks",
            body = buildJsonObject {
                put("blocker_id", api.currentUserId())
                put("blocked_id", accountId)
            },
            prefer = "return=representation"
        )
        relationship(accountId, following = false).copy(blocked = true)
    }

    override fun unblockAccount(
        accountId: String, username: String
    ): Flow<Resource<Relationship>> = flowResult {
        api.delete(
            "/blocks",
            mapOf(
                "blocker_id" to "eq.${api.currentUserId()}",
                "blocked_id" to "eq.$accountId"
            )
        )
        relationship(accountId, following = false)
    }

    override fun getMutedAccounts(): Flow<Resource<List<MutedAccount>>> =
        flowOfSuccess(emptyList())

    override fun getBlockedAccounts(): Flow<Resource<List<Account>>> = flowResult {
        api.get<List<LyndexBlockRow>>(
            "/blocks",
            mapOf(
                "select" to "blocked:profiles!blocks_blocked_id_fkey(id,username,display_name,avatar_url)",
                "blocker_id" to "eq.${api.currentUserId()}"
            )
        ).mapNotNull { it.blocked?.toAccount() }
    }

    override fun getAccountsFollowers(
        accountId: String, username: String, cursor: String?
    ): Flow<Resource<PaginatedResponse<Account>>> = flowResult {
        val rows = api.get<List<LyndexFollowProfileRow>>(
            "/follows",
            mapOf(
                "select" to "follower:profiles!follows_follower_id_fkey(id,username,display_name,avatar_url)",
                "following_id" to "eq.$accountId"
            )
        )
        PaginatedResponse(rows.mapNotNull { it.follower?.toAccount() })
    }

    override fun getAccountsFollowing(
        accountId: String, username: String, cursor: String?
    ): Flow<Resource<PaginatedResponse<Account>>> = flowResult {
        val rows = api.get<List<LyndexFollowProfileRow>>(
            "/follows",
            mapOf(
                "select" to "following:profiles!follows_following_id_fkey(id,username,display_name,avatar_url)",
                "follower_id" to "eq.$accountId"
            )
        )
        PaginatedResponse(rows.mapNotNull { it.following?.toAccount() })
    }

    override fun acceptFollowRequest(accountId: String): Flow<Resource<Relationship>> =
        flowOfError("Follow requests are not used on Lyndex")

    override fun rejectFollowRequest(accountId: String): Flow<Resource<Relationship>> =
        flowOfError("Follow requests are not used on Lyndex")

    private fun relationship(accountId: String, following: Boolean) = Relationship(
        id = accountId,
        following = following,
        followedBy = false,
        blocked = false,
        requested = false,
        requestedBy = false
    )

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
}
