package com.exelyn.lyndex.domain.model

import com.exelyn.lyndex.domain.service.general.BackendType
import kotlinx.serialization.Serializable

@Serializable
data class Credentials(
    val accountId: String,
    val username: String,
    val acct: String? = null,
    val displayName: String,
    val avatar: String,
    val serverUrl: String,
    val token: String,
    val refreshToken: String,
    val clientId: String,
    val clientSecret: String,
    val createdAt: String,
    val backendType: BackendType,
    val expiresAtEpochSeconds: Long = 0
) {
    fun key(): String {
        val cleanUrl =
            serverUrl.removePrefix("https://").removePrefix("http://").removeSuffix("/")
        return "$cleanUrl:$accountId".lowercase()
    }
}