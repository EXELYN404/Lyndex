package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Chat
import com.exelyn.lyndex.domain.model.MediaAttachment
import com.exelyn.lyndex.domain.model.Message
import com.exelyn.lyndex.domain.model.MessageDeliveryState
import com.exelyn.lyndex.domain.model.NewMessage
import com.exelyn.lyndex.domain.service.general.NetworkProxy
import com.exelyn.lyndex.domain.service.utils.Resource
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import org.openani.mediamp.compose.rememberMediampPlayer
import org.openani.mediamp.playUri
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.arrow_left
import lyndex.app.generated.resources.autoplay
import lyndex.app.generated.resources.chatbubble
import lyndex.app.generated.resources.check
import lyndex.app.generated.resources.check_double
import lyndex.app.generated.resources.close
import lyndex.app.generated.resources.clock
import lyndex.app.generated.resources.copy
import lyndex.app.generated.resources.error
import lyndex.app.generated.resources.heart
import lyndex.app.generated.resources.heart_filled
import lyndex.app.generated.resources.mic
import lyndex.app.generated.resources.pause
import lyndex.app.generated.resources.send
import lyndex.app.generated.resources.trash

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
    val clipboard = LocalClipboardManager.current
    var chat by remember { mutableStateOf<Chat?>(null) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var replyingTo by remember { mutableStateOf<Message?>(null) }
    var actionMessage by remember { mutableStateOf<Message?>(null) }
    var recording by remember { mutableStateOf(false) }
    var recordingStartedAt by remember { mutableLongStateOf(0L) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }

    suspend fun load() {
        appComponent.directMessagesService.getChatMessages(conversationId).collect {
            if (it is Resource.Success) chat = it.data
            if (it is Resource.Error) toast(it.message.orEmpty())
        }
        appComponent.directMessagesService.markConversationAsRead(conversationId).collect {}
        appComponent.directMessagesBadgeRefresher.refresh()
    }
    LaunchedEffect(conversationId) {
        while (isActive) {
            load()
            delay(5_000)
        }
    }
    LaunchedEffect(chat?.messages?.lastOrNull()?.id) {
        val lastIndex = chat?.messages?.lastIndex ?: -1
        if (lastIndex >= 0) listState.scrollToItem(lastIndex)
    }
    LaunchedEffect(recording) {
        while (recording) {
            recordingSeconds = (Clock.System.now().toEpochMilliseconds() - recordingStartedAt) / 1000
            delay(250)
        }
    }

    fun submit(text: String, audioUrl: String? = null, audioDurationMs: Long? = null) {
        if (sending) return
        val reply = replyingTo
        sending = true
        scope.launch {
            appComponent.directMessagesService.sendMessage(
                NewMessage(
                    conversationId = conversationId,
                    message = text,
                    type = if (audioUrl != null) "voice" else "text",
                    inReplyToId = reply?.id,
                    replyPreview = reply?.let { if (it.kind == "voice") "Voice note" else it.text },
                    audioUrl = audioUrl,
                    audioDurationMs = audioDurationMs
                )
            ).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        if (result.data.deliveryState == MessageDeliveryState.PENDING) {
                            toast("Pesan masuk antrean dan akan dikirim saat online.")
                        }
                    }
                    is Resource.Error -> {
                        toast(result.message.orEmpty())
                        if (audioUrl == null && input.isBlank()) input = text
                    }
                    is Resource.Loading -> Unit
                }
            }
            replyingTo = null
            load()
            sending = false
        }
    }

    fun toggleRecording() {
        if (sending) return
        if (!recording) {
            if (!appComponent.platform.requestVoicePermission()) {
                toast("Izinkan mikrofon, lalu ketuk mic sekali lagi.")
                return
            }
            if (!appComponent.platform.startVoiceRecording()) {
                toast("Tidak bisa mulai merekam audio.")
                return
            }
            recordingStartedAt = Clock.System.now().toEpochMilliseconds()
            recordingSeconds = 0
            recording = true
        } else {
            recording = false
            scope.launch {
                val voice = appComponent.platform.stopVoiceRecording()
                if (voice == null) {
                    toast("Rekaman terlalu pendek atau gagal disimpan.")
                    return@launch
                }
                sending = true
                var uploaded: MediaAttachment? = null
                appComponent.postEditorService.uploadMedia(voice.uri).collect { result ->
                    when (result) {
                        is Resource.Success -> uploaded = result.data
                        is Resource.Error -> toast(result.message.orEmpty())
                        is Resource.Loading -> Unit
                    }
                }
                val media = uploaded
                if (media == null) {
                    sending = false
                    return@launch
                }
                appComponent.directMessagesService.sendMessage(
                    NewMessage(
                        conversationId = conversationId,
                        message = "",
                        type = "voice",
                        inReplyToId = replyingTo?.id,
                        replyPreview = replyingTo?.let {
                            if (it.kind == "voice") "Voice note" else it.text
                        },
                        audioUrl = media.url,
                        audioDurationMs = voice.durationMs
                    )
                ).collect { result ->
                    when (result) {
                        is Resource.Success -> Unit
                        is Resource.Error -> toast(result.message.orEmpty())
                        is Resource.Loading -> Unit
                    }
                }
                replyingTo = null
                load()
                sending = false
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
        ) {
            val currentChat = chat
            if (currentChat == null) {
                item { LxLoading() }
            } else {
                items(currentChat.messages, key = { it.id }) { message ->
                    LxBubble(
                        message = message,
                        onOpenActions = { actionMessage = message },
                        onReact = { emoji ->
                            if (message.deliveryState != MessageDeliveryState.PENDING) {
                                scope.launch {
                                    appComponent.directMessagesService.reactToMessage(
                                        conversationId, message.id, emoji
                                    ).collect {}
                                    load()
                                }
                            }
                        }
                    )
                }
            }
        }
        replyingTo?.let { reply ->
            Row(
                Modifier.fillMaxWidth().background(p.fill).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(Modifier.width(3.dp).height(30.dp).clip(RoundedCornerShape(2.dp)).background(p.accent))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Replying to ${reply.senderName.orEmpty().ifBlank { "message" }}",
                        color = p.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (reply.kind == "voice") "Voice note" else reply.text,
                        color = p.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LxIconButton(
                    Res.drawable.close,
                    "Cancel reply",
                    onClick = { replyingTo = null },
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().background(p.bg).padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape)
                    .background(if (recording) p.danger else p.fill)
                    .clickable { toggleRecording() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    vectorResource(if (recording) Res.drawable.close else Res.drawable.mic),
                    contentDescription = if (recording) "Stop recording" else "Record voice note",
                    tint = if (recording) p.accentContrast else p.text,
                    modifier = Modifier.size(19.dp),
                )
            }
            Box(
                Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(15.dp)).background(p.fill)
                    .padding(horizontal = 13.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (recording) {
                    Text(
                        "Recording ${recordingSeconds}s · tap ✕ to send",
                        color = p.danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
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
            }
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(p.accent)
                    .clickable(enabled = !sending && !recording && input.isNotBlank()) {
                        val text = input.trim()
                        input = ""
                        submit(text)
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

    actionMessage?.let { message ->
        LxMessageActions(
            message = message,
            onDismiss = { actionMessage = null },
            onReply = {
                replyingTo = message
                actionMessage = null
            },
            onReact = { emoji ->
                actionMessage = null
                if (message.deliveryState != MessageDeliveryState.PENDING) {
                    scope.launch {
                        appComponent.directMessagesService.reactToMessage(
                            conversationId, message.id, emoji
                        ).collect {}
                        load()
                    }
                }
            },
            onCopy = {
                clipboard.setText(AnnotatedString(message.text))
                actionMessage = null
                toast("Copied")
            },
            onDelete = {
                actionMessage = null
                scope.launch {
                    appComponent.directMessagesService.deleteMessage(conversationId, message.id)
                        .collect { result ->
                            if (result is Resource.Error) toast(result.message.orEmpty())
                        }
                    load()
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LxBubble(
    message: Message,
    onOpenActions: () -> Unit,
    onReact: (String) -> Unit,
) {
    val p = LocalLxPalette.current
    val mine = message.isAuthor
    val bubbleColor = if (mine) p.accent else p.fill
    val textColor = if (mine) p.accentContrast else p.text
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Column(
            Modifier.fillMaxWidth(0.78f).clip(
                RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (mine) 18.dp else 6.dp,
                    bottomEnd = if (mine) 6.dp else 18.dp,
                )
            ).background(bubbleColor)
                .combinedClickable(onClick = onOpenActions, onLongClick = onOpenActions)
                .padding(horizontal = 13.dp, vertical = 9.dp),
        ) {
            message.replyTo?.let { reply ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (mine) p.accentContrast.copy(alpha = 0.12f)
                            else p.bg.copy(alpha = 0.72f)
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.width(2.5.dp).height(26.dp).clip(RoundedCornerShape(2.dp))
                            .background(if (mine) p.accentContrast else p.accent)
                    )
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text(
                            reply.displayName.ifBlank { reply.username.ifBlank { "Reply" } },
                            color = textColor.copy(alpha = 0.92f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            reply.preview,
                            color = textColor.copy(alpha = 0.7f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (message.kind == "voice" && message.audioUrl != null) {
                LxVoiceBubble(
                    url = message.audioUrl!!,
                    durationMs = message.audioDurationMs ?: 0L,
                    tint = textColor,
                )
            } else if (message.text.isNotBlank()) {
                Text(
                    message.text,
                    color = textColor,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
            }
            Row(
                modifier = Modifier.padding(top = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    relativeTime(message.timestamp).ifBlank { message.timeAgo },
                    color = textColor.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                )
                if (mine) {
                    Spacer(Modifier.size(1.dp))
                    LxMessageStatus(message.deliveryState, textColor, p.danger)
                }
            }
        }
        if (message.reactions.isNotEmpty() || message.likesCount > 0) {
            Row(
                Modifier.padding(top = 2.dp, start = 5.dp, end = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (message.likesCount > 0) {
                    LxReactionChip(
                        emoji = "❤️",
                        count = message.likesCount,
                        selected = message.liked,
                        onClick = { onReact("❤️") },
                    )
                }
                message.reactions.filter { it.emoji != "❤️" }.forEach { reaction ->
                    LxReactionChip(
                        emoji = reaction.emoji,
                        count = reaction.count,
                        selected = false,
                        onClick = { onReact(reaction.emoji) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LxReactionChip(
    emoji: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalLxPalette.current
    Row(
        Modifier.clip(CircleShape)
            .background(if (selected) p.accent.copy(alpha = 0.18f) else p.fill)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(emoji, fontSize = 11.sp)
        if (count > 1) Text("$count", color = p.muted, fontSize = 10.sp)
    }
}

@Composable
private fun LxVoiceBubble(url: String, durationMs: Long, tint: Color) {
    val player = rememberMediampPlayer()
    val state by player.state.collectAsState()
    var ready by remember(url) { mutableStateOf(false) }
    LaunchedEffect(url) {
        runCatching {
            player.playUri(NetworkProxy.url(url), playWhenReady = false)
            ready = true
        }
    }
    DisposableEffect(url) {
        onDispose { runCatching { player.pause() } }
    }
    Row(
        Modifier.fillMaxWidth().clickable {
            if (state.playWhenReady) {
                player.pause()
            } else if (ready) {
                player.play()
            }
        }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                vectorResource(if (state.playWhenReady) Res.drawable.pause else Res.drawable.autoplay),
                contentDescription = if (state.playWhenReady) "Pause" else "Play",
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
        }
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            listOf(6, 11, 17, 9, 14, 7, 16, 10, 19, 8, 13, 6, 15, 9, 12).forEach { height ->
                Box(
                    Modifier.size(width = 2.dp, height = height.dp)
                        .clip(CircleShape).background(tint.copy(alpha = 0.55f))
                )
            }
        }
        Text(
            formatDuration(durationMs),
            color = tint.copy(alpha = 0.72f),
            fontSize = 10.sp,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LxMessageActions(
    message: Message,
    onDismiss: () -> Unit,
    onReply: () -> Unit,
    onReact: (String) -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalLxPalette.current
    val pending = message.deliveryState == MessageDeliveryState.PENDING
    val emojis = listOf("❤️", "😂", "😮", "😢", "👍", "🔥")
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.bg,
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(
                if (message.kind == "voice") "Voice note" else message.text,
                color = p.text,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            if (!pending) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    emojis.forEach { emoji ->
                        Box(
                            Modifier.size(46.dp).clip(CircleShape).background(p.fill)
                                .clickable { onReact(emoji) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji, fontSize = 21.sp)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
            if (!pending) {
                LxActionRow(Res.drawable.chatbubble, "Reply", p.text, onReply)
            }
            if (message.text.isNotBlank()) {
                LxActionRow(Res.drawable.copy, "Copy text", p.text, onCopy)
            }
            if (!pending) {
                LxActionRow(Res.drawable.heart, if (message.liked) "Unlike" else "Like", p.text) {
                    onReact("❤️")
                }
            }
            if (!pending && message.isAuthor) {
                LxActionRow(Res.drawable.trash, "Delete message", p.danger, onDelete)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun LxActionRow(
    icon: org.jetbrains.compose.resources.DrawableResource,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(vectorResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Text(label, color = tint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun LxMessageStatus(
    state: MessageDeliveryState,
    onBubble: Color,
    danger: Color,
) {
    val icon = when (state) {
        MessageDeliveryState.PENDING -> Res.drawable.clock
        MessageDeliveryState.SENT -> Res.drawable.check
        MessageDeliveryState.DELIVERED, MessageDeliveryState.READ -> Res.drawable.check_double
        MessageDeliveryState.FAILED -> Res.drawable.error
    }
    val tint = when (state) {
        MessageDeliveryState.READ -> onBubble
        MessageDeliveryState.FAILED -> danger
        else -> onBubble.copy(alpha = 0.55f)
    }
    Icon(
        vectorResource(icon),
        contentDescription = when (state) {
            MessageDeliveryState.PENDING -> "Queued"
            MessageDeliveryState.SENT -> "Sent"
            MessageDeliveryState.DELIVERED -> "Delivered"
            MessageDeliveryState.READ -> "Read"
            MessageDeliveryState.FAILED -> "Failed"
        },
        tint = tint,
        modifier = Modifier.size(12.dp),
    )
}
