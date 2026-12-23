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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.service.general.ReplyNode
import com.exelyn.lyndex.domain.service.utils.Resource
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.bookmark
import lyndex.app.generated.resources.bookmark_filled
import lyndex.app.generated.resources.chatbubble
import lyndex.app.generated.resources.heart
import lyndex.app.generated.resources.heart_filled
import lyndex.app.generated.resources.more_menu
import lyndex.app.generated.resources.send
import lyndex.app.generated.resources.share

@Composable
fun LxPostScreen(
    appComponent: AppComponent,
    postId: String,
    onBack: () -> Unit,
    onOpenAccount: (String, String) -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var post by remember { mutableStateOf<Post?>(null) }
    var replies by remember { mutableStateOf<List<ReplyNode>>(emptyList()) }
    var likeBusy by remember { mutableStateOf(false) }
    var bookmarkBusy by remember { mutableStateOf(false) }
    var followBusy by remember { mutableStateOf(false) }
    var following by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }
    var sensitiveRevealed by remember(postId) { mutableStateOf(false) }
    var deleteArmed by remember(postId) { mutableStateOf(false) }
    val myId = appComponent.authService.getCurrentSession()?.accountId

    LaunchedEffect(postId, reload) {
        appComponent.postService.getPostById(postId).collect {
            if (it is Resource.Success) post = it.data
            if (it is Resource.Error) toast(it.message.orEmpty())
        }
        appComponent.postService.getReplies(postId).collect {
            if (it is Resource.Success) replies = it.data
        }
    }

    LaunchedEffect(post?.account?.id) {
        val authorId = post?.account?.id ?: return@LaunchedEffect
        if (authorId == myId) return@LaunchedEffect
        appComponent.accountService.getRelationships(listOf(authorId)).collect { result ->
            if (result is Resource.Success) following = result.data.firstOrNull()?.following == true
        }
    }

    val current = post
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(p.bg),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            LxTopBar(title = "Post", onBack = onBack, actions = {
                if (post?.account?.id == myId) {
                    LxButton(
                        if (deleteArmed) "Confirm delete" else "Delete",
                        primary = false,
                    ) {
                        if (!deleteArmed) {
                            deleteArmed = true
                        } else {
                            scope.launch {
                                when (val result = appComponent.postEditorService.deletePost(postId).last()) {
                                    is Resource.Success -> onBack()
                                    is Resource.Error -> toast(result.message.orEmpty())
                                    is Resource.Loading -> Unit
                                }
                            }
                        }
                    }
                }
            })
        }
        if (current == null) {
            item { LxLoading() }
        } else {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.clickable {
                            onOpenAccount(current.account.id, current.account.username)
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LxAvatar(current.account, size = 38.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                current.account.displayname ?: current.account.username,
                                color = p.text,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("@${current.account.username}", color = p.muted, fontSize = 11.5.sp)
                        }
                        if (current.account.id != myId) {
                            LxButton(
                                if (following) "Following" else "Follow",
                                primary = !following,
                                enabled = !followBusy,
                                onClick = {
                                    if (!followBusy) {
                                        followBusy = true
                                        scope.launch {
                                            val flow = if (following) {
                                                appComponent.accountService.unfollowAccount(
                                                    current.account.id, current.account.username
                                                )
                                            } else {
                                                appComponent.accountService.followAccount(
                                                    current.account.id, current.account.username
                                                )
                                            }
                                            flow.collect {
                                                when (it) {
                                                    is Resource.Success -> following = it.data.following
                                                    is Resource.Error -> toast(it.message.orEmpty())
                                                    is Resource.Loading -> Unit
                                                }
                                            }
                                            followBusy = false
                                        }
                                    }
                                },
                            )
                        }
                    }
                    val mediaItems = current.mediaAttachments
                    if (mediaItems.isNotEmpty()) {
                        val pagerState = rememberPagerState(pageCount = { mediaItems.size })
                        val media = mediaItems.getOrNull(pagerState.currentPage) ?: mediaItems.first()
                        Box(
                            Modifier.fillMaxWidth().padding(top = 12.dp).aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF0A0A0A), Color(0xFF3A3A3C), Color(0xFF8E8E93)))),
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize(),
                            ) { page ->
                                val item = mediaItems[page]
                                AsyncImage(
                                    model = item.previewUrl ?: item.url,
                                    contentDescription = item.description,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                        .blur(if (current.sensitive && !sensitiveRevealed) 26.dp else 0.dp),
                                )
                            }
                            if (!media.description.isNullOrBlank()) {
                                Text(
                                    media.description.uppercase(),
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                                        .clip(RoundedCornerShape(999.dp)).background(Color(0x8C000000))
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                )
                            }
                            Text(
                                "ALT",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                                    .clip(RoundedCornerShape(999.dp)).background(Color(0x8C000000))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                            if (mediaItems.size > 1) {
                                Text(
                                    "${pagerState.currentPage + 1} / ${mediaItems.size}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                                        .clip(RoundedCornerShape(999.dp)).background(Color(0x8C000000))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            if (current.sensitive && !sensitiveRevealed) {
                                Box(
                                    Modifier.fillMaxSize().background(Color(0xCC0A0A0A))
                                        .clickable { sensitiveRevealed = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "Sensitive content\nTap to view",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LxDetailAction(
                            if (current.favourited) Res.drawable.heart_filled else Res.drawable.heart,
                            current.favouritesCount.toString(),
                            current.favourited,
                        ) {
                            if (likeBusy) return@LxDetailAction
                            likeBusy = true
                            scope.launch {
                                val flow = if (current.favourited) appComponent.postService.unlikePost(current.id)
                                else appComponent.postService.likePost(current.id)
                                flow.collect {
                                    if (it is Resource.Success) post = it.data
                                    if (it is Resource.Error) toast(it.message.orEmpty())
                                }
                                likeBusy = false
                            }
                        }
                        LxDetailAction(Res.drawable.chatbubble, current.replyCount.toString(), false) {
                            scope.launch { listState.animateScrollToItem(2) }
                        }
                        LxDetailAction(Res.drawable.share, "", false) {
                            appComponent.platform.shareText(
                                "${current.content}\n\n@${current.account.username} on Lyndex".trim()
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        LxDetailAction(
                            if (current.bookmarked) Res.drawable.bookmark_filled else Res.drawable.bookmark,
                            "",
                            current.bookmarked,
                        ) {
                            if (!bookmarkBusy) {
                                bookmarkBusy = true
                                scope.launch {
                                    val flow = if (current.bookmarked) appComponent.postService.unBookmarkPost(current.id)
                                    else appComponent.postService.bookmarkPost(current.id)
                                    flow.collect {
                                        if (it is Resource.Success) post = it.data
                                        if (it is Resource.Error) toast(it.message.orEmpty())
                                    }
                                    bookmarkBusy = false
                                }
                            }
                        }
                    }
                    Text(
                        "${current.favouritesCount} likes",
                        color = p.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(current.account.username) }
                            append(" ")
                            append(current.content)
                        },
                        color = p.text,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(top = 5.dp),
                    )
                    Text(
                        "${relativeTime(current.createdAt)} ago · ${current.visibility.name.lowercase()}",
                        color = p.faint,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(top = 10.dp, bottom = 14.dp),
                    )
                    LxDivider()
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Comments", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(replies.size.toString(), color = p.muted, fontSize = 12.sp)
                }
            }
            if (replies.isEmpty()) {
                item { LxCenteredMessage("No comments yet. Start the conversation.") }
            } else {
                items(replies.size) { index ->
                    val reply = replies[index].post
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LxAvatar(reply.account, size = 34.dp)
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    reply.account.displayname ?: reply.account.username,
                                    color = p.text,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(relativeTime(reply.createdAt), color = p.muted, fontSize = 10.5.sp)
                            }
                            Text(reply.content, color = p.text, fontSize = 13.sp, lineHeight = 19.sp)
                        }
                    }
                }
            }
            item {
                if (current.commentsDisabled) {
                    LxCenteredMessage("Comments are off for this post.")
                } else {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Box(
                        Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(15.dp)).background(p.fill)
                            .padding(horizontal = 13.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (input.isEmpty()) Text("Add a comment…", color = p.faint, fontSize = 13.sp)
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            textStyle = TextStyle(color = p.text, fontSize = 13.sp),
                            cursorBrush = SolidColor(p.text),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(p.accent)
                            .clickable(enabled = input.isNotBlank()) {
                                val text = input.trim()
                                input = ""
                                scope.launch {
                                    appComponent.postService.createReply(current.id, text).collect {
                                        when (it) {
                                            is Resource.Success -> reload++
                                            is Resource.Error -> toast(it.message.orEmpty())
                                            is Resource.Loading -> Unit
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(vectorResource(Res.drawable.send), contentDescription = "Send", tint = p.accentContrast, modifier = Modifier.size(19.dp))
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun LxDetailAction(icon: org.jetbrains.compose.resources.DrawableResource, label: String, active: Boolean, onClick: () -> Unit) {
    val p = LocalLxPalette.current
    Row(
        Modifier.clip(RoundedCornerShape(11.dp)).clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(vectorResource(icon), contentDescription = null, tint = if (active) p.text else p.muted, modifier = Modifier.size(18.dp))
        if (label.isNotEmpty()) Text(label, color = if (active) p.text else p.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
