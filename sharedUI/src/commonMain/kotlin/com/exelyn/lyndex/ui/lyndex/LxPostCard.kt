package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Post
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.bookmark
import lyndex.app.generated.resources.bookmark_filled
import lyndex.app.generated.resources.chatbubble
import lyndex.app.generated.resources.heart
import lyndex.app.generated.resources.heart_filled
import lyndex.app.generated.resources.more_menu
import lyndex.app.generated.resources.pin
import lyndex.app.generated.resources.share

@Composable
fun LxPostCard(
    post: Post,
    onOpen: () -> Unit,
    onLike: suspend (Boolean) -> Boolean,
    onBookmark: suspend (Boolean) -> Boolean,
    onComment: () -> Unit = onOpen,
    onShare: () -> Unit = {},
    onMore: (() -> Unit)? = null,
    onOpenAccount: (Account) -> Unit,
) {
    val p = LocalLxPalette.current
    val scope = rememberCoroutineScope()
    var liked by remember(post.id, post.favourited) { mutableStateOf(post.favourited) }
    var saved by remember(post.id, post.bookmarked) { mutableStateOf(post.bookmarked) }
    var likeBusy by remember(post.id) { mutableStateOf(false) }
    var bookmarkBusy by remember(post.id) { mutableStateOf(false) }
    var sensitiveRevealed by remember(post.id) { mutableStateOf(false) }
    val likes = post.favouritesCount + if (liked && !post.favourited) 1 else if (!liked && post.favourited) -1 else 0
    LxCard(corner = 26.dp) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 13.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.clip(CircleShape).clickable { onOpenAccount(post.account) }) {
                    LxAvatar(post.account, size = 38.dp)
                }
                Column(
                    Modifier.weight(1f).clickable { onOpenAccount(post.account) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            post.account.displayname ?: post.account.username,
                            color = p.text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        LxVerifiedBadge(post.account.username, 12.dp, Modifier.padding(start = 3.dp))
                    }
                    Text(
                        "@${post.account.username} · ${relativeTime(post.createdAt)}",
                        color = p.muted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                    )
                }
                if (onMore != null) {
                    LxIconButton(Res.drawable.more_menu, "Post options", onMore, tint = p.muted, size = 19.dp)
                }
            }

            val mediaItems = post.mediaAttachments
            if (mediaItems.isNotEmpty()) {
                val pagerState = rememberPagerState(pageCount = { mediaItems.size })
                val currentMedia = mediaItems.getOrNull(pagerState.currentPage) ?: mediaItems.first()
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp).aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0A0A0A), Color(0xFF3A3A3C), Color(0xFF8E8E93), Color(0xFFD1D1D6))
                            )
                        ),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    ) { page ->
                        val item = mediaItems[page]
                        AsyncImage(
                            model = item.previewUrl ?: item.url,
                            contentDescription = item.description,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                                .blur(if (post.sensitive && !sensitiveRevealed) 26.dp else 0.dp)
                                .clickable(onClick = onOpen),
                        )
                    }
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(1f).background(
                            Brush.verticalGradient(0f to Color.Transparent, 1f to Color(0x80000000))
                        )
                    )
                    if (!currentMedia.description.isNullOrBlank()) {
                        Text(
                            currentMedia.description.uppercase(),
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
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
                        Row(
                            Modifier.align(Alignment.TopStart).padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            repeat(mediaItems.size.coerceAtMost(8)) { index ->
                                Box(
                                    Modifier.size(if (index == pagerState.currentPage) 6.dp else 4.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (index == pagerState.currentPage) Color.White
                                            else Color.White.copy(alpha = 0.45f)
                                        )
                                )
                            }
                        }
                    }
                    if (post.sensitive && !sensitiveRevealed) {
                        Box(
                            Modifier.fillMaxSize().background(Color(0xCC0A0A0A))
                                .clickable { sensitiveRevealed = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "Sensitive content\nTap to view",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LxAction(
                    icon = if (liked) Res.drawable.heart_filled else Res.drawable.heart,
                    label = likes.toString(),
                    active = liked,
                    onClick = {
                        if (likeBusy) return@LxAction
                        val next = !liked
                        liked = next
                        likeBusy = true
                        scope.launch {
                            if (!onLike(next)) liked = !next
                            likeBusy = false
                        }
                    },
                )
                LxAction(
                    icon = Res.drawable.chatbubble,
                    label = post.replyCount.toString(),
                    active = false,
                    onClick = onComment,
                )
                LxAction(
                    icon = Res.drawable.share,
                    label = "",
                    active = false,
                    onClick = onShare,
                )
                Box(Modifier.weight(1f))
                LxAction(
                    icon = if (saved) Res.drawable.bookmark_filled else Res.drawable.bookmark,
                    label = "",
                    active = saved,
                    onClick = {
                        if (bookmarkBusy) return@LxAction
                        val next = !saved
                        saved = next
                        bookmarkBusy = true
                        scope.launch {
                            if (!onBookmark(next)) saved = !next
                            bookmarkBusy = false
                        }
                    },
                )
            }

            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                Text("$likes likes", color = p.text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                LxRichText(
                    text = post.content,
                    onOpenAccount = { onOpenAccount(Account(id = "", username = it)) },
                    prefixUsername = post.account.username,
                    color = p.text,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    maxLines = 6,
                    modifier = Modifier.padding(top = 3.dp),
                )
                if (post.place?.name != null) {
                    Row(
                        Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            vectorResource(Res.drawable.pin),
                            contentDescription = null,
                            tint = p.muted,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(post.place.name, color = p.muted, fontSize = 12.sp)
                    }
                }
                if (post.replyCount > 0) {
                    Text(
                        "View all ${post.replyCount} comments",
                        color = p.muted,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LxAction(icon: org.jetbrains.compose.resources.DrawableResource, label: String, active: Boolean, onClick: () -> Unit) {
    val p = LocalLxPalette.current
    Row(
        modifier = Modifier.clip(RoundedCornerShape(11.dp)).clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            vectorResource(icon),
            contentDescription = null,
            tint = if (active) p.text else p.muted,
            modifier = Modifier.size(18.dp),
        )
        if (label.isNotEmpty()) {
            Text(label, color = if (active) p.text else p.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

fun postAccountLabel(account: Account): String = account.displayname ?: account.username
