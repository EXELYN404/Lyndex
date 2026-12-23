package com.exelyn.lyndex.domain.service.general

import io.ktor.client.plugins.api.SendingRequest
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.Url
import io.ktor.http.encodeURLParameter
import io.ktor.http.takeFrom

internal expect val PROXY_URL: String

object NetworkProxy {
    fun url(originalUrl: String): String {
        val base = PROXY_URL.trimEnd('/')
        if (base.isEmpty() || !originalUrl.startsWith("http://", ignoreCase = true) &&
            !originalUrl.startsWith("https://", ignoreCase = true)
        ) return originalUrl
        val host = Url(originalUrl).host
        if (host == Url(base).host || host in DIRECT_HOSTS) return originalUrl
        // Encode the whole URL so ?, #, % and duplicate query parameters survive routing.
        return "$base/${originalUrl.encodeURLParameter()}"
    }

    private val DIRECT_HOSTS = setOf("api.github.com")
}

// Runs immediately before the engine: session host selection and auth/refresh logic
// still see the original URL. Includes redirects and retries without double wrapping.
val NetworkProxyPlugin = createClientPlugin("NetworkProxy") {
    on(SendingRequest) { request, _ ->
        val originalUrl = request.url.buildString()
        val proxiedUrl = NetworkProxy.url(originalUrl)
        if (proxiedUrl != originalUrl) {
            // takeFrom adds to the existing query parameters instead of replacing them
            request.url.encodedParameters.clear()
            request.url.takeFrom(proxiedUrl)
        }
    }
}
