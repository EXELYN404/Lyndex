package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.model.credentialsToAccount
import com.exelyn.lyndex.domain.model.uiKey
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.add_circle
import lyndex.app.generated.resources.notifications
import lyndex.app.generated.resources.search
import lyndex.app.generated.resources.settings

@Composable
fun LxHomeScreen(
    appComponent: AppComponent,
    activeUserName: String?,
    onOpenPost: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onCreate: () -> Unit,
    onExplore: () -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val scope = rememberCoroutineScope()
    val unreadNotifications by appComponent.notificationBadgeState.count.collectAsState()
    var me by remember { mutableStateOf<Account?>(null) }
    var tab by remember { mutableIntStateOf(0) }
    var reload by remember { mutableIntStateOf(0) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        appComponent.accountService.getOwnAccount().collect { result ->
            if (result is Resource.Success) me = result.data
        }
    }
    if (me == null) {
        val session = appComponent.authService.getCurrentSession()
        if (session != null) me = credentialsToAccount(session)
    }

    LaunchedEffect(tab, reload) {
        loading = true
        error = null
        val flow = when (tab) {
            1 -> appComponent.timelineService.getLocalTimeline()
            2 -> appComponent.timelineService.getGlobalTimeline()
            else -> appComponent.timelineService.getHomeTimeline()
        }
        flow.collect { result ->
            when (result) {
                is Resource.Success -> {
                    posts = result.data.data
                    loading = false
                }
                is Resource.Error -> {
                    error = result.message
                    loading = false
                }
                is Resource.Loading -> loading = true
            }
        }
    }

    val stories = remember(posts, me) {
        (listOfNotNull(me) + posts.map { it.account }).distinctBy { it.id }.take(6)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(p.bg),
        contentPadding = PaddingValues(bottom = 102.dp),
    ) {
        item {
            LxTopBar(brand = true, actions = {
                LxIconButton(Res.drawable.search, "Search", onExplore)
                Box {
                    LxIconButton(
                        Res.drawable.notifications,
                        "Notifications",
                        onOpenNotifications,
                        tint = p.text,
                    )
                    if (unreadNotifications > 0) {
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 4.dp)
                                .size(15.dp).clip(CircleShape).background(p.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (unreadNotifications > 99) "99" else unreadNotifications.toString(),
                                color = p.accentContrast,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
                LxIconButton(Res.drawable.settings, "Settings", onOpenSettings)
            })
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(58.dp).clip(CircleShape).background(p.surface)
                                .border(1.dp, p.stroke, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                vectorResource(Res.drawable.add_circle),
                                contentDescription = "Your story",
                                tint = p.muted,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text("Your story", color = p.muted, fontSize = 9.5.sp, modifier = Modifier.padding(top = 5.dp))
                    }
                }
                items(stories) { account ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(58.dp).clip(CircleShape)
                                .background(Brush.linearGradient(listOf(p.faint, p.text)))
                                .padding(2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LxAvatar(account, size = 54.dp)
                        }
                        Text(
                            (account.displayname ?: account.username).substringBefore(" "),
                            color = p.muted,
                            fontSize = 9.5.sp,
                            modifier = Modifier.padding(top = 5.dp),
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }

        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("Home", "Local", "Global").forEachIndexed { index, label ->
                    Box(
                        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (tab == index) p.surface3 else Color.Transparent)
                            .clickable { tab = index },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            color = if (tab == index) p.text else p.muted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(18.dp)).background(p.surface)
                    .clickable(onClick = onCreate)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LxAvatar(me, name = activeUserName, size = 34.dp)
                Text("Share a new moment…", color = p.faint, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(p.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        vectorResource(Res.drawable.add_circle),
                        contentDescription = "New post",
                        tint = p.accentContrast,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        when {
            loading && posts.isEmpty() -> item { LxLoading() }
            error != null && posts.isEmpty() -> item {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = p.muted, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    LxButton("Try again", onClick = { reload++ })
                }
            }
            posts.isEmpty() -> item { LxCenteredMessage("No posts yet.") }
            else -> items(posts, key = { it.uiKey }) { post ->
                Box(Modifier.padding(horizontal = 16.dp, vertical = 7.dp)) {
                    LxPostCard(
                        post = post,
                        onOpen = { onOpenPost(post.id) },
                        onLike = { liked ->
                            scope.launch {
                                val flow = if (liked) appComponent.postService.likePost(post.id)
                                else appComponent.postService.unlikePost(post.id)
                                val result = flow.last()
                                if (result is Resource.Error) toast(result.message.orEmpty())
                            }
                        },
                        onBookmark = { saved ->
                            scope.launch {
                                val flow = if (saved) appComponent.postService.bookmarkPost(post.id)
                                else appComponent.postService.unBookmarkPost(post.id)
                                val result = flow.last()
                                if (result is Resource.Error) toast(result.message.orEmpty())
                            }
                        },
                        onShare = { toast("Share sheet") },
                        onMore = { toast("Post options") },
                    )
                }
            }
        }
    }
}
