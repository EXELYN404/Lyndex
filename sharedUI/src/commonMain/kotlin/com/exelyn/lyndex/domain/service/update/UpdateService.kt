package com.exelyn.lyndex.domain.service.update

import com.exelyn.lyndex.di.AppComponent.SimpleClient
import com.exelyn.lyndex.di.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class AppRelease(
    val tag: String,
    val name: String,
    val url: String,
    val apkUrl: String?,
    val publishedAt: String,
)

interface UpdateService {
    suspend fun latestRelease(): AppRelease
}

@Inject
@SingleIn(AppScope::class)
class GithubUpdateService(
    @SimpleClient private val client: HttpClient,
    private val json: Json,
) : UpdateService {
    override suspend fun latestRelease(): AppRelease {
        val body = client.get(LATEST_RELEASE_URL) {
            header("Accept", "application/vnd.github+json")
        }.bodyAsText()
        return json.decodeFromString<GithubRelease>(body).let {
            AppRelease(
                tag = it.tagName,
                name = it.name.ifBlank { it.tagName },
                url = it.htmlUrl,
                apkUrl = it.assets.firstOrNull { asset ->
                    asset.name.endsWith(".apk", ignoreCase = true)
                }?.downloadUrl,
                publishedAt = it.publishedAt,
            )
        }
    }

    @Serializable
    private data class GithubRelease(
        @SerialName("tag_name") val tagName: String,
        val name: String = "",
        @SerialName("html_url") val htmlUrl: String,
        @SerialName("published_at") val publishedAt: String = "",
        val assets: List<GithubAsset> = emptyList(),
    )

    @Serializable
    private data class GithubAsset(
        val name: String,
        @SerialName("browser_download_url") val downloadUrl: String,
    )

    private companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/EXELYN404/Lyndex/releases/latest"
    }
}

fun String.isNewerThan(other: String): Boolean {
    val latest = versionParts()
    val current = other.versionParts()
    val size = maxOf(latest.size, current.size)
    for (index in 0 until size) {
        val comparison = (latest.getOrNull(index) ?: 0).compareTo(current.getOrNull(index) ?: 0)
        if (comparison != 0) return comparison > 0
    }
    return false
}

private fun String.versionParts(): List<Int> = trim()
    .removePrefix("v")
    .removePrefix("V")
    .substringBefore('-')
    .substringBefore('+')
    .split('.')
    .map { it.toIntOrNull() ?: 0 }
