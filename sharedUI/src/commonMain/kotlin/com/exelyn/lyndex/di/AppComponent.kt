package com.exelyn.lyndex.di

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import co.touchlab.kermit.Logger
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.CachePolicy
import com.exelyn.lyndex.domain.model.SavedSearches
import com.exelyn.lyndex.domain.model.SessionStorage
import com.exelyn.lyndex.domain.repository.database.CacheDatabase
import com.exelyn.lyndex.domain.repository.database.FediseaDao
import com.exelyn.lyndex.domain.repository.database.createCacheDatabase
import com.exelyn.lyndex.domain.repository.federation.FederationApi
import com.exelyn.lyndex.domain.repository.federation.createFederationApi
import com.exelyn.lyndex.domain.repository.serializers.SavedSearchesSerializer
import com.exelyn.lyndex.domain.repository.serializers.SessionStorageSerializer
import com.exelyn.lyndex.domain.repository.atelier.AtelierApi
import com.exelyn.lyndex.domain.repository.atelier.createAtelierApi
import com.exelyn.lyndex.domain.service.file.FileService
import com.exelyn.lyndex.domain.service.general.AccountService
import com.exelyn.lyndex.domain.service.general.AccountServiceDelegate
import com.exelyn.lyndex.domain.service.general.AppIconManager
import com.exelyn.lyndex.domain.service.general.AppIconService
import com.exelyn.lyndex.domain.service.general.AppIconServiceDelegate
import com.exelyn.lyndex.domain.service.general.AuthService
import com.exelyn.lyndex.domain.service.general.AuthServiceDelegate
import com.exelyn.lyndex.domain.service.general.CollectionService
import com.exelyn.lyndex.domain.service.general.CollectionServiceDelegate
import com.exelyn.lyndex.domain.service.general.DirectMessagesService
import com.exelyn.lyndex.domain.service.general.DirectMessagesServiceDelegate
import com.exelyn.lyndex.domain.service.general.ExploreService
import com.exelyn.lyndex.domain.service.general.ExploreServiceDelegate
import com.exelyn.lyndex.domain.service.general.InstanceService
import com.exelyn.lyndex.domain.service.general.InstanceServiceDelegate
import com.exelyn.lyndex.domain.service.general.NetworkProxyPlugin
import com.exelyn.lyndex.domain.service.general.NotificationService
import com.exelyn.lyndex.domain.service.general.NotificationServiceDelegate
import com.exelyn.lyndex.domain.service.general.PostEditorService
import com.exelyn.lyndex.domain.service.general.PostEditorServiceDelegate
import com.exelyn.lyndex.domain.service.general.PostService
import com.exelyn.lyndex.domain.service.general.PostServiceDelegate
import com.exelyn.lyndex.domain.service.general.PushSubscriptionService
import com.exelyn.lyndex.domain.service.general.PushSubscriptionServiceDelegate
import com.exelyn.lyndex.domain.service.general.Session
import com.exelyn.lyndex.domain.service.general.StoryService
import com.exelyn.lyndex.domain.service.general.StoryServiceDelegate
import com.exelyn.lyndex.domain.service.general.TimelineService
import com.exelyn.lyndex.domain.service.general.TimelineServiceDelegate
import com.exelyn.lyndex.domain.service.general.WidgetService
import com.exelyn.lyndex.domain.service.general.WidgetServiceDelegate
import com.exelyn.lyndex.domain.service.lyndex.LyndexAuthService
import com.exelyn.lyndex.domain.service.federation.FederationAuthInterceptor
import com.exelyn.lyndex.domain.service.platform.Platform
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.domain.service.update.GithubUpdateService
import com.exelyn.lyndex.domain.service.update.UpdateService
import com.exelyn.lyndex.domain.service.atelier.AtelierAuthInterceptor
import com.exelyn.lyndex.ui.events.AccountIntentHandler
import com.exelyn.lyndex.ui.events.BackToTopTrigger
import com.exelyn.lyndex.ui.events.DirectMessageIntentHandler
import com.exelyn.lyndex.ui.events.DirectMessagesBadgeRefresher
import com.exelyn.lyndex.ui.events.DirectMessagesBadgeState
import com.exelyn.lyndex.ui.events.GlobalNavigator
import com.exelyn.lyndex.ui.events.GlobalNavigatorImpl
import com.exelyn.lyndex.ui.events.NotificationBadgeRefresher
import com.exelyn.lyndex.ui.events.NotificationBadgeState
import com.exelyn.lyndex.ui.events.PushNotificationIntentHandler
import com.exelyn.lyndex.ui.events.SearchFieldFocus
import com.exelyn.lyndex.ui.events.SystemFileShare
import com.exelyn.lyndex.ui.events.SystemUrlHandler
import com.exelyn.lyndex.utils.AppBuildConfig
import com.exelyn.lyndex.utils.KmpContext
import com.exelyn.lyndex.utils.coilContext
import de.jensklingenberg.ktorfit.Ktorfit
import de.jensklingenberg.ktorfit.converter.CallConverterFactory
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.Qualifier
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.plugin
import io.ktor.http.Url
import io.ktor.http.set
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlin.reflect.KClass

abstract class AppScope private constructor()

val LocalAppComponent = staticCompositionLocalOf<AppComponent> { error("no AppComponent") }

@Inject
@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
class LyndexViewModelFactory(
    override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel>,
    override val manualAssistedFactoryProviders:
        Map<KClass<out ManualViewModelAssistedFactory>, () -> ManualViewModelAssistedFactory>,
) : MetroViewModelFactory()

@OptIn(ExperimentalCoilApi::class)
@DependencyGraph(AppScope::class)
abstract class AppComponent : ViewModelGraph {
    abstract val context: KmpContext
    abstract val iconManager: AppIconManager
    abstract val systemUrlHandler: SystemUrlHandler
    abstract val systemFileShare: SystemFileShare
    abstract val platform: Platform

    abstract val accountIntentHandler: AccountIntentHandler
    abstract val pushNotificationIntentHandler: PushNotificationIntentHandler
    abstract val directMessageIntentHandler: DirectMessageIntentHandler

    abstract val authService: AuthService
    abstract val accountService: AccountService
    abstract val timelineService: TimelineService
    abstract val exploreService: ExploreService
    abstract val directMessagesService: DirectMessagesService
    abstract val notificationService: NotificationService
    abstract val postService: PostService
    abstract val postEditorService: PostEditorService
    abstract val storyService: StoryService
    abstract val widgetService: WidgetService
    abstract val notificationBadgeRefresher: NotificationBadgeRefresher
    abstract val directMessagesBadgeRefresher: DirectMessagesBadgeRefresher

    abstract val preferences: UserPreferences
    abstract val searchFieldFocus: SearchFieldFocus
    abstract val backToTopTrigger: BackToTopTrigger
    abstract val globalNavigator: GlobalNavigator
    abstract val notificationBadgeState: NotificationBadgeState
    abstract val directMessagesBadgeState: DirectMessagesBadgeState
    abstract val pushSubscriptionService: PushSubscriptionService
    abstract val updateService: UpdateService

    @Binds
    abstract val GlobalNavigatorImpl.bindGlobalNavigator: GlobalNavigator

    @Binds
    abstract val TimelineServiceDelegate.provideTimelineService: TimelineService

    @Binds
    abstract val ExploreServiceDelegate.provideExploreService: ExploreService

    @Binds
    abstract val AppIconServiceDelegate.provideAppIconService: AppIconService

    @Binds
    abstract val PostEditorServiceDelegate.providePostEditorService: PostEditorService

    @Binds
    abstract val PostServiceDelegate.providePostService: PostService

    @Binds
    abstract val StoryServiceDelegate.provideStoryService: StoryService

    @Binds
    abstract val WidgetServiceDelegate.provideWidgetService: WidgetService

    @Binds
    abstract val NotificationServiceDelegate.provideNotificationService: NotificationService

    @Binds
    abstract val InstanceServiceDelegate.provideInstanceService: InstanceService

    @Binds
    abstract val AuthServiceDelegate.provideAuthService: AuthService

    @Binds
    abstract val AccountServiceDelegate.provideAccountService: AccountService

    @Binds
    abstract val CollectionServiceDelegate.provideCollectionService: CollectionService

    @Binds
    abstract val DirectMessagesServiceDelegate.provideDirectMessagesService: DirectMessagesService

    @Binds
    abstract val PushSubscriptionServiceDelegate.provideDirectMessagesService: PushSubscriptionService

    @Binds
    abstract val GithubUpdateService.bindUpdateService: UpdateService

    @Provides
    @SingleIn(AppScope::class)
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        encodeDefaults = true
        coerceInputValues = true
    }

    @Qualifier
    @Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.VALUE_PARAMETER)
    annotation class FederationClient

    @Qualifier
    @Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.VALUE_PARAMETER)
    annotation class AtelierClient

    @Qualifier
    @Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.VALUE_PARAMETER)
    annotation class SimpleClient

    @Qualifier
    @Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.VALUE_PARAMETER)
    annotation class LyndexClient

    @Provides
    @SingleIn(AppScope::class)
    @FederationClient
    fun provideFederationHttpClient(
        json: Json,
        session: Session,
        sessionStorage: DataStore<SessionStorage>,
        globalNavigator: GlobalNavigator
    ): HttpClient {
        val authInterceptor =
            FederationAuthInterceptor(session, json, sessionStorage, globalNavigator)

        return HttpClient {
            install(NetworkProxyPlugin)

            expectSuccess = true
            install(ContentNegotiation) { json(json) }
            install(Logging) {
                logger = object : io.ktor.client.plugins.logging.Logger {
                    override fun log(message: String) {
                        val formattedMessage =
                            message.lines().joinToString(separator = "\n") { "\t\t$it" }
                        Logger.v(tag = "LyndexHttp") {
                            formattedMessage
                        }
                    }
                }
                level = if (AppBuildConfig.isDebug) {
                    LogLevel.ALL
                } else {
                    LogLevel.NONE
                }
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 60000
                socketTimeoutMillis = 60000
                connectTimeoutMillis = 60000
            }
        }.apply {
            plugin(HttpSend).intercept { request ->
                // Apply the correct server URL from session credentials without executing.
                // Previously Session.intercept() called execute() here, which caused every
                // request to be sent twice: once without the Bearer token (triggering a 401
                // from the server) and once with it. For multipart uploads the first execute
                // consumes the request body, so the retried authenticated request fails too.
                session.credentials.value?.let { creds ->
                    if (request.url.host == "err.or") {
                        request.url.set(host = Url(creds.serverUrl).host)
                    }
                }
                with(authInterceptor) { intercept(request) }
            }
        }
    }

    @Provides
    @SingleIn(AppScope::class)
    fun provideFederationApi(@FederationClient client: HttpClient): FederationApi =
        Ktorfit.Builder()
            .converterFactories(CallConverterFactory())
            .httpClient(client)
            .baseUrl("https://err.or/")
            .build()
            .createFederationApi()

    @Provides
    @SingleIn(AppScope::class)
    @AtelierClient
    fun provideAtelierHttpClient(
        json: Json,
        session: Session,
        sessionStorage: DataStore<SessionStorage>,
        globalNavigator: GlobalNavigator
    ): HttpClient {
        val authInterceptor =
            AtelierAuthInterceptor(session, json, sessionStorage, globalNavigator)

        return HttpClient {
            install(NetworkProxyPlugin)

            expectSuccess = true
            install(ContentNegotiation) { json(json) }
            install(Logging) {
                logger = object : io.ktor.client.plugins.logging.Logger {
                    override fun log(message: String) {
                        Logger.v(tag = "Lyndex HttpClient") {
                            message.lines().joinToString { "\n\t\t$it" }
                        }
                    }
                }
                level = if (AppBuildConfig.isDebug) {
                    LogLevel.ALL
                } else {
                    LogLevel.NONE
                }
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 60000
                socketTimeoutMillis = 60000
                connectTimeoutMillis = 60000
            }
        }.apply {
            plugin(HttpSend).intercept { request ->
                session.credentials.value?.let { creds ->
                    if (request.url.host == "err.or") {
                        request.url.set(host = Url(creds.serverUrl).host)
                    }
                }
                with(authInterceptor) { intercept(request) }
            }
        }
    }

    @Provides
    @SingleIn(AppScope::class)
    @SimpleClient
    fun provideSimpleHttpClient(): HttpClient {
        return HttpClient {
            install(NetworkProxyPlugin)
            expectSuccess = true
        }
    }

    @Provides
    @SingleIn(AppScope::class)
    @LyndexClient
    fun provideLyndexHttpClient(json: Json): HttpClient {
        return HttpClient {
            expectSuccess = false
            install(ContentNegotiation) { json(json) }
            install(HttpTimeout) {
                requestTimeoutMillis = 60000
                socketTimeoutMillis = 60000
                connectTimeoutMillis = 60000
            }
            install(Logging) {
                logger = object : io.ktor.client.plugins.logging.Logger {
                    override fun log(message: String) {
                        Logger.v(tag = "LyndexBackend") { message }
                    }
                }
                level = if (AppBuildConfig.isDebug) LogLevel.INFO else LogLevel.NONE
            }
        }
    }

    @Provides
    @SingleIn(AppScope::class)
    fun provideAtelierApi(@AtelierClient client: HttpClient): AtelierApi =
        Ktorfit.Builder()
            .converterFactories(CallConverterFactory())
            .httpClient(client)
            .baseUrl("https://err.or/")
            .build()
            .createAtelierApi()

    @Provides
    @SingleIn(AppScope::class)
    fun providePreferences(): DataStore<Preferences> =
        FileService.createPreferences("settings.preferences_pb")

    @Provides
    @SingleIn(AppScope::class)
    fun provideSavedSearchesDataStore(): DataStore<SavedSearches> =
        FileService.createDataStore("saved_searches_2.json", SavedSearchesSerializer)

    @Provides
    @SingleIn(AppScope::class)
    fun provideSessionStorageDataStore(): DataStore<SessionStorage> =
        FileService.createDataStore("session_storage_datastore.json", SessionStorageSerializer)

    @Provides
    @SingleIn(AppScope::class)
    fun provideCacheDatabase(context: KmpContext): CacheDatabase = createCacheDatabase(context)

    @Provides
    fun provideFediseaDao(database: CacheDatabase): FediseaDao = database.fediseaDao()

    @Provides
    @SingleIn(AppScope::class)
    fun provideImageLoader(): ImageLoader =
        ImageLoader.Builder(context.coilContext)
            .components { add(KtorNetworkFetcherFactory(provideSimpleHttpClient())) }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .memoryCache(
                MemoryCache.Builder()
                    .maxSizePercent(context.coilContext, 0.2)
                    .build()
            )
            .diskCachePolicy(CachePolicy.ENABLED)
            .diskCache(FileService.createDiskCache())
            .build()

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides context: KmpContext,
            @Provides iconManager: AppIconManager,
        ): AppComponent
    }
}