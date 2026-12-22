package com.exelyn.lyndex.domain.service.lyndex

import androidx.datastore.core.DataStore
import co.touchlab.kermit.Logger
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.di.AppComponent.LyndexClient
import com.exelyn.lyndex.domain.model.Credentials
import com.exelyn.lyndex.domain.model.SessionStorage
import com.exelyn.lyndex.domain.service.capabilities.Capabilities
import com.exelyn.lyndex.domain.service.general.AuthService
import com.exelyn.lyndex.domain.service.general.BackendType
import com.exelyn.lyndex.domain.service.general.Session
import com.exelyn.lyndex.domain.service.search.SavedSearchesService
import com.exelyn.lyndex.utils.LyndexBackend
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock

@Serializable
private data class PasswordGrant(val email: String, val password: String)

@Serializable
private data class RefreshGrant(@SerialName("refresh_token") val refreshToken: String)

@Serializable
private data class SignUpData(
    val username: String,
    @SerialName("display_name") val displayName: String
)

@Serializable
private data class SignUpRequest(
    val email: String,
    val password: String,
    val data: SignUpData
)

@Serializable
private data class SupabaseUser(
    val id: String,
    val email: String? = null,
    @SerialName("user_metadata") val userMetadata: JsonObject? = null
)

@Serializable
private data class SupabaseTokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long = 3600,
    val user: SupabaseUser? = null
)

@Serializable
private data class LyndexAuthProfileDto(
    val id: String,
    val username: String,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Serializable
private data class ProfileInsert(
    val id: String,
    val username: String,
    @SerialName("display_name") val displayName: String
)

@Inject
@SingleIn(AppScope::class)
class LyndexAuthService(
    @LyndexClient private val client: HttpClient,
    private val session: Session,
    private val sessionStorage: DataStore<SessionStorage>,
    private val savedSearchesService: SavedSearchesService,
    private val json: Json
) : AuthService {

    override val activeUser: Flow<String?> = session.credentials.map { it?.accountId }
    override val activeUserName: Flow<String?> = session.credentials.map { it?.username }

    override suspend fun auth(host: String) {
        throw UnsupportedOperationException("Lyndex uses email and password, not server OAuth")
    }

    override suspend fun login(email: String, password: String) {
        val response = requestToken("password", PasswordGrant(email.trim(), password))
        val user = response.user ?: throw IllegalStateException("Login did not return a user")
        val profile = ensureProfile(response.accessToken, user)
        storeSession(response, profile)
    }

    override suspend fun register(
        email: String,
        password: String,
        username: String,
        displayName: String
    ) {
        val cleanUsername = normalizeUsername(username)
        val response = runCatching {
            client.post("${LyndexBackend.AUTH_URL}/signup") {
                header("apikey", LyndexBackend.SUPABASE_PUBLISHABLE_KEY)
                contentType(ContentType.Application.Json)
                setBody(
                    SignUpRequest(
                        email = email.trim(),
                        password = password,
                        data = SignUpData(
                            username = cleanUsername,
                            displayName = displayName.ifBlank { cleanUsername }
                        )
                    )
                )
            }.body<SupabaseTokenResponse>()
        }.getOrElse { error ->
            throw IllegalStateException(readError(error), error)
        }

        val token = response.accessToken
        val user = response.user ?: throw IllegalStateException("Registration did not return a user")
        val profile = ensureProfile(token, user, cleanUsername, displayName)
        storeSession(response, profile)
    }

    override suspend fun openSessionIfExist(key: String?) {
        var resolved: Credentials? = null
        sessionStorage.updateData { data ->
            val candidate = if (key == null) data.getActiveSession() else data.sessions[key]
            resolved = candidate?.takeIf { it.backendType == BackendType.LYNDEX }
            if (resolved == null) {
                data.copy(activeKey = null)
            } else {
                data.copy(activeKey = resolved!!.key())
            }
        }

        val current = resolved ?: run {
            session.setCredentials(null)
            return
        }

        if (isExpired(current)) {
            refresh(current)
        } else {
            session.setCredentials(current)
        }
    }

    override suspend fun deleteSession(keyParam: String?) {
        val current = session.credentials.value
        val key = keyParam ?: current?.key()
        if (current != null && (keyParam == null || keyParam == current.key())) {
            runCatching {
                client.post("${LyndexBackend.AUTH_URL}/logout") {
                    header("apikey", LyndexBackend.SUPABASE_PUBLISHABLE_KEY)
                    header(HttpHeaders.Authorization, "Bearer ${current.token}")
                }
            }
        }

        var remaining: SessionStorage? = null
        sessionStorage.updateData { data ->
            val target = key ?: data.activeKey
            val sessions = data.sessions.filterValues { it.backendType == BackendType.LYNDEX }
                .filterKeys { it != target }
            val next = SessionStorage(
                sessions = sessions,
                activeKey = if (data.activeKey == target) sessions.values.firstOrNull()?.key() else data.activeKey
            )
            remaining = next
            next
        }

        if (keyParam == null) {
            savedSearchesService.clearSavedSearches()
            session.setCredentials(remaining?.getActiveSession())
        } else if (remaining?.getActiveSession() == null) {
            session.setCredentials(null)
        }
    }

    override suspend fun getAvailableSessions(): SessionStorage {
        val data = sessionStorage.data.first()
        return data.copy(sessions = data.sessions.filterValues { it.backendType == BackendType.LYNDEX })
    }

    override suspend fun updateSessionAvatar(accountId: String, avatarUrl: String) {
        sessionStorage.updateData { data ->
            data.copy(sessions = data.sessions.mapValues { (_, credentials) ->
                if (credentials.accountId == accountId) credentials.copy(avatar = avatarUrl) else credentials
            })
        }
        session.credentials.value?.let { current ->
            if (current.accountId == accountId) {
                session.setCredentials(current.copy(avatar = avatarUrl))
            }
        }
    }

    override fun getCurrentSession(): Credentials? = session.credentials.value

    override fun getCurrentCapabilities(): Capabilities = session.capabilities.value

    suspend fun ensureFreshToken(): String? {
        val current = session.credentials.value ?: return null
        if (current.backendType != BackendType.LYNDEX) return null
        return if (isExpired(current)) refresh(current) else current.token
    }

    private suspend fun requestToken(grantType: String, body: Any): SupabaseTokenResponse {
        val response = runCatching {
            client.post("${LyndexBackend.AUTH_URL}/token") {
                header("apikey", LyndexBackend.SUPABASE_PUBLISHABLE_KEY)
                parameter("grant_type", grantType)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }.getOrElse { error ->
            throw IllegalStateException(readError(error), error)
        }

        if (!response.status.isSuccess()) {
            throw IllegalStateException(response.bodyAsText().ifBlank { "Lyndex authentication failed" })
        }
        return response.body()
    }

    private suspend fun refresh(current: Credentials): String? {
        if (current.refreshToken.isBlank()) return null
        return runCatching {
            val response = requestToken("refresh_token", RefreshGrant(current.refreshToken))
            val updated = current.copy(
                token = response.accessToken,
                refreshToken = response.refreshToken ?: current.refreshToken,
                expiresAtEpochSeconds = expiresAt(response)
            )
            storeCredentials(updated)
            updated.token
        }.onFailure { error ->
            Logger.w(tag = "LyndexAuth", throwable = error) { "Token refresh failed" }
        }.getOrNull()
    }

    private suspend fun ensureProfile(
        token: String,
        user: SupabaseUser,
        fallbackUsername: String = "",
        fallbackDisplayName: String = ""
    ): LyndexAuthProfileDto {
        fetchProfile(token, user.id)?.let { return it }

        val metadataUsername = user.userMetadata?.get("username")?.jsonPrimitive?.contentOrNull.orEmpty()
        val metadataDisplay = user.userMetadata?.get("display_name")?.jsonPrimitive?.contentOrNull.orEmpty()
        val username = normalizeUsername(
            fallbackUsername.ifBlank { metadataUsername.ifBlank { "user_${user.id.take(8)}" } }
        )
        val displayName = fallbackDisplayName.ifBlank {
            metadataDisplay.ifBlank { username }
        }

        runCatching {
            client.post("${LyndexBackend.REST_URL}/profiles") {
                header("apikey", LyndexBackend.SUPABASE_PUBLISHABLE_KEY)
                header(HttpHeaders.Authorization, "Bearer $token")
                header("Prefer", "return=representation")
                contentType(ContentType.Application.Json)
                setBody(ProfileInsert(user.id, username, displayName))
            }
        }

        return fetchProfile(token, user.id) ?: LyndexAuthProfileDto(
            id = user.id,
            username = username,
            displayName = displayName,
            avatarUrl = null
        )
    }

    private suspend fun fetchProfile(token: String, userId: String): LyndexAuthProfileDto? = runCatching {
        client.get("${LyndexBackend.REST_URL}/profiles") {
            header("apikey", LyndexBackend.SUPABASE_PUBLISHABLE_KEY)
            header(HttpHeaders.Authorization, "Bearer $token")
            parameter("select", "id,username,display_name,avatar_url")
            parameter("id", "eq.$userId")
        }.body<List<LyndexAuthProfileDto>>().firstOrNull()
    }.getOrNull()

    private suspend fun storeSession(response: SupabaseTokenResponse, profile: LyndexAuthProfileDto) {
        val username = profile.username
        val credentials = Credentials(
            accountId = profile.id,
            username = username,
            acct = username,
            displayName = profile.displayName ?: username,
            avatar = profile.avatarUrl.orEmpty(),
            serverUrl = LyndexBackend.SUPABASE_URL,
            token = response.accessToken,
            refreshToken = response.refreshToken.orEmpty(),
            clientId = "",
            clientSecret = "",
            createdAt = Clock.System.now().toEpochMilliseconds().toString(),
            backendType = BackendType.LYNDEX,
            expiresAtEpochSeconds = expiresAt(response)
        )
        storeCredentials(credentials)
    }

    private suspend fun storeCredentials(credentials: Credentials) {
        sessionStorage.updateData { data ->
            data.copy(
                sessions = data.sessions + (credentials.key() to credentials),
                activeKey = credentials.key()
            )
        }
        session.setCredentials(credentials)
    }

    private fun expiresAt(response: SupabaseTokenResponse): Long =
        Clock.System.now().epochSeconds + response.expiresIn.coerceAtLeast(60)

    private fun isExpired(credentials: Credentials): Boolean =
        credentials.expiresAtEpochSeconds > 0 &&
            credentials.expiresAtEpochSeconds <= Clock.System.now().epochSeconds + 60

    private fun normalizeUsername(value: String): String {
        val clean = value.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "")
        return if (clean.length in 3..30) clean else "user_${Clock.System.now().epochSeconds}"
    }

    private fun readError(error: Throwable): String {
        val raw = error.message.orEmpty()
        return runCatching {
            val element = json.parseToJsonElement(raw)
            element.jsonObject["msg"]?.jsonPrimitive?.contentOrNull
                ?: element.jsonObject["message"]?.jsonPrimitive?.contentOrNull
                ?: raw
        }.getOrDefault(raw).ifBlank { "Lyndex authentication failed" }
    }
}
