package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Chat
import com.exelyn.lyndex.domain.model.MediaAttachment
import com.exelyn.lyndex.domain.model.Message
import com.exelyn.lyndex.domain.model.MessageDeliveryState
import com.exelyn.lyndex.domain.model.NewMessage
import com.exelyn.lyndex.domain.service.general.NetworkProxy
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.Sfx
import com.exelyn.lyndex.utils.playSfx
import com.exelyn.lyndex.utils.toKmpUri
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import coil3.compose.AsyncImage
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
import lyndex.app.generated.resources.photo
import lyndex.app.generated.resources.send
import lyndex.app.generated.resources.trash
import lyndex.app.generated.resources.undo

@Composable
fun LxChatScreen(
    appComponent: AppComponent,
    conversationId: String,
    onBack: () -> Unit,
    onOpenGroupInfo: (String) -> Unit,
    onOpenAccount: (String, String) -> Unit,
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
    var typingUsers by remember { mutableStateOf<List<Account>>(emptyList()) }
    var heardMessageId by remember { mutableStateOf<String?>(null) }
    var loadingEarlier by remember { mutableStateOf(false) }
    var removedMessageIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    suspend fun load() {
        val previous = chat
        appComponent.directMessagesService.getChatMessages(conversationId).collect {
            if (it is Resource.Success) {
                val merged = (if (previous == null) it.data.messages else
                    (it.data.messages + previous.messages)
                        .distinctBy { message -> message.clientMessageId ?: message.id })
                    .filterNot { message -> message.id in removedMessageIds }
                    .sortedBy { message -> message.timestamp }
                chat = it.data.copy(
                    messages = merged,
                    hasMore = previous?.hasMore ?: it.data.hasMore,
                )
            }
            if (it is Resource.Error) toast(it.message.orEmpty())
        }
        appComponent.directMessagesService.markConversationAsRead(conversationId).collect {}
        appComponent.directMessagesBadgeRefresher.refresh()
    }

    fun loadEarlier() {
        val oldest = chat?.messages?.firstOrNull()?.timestamp ?: return
        if (loadingEarlier) return
        loadingEarlier = true
        scope.launch {
            appComponent.directMessagesService
                .getChatMessages(conversationId, maxId = oldest)
                .collect { result ->
                    if (result is Resource.Success) {
                        val current = chat ?: return@collect
                        val merged = (result.data.messages + current.messages)
                            .distinctBy { message -> message.clientMessageId ?: message.id }
                            .filterNot { message -> message.id in removedMessageIds }
                            .sortedBy { message -> message.timestamp }
                        chat = current.copy(messages = merged, hasMore = result.data.hasMore)
                    }
                    if (result is Resource.Error) toast(result.message.orEmpty())
                }
            loadingEarlier = false
        }
    }
    LaunchedEffect(conversationId) {
        while (isActive) {
            load()
            delay(5_000)
        }
    }
    LaunchedEffect(conversationId) {
        while (isActive) {
            appComponent.directMessagesService.getTypingUsers(conversationId).collect {
                if (it is Resource.Success) typingUsers = it.data
            }
            delay(2_000)
        }
    }
    LaunchedEffect(input) {
        if (input.isBlank()) {
            appComponent.directMessagesService.setTyping(conversationId, false).collect {}
        } else {
            appComponent.directMessagesService.setTyping(conversationId, true).collect {}
            delay(2_500)
            appComponent.directMessagesService.setTyping(conversationId, false).collect {}
        }
    }
    DisposableEffect(conversationId) {
        onDispose {
            scope.launch {
                appComponent.directMessagesService.setTyping(conversationId, false).collect {}
            }
        }
    }
    LaunchedEffect(chat?.messages?.lastOrNull()?.id) {
        val last = chat?.messages?.lastOrNull()
        if (last != null && heardMessageId != null && last.id != heardMessageId && !last.isAuthor) {
            playSfx(Sfx.RECEIVE)
        }
        heardMessageId = last?.id
        val lastIndex = chat?.messages?.lastIndex ?: -1
        if (lastIndex >= 0) listState.scrollToItem(lastIndex)
    }
    LaunchedEffect(recording) {
        while (recording) {
            recordingSeconds = (Clock.System.now().toEpochMilliseconds() - recordingStartedAt) / 1000
            delay(250)
        }
    }

    fun submit(
        text: String,
        audioUrl: String? = null,
        audioDurationMs: Long? = null,
        imageUrl: String? = null,
    ) {
        if (sending) return
        val reply = replyingTo
        sending = true
        scope.launch {
            appComponent.directMessagesService.sendMessage(
                NewMessage(
                    conversationId = conversationId,
                    message = text,
                    type = when {
                        imageUrl != null -> "image"
                        audioUrl != null -> "voice"
                        else -> "text"
                    },
                    inReplyToId = reply?.id,
                    replyPreview = reply?.let {
                        when (it.kind) {
                            "voice" -> "Voice note"
                            "image" -> "Photo"
                            else -> it.text
                        }
                    },
                    audioUrl = audioUrl,
                    audioDurationMs = audioDurationMs,
                    imageUrl = imageUrl,
                )
            ).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        playSfx(Sfx.SEND)
                        if (result.data.deliveryState == MessageDeliveryState.PENDING) {
                            toast("Pesan masuk antrean dan akan dikirim saat online.")
                        }
                    }
                    is Resource.Error -> {
                        playSfx(Sfx.ERROR)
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

    fun startRecording() {
        if (sending || recording) return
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
    }

    fun cancelRecording() {
        if (!recording) return
        recording = false
        recordingSeconds = 0
        appComponent.platform.cancelVoiceRecording()
    }

    fun sendImage(file: PlatformFile) {
        if (sending) return
        sending = true
        scope.launch {
            var url: String? = null
            appComponent.directMessagesService.uploadImage(file.toKmpUri()).collect { result ->
                when (result) {
                    is Resource.Success -> url = result.data.url
                    is Resource.Error -> toast(result.message.orEmpty())
                    is Resource.Loading -> Unit
                }
            }
            sending = false
            if (url != null) submit("", imageUrl = url)
        }
    }

    fun sendRecording() {
        if (sending || !recording) return
        recording = false
        scope.launch {
            val voice = appComponent.platform.stopVoiceRecording()
            if (voice == null) {
                toast("Rekaman gagal disimpan. Coba rekam ulang.")
                return@launch
            }
            recordingSeconds = 0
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
                        when (it.kind) {
                            "voice" -> "Voice note"
                            "image" -> "Photo"
                            else -> it.text
                        }
                    },
                    audioUrl = media.url,
                    audioDurationMs = voice.durationMs,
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

    val imagePicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        mode = FileKitMode.Single,
    ) { file ->
        file?.let(::sendImage)
    }

    Column(Modifier.fillMaxSize().background(p.bg).imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LxIconButton(Res.drawable.arrow_left, "Back", onBack)
            val directAccount = chat?.accounts?.firstOrNull()
            val openHeader = {
                if (chat?.isGroup == true) {
                    onOpenGroupInfo(conversationId)
                } else if (chat != null) {
                    onOpenAccount(
                        directAccount?.id ?: chat?.participantId.orEmpty(),
                        directAccount?.username ?: chat?.username.orEmpty(),
                    )
                }
            }
            Box(Modifier.clip(CircleShape).clickable(onClick = openHeader)) {
                if (chat?.isGroup == true) {
                    LxGroupAvatar(
                        chat?.accounts.orEmpty(),
                        size = 36.dp,
                        avatarUrl = chat?.avatar,
                        name = chat?.name,
                    )
                } else {
                    LxAvatar(name = chat?.name, url = chat?.avatar, size = 36.dp)
                }
            }
            Column(
                Modifier.weight(1f).clickable(onClick = openHeader),
            ) {
                Text(
                    chat?.name.orEmpty(),
                    color = p.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (chat?.isGroup == true) {
                        "${chat?.memberCount ?: 0} members"
                    } else {
                        "@${chat?.username.orEmpty()}"
                    },
                    color = p.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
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
                if (currentChat.hasMore) {
                    item(key = "load-earlier") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                if (loadingEarlier) "Loading earlier messages…" else "Load earlier messages",
                                color = p.accent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { loadEarlier() }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                itemsIndexed(currentChat.messages, key = { _, message -> message.id }) { index, message ->
                    if (message.kind == "system") {
                        LxSystemMessage(message.text)
                    } else {
                        val previous = currentChat.messages.getOrNull(index - 1)
                        val changedSender = previous?.senderId != message.senderId ||
                            previous?.kind == "system"
                        Column {
                            if (chatDayKey(previous?.timestamp) != chatDayKey(message.timestamp)) {
                                LxChatDateSeparator(message.timestamp)
                            }
                            LxBubble(
                                message = message,
                                chat = currentChat,
                                showAvatar = !message.isAuthor && changedSender,
                                showSenderName = currentChat.isGroup && !message.isAuthor && changedSender,
                                onOpenActions = { actionMessage = message },
                                onSwipeReply = { replyingTo = message },
                                onOpenAccount = onOpenAccount,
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
            }
        }
        if (typingUsers.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                LxAvatar(
                    name = typingUsers.first().displayname ?: typingUsers.first().username,
                    url = typingUsers.first().avatar,
                    size = 22.dp,
                )
                LxTypingDots(p.muted)
                Text(
                    if (typingUsers.size == 1) {
                        "${typingUsers.first().username} is typing"
                    } else {
                        "${typingUsers.size} people are typing"
                    },
                    color = p.muted,
                    fontSize = 10.5.sp,
                )
            }
        }
        replyingTo?.let { reply ->
            Row(
                Modifier.fillMaxWidth().background(p.bg).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                LxReplyQuote(
                    label = "Replying to ${reply.senderName.orEmpty().ifBlank { "message" }}",
                    preview = when (reply.kind) {
                        "voice" -> "Voice note"
                        "image" -> "Photo"
                        else -> reply.text
                    },
                    mine = false,
                    modifier = Modifier.weight(1f),
                    bottomPadding = 0.dp,
                )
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
                Modifier.size(38.dp).clip(CircleShape)
                    .background(p.fill)
                    .clickable(enabled = !sending && !recording) { imagePicker.launch() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    vectorResource(Res.drawable.photo),
                    contentDescription = "Send photo",
                    tint = p.text,
                    modifier = Modifier.size(18.dp),
                )
            }
            Box(
                Modifier.size(42.dp).clip(CircleShape)
                    .background(if (recording) p.danger else p.fill)
                    .clickable { if (recording) cancelRecording() else startRecording() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    vectorResource(if (recording) Res.drawable.close else Res.drawable.mic),
                    contentDescription = if (recording) "Cancel recording" else "Record voice note",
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
                        "Recording ${recordingSeconds}s · tap send when done",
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
                    .clickable(enabled = !sending && (recording || input.isNotBlank())) {
                        if (recording) {
                            sendRecording()
                        } else {
                            val text = input.trim()
                            input = ""
                            submit(text)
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
                            if (result is Resource.Success) {
                                removedMessageIds = removedMessageIds + message.id
                                chat = chat?.copy(messages = chat?.messages.orEmpty()
                                    .filterNot { it.id == message.id })
                            }
                            if (result is Resource.Error) toast(result.message.orEmpty())
                        }
                    load()
                }
            }
        )
    }
}

@Composable
private fun LxReplyQuote(
    label: String,
    preview: String,
    mine: Boolean,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 8.dp,
) {
    val p = LocalLxPalette.current
    val dark = p.bg.luminance() < 0.5f
    val shape = RoundedCornerShape(9.dp)
    val container = when {
        mine && dark -> Color.White.copy(alpha = 0.08f)
        mine -> Color.White.copy(alpha = 0.16f)
        dark -> Color.Black.copy(alpha = 0.20f)
        else -> p.bg.copy(alpha = 0.55f)
    }
    val lightOnBubble = mine && !dark
    val barColor = if (lightOnBubble) p.accentContrast else p.accent
    val labelColor = when {
        lightOnBubble -> p.accentContrast.copy(alpha = 0.92f)
        mine -> Color.White.copy(alpha = 0.92f)
        else -> p.accent
    }
    val previewColor = if (lightOnBubble) {
        p.accentContrast.copy(alpha = 0.68f)
    } else {
        p.text.copy(alpha = 0.66f)
    }

    Row(
        modifier.fillMaxWidth().padding(bottom = bottomPadding)
            .clip(shape)
            .background(container)
            .padding(start = 9.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(2.5.dp).height(30.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(barColor, barColor.copy(alpha = 0.35f))))
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                label,
                color = labelColor,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                preview,
                color = previewColor,
                fontSize = 12.sp,
                lineHeight = 15.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LxBubble(
    message: Message,
    chat: Chat,
    showAvatar: Boolean,
    showSenderName: Boolean,
    onOpenActions: () -> Unit,
    onSwipeReply: () -> Unit,
    onOpenAccount: (String, String) -> Unit,
    onReact: (String) -> Unit,
) {
    val p = LocalLxPalette.current
    val mine = message.isAuthor
    val dark = p.bg.luminance() < 0.5f
    val bubbleColor = when {
        mine && dark -> p.surface3
        mine -> p.accent
        else -> p.fill
    }
    val textColor = if (mine && !dark) p.accentContrast else p.text
    val status = outgoingStatusLabel(
        createdAt = message.timestamp,
        deliveredAt = null,
        readAt = if (message.deliveryState == MessageDeliveryState.READ) message.timestamp else null,
        pending = message.deliveryState == MessageDeliveryState.PENDING,
        failed = message.deliveryState == MessageDeliveryState.FAILED,
    )

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).clickable {
                    val username = message.senderUsername.orEmpty()
                    if (username.isNotBlank()) {
                        onOpenAccount(message.senderId.orEmpty(), username)
                    }
                }
            ) {
                if (showAvatar) {
                    LxAvatar(
                        name = message.senderName ?: message.senderUsername,
                        url = message.senderAvatar,
                        size = 26.dp,
                    )
                }
            }
            Spacer(Modifier.width(7.dp))
        }
        Column(
            Modifier.fillMaxWidth(if (mine) 0.78f else 0.84f),
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
        ) {
            if (showSenderName) {
                Text(
                    message.senderUsername ?: message.senderName.orEmpty(),
                    color = p.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 7.dp, bottom = 3.dp).clickable {
                        val username = message.senderUsername.orEmpty()
                        if (username.isNotBlank()) {
                            onOpenAccount(message.senderId.orEmpty(), username)
                        }
                    },
                )
            }
            val density = LocalDensity.current
            val swipeThreshold = with(density) { 52.dp.toPx() }
            val maxSwipe = with(density) { 76.dp.toPx() }
            var swipe by remember(message.id) { mutableFloatStateOf(0f) }
            val animatedSwipe by animateFloatAsState(swipe, label = "swipe-reply")
            val shift = if (mine) animatedSwipe * 0.32f else animatedSwipe
            val replyAlpha = (animatedSwipe / swipeThreshold).coerceIn(0f, 1f)

            Box(contentAlignment = Alignment.CenterStart) {
                Icon(
                    vectorResource(Res.drawable.undo),
                    contentDescription = "Reply",
                    tint = p.accent.copy(alpha = 0.55f * replyAlpha),
                    modifier = Modifier.size(19.dp),
                )
                Column(
                    Modifier.offset { IntOffset(shift.roundToInt(), 0) }
                        .pointerInput(message.id, mine) {
                            detectHorizontalDragGestures(
                                onDragStart = { swipe = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (dragAmount > 0f || swipe > 0f) {
                                        change.consume()
                                        swipe = (swipe + dragAmount).coerceIn(0f, maxSwipe)
                                    }
                                },
                                onDragEnd = {
                                    if (swipe >= swipeThreshold) onSwipeReply()
                                    swipe = 0f
                                },
                                onDragCancel = { swipe = 0f },
                            )
                        },
                ) {
                    Column(
                        Modifier.clip(
                            RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 20.dp,
                                bottomStart = if (mine) 20.dp else 5.dp,
                                bottomEnd = if (mine) 5.dp else 20.dp,
                            )
                        ).background(bubbleColor)
                            .combinedClickable(onClick = {}, onLongClick = onOpenActions)
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                    ) {
                        message.replyTo?.let { reply ->
                            val quotedIsMine = chat.messages.firstOrNull { it.id == reply.id }?.isAuthor == true
                            val replyLabel = when {
                                mine -> "You replied"
                                quotedIsMine -> "Replying to you"
                                chat.isGroup -> "Replying to ${reply.username.ifBlank { reply.displayName }}"
                                else -> "Replying to a message"
                            }
                            LxReplyQuote(
                                label = replyLabel,
                                preview = reply.preview,
                                mine = mine,
                            )
                        }
                        if (message.imageSource != null) {
                            AsyncImage(
                                model = message.imageSource,
                                contentDescription = "Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .sizeIn(maxWidth = 220.dp, maxHeight = 280.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        } else if (message.kind == "voice" && message.audioUrl != null) {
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
                                if (mine) status else relativeTime(message.timestamp).ifBlank { message.timeAgo },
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
        }
    }
}

@Composable
private fun LxSystemMessage(text: String) {
    val p = LocalLxPalette.current
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            color = p.faint,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(p.fill)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun LxChatDateSeparator(timestamp: String) {
    val p = LocalLxPalette.current
    val date = runCatching {
        kotlin.time.Instant.parse(timestamp)
            .toLocalDateTime(TimeZone.currentSystemDefault()).date
    }.getOrNull() ?: return
    val today = kotlin.time.Clock.System.now()
        .toLocalDateTime(TimeZone.currentSystemDefault()).date
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(
            if (date == today) "Today" else date.toString(),
            color = p.faint,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

private fun chatDayKey(timestamp: String?): String? {
    if (timestamp.isNullOrBlank()) return null
    return runCatching { timestamp.substringBefore('T') }.getOrNull()
}

@Composable
private fun LxTypingDots(color: Color) {
    val transition = rememberInfiniteTransition(label = "typing")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "dot",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { index ->
            Text(
                "●",
                color = color.copy(alpha = if (index == 2) alpha else 1f - alpha * 0.5f),
                fontSize = 6.sp,
            )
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
                message.displayText,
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
