package com.exelyn.lyndex.domain.repository.federation

import co.touchlab.kermit.Logger
import com.exelyn.lyndex.domain.model.AuthData
import com.exelyn.lyndex.domain.model.AuthToken
import com.exelyn.lyndex.domain.service.general.NetworkProxyPlugin
import com.exelyn.lyndex.domain.service.federation.model.FederationAccountDto
import de.jensklingenberg.ktorfit.Ktorfit
import de.jensklingenberg.ktorfit.http.Field
import de.jensklingenberg.ktorfit.http.FormUrlEncoded
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Header
import de.jensklingenberg.ktorfit.http.POST
import de.jensklingenberg.ktorfit.http.Query
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json


interface FederationAuthApi {
    companion object {
        fun createFederationAuthApi(baseUrl: Url, json: Json): FederationAuthApi {
            val httpClient = HttpClient {
                install(NetworkProxyPlugin)
                install(ContentNegotiation) { json(json) }
                install(Logging) {
                    logger = object : io.ktor.client.plugins.logging.Logger {
                        override fun log(message: String) {
                            Logger.v(tag = "Lyndex HttpAuth") {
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
            return ktorfit.createFederationAuthApi()
        }
    }

    @POST("api/v1/apps")
    suspend fun getAuthData(
        @Query("client_name") clientName: String,
        @Query("redirect_uris") redirectUrl: String
    ): AuthData

    @FormUrlEncoded
    @POST("oauth/token")
    suspend fun getToken(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("code") code: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("grant_type") grantType: String
    ): AuthToken

    @FormUrlEncoded
    @POST("oauth/token")
    suspend fun getTokenRefresh(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("refresh_token") refreshToken: String,
        @Field("grant_type") grantType: String
    ): AuthToken

    @GET("api/v1/accounts/verify_credentials")
    suspend fun verify(
        @Header("Authorization") token: String
    ): FederationAccountDto
}