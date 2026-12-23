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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Chat
import com.exelyn.lyndex.domain.model.Message
import com.exelyn.lyndex.domain.model.NewMessage
import com.exelyn.lyndex.domain.service.utils.Resource
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.arrow_left
import lyndex.app.generated.resources.send

@Composable
fun LxChatScreen(
    appComponent: AppComponent,
    conversationId: String,
    onBack: () -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var chat by remember { mutableStateOf<Chat?>(null) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    fun load() {
        scope.launch {
            appComponent.directMessagesService.getChatMessages(conversationId).collect {
                if (it is Resource.Success) chat = it.data
                if (it is Resource.Error) toast(it.message.orEmpty())
            }
            appComponent.directMessagesService.markConversationAsRead(conversationId).collect {}
        }
    }
    LaunchedEffect(conversationId) { load() }
    LaunchedEffect(chat?.messages?.size) {
        val size = chat?.messages?.size ?: 0
        // Item 0 is the day label, so the last message is at index size.
        if (size > 0) listState.animateScrollToItem(size)
    }

    Column(Modifier.fillMaxSize().background(p.bg).imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LxIconButton(Res.drawable.arrow_left, "Back", onBack)
            LxAvatar(name = chat?.name, url = chat?.avatar, size = 36.dp)
            Column(Modifier.weight(1f)) {
                Text(chat?.name.orEmpty(), color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Direct message", color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        LxDivider()
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { Text("TODAY", color = p.faint, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
            val currentChat = chat
            if (currentChat == null) {
                item { LxLoading() }
            } else {
                items(currentChat.messages, key = { it.id }) { message -> LxBubble(message) }
            }
        }
        Row(
            Modifier.fillMaxWidth().background(p.bg).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(15.dp)).background(p.fill)
                    .padding(horizontal = 13.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (input.isEmpty()) {
                    Text("Message ${chat?.name.orEmpty()}…", color = p.faint, fontSize = 13.sp)
                }
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    textStyle = TextStyle(color = p.text, fontSize = 13.sp),
                    cursorBrush = SolidColor(p.text),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(p.accent)
                    .clickable(enabled = !sending && input.isNotBlank()) {
                        val text = input.trim()
                        input = ""
                        sending = true
                        scope.launch {
                            appComponent.directMessagesService.sendMessage(
                                NewMessage(conversationId = conversationId, message = text)
                            ).collect { result ->
                                when (result) {
                                    is Resource.Success -> load()
                                    is Resource.Error -> toast(result.message.orEmpty())
                                    is Resource.Loading -> Unit
                                }
                            }
                            sending = false
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    vectorResource(Res.drawable.send),
                    contentDescription = "Send",
                    tint = p.accentContrast,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun LxBubble(message: Message) {
    val p = LocalLxPalette.current
    val mine = message.isAuthor
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            Modifier.fillMaxWidth(0.76f).clip(
                RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (mine) 18.dp else 6.dp,
                    bottomEnd = if (mine) 6.dp else 18.dp,
                )
            ).background(if (mine) p.accent else p.fill)
                .padding(horizontal = 13.dp, vertical = 10.dp),
        ) {
            Text(
                message.text,
                color = if (mine) p.accentContrast else p.text,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            )
            Text(
                relativeTime(message.timestamp).ifBlank { message.timeAgo },
                color = if (mine) p.accentContrast.copy(alpha = 0.55f) else p.muted,
                fontSize = 10.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
