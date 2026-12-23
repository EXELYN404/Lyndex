package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.service.utils.Resource
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.mail
import lyndex.app.generated.resources.share

@Composable
fun LxAccountProfileScreen(
    appComponent: AppComponent,
    accountId: String,
    username: String,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenChat: (String) -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val scope = rememberCoroutineScope()
    var account by remember { mutableStateOf<Account?>(null) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var following by remember { mutableStateOf(false) }
    var followedBy by remember { mutableStateOf(false) }
    var followBusy by remember { mutableStateOf(false) }
    var messageBusy by remember { mutableStateOf(false) }
    val myId = appComponent.authService.getCurrentSession()?.accountId

    LaunchedEffect(accountId, username) {
        appComponent.accountService.getAccount(accountId, username).collect { result ->
            if (result is Resource.Success) account = result.data
            if (result is Resource.Error) toast(result.message.orEmpty())
        }
    }
    LaunchedEffect(accountId, username) {
        appComponent.postService.getPostsOfAccount(accountId, username).collect { result ->
            if (result is Resource.Success) posts = result.data.data
        }
    }
    LaunchedEffect(account?.id) {
        val id = account?.id ?: return@LaunchedEffect
        if (id == myId) return@LaunchedEffect
        appComponent.accountService.getRelationships(listOf(id)).collect { result ->
            if (result is Resource.Success) {
                val relationship = result.data.firstOrNull()
                following = relationship?.following == true
                followedBy = relationship?.followedBy == true
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(p.bg),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            LxTopBar(title = "@$username", onBack = onBack, actions = {
                LxIconButton(Res.drawable.share, "Share profile", {
                    val handle = account?.username ?: username
                    appComponent.platform.shareText("Follow @$handle on Lyndex")
                })
            })
        }
        item {
            val current = account
            if (current == null) {
                LxLoading()
            } else {
                Column(Modifier.padding(horizontal = 18.dp)) {
                    if (!current.headerUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = current.headerUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(120.dp)
                                .clip(RoundedCornerShape(18.dp)),
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    LxAvatar(current, size = 78.dp, border = 3.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 10.dp),
                    ) {
                        Text(
                            current.displayname ?: current.username,
                            color = p.text,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        LxVerifiedBadge(current.username, 17.dp, Modifier.padding(start = 5.dp))
                    }
                    Text("@${current.username}", color = p.muted, fontSize = 12.5.sp)
                    if (current.note.isNotBlank()) {
                        Text(
                            current.note,
                            color = p.text,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                    Row(
                        Modifier.padding(top = 6.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        LxProfileStat((current.postsCount.takeIf { it > 0 } ?: posts.size).toString(), "posts")
                        LxProfileStat(current.followersCount.toString(), "followers")
                        LxProfileStat(current.followingCount.toString(), "following")
                    }
                    if (current.id != myId) {
                        LxIconButton(Res.drawable.mail, "Message", onClick = {
                            if (!messageBusy) {
                                messageBusy = true
                                scope.launch {
                                    when (val result = appComponent.directMessagesService
                                        .startConversation(listOf(current.id)).last()) {
                                        is Resource.Success -> onOpenChat(result.data.id)
                                        is Resource.Error -> toast(result.message.orEmpty())
                                        is Resource.Loading -> Unit
                                    }
                                    messageBusy = false
                                }
                            }
                        })
                        LxButton(
                            followButtonLabel(following, followedBy),
                            primary = !following,
                            enabled = !followBusy,
                            onClick = {
                                if (!followBusy) {
                                    followBusy = true
                                    scope.launch {
                                        val flow = if (following) {
                                            appComponent.accountService.unfollowAccount(current.id, current.username)
                                        } else {
                                            appComponent.accountService.followAccount(current.id, current.username)
                                        }
                                        when (val result = flow.last()) {
                                            is Resource.Success -> {
                                                if (result.data.following != following) {
                                                    account = account?.copy(
                                                        followersCount = (current.followersCount +
                                                            if (result.data.following) 1 else -1)
                                                            .coerceAtLeast(0)
                                                    )
                                                }
                                                following = result.data.following
                                                                                            }
                                            is Resource.Error -> toast(result.message.orEmpty())
                                            is Resource.Loading -> Unit
                                        }
                                        followBusy = false
                                    }
                                }
                            },
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
        item {
            if (account != null && posts.isEmpty()) {
                LxCenteredMessage("No posts yet.")
            } else {
                Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    posts.chunked(3).forEach { rowPosts ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            rowPosts.forEach { post ->
                                LxPostTile(
                                    post = post,
                                    onClick = { onOpenPost(post.id) },
                                    modifier = Modifier.weight(1f).aspectRatio(1f),
                                )
                            }
                            repeat(3 - rowPosts.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LxProfileStat(value: String, label: String) {
    val p = LocalLxPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(value, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = p.muted, fontSize = 11.5.sp, modifier = Modifier.padding(start = 4.dp))
    }
}
