package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.domain.service.lyndex.LynKataPlayerDto
import com.exelyn.lyndex.domain.service.lyndex.LynKataRoomDto
import com.exelyn.lyndex.domain.service.lyndex.LynKataService
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.clock
import lyndex.app.generated.resources.close
import lyndex.app.generated.resources.gamepad
import lyndex.app.generated.resources.lock
import lyndex.app.generated.resources.send
import org.jetbrains.compose.resources.vectorResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LxLynKataSheet(
    service: LynKataService,
    conversationId: String,
    hostName: String,
    isGroup: Boolean,
    onDismiss: () -> Unit,
) {
    val p = LocalLxPalette.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fallbackHost = hostName.ifBlank { "Lawan" }

    var roomId by remember { mutableStateOf<String?>(null) }
    var room by remember { mutableStateOf<LynKataRoomDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf("") }
    var loadError by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    var nowMs by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }

    suspend fun refreshRoom() {
        val currentId = roomId
        val next = if (currentId == null) {
            service.activeRoom(conversationId)
        } else {
            service.getRoom(currentId)
        }
        if (currentId == null && next != null) roomId = next.id
        if (next == null && currentId != null) {
            room = null
            roomId = null
        } else {
            room = next
        }
    }

    LaunchedEffect(conversationId) {
        while (isActive) {
            try {
                refreshRoom()
                loadError = ""
            } catch (error: Exception) {
                if (room == null) loadError = error.message ?: "Gagal memuat room"
            }
            loading = false
            delay(700)
        }
    }

    LaunchedEffect(room?.status, room?.round) {
        while (isActive) {
            nowMs = Clock.System.now().toEpochMilliseconds()
            delay(1_000)
        }
    }

    fun runRoomAction(block: suspend () -> LynKataRoomDto) {
        if (busy) return
        busy = true
        actionError = ""
        scope.launch {
            try {
                val next = block()
                room = next
                roomId = next.id
            } catch (error: Exception) {
                actionError = error.message ?: "Aksi gagal"
            } finally {
                busy = false
            }
        }
    }

    fun createRoom() = runRoomAction { service.createRoom(conversationId) }

    fun joinRoom() {
        val id = roomId ?: return
        runRoomAction { service.joinRoom(id) }
    }

    fun toggleReady() {
        val current = room ?: return
        val ready = current.you?.ready == true
        runRoomAction { service.setReady(current.id, !ready) }
    }

    fun submit() {
        val current = room ?: return
        val text = input.trim()
        if (text.isBlank() || busy) return
        busy = true
        actionError = ""
        scope.launch {
            try {
                val next = if (current.you?.isClueGiver == true) {
                    service.submitClue(current.id, text)
                } else {
                    service.submitGuess(current.id, text)
                }
                room = next
                roomId = next.id
                input = ""
            } catch (error: Exception) {
                actionError = error.message ?: "Jawaban gagal dikirim"
            } finally {
                busy = false
            }
        }
    }

    fun skip() {
        val current = room ?: return
        runRoomAction { service.skipRound(current.id) }
    }

    fun nextRound() {
        val current = room ?: return
        runRoomAction { service.nextRound(current.id) }
    }

    fun restart() {
        val current = room ?: return
        runRoomAction { service.restartRoom(current.id) }
    }

    fun leave() {
        val current = room ?: return
        if (busy) return
        busy = true
        actionError = ""
        scope.launch {
            try {
                service.leaveRoom(current.id)
                room = null
                roomId = null
            } catch (error: Exception) {
                actionError = error.message ?: "Gagal keluar room"
            } finally {
                busy = false
            }
        }
    }

    val you = room?.you
    val hostPlayer = room?.let { current -> current.players.firstOrNull { it.id == current.hostId } }
    val clueGiver = room?.let { current -> current.players.firstOrNull { it.id == current.clueGiverId } }
    val winner = room?.let { current -> current.players.firstOrNull { it.id == current.winnerId } }
    val secondsLeft = room?.roundEndsAt?.let { iso ->
        runCatching { Instant.parse(iso) }.getOrNull()?.let { end ->
            ((end.toEpochMilliseconds() - nowMs) / 1_000).coerceAtLeast(0).toInt()
        }
    } ?: 0
    val errorText = actionError.ifBlank { loadError }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.bg,
        dragHandle = {
            Box(
                Modifier.padding(top = 10.dp).width(36.dp).height(4.dp)
                    .clip(CircleShape).background(p.surface3),
            )
        },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LxPlayHead(
                kicker = when (room?.status) {
                    "playing", "result" -> "Ronde ${room?.round ?: 0}/${room?.maxRounds ?: 5}"
                    else -> "Lyndex Play"
                },
                onClose = onDismiss,
            )

            if (loading && room == null) {
                LxLoading()
                return@Column
            }

            val currentRoom = room
            if (currentRoom == null) {
                    Text(
                        "Main Lyn Kata",
                        color = p.text,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.7).sp,
                    )
                    Text(
                        if (isGroup) "Ajak anggota grup main bersama · 60 detik · 5 ronde"
                        else "Ajak $fallbackHost main berdua · 60 detik · 5 ronde",
                        color = p.muted,
                        fontSize = 12.sp,
                    )
                    LxPlayStats(
                        "5" to "ronde",
                        "60" to "detik",
                        if (isGroup) "8" to "maks pemain" else "2" to "pemain",
                    )
                    Text(
                        "Kamu akan menjadi pembuat room. Pemain lain melihat banner Lyn Kata di chat dan bisa bergabung.",
                        color = p.faint,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                    )
                    LxButton("Buat room", modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                        createRoom()
                    }
                    LxPlayLink("Nanti", onDismiss)
            } else when (currentRoom.status) {
                "lobby" -> {
                    if (you == null) {
                        Text(
                            "${hostPlayer?.displayName ?: fallbackHost} mengajak main",
                            color = p.text,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.7).sp,
                        )
                        Text("Room sudah dibuat · pilih gabung untuk ikut.", color = p.muted, fontSize = 12.sp)
                        LxPlayRoster(
                            players = currentRoom.players,
                            hostId = currentRoom.hostId,
                            currentUserId = null,
                        )
                        if (currentRoom.players.size < currentRoom.maxPlayers) {
                            LxButton("Gabung room", modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                                joinRoom()
                            }
                        } else {
                            LxPlayStatus("Room sudah penuh (${currentRoom.maxPlayers} pemain)")
                        }
                    } else {
                        Text(
                            "Siap main?",
                            color = p.text,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.7).sp,
                        )
                        LxPlayStatus("${currentRoom.players.size}/${currentRoom.maxPlayers} pemain")
                        LxPlayRoster(
                            players = currentRoom.players,
                            hostId = currentRoom.hostId,
                            currentUserId = you.id,
                        )
                        if (currentRoom.players.size < 2) {
                            Text(
                                "Menunggu pemain lain…",
                                color = p.muted,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        LxButton(
                            if (you.ready) "Batalkan siap" else "Siap",
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy && currentRoom.players.size >= 2,
                        ) {
                            toggleReady()
                        }
                        Text(
                            "Semua pemain harus siap. Pemberi petunjuk bergantian tiap ronde.",
                            color = p.faint,
                            fontSize = 10.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        LxPlayLink("Keluar room", onClick = { leave() })
                    }
                }

                "playing" -> {
                    if (you == null) {
                        Text("Room sedang berjalan", color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Selesaikan ronde ini sebelum bergabung.", color = p.muted, fontSize = 12.sp)
                        LxPlayLink("Tutup", onDismiss)
                    } else {
                        LxPlayRoleRow(
                            isClueGiver = you.isClueGiver,
                            clueGiverName = clueGiver?.displayName ?: "Pemain",
                            guesserCount = (currentRoom.players.size - 1).coerceAtLeast(1),
                            timeLeft = secondsLeft,
                        )
                        LxPlayScores(
                            players = currentRoom.players,
                            currentUserId = you.id,
                            clueGiverId = currentRoom.clueGiverId,
                        )
                        if (you.isClueGiver) {
                            LxPlaySecretCard(
                                word = currentRoom.secretWord ?: "—",
                                forbidden = currentRoom.forbiddenWords,
                            )
                            if (currentRoom.clueSubmitted) {
                                LxPlaySentClue(currentRoom.clue.orEmpty())
                            } else {
                                LxPlayInput(
                                    value = input,
                                    placeholder = "Beri petunjuk…",
                                    enabled = !busy,
                                    onValueChange = { input = it },
                                    onSend = { submit() },
                                )
                                Text(
                                    "Jangan sebut kata rahasia atau kata terlarang.",
                                    color = p.faint,
                                    fontSize = 10.sp,
                                )
                            }
                        } else {
                            if (currentRoom.clue.isNullOrBlank()) {
                                LxPlayWaitingClue(clueGiver?.displayName ?: "Pemain lain")
                            } else {
                                LxPlayGuessCard(clueGiver?.displayName ?: "Pemain lain", currentRoom.clue)
                                LxPlayInput(
                                    value = input,
                                    placeholder = "Tulis tebakan…",
                                    enabled = !busy,
                                    onValueChange = { input = it },
                                    onSend = { submit() },
                                )
                            }
                        }
                        if (errorText.isNotBlank()) {
                            Text(errorText, color = p.danger, fontSize = 11.5.sp)
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            LxPlayLink(
                                "Lewati",
                                onClick = { skip() },
                                modifier = Modifier.width(110.dp),
                            )
                            Text(
                                if (you.isClueGiver) "Petunjuk dikirim ke lawan." else "Jawaban tidak dikirim ke chat.",
                                color = p.faint,
                                fontSize = 10.sp,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                "result" -> {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                            .background(p.surface2).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val resultGuesser = currentRoom.players.firstOrNull {
                            it.id == currentRoom.lastRoundGuesserId
                        }
                        Text(
                            if (currentRoom.lastRoundCorrect == true) {
                                "Tebakan benar oleh ${resultGuesser?.displayName?.ifBlank { resultGuesser.username } ?: "pemain"}"
                            } else {
                                "Tidak ada poin"
                            },
                            color = p.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            currentRoom.revealedWord ?: "—",
                            color = p.text,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1.2).sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        Text(
                            currentRoom.players.joinToString(" · ") { player ->
                                "${if (player.id == you?.id) "Kamu" else player.displayName.ifBlank { player.username }} ${player.score}"
                            },
                            color = p.muted,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(top = 8.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                    LxButton(
                        if (currentRoom.round >= currentRoom.maxRounds) "Lihat hasil" else "Ronde berikutnya",
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    ) { nextRound() }
                    Text(
                        if (currentRoom.round >= currentRoom.maxRounds) "5 ronde selesai."
                        else "Ronde ${currentRoom.round + 1} · pemberi petunjuk bergantian",
                        color = p.faint,
                        fontSize = 10.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (errorText.isNotBlank()) Text(errorText, color = p.danger, fontSize = 11.5.sp)
                }

                "finished" -> {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                            .background(p.surface2).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            when {
                                currentRoom.winnerId == null -> "Seri"
                                currentRoom.winnerId == you?.id -> "Kamu menang"
                                else -> "${winner?.displayName ?: "Lawan"} menang"
                            },
                            color = p.text,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp,
                        )
                        Text("${currentRoom.maxRounds} ronde selesai", color = p.muted, fontSize = 11.sp)
                        Box(Modifier.padding(top = 18.dp)) {
                            LxPlayScores(
                                players = currentRoom.players,
                                currentUserId = you?.id,
                                clueGiverId = null,
                                final = true,
                            )
                        }
                    }
                    LxButton("Main lagi", modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                        restart()
                    }
                    LxPlayLink("Kembali ke chat", onDismiss)
                }

                "cancelled" -> {
                    Text(
                        "Room sudah ditutup",
                        color = p.text,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text("Salah satu pemain keluar dari currentRoom.", color = p.muted, fontSize = 12.sp)
                    LxButton("Buat room baru", modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                        createRoom()
                    }
                    LxPlayLink("Kembali ke chat", onDismiss)
                }
            }

            if (room?.status != "playing" && errorText.isNotBlank()) {
                Text(errorText, color = p.danger, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun LxPlayHead(kicker: String, onClose: () -> Unit) {
    val p = LocalLxPalette.current
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(p.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                vectorResource(Res.drawable.gamepad),
                contentDescription = null,
                tint = p.text,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                kicker.uppercase(),
                color = p.faint,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Text(
                "Lyn Kata",
                color = p.text,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
            )
        }
        LxIconButton(Res.drawable.close, "Tutup", onClose)
    }
}

@Composable
private fun LxPlayStats(vararg items: Pair<String, String>) {
    val p = LocalLxPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.surface2)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (value, label) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(label, color = p.faint, fontSize = 9.5.sp)
            }
        }
    }
}

@Composable
private fun LxPlayRoster(
    players: List<LynKataPlayerDto>,
    hostId: String?,
    currentUserId: String?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        players.forEach { player ->
            val isMe = player.id == currentUserId
            LxPlayPersonRow(
                name = player.displayName.ifBlank { player.username },
                subtitle = when {
                    player.id == hostId && isMe -> "Kamu · pembuat room"
                    player.id == hostId -> "Pembuat room"
                    isMe -> "Kamu"
                    else -> "Pemain"
                },
                username = player.username,
                avatar = player.avatarUrl,
                trailing = when {
                    player.ready -> "Siap"
                    player.score > 0 -> "${player.score} poin"
                    else -> "Belum"
                },
            )
        }
    }
}

@Composable
private fun LxPlayPersonRow(
    name: String,
    subtitle: String,
    username: String?,
    avatar: String?,
    trailing: String,
) {
    val p = LocalLxPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(p.surface2)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LxAvatar(name = name, url = avatar, size = 36.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    color = p.text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                LxVerifiedBadge(username, 11.dp, Modifier.padding(start = 3.dp))
            }
            Text(subtitle, color = p.faint, fontSize = 9.5.sp)
        }
        if (trailing.isNotBlank()) {
            Text(trailing, color = p.muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun LxPlayStatus(text: String) {
    val p = LocalLxPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(p.text))
        Text(text, color = p.muted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LxPlayRoleRow(
    isClueGiver: Boolean,
    clueGiverName: String,
    guesserCount: Int,
    timeLeft: Int,
) {
    val p = LocalLxPalette.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (isClueGiver) "Kamu memberi petunjuk" else "Kamu menebak",
                color = p.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text("$clueGiverName memberi petunjuk · $guesserCount penebak", color = p.muted, fontSize = 10.5.sp)
        }
        Row(
            Modifier.clip(RoundedCornerShape(10.dp)).background(p.surface2)
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                vectorResource(Res.drawable.clock),
                contentDescription = null,
                tint = p.muted,
                modifier = Modifier.size(13.dp),
            )
            Text("${timeLeft}s", color = p.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LxPlayWaitingClue(clueGiverName: String) {
    val p = LocalLxPalette.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface2)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text("MENUNGGU PETUNJUK", color = p.faint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text("$clueGiverName sedang menyiapkan petunjuk.", color = p.text, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun LxPlayGuessCard(clueGiverName: String, clue: String) {
    val p = LocalLxPalette.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface2)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(
                vectorResource(Res.drawable.lock),
                contentDescription = null,
                tint = p.faint,
                modifier = Modifier.size(12.dp),
            )
            Text("KATA DISEMBUNYIKAN", color = p.faint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        }
        Text("Petunjuk dari $clueGiverName", color = p.muted, fontSize = 10.5.sp, modifier = Modifier.padding(top = 8.dp))
        Text(
            clue,
            color = p.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 21.sp,
            modifier = Modifier.padding(top = 3.dp),
        )
    }
}

@Composable
private fun LxPlaySecretCard(word: String, forbidden: List<String>) {
    val p = LocalLxPalette.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface)
            .padding(horizontal = 16.dp, vertical = 15.dp),
    ) {
        Text("KATA RAHASIA", color = p.faint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text(
            word,
            color = p.text,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.1).sp,
            modifier = Modifier.padding(top = 2.dp),
        )
        if (forbidden.isNotEmpty()) {
            Text(
                "Jangan sebut ${forbidden.joinToString(", ")}",
                color = p.muted,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(top = 5.dp),
            )
        }
    }
}

@Composable
private fun LxPlaySentClue(clue: String) {
    val p = LocalLxPalette.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface2)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text("PETUNJUK TERKIRIM", color = p.faint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text(clue, color = p.text, fontSize = 13.5.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 4.dp))
        Text("Menunggu tebakan lawan…", color = p.muted, fontSize = 10.5.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun LxPlayInput(
    value: String,
    placeholder: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    val p = LocalLxPalette.current
    Row(
        Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(15.dp)).background(p.fill)
            .alpha(if (enabled) 1f else 0.55f)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(placeholder, color = p.faint, fontSize = 13.sp)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(color = p.text, fontSize = 13.sp),
                cursorBrush = SolidColor(p.text),
                maxLines = 2,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(p.accent)
                .clickable(enabled = enabled, onClick = onSend),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                vectorResource(Res.drawable.send),
                contentDescription = "Kirim",
                tint = p.accentContrast,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun LxPlayLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val p = LocalLxPalette.current
    Box(
        modifier.clickable(onClick = onClick).padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LxPlayScores(
    players: List<LynKataPlayerDto>,
    currentUserId: String?,
    clueGiverId: String?,
    final: Boolean = false,
) {
    val p = LocalLxPalette.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        players.forEach { player ->
            val name = if (player.id == currentUserId) {
                "${player.displayName.ifBlank { player.username }} (Kamu)"
            } else {
                player.displayName.ifBlank { player.username }
            }
            Column(
                Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (player.id == clueGiverId) p.surface else p.surface2)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    name,
                    color = if (player.id == clueGiverId) p.text else p.muted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    if (final) "${player.score}" else "${player.score} poin",
                    color = p.text,
                    fontSize = if (final) 18.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
