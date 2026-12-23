package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Notification
import com.exelyn.lyndex.domain.model.NotificationType
import com.exelyn.lyndex.domain.service.utils.Resource
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.chatbubble
import lyndex.app.generated.resources.heart_filled
import lyndex.app.generated.resources.user_group

@Composable
fun LxNotificationsScreen(
    appComponent: AppComponent,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenAccount: (String, String) -> Unit,
    onOpenChat: (String) -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<Notification>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var filter by remember { mutableStateOf("all") }

    LaunchedEffect(Unit) {
        while (isActive) {
            appComponent.notificationService.getNotifications().collect {
                if (it is Resource.Success) items = it.data.data
                loading = false
            }
            delay(15_000)
        }
    }
    val shown = items.filter { notification ->
        notification.type != NotificationType.DIRECT_MESSAGE && when (filter) {
            "mentions" -> notification.type == NotificationType.MENTION ||
                notification.type == NotificationType.NEW_COMMENT ||
                notification.type == NotificationType.COMMENT_REPLY ||
                notification.type == NotificationType.COMMENT_LIKE
            "follows" -> notification.type == NotificationType.FOLLOW ||
                notification.type == NotificationType.FOLLOW_REQUEST
            else -> true
        }
    }

    Column(Modifier.fillMaxSize().background(p.bg)) {
        Box(Modifier.fillMaxWidth().background(p.bg)) {
            LxTopBar(title = "Notifications", onBack = onBack, actions = {
                LxButton("Mark all read", primary = false, onClick = {
                    scope.launch {
                        appComponent.notificationService.markAllNotifications().collect { result ->
                            when (result) {
                                is Resource.Success -> {
                                    items = items.map { it.copy(isRead = true) }
                                    appComponent.notificationBadgeRefresher.refresh()
                                }
                                is Resource.Error -> toast(result.message.orEmpty())
                                is Resource.Loading -> Unit
                            }
                        }
                    }
                })
            })
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item { LxChip("All", filter == "all") { filter = "all" } }
                    item { LxChip("Mentions", filter == "mentions") { filter = "mentions" } }
                    item { LxChip("Follows", filter == "follows") { filter = "follows" } }
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
            if (loading) item { LxLoading() }
            else if (shown.isEmpty()) item { LxCenteredMessage("Nothing here yet.") }
            else items(shown, key = { it.id }) { notification ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable {
                            if (!notification.isRead) {
                                appComponent.notificationBadgeRefresher.markRead(notification.id)
                            }
                            when {
                                notification.conversationId != null -> onOpenChat(notification.conversationId)
                                notification.post != null -> onOpenPost(notification.post.id)
                                notification.account.id.isNotBlank() ->
                                    onOpenAccount(notification.account.id, notification.account.username)
                            }
                        }
                        .background(if (!notification.isRead) p.fill else Color.Transparent)
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).clickable {
                            if (notification.account.id.isNotBlank()) {
                                onOpenAccount(notification.account.id, notification.account.username)
                            }
                        }
                    ) {
                        LxAvatar(notification.account, size = 44.dp)
                        Box(
                            Modifier.align(Alignment.BottomEnd).size(19.dp).clip(CircleShape)
                                .background(p.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                vectorResource(notificationIcon(notification.type)),
                                contentDescription = null,
                                tint = p.accentContrast,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                notification.account.displayname ?: notification.account.username,
                                color = p.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            LxVerifiedBadge(
                                notification.account.username,
                                11.dp,
                                Modifier.padding(start = 3.dp),
                            )
                            Text(
                                notificationText(notification.type),
                                color = p.text,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 4.dp).weight(2f, fill = false),
                            )
                        }
                        Text(relativeTime(notification.createdAt), color = p.muted, fontSize = 11.sp)
                    }
                    notification.post?.mediaAttachments?.firstOrNull()?.let { media ->
                        AsyncImage(
                            model = media.previewUrl ?: media.url,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)),
                        )
                    }
                    if (!notification.isRead) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(p.danger))
                    }
                }
            }
        }
    }
}

private fun notificationIcon(type: NotificationType): DrawableResource = when (type) {
    NotificationType.FAVOURITE, NotificationType.COMMENT_LIKE -> Res.drawable.heart_filled
    NotificationType.NEW_COMMENT, NotificationType.COMMENT_REPLY,
    NotificationType.MENTION -> Res.drawable.chatbubble
    else -> Res.drawable.user_group
}

private fun notificationText(type: NotificationType): String = when (type) {
    NotificationType.FAVOURITE -> "liked your photo."
    NotificationType.NEW_COMMENT -> "commented on your photo."
    NotificationType.COMMENT_REPLY -> "replied to your comment."
    NotificationType.COMMENT_LIKE -> "liked your comment."
    NotificationType.MENTION -> "mentioned you in a post."
    NotificationType.FOLLOW -> "started following you."
    NotificationType.FOLLOW_REQUEST -> "requested to follow you."
    NotificationType.REBLOG -> "shared your post."
    else -> "interacted with you."
}
