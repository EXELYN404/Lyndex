package com.exelyn.lyndex.domain.service.general

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Credentials
import com.exelyn.lyndex.domain.model.SessionStorage
import com.exelyn.lyndex.domain.service.capabilities.Capabilities
import com.exelyn.lyndex.domain.service.lyndex.LyndexAuthService
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.http.Url
import kotlinx.coroutines.flow.Flow

interface AuthService {
    companion object {
        const val clientName = "lyndex"
        const val grantType = "authorization_code"
        val domainRegex: Regex =
            "^((\\*)|((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)|((\\*\\.)?([a-zA-Z0-9-]+\\.){0,5}[a-zA-Z0-9-][a-zA-Z0-9-]+\\.[a-zA-Z]{2,63}?))\$".toRegex()
    }

    val activeUser: Flow<String?>
    val activeUserName: Flow<String?>

    suspend fun auth(host: String)

    suspend fun login(email: String, password: String) {
        throw UnsupportedOperationException("This backend does not support email login")
    }

    suspend fun register(
        email: String, password: String, username: String, displayName: String
    ) {
        throw UnsupportedOperationException("This backend does not support email registration")
    }

    suspend fun openSessionIfExist(key: String? = null)

    fun isValidHost(host: String): Boolean = domainRegex.matches(host)

    suspend fun deleteSession(keyParam: String? = null)

    suspend fun getAvailableSessions(): SessionStorage

    suspend fun updateSessionAvatar(accountId: String, avatarUrl: String)

    fun getCurrentSession(): Credentials?
    fun getCurrentCapabilities(): Capabilities

    fun getServerUrl(host: String): Url {
        require(isValidHost(host)) { "The host is invalid '$host'" }
        return Url("https://$host/")
    }
}

@Inject
@SingleIn(AppScope::class)
class AuthServiceDelegate(
    private val lyndex: LyndexAuthService
) : AuthService {

    override val activeUser: Flow<String?> = lyndex.activeUser
    override val activeUserName: Flow<String?> = lyndex.activeUserName

    override suspend fun auth(host: String) = lyndex.auth(host)

    override suspend fun login(email: String, password: String) = lyndex.login(email, password)

    override suspend fun register(
        email: String, password: String, username: String, displayName: String
    ) = lyndex.register(email, password, username, displayName)

    override suspend fun openSessionIfExist(key: String?) = lyndex.openSessionIfExist(key)

    override suspend fun deleteSession(keyParam: String?) = lyndex.deleteSession(keyParam)

    override suspend fun getAvailableSessions(): SessionStorage = lyndex.getAvailableSessions()

    override suspend fun updateSessionAvatar(accountId: String, avatarUrl: String) =
        lyndex.updateSessionAvatar(accountId, avatarUrl)

    override fun getCurrentSession(): Credentials? = lyndex.getCurrentSession()
    override fun getCurrentCapabilities(): Capabilities = lyndex.getCurrentCapabilities()
}