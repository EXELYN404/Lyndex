package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.di.LocalAppComponent
import com.exelyn.lyndex.domain.service.general.Session
import com.exelyn.lyndex.domain.service.platform.PlatformFeatures
import com.exelyn.lyndex.ui.theme.LyndexTheme
import com.exelyn.lyndex.utils.PushPermissionRequester
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.add_circle
import lyndex.app.generated.resources.house
import lyndex.app.generated.resources.mail
import lyndex.app.generated.resources.search
import lyndex.app.generated.resources.user_group

sealed interface LxRoute {
    data object Home : LxRoute
    data object Explore : LxRoute
    data object Create : LxRoute
    data object Inbox : LxRoute
    data object Profile : LxRoute
    data object Settings : LxRoute
    data object Notifications : LxRoute
    data object About : LxRoute
    data object EditProfile : LxRoute
    data object NewMessage : LxRoute
    data object NewGroup : LxRoute
    data class GroupInfo(val conversationId: String) : LxRoute
    data class AccountProfile(val accountId: String, val username: String) : LxRoute
    data class Post(val id: String) : LxRoute
    data class Chat(val conversationId: String) : LxRoute
}

private data class LxTab(val route: LxRoute, val label: String, val icon: org.jetbrains.compose.resources.DrawableResource)

private val tabs = listOf(
    LxTab(LxRoute.Home, "Home", Res.drawable.house),
    LxTab(LxRoute.Explore, "Explore", Res.drawable.search),
    LxTab(LxRoute.Create, "Create", Res.drawable.add_circle),
    LxTab(LxRoute.Inbox, "Inbox", Res.drawable.mail),
    LxTab(LxRoute.Profile, "You", Res.drawable.user_group),
)

private fun LxRoute.isTab(): Boolean = this == LxRoute.Home || this == LxRoute.Explore ||
    this == LxRoute.Create || this == LxRoute.Inbox || this == LxRoute.Profile

private fun LxRoute.showsBottomBar(): Boolean = isTab() || this == LxRoute.Settings

@Composable
fun App(appComponent: AppComponent, exitApp: () -> Unit) {
    CompositionLocalProvider(
        LocalAppComponent provides appComponent,
        LocalMetroViewModelFactory provides appComponent.metroViewModelFactory,
    ) {
        LyndexTheme {
            ProvideLxPalette {
                var activeUser by remember { mutableStateOf<String?>("unknown") }
                var activeUserName by remember { mutableStateOf<String?>(null) }
                var activeSessionKey by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(Unit) {
                    appComponent.preferences.preload()
                    val authService = appComponent.authService
                    authService.openSessionIfExist()
                    authService.activeUser.collect {
                        activeSessionKey = authService.getCurrentSession()?.key()
                        activeUser = it
                    }
                }
                LaunchedEffect(activeUser) {
                    appComponent.authService.activeUserName.collect { activeUserName = it }
                }

                val p = LocalLxPalette.current
                if (activeUser == "unknown") {
                    Box(Modifier.fillMaxSize().background(p.bg))
                    return@ProvideLxPalette
                }

                key(activeSessionKey, activeUser) {
                    if (activeUser == null) {
                        LxAuthScreen(appComponent)
                    } else {
                        LxShell(appComponent, activeUserName, exitApp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LxShell(appComponent: AppComponent, activeUserName: String?, exitApp: () -> Unit) {
    val p = LocalLxPalette.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val notify: (String) -> Unit = remember(scope, snackbar) {
        { message -> scope.launch { snackbar.showSnackbar(message) } }
    }
    val unread by appComponent.directMessagesBadgeState.count.collectAsState()
    val stack = remember { mutableStateListOf<LxRoute>() }
    var route by remember { mutableStateOf<LxRoute>(LxRoute.Home) }
    var notificationPermissionAsked by rememberSaveable { mutableStateOf(false) }

    if (PlatformFeatures.supportsPushNotifications && !notificationPermissionAsked) {
        PushPermissionRequester { notificationPermissionAsked = true }
    }

    val go: (LxRoute) -> Unit = { next ->
        if (next != route) {
            if (next.isTab()) {
                stack.clear()
            } else {
                stack.add(route)
            }
            route = next
        }
    }
    val back: () -> Unit = {
        route = stack.removeLastOrNull() ?: LxRoute.Home
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = route !is LxRoute.Home,
        onBackCompleted = back,
    )

    LaunchedEffect(Unit) {
        appComponent.directMessagesBadgeRefresher.start()
        appComponent.notificationBadgeRefresher.start()
        appComponent.directMessageIntentHandler.pendingChatOpen.collect { conversationId ->
            if (!conversationId.isNullOrBlank()) go(LxRoute.Chat(conversationId))
        }
    }

    CompositionLocalProvider(LocalLxToast provides notify) {
        Scaffold(
            containerColor = p.bg,
            contentWindowInsets = WindowInsets(0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier.padding(bottom = if (route.showsBottomBar()) 82.dp else 12.dp)
                        .windowInsetsPadding(WindowInsets.navigationBars),
                )
            },
            bottomBar = {
                if (route.showsBottomBar()) {
                    LxBottomBar(
                        selected = route,
                        unread = unread,
                        onSelect = go,
                    )
                }
            },
        ) { padding ->
            Box(
                Modifier.fillMaxSize().padding(padding)
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars)),
            ) {
                when (val current = route) {
                    LxRoute.Home -> LxHomeScreen(
                        appComponent = appComponent,
                        activeUserName = activeUserName,
                        onOpenPost = { go(LxRoute.Post(it)) },
                        onOpenNotifications = { go(LxRoute.Notifications) },
                        onOpenSettings = { go(LxRoute.Settings) },
                        onCreate = { go(LxRoute.Create) },
                        onExplore = { go(LxRoute.Explore) },
                        onOpenAccount = { id, username -> go(LxRoute.AccountProfile(id, username)) },
                    )

                    LxRoute.Explore -> LxExploreScreen(
                        appComponent = appComponent,
                        onOpenPost = { go(LxRoute.Post(it)) },
                        onOpenAccount = { id, username -> go(LxRoute.AccountProfile(id, username)) },
                    )

                    LxRoute.Create -> LxCreateScreen(
                        appComponent = appComponent,
                        onClose = { go(LxRoute.Home) },
                        onPublished = { go(LxRoute.Profile) },
                        onOpenSettings = { go(LxRoute.Settings) },
                    )

                    LxRoute.Inbox -> LxInboxScreen(
                        appComponent = appComponent,
                        onOpenChat = { go(LxRoute.Chat(it)) },
                        onOpenAccount = { id, username -> go(LxRoute.AccountProfile(id, username)) },
                        onNewMessage = { go(LxRoute.NewMessage) },
                        onNewGroup = { go(LxRoute.NewGroup) },
                    )

                    LxRoute.Profile -> LxProfileScreen(
                        appComponent = appComponent,
                        onOpenSettings = { go(LxRoute.Settings) },
                        onEditProfile = { go(LxRoute.EditProfile) },
                        onOpenPost = { go(LxRoute.Post(it)) },
                    )

                    LxRoute.Settings -> LxSettingsScreen(
                        appComponent = appComponent,
                        onBack = back,
                        onOpenAbout = { go(LxRoute.About) },
                        onOpenNotifications = { go(LxRoute.Notifications) },
                        onOpenProfile = { go(LxRoute.Profile) },
                        onEditProfile = { go(LxRoute.EditProfile) },
                        onLogout = {
                            scope.launch {
                                appComponent.authService.deleteSession()
                            }
                        },
                    )

                    LxRoute.Notifications -> LxNotificationsScreen(
                        appComponent = appComponent,
                        onBack = back,
                        onOpenPost = { go(LxRoute.Post(it)) },
                        onOpenAccount = { id, username -> go(LxRoute.AccountProfile(id, username)) },
                        onOpenChat = { go(LxRoute.Chat(it)) },
                    )

                    LxRoute.About -> LxAboutScreen(onBack = back)

                    LxRoute.EditProfile -> LxEditProfileScreen(
                        appComponent = appComponent,
                        onBack = back,
                    )

                    LxRoute.NewMessage -> LxNewMessageScreen(
                        appComponent = appComponent,
                        onBack = back,
                        onOpenChat = { go(LxRoute.Chat(it)) },
                        onOpenAccount = { id, username -> go(LxRoute.AccountProfile(id, username)) },
                    )

                    LxRoute.NewGroup -> LxNewGroupScreen(
                        appComponent = appComponent,
                        onBack = back,
                        onCreated = { go(LxRoute.Chat(it)) },
                        onOpenAccount = { id, username -> go(LxRoute.AccountProfile(id, username)) },
                    )

                    is LxRoute.AccountProfile -> LxAccountProfileScreen(
                        appComponent = appComponent,
                        accountId = current.accountId,
                        username = current.username,
                        onBack = back,
                        onOpenPost = { go(LxRoute.Post(it)) },
                        onOpenChat = { go(LxRoute.Chat(it)) },
                    )

                    is LxRoute.Post -> LxPostScreen(
                        appComponent = appComponent,
                        postId = current.id,
                        onBack = back,
                        onOpenAccount = { id, username -> go(LxRoute.AccountProfile(id, username)) },
                    )

                    is LxRoute.Chat -> LxChatScreen(
                        appComponent = appComponent,
                        conversationId = current.conversationId,
                        onBack = back,
                        onOpenGroupInfo = { go(LxRoute.GroupInfo(it)) },
                        onOpenAccount = { id, username -> go(LxRoute.AccountProfile(id, username)) },
                    )

                    is LxRoute.GroupInfo -> LxGroupInfoScreen(
                        appComponent = appComponent,
                        conversationId = current.conversationId,
                        onBack = back,
                        onOpenAccount = { id, username -> go(LxRoute.AccountProfile(id, username)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LxBottomBar(selected: LxRoute, unread: Int, onSelect: (LxRoute) -> Unit) {
    val p = LocalLxPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(52.dp).shadow(16.dp, RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
            .background(p.bg2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        tabs.forEach { tab ->
            val active = selected == tab.route ||
                (selected is LxRoute.Chat && tab.route == LxRoute.Inbox)
            Box(
                modifier = Modifier.weight(1f).height(48.dp)
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) p.fill else Color.Transparent)
                    .clickable { onSelect(tab.route) },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        vectorResource(tab.icon),
                        contentDescription = tab.label,
                        tint = if (active) p.text else p.faint,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        tab.label,
                        color = if (active) p.text else p.faint,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (tab.route == LxRoute.Inbox && unread > 0) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 6.dp)
                            .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                            .clip(RoundedCornerShape(999.dp)).background(p.danger)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (unread > 99) "99+" else unread.toString(),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}
