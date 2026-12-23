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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.model.credentialsToAccount
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.heart_filled
import lyndex.app.generated.resources.settings
import lyndex.app.generated.resources.share

@Composable
fun LxProfileScreen(
    appComponent: AppComponent,
    onOpenSettings: () -> Unit,
    onOpenPost: (String) -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    var me by remember { mutableStateOf<Account?>(null) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var likedPosts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var tab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        appComponent.accountService.getOwnAccount().collect {
            if (it is Resource.Success) me = it.data
        }
    }
    LaunchedEffect(Unit) {
        appComponent.postService.getOwnPosts().collect {
            if (it is Resource.Success) posts = it.data.data
        }
        appComponent.postService.getLikedPosts().collect {
            if (it is Resource.Success) likedPosts = it.data.data
        }
    }
    if (me == null) {
        appComponent.authService.getCurrentSession()?.let { me = credentialsToAccount(it) }
    }
    val account = me ?: Account.unknown()
    val shown = when (tab) {
        1 -> posts.filter { it.mediaAttachments.isNotEmpty() }
        2 -> likedPosts
        else -> posts
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(p.bg),
        contentPadding = PaddingValues(bottom = 102.dp),
    ) {
        item {
            Box(Modifier.fillMaxWidth().height(132.dp).background(
                Brush.linearGradient(listOf(Color(0xFF0A0A0A), Color(0xFF3A3A3C), Color(0xFFA1A1A6)))
            )) {
                if (!account.headerUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = account.headerUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End) {
                    LxIconButton(Res.drawable.settings, "Settings", onOpenSettings)
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val shift = (-38.dp).roundToPx()
                        layout(placeable.width, placeable.height + shift) {
                            placeable.place(0, shift)
                        }
                    }
                    .padding(horizontal = 18.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LxAvatar(account, size = 78.dp, border = 3.dp)
                }
                Text(
                    account.displayname ?: account.username,
                    color = p.text,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Text("@${account.username}", color = p.muted, fontSize = 12.5.sp)
                if (account.note.isNotBlank()) {
                    Text(
                        account.note,
                        color = p.text,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                Row(Modifier.padding(top = 4.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    LxStat(posts.size.toString(), "posts")
                    LxStat(account.followersCount.toString(), "followers")
                    LxStat(account.followingCount.toString(), "following")
                }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    listOf("Film", "Zines", "Studio", "Travel").forEach { label ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { toast("Highlight $label") },
                        ) {
                            Box(
                                Modifier.size(54.dp).clip(RoundedCornerShape(999.dp))
                                    .background(Brush.linearGradient(listOf(p.faint, p.surface3, p.text)))
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.fillMaxSize().clip(RoundedCornerShape(999.dp)).background(p.bg2),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(label.first().toString(), color = p.text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Text(label, color = p.muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 5.dp))
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LxButton("Edit profile", modifier = Modifier.weight(1f), onClick = { toast("Edit profile") })
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(p.fill)
                            .clickable { toast("Share profile") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            vectorResource(Res.drawable.share),
                            contentDescription = "Share profile",
                            tint = p.text,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                listOf("Posts", "Media", "Likes").forEachIndexed { index, label ->
                    Column(
                        Modifier.weight(1f).clickable { tab = index }
                            .padding(vertical = 11.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            label,
                            color = if (tab == index) p.text else p.muted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Box(
                            Modifier.fillMaxWidth().padding(top = 8.dp).height(2.dp)
                                .background(if (tab == index) p.accent else Color.Transparent)
                        )
                    }
                }
            }
        }
        item {
            if (shown.isEmpty()) {
                LxCenteredMessage("Nothing here yet.")
            } else {
                Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    shown.chunked(3).forEach { rowPosts ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            rowPosts.forEach { post ->
                                val media = post.mediaAttachments.firstOrNull()
                                Box(
                                    Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(7.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF1C1C1E), Color(0xFF8E8E93))))
                                        .clickable { onOpenPost(post.id) },
                                ) {
                                    if (media != null) {
                                        AsyncImage(
                                            model = media.previewUrl ?: media.url,
                                            contentDescription = media.description,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    if (tab == 2) {
                                        Icon(
                                            vectorResource(Res.drawable.heart_filled),
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(14.dp),
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowPosts.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun LxStat(value: String, label: String) {
    val p = LocalLxPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(value, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = p.muted, fontSize = 11.5.sp, modifier = Modifier.padding(start = 4.dp))
    }
}
