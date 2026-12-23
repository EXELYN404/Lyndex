package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Conversation
import com.exelyn.lyndex.domain.service.general.ConversationFilter
import com.exelyn.lyndex.domain.service.utils.Resource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlin.time.Clock
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.add_circle
import lyndex.app.generated.resources.user_group

@Composable
fun LxInboxScreen(
    appComponent: AppComponent,
    onOpenChat: (String) -> Unit,
    onOpenAccount: (String, String) -> Unit,
    onNewMessage: () -> Unit,
    onNewGroup: () -> Unit,
) {
    val p = LocalLxPalette.current
    val scope = rememberCoroutineScope()
    var conversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var nowTick by remember { mutableLongStateOf(0L) }
    val myId = appComponent.authService.getCurrentSession()?.accountId

    LaunchedEffect(Unit) {
        while (isActive) {
            appComponent.directMessagesService.getConversations(1, 30, ConversationFilter.PRIMARY).collect {
                if (it is Resource.Success) conversations = it.data.data
                loading = false
            }
            delay(10_000)
        }
    }
    LaunchedEffect(Unit) {
        while (isActive) {
            nowTick = Clock.System.now().toEpochMilliseconds()
            delay(30_000)
        }
    }

    Column(Modifier.fillMaxSize().background(p.bg)) {
        Box(Modifier.fillMaxWidth().background(p.bg)) {
            LxTopBar(title = "Messages", actions = {
                LxIconButton(Res.drawable.user_group, "New group", onNewGroup)
                LxIconButton(Res.drawable.add_circle, "New message", onNewMessage)
            })
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 102.dp),
        ) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        LxChip(
                            "Inbox · ${conversations.sumOf { it.unreadCount }}",
                            active = true,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(6.dp)) }
            if (loading) item { LxLoading() }
            else if (conversations.isEmpty()) item { LxCenteredMessage("No conversations here.") }
            else items(conversations, key = { it.id }) { conversation ->
                val outgoing = conversation.lastMessageSenderId != null &&
                    conversation.lastMessageSenderId == myId
                val status = remember(
                    nowTick,
                    conversation.lastMessageId,
                    conversation.lastMessageDeliveredAt,
                    conversation.lastMessageReadAt,
                ) {
                    outgoingStatusLabel(
                        createdAt = conversation.lastActivityAt.orEmpty(),
                        deliveredAt = conversation.lastMessageDeliveredAt,
                        readAt = conversation.lastMessageReadAt,
                    )
                }
                val title = if (conversation.isGroup) {
                    conversation.title.orEmpty().ifBlank { "Group" }
                } else {
                    conversation.accounts.joinToString(", ") {
                        it.displayname ?: it.username
                    }.ifBlank { "Conversation" }
                }
                val incomingSender = conversation.accounts
                    .firstOrNull { it.id == conversation.lastMessageSenderId }
                    ?.username
                val preview = when {
                    conversation.isRequest -> "Message request"
                    outgoing -> status
                    conversation.isGroup && !incomingSender.isNullOrBlank() ->
                        "$incomingSender: ${conversation.lastMessageText.orEmpty()}"
                    else -> conversation.lastMessageText.orEmpty()
                }
                Row(
                    Modifier.fillMaxWidth().clickable {
                        if (conversation.isRequest) {
                            scope.launch {
                                appComponent.directMessagesService
                                    .acceptConversationRequest(conversation.id).collect {}
                                onOpenChat(conversation.id)
                            }
                        } else {
                            onOpenChat(conversation.id)
                        }
                    }.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (conversation.isGroup) {
                        LxGroupAvatar(
                            conversation.accounts,
                            avatarUrl = conversation.avatarUrl,
                            name = conversation.title,
                        )
                    } else {
                        Box(
                            Modifier.size(46.dp).clip(CircleShape).clickable {
                                conversation.accounts.firstOrNull()?.let {
                                    onOpenAccount(it.id, it.username)
                                }
                            }
                        ) {
                            conversation.accounts.take(2).forEachIndexed { index, account ->
                                Box(Modifier.padding(start = (index * 10).dp)) {
                                    LxAvatar(account, size = 46.dp)
                                }
                            }
                            if (conversation.accounts.isEmpty()) LxAvatar(size = 46.dp)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                title,
                                color = p.text,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            LxVerifiedBadge(
                                conversation.accounts.firstOrNull()?.username,
                                11.dp,
                                Modifier.padding(start = 3.dp),
                            )
                            Spacer(Modifier.weight(1f))
                            if (!outgoing) {
                                Text(
                                    relativeTime(conversation.lastActivityAt.orEmpty()),
                                    color = p.faint,
                                    fontSize = 10.5.sp,
                                )
                            }
                        }
                        Text(
                            preview,
                            color = p.muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (conversation.isRequest) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Join",
                                color = p.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        appComponent.directMessagesService
                                            .acceptConversationRequest(conversation.id).collect {}
                                        onOpenChat(conversation.id)
                                    }
                                }.padding(4.dp),
                            )
                            Text(
                                "Decline",
                                color = p.muted,
                                fontSize = 11.sp,
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        appComponent.directMessagesService
                                            .declineGroupRequest(conversation.id).collect {}
                                        conversations = conversations.filterNot { it.id == conversation.id }
                                    }
                                }.padding(4.dp),
                            )
                        }
                    } else if (conversation.unreadCount > 0) {
                        Box(
                            Modifier.defaultMinSize(minWidth = 19.dp, minHeight = 19.dp)
                                .clip(CircleShape)
                                .background(p.danger)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (conversation.unreadCount > 99) "99+"
                                else conversation.unreadCount.toString(),
                                color = Color.White,
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
