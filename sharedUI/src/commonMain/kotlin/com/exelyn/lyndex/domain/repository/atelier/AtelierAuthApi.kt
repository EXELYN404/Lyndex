package com.exelyn.lyndex.domain.repository.atelier

import co.touchlab.kermit.Logger
import com.exelyn.lyndex.domain.model.AuthDataAtelier
import com.exelyn.lyndex.domain.model.AuthTokenAtelier
import com.exelyn.lyndex.domain.service.general.NetworkProxyPlugin
import com.exelyn.lyndex.domain.service.atelier.model.AtelierAccountDto
import de.jensklingenberg.ktorfit.Ktorfit
import de.jensklingenberg.ktorfit.http.Field
import de.jensklingenberg.ktorfit.http.FormUrlEncoded
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Header
import de.jensklingenberg.ktorfit.http.POST
import de.jensklingenberg.ktorfit.http.Path
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json


interface AtelierAuthApi {
    companion object {
        fun createAtelierAuthApi(baseUrl: Url, json: Json): AtelierAuthApi {
            val httpClient = HttpClient {
                install(NetworkProxyPlugin)
                install(ContentNegotiation) { json(json) }
                install(Logging) {
                    logger = object : io.ktor.client.plugins.logging.Logger {
                        override fun log(message: String) {
                            Logger.v(tag = "Atelier HttpAuth") {
                                message.lines().joinToString { "\n\t\t$it" }
                            }
                        }
                    }
                    level = LogLevel.INFO
                }
            }
            val ktorfit = Ktorfit.Builder()
                .httpClient(httpClient)
                .baseUrl(baseUrl.toString())
                .build()
            return ktorfit.createAtelierAuthApi()
        }
    }

    @FormUrlEncoded
    @POST("api/v1/auth-dynamic-clients")
    suspend fun getAuthData(
        @Field("client_name") clientName: String,
        @Field("redirect_uris") redirectUris: List<String>,
        @Field("grant_types") grantTypes: List<String> = listOf("authorization_code", "refresh_token"),
        @Field("response_types") responseTypes: List<String> = listOf("code")
    ): AuthDataAtelier

    @FormUrlEncoded
    @POST("api/v1/oauth/token")
    suspend fun getToken(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String?,
        @Field("code") code: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("grant_type") grantType: String
    ): AuthTokenAtelier

    @FormUrlEncoded
    @POST("api/v1/oauth/token")
    suspend fun getTokenRefresh(
        @Field("client_id") clientId: String,
        @Field("refresh_token") refreshToken: String,
        @Field("grant_type") grantType: String
    ): AuthTokenAtelier

    @GET("api/v1/users/{username}")
    suspend fun verify(
        @Header("Authorization") token: String,
        @Path("username") username: String
    ): AtelierAccountDto
}