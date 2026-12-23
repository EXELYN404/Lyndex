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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.exelyn.lyndex.domain.model.Tag
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.ui.composables.explore.trending.TrendingRange
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.search

@Composable
fun LxExploreScreen(
    appComponent: AppComponent,
    onOpenPost: (String) -> Unit,
    onOpenAccount: (String, String) -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf<List<Tag>>(emptyList()) }
    var accounts by remember { mutableStateOf<List<Account>>(emptyList()) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var followingIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var followedByIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var followBusyIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(query) {
        val term = query.trim()
        if (term.isBlank()) {
            loading = true
            appComponent.exploreService.getTrendingHashtags(TrendingRange.DAILY).collect {
                if (it is Resource.Success) tags = it.data.data
            }
            appComponent.exploreService.getTrendingAccounts(TrendingRange.DAILY).collect {
                if (it is Resource.Success) accounts = it.data.data
            }
            appComponent.exploreService.getTrendingPosts(TrendingRange.DAILY).collect {
                if (it is Resource.Success) posts = it.data.data
                if (it is Resource.Error) toast(it.message.orEmpty())
                loading = false
            }
            return@LaunchedEffect
        }
        delay(280)
        loading = true
        appComponent.exploreService.search(term, limit = 20, includePosts = true).collect { result ->
            when (result) {
                is Resource.Success -> {
                    tags = result.data.tags
                    accounts = result.data.accounts
                    posts = result.data.posts
                }
                is Resource.Error -> toast(result.message.orEmpty())
                is Resource.Loading -> Unit
            }
            loading = false
        }
    }

    LaunchedEffect(accounts) {
        val ids = accounts.map { it.id }.distinct()
        if (ids.isEmpty()) return@LaunchedEffect
        appComponent.accountService.getRelationships(ids).collect { result ->
            if (result is Resource.Success) {
                followingIds = result.data.filter { it.following }.map { it.id }.toSet()
                followedByIds = result.data.filter { it.followedBy }.map { it.id }.toSet()
            }
        }
    }

    Column(Modifier.fillMaxSize().background(p.bg)) {
        Box(Modifier.fillMaxWidth().background(p.bg)) { LxTopBar(title = "Explore") }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 102.dp),
        ) {
            item {
                LxField(
                    icon = Res.drawable.search,
                    placeholder = "Search people or captions",
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            item { LxSectionTitle("Trending tags") }
            item {
                if (tags.isEmpty()) {
                    Text("No tags yet.", color = p.faint, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp))
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(tags.take(12)) { tag ->
                            LxChip("#${tag.name}", onClick = { query = tag.name })
                        }
                    }
                }
            }
            item { LxSectionTitle("Editors' choice") }
            item {
                val media = posts.filterNot { it.sensitive }.flatMap { it.mediaAttachments }.take(6)
                if (media.isEmpty()) {
                    Text("No curated photos yet.", color = p.faint, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp))
                } else {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        media.chunked(3).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                rowItems.forEach { item ->
                                    Box(
                                        Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFF0A0A0A), Color(0xFF3A3A3C), Color(0xFFA1A1A6))
                                                )
                                            ).clickable {
                                                posts.firstOrNull { it.mediaAttachments.any { m -> m.id == item.id } }
                                                    ?.let { onOpenPost(it.id) }
                                            },
                                    ) {
                                        AsyncImage(
                                            model = item.previewUrl ?: item.url,
                                            contentDescription = item.description,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
            item { LxSectionTitle("Trending profiles") }
            if (loading) item { LxLoading() }
            items(accounts.take(10), key = { it.id }) { account ->
                val following = account.id in followingIds
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenAccount(account.id, account.username) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    LxAvatar(account, size = 42.dp)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                account.displayname ?: account.username,
                                color = p.text,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            LxVerifiedBadge(account.username, 12.dp, Modifier.padding(start = 3.dp))
                        }
                        Text(
                            "@${account.username} · ${account.followersCount} followers",
                            color = p.muted,
                            fontSize = 11.5.sp,
                        )
                    }
                    LxButton(
                        followButtonLabel(following, account.id in followedByIds),
                        primary = !following,
                        enabled = account.id !in followBusyIds,
                        onClick = {
                            followBusyIds = followBusyIds + account.id
                            scope.launch {
                                val flow = if (following) {
                                    appComponent.accountService.unfollowAccount(account.id, account.username)
                                } else {
                                    appComponent.accountService.followAccount(account.id, account.username)
                                }
                                when (val result = flow.last()) {
                                    is Resource.Success -> {
                                        val wasFollowing = followingIds.contains(account.id)
                                        if (result.data.following != wasFollowing) {
                                            accounts = accounts.map {
                                                if (it.id == account.id) it.copy(
                                                    followersCount = (it.followersCount +
                                                        if (result.data.following) 1 else -1)
                                                        .coerceAtLeast(0)
                                                ) else it
                                            }
                                        }
                                        followingIds = if (result.data.following) {
                                            followingIds + account.id
                                        } else {
                                            followingIds - account.id
                                        }
                                                                            }
                                    is Resource.Error -> toast(result.message.orEmpty())
                                    is Resource.Loading -> Unit
                                }
                                followBusyIds = followBusyIds - account.id
                            }
                        },
                    )
                }
            }
            if (tags.isEmpty() && accounts.isEmpty() && posts.isEmpty() && !loading) {
                item { LxCenteredMessage("Nothing to explore yet.") }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
