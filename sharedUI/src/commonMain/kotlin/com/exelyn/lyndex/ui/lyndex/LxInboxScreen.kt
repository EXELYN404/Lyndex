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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import kotlinx.coroutines.isActive
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.add_circle

@Composable
fun LxInboxScreen(
    appComponent: AppComponent,
    onOpenChat: (String) -> Unit,
    onNewMessage: () -> Unit,
) {
    val p = LocalLxPalette.current
    var conversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        while (isActive) {
            appComponent.directMessagesService.getConversations(1, 30, ConversationFilter.PRIMARY).collect {
                if (it is Resource.Success) conversations = it.data.data
                loading = false
            }
            delay(10_000)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(p.bg),
        contentPadding = PaddingValues(bottom = 102.dp),
    ) {
        item {
            LxTopBar(title = "Messages", actions = {
                LxIconButton(Res.drawable.add_circle, "New message", onNewMessage)
            })
        }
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
            Row(
                Modifier.fillMaxWidth().clickable { onOpenChat(conversation.id) }
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(46.dp)) {
                    conversation.accounts.take(2).forEachIndexed { index, account ->
                        Box(Modifier.padding(start = (index * 10).dp)) {
                            LxAvatar(account, size = 46.dp)
                        }
                    }
                    if (conversation.accounts.isEmpty()) LxAvatar(size = 46.dp)
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            conversation.accounts.joinToString(", ") {
                                it.displayname ?: it.username
                            }.ifBlank { "Conversation" },
                            color = p.text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            relativeTime(conversation.lastActivityAt.orEmpty()),
                            color = p.faint,
                            fontSize = 10.5.sp,
                        )
                    }
                    val handles = conversation.accounts
                        .mapNotNull { it.username.takeIf(String::isNotBlank) }
                        .joinToString(", ") { "@$it" }
                    Text(
                        listOf(handles, conversation.lastMessageText.orEmpty())
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        color = p.muted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                if (conversation.unreadCount > 0) {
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
