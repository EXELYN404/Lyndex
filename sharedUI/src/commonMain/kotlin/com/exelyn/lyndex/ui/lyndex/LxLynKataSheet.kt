package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.check
import lyndex.app.generated.resources.clock
import lyndex.app.generated.resources.close
import lyndex.app.generated.resources.gamepad
import lyndex.app.generated.resources.lock
import lyndex.app.generated.resources.send
import org.jetbrains.compose.resources.vectorResource

private data class LxPlayWord(
    val word: String,
    val forbidden: List<String>,
    val clue: String,
)

private val lxPlayWords = listOf(
    LxPlayWord("BAKSO", listOf("bulat", "kuah", "mie"), "Makanan gurih berisi daging, biasanya disantap malam."),
    LxPlayWord("KOPI", listOf("pahit", "hitam", "pagi"), "Minuman stimulan yang diseduh dari biji."),
    LxPlayWord("SENJA", listOf("oranye", "langit", "sore"), "Waktu menjelang malam saat warna jingga muncul."),
    LxPlayWord("SEPEDA", listOf("roda", "kayuh", "jalan"), "Kendaraan tanpa mesin, digerakkan kaki."),
    LxPlayWord("HUJAN", listOf("air", "awan", "payung"), "Turun dari langit saat mendung."),
)

private enum class LxPlayStage { Invite, Lobby, Round, RoundResult, Result }

private fun normalizePlayText(value: String): String =
    value.lowercase().filter { it.isLetterOrDigit() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LxLynKataSheet(
    hostName: String,
    hostUsername: String?,
    hostAvatar: String?,
    isGroup: Boolean,
    extraPlayers: List<Pair<String, String?>>,
    onDismiss: () -> Unit,
) {
    val p = LocalLxPalette.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val host = hostName.ifBlank { "Lawan" }
    val teamLabel = if (isGroup) "Tim kamu" else "Kamu"

    var stage by remember { mutableStateOf(LxPlayStage.Invite) }
    var round by remember { mutableIntStateOf(1) }
    var wordIndex by remember { mutableIntStateOf(0) }
    var guesser by remember { mutableStateOf(true) }
    var timeLeft by remember { mutableIntStateOf(60) }
    var hostScore by remember { mutableIntStateOf(0) }
    var playerScore by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var hostGuess by remember { mutableStateOf("") }
    var lastCorrect by remember { mutableStateOf(false) }
    var lastScorerHost by remember { mutableStateOf(false) }
    val word = lxPlayWords[wordIndex]

    fun resetMatch() {
        round = 1
        wordIndex = 0
        guesser = true
        timeLeft = 60
        hostScore = 0
        playerScore = 0
        input = ""
        error = ""
        hostGuess = ""
        lastCorrect = false
        lastScorerHost = false
        stage = LxPlayStage.Lobby
    }

    fun finishRound(correct: Boolean, scorerHost: Boolean) {
        if (stage != LxPlayStage.Round) return
        lastCorrect = correct
        lastScorerHost = scorerHost
        if (correct) {
            if (scorerHost) hostScore += 1 else playerScore += 1
        }
        hostGuess = ""
        error = ""
        stage = LxPlayStage.RoundResult
    }

    fun submit() {
        if (stage != LxPlayStage.Round) return
        val value = input.trim()
        if (value.isBlank()) return
        if (guesser) {
            if (normalizePlayText(value) == normalizePlayText(word.word)) {
                input = ""
                finishRound(true, false)
            } else {
                error = "Belum. Coba lagi."
            }
            return
        }
        if (normalizePlayText(value).contains(normalizePlayText(word.word))) {
            error = "Jangan sebut kata rahasianya."
            return
        }
        val banned = word.forbidden.firstOrNull {
            normalizePlayText(value).contains(normalizePlayText(it))
        }
        if (banned != null) {
            error = "Jangan sebut “$banned”."
            return
        }
        if (hostGuess.isNotBlank()) return
        input = ""
        error = ""
        hostGuess = "${word.word}?"
        timeLeft = 60
        scope.launch {
            delay(750)
            if (stage == LxPlayStage.Round) finishRound(true, true)
        }
    }

    fun nextRound() {
        if (stage != LxPlayStage.RoundResult) return
        if (round >= 5) {
            stage = LxPlayStage.Result
            return
        }
        round += 1
        wordIndex = (wordIndex + 1) % lxPlayWords.size
        guesser = !guesser
        input = ""
        error = ""
        hostGuess = ""
        lastCorrect = false
        lastScorerHost = false
        stage = LxPlayStage.Round
    }

    LaunchedEffect(stage, round) {
        if (stage != LxPlayStage.Round) return@LaunchedEffect
        timeLeft = 60
        while (timeLeft > 0) {
            delay(1_000)
            if (stage != LxPlayStage.Round) return@LaunchedEffect
            timeLeft -= 1
        }
        if (stage == LxPlayStage.Round) finishRound(false, false)
    }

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
                kicker = if (stage == LxPlayStage.Round || stage == LxPlayStage.RoundResult) {
                    "Ronde $round/5"
                } else {
                    "Lyndex Play"
                },
                onClose = onDismiss,
            )
            when (stage) {
                LxPlayStage.Invite -> {
                    Text(
                        "$host mengajak main",
                        color = p.text,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.7).sp,
                    )
                    Text(
                        "Room ${if (isGroup) "grup" else "berdua"} · 60 detik · 5 ronde",
                        color = p.muted,
                        fontSize = 12.sp,
                    )
                    LxPlayStats(
                        (if (isGroup) "Grup" else "Berdua") to "mode",
                        "5" to "ronde",
                        "60" to "detik",
                    )
                    LxPlayRoster(host, hostUsername, hostAvatar, isGroup, extraPlayers)
                    LxButton("Gabung room", modifier = Modifier.fillMaxWidth()) {
                        stage = LxPlayStage.Lobby
                    }
                    LxPlayLink("Nanti", onDismiss)
                }

                LxPlayStage.Lobby -> {
                    Text(
                        "Siap main?",
                        color = p.text,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.7).sp,
                    )
                    LxPlayStatus("${2 + extraPlayers.size} pemain siap")
                    LxPlayRoster(host, hostUsername, hostAvatar, isGroup, extraPlayers)
                    LxPlayStats(
                        "5" to "ronde",
                        "60" to "detik",
                        (if (isGroup) "Grup" else "2") to (if (isGroup) "mode" else "pemain"),
                    )
                    LxButton("Siap", modifier = Modifier.fillMaxWidth()) {
                        resetMatch()
                        stage = LxPlayStage.Round
                    }
                    Text(
                        "$host mulai sebagai pemberi petunjuk · peran bergantian tiap ronde.",
                        color = p.faint,
                        fontSize = 10.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                LxPlayStage.Round -> {
                    LxPlayRoleRow(
                        guesser = guesser,
                        host = host,
                        teamLabel = teamLabel,
                        hostScore = hostScore,
                        playerScore = playerScore,
                        timeLeft = timeLeft,
                        isGroup = isGroup,
                    )
                    if (guesser) {
                        LxPlayGuessCard(host, word.clue)
                    } else {
                        LxPlaySecretCard(word)
                    }
                    if (hostGuess.isNotBlank()) {
                        Text(
                            "$host: $hostGuess",
                            color = p.muted,
                            fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp)).background(p.surface2)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                    LxPlayInput(
                        value = input,
                        placeholder = if (guesser) "Tulis tebakan…" else "Beri petunjuk…",
                        onValueChange = { input = it },
                        onSend = { submit() },
                    )
                    if (error.isNotBlank()) {
                        Text(error, color = p.danger, fontSize = 11.5.sp)
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        LxPlayLink(
                            "Lewati",
                            onClick = { finishRound(false, false) },
                            modifier = Modifier.width(110.dp),
                        )
                        Text(
                            if (guesser) "Jawaban tidak dikirim ke chat." else "Arahkan, jangan sebut kata rahasia.",
                            color = p.faint,
                            fontSize = 10.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                LxPlayStage.RoundResult -> {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                            .background(p.surface2).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            if (!lastCorrect) "Tidak ada poin"
                            else if (lastScorerHost) "$host dapat 1 poin"
                            else "$teamLabel dapat 1 poin",
                            color = p.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            word.word,
                            color = p.text,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1.2).sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        Text(
                            "$host $hostScore · $teamLabel $playerScore",
                            color = p.muted,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    LxButton(
                        if (round >= 5) "Lihat hasil" else "Ronde berikutnya",
                        modifier = Modifier.fillMaxWidth(),
                    ) { nextRound() }
                    Text(
                        if (round >= 5) "5 ronde selesai."
                        else "Ronde ${round + 1} · ${if (guesser) "kamu memberi petunjuk" else "kamu menebak"}",
                        color = p.faint,
                        fontSize = 10.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                LxPlayStage.Result -> {
                    val winner = when {
                        hostScore == playerScore -> "Seri"
                        hostScore > playerScore -> "$host menang"
                        else -> "$teamLabel menang"
                    }
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                            .background(p.surface2).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            winner,
                            color = p.text,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp,
                        )
                        Text("5 ronde selesai", color = p.muted, fontSize = 11.sp)
                        Row(
                            Modifier.fillMaxWidth().padding(top = 18.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            LxPlayFinalScore(host, hostScore)
                            LxPlayFinalScore(teamLabel, playerScore)
                        }
                    }
                    LxButton("Main lagi", modifier = Modifier.fillMaxWidth()) { resetMatch() }
                    LxPlayLink("Kembali ke chat", onDismiss)
                }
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
    host: String,
    hostUsername: String?,
    hostAvatar: String?,
    isGroup: Boolean,
    extraPlayers: List<Pair<String, String?>>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LxPlayPersonRow(host, "Pembuat room", hostUsername, hostAvatar)
        if (isGroup) {
            extraPlayers.forEach { (name, avatar) ->
                LxPlayPersonRow(name, "Anggota", null, avatar)
            }
        }
        LxPlayPersonRow("Kamu", "Kamu", null, null)
    }
}

@Composable
private fun LxPlayPersonRow(
    name: String,
    subtitle: String,
    username: String?,
    avatar: String?,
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
        Icon(
            vectorResource(Res.drawable.check),
            contentDescription = null,
            tint = p.muted,
            modifier = Modifier.size(15.dp),
        )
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
    guesser: Boolean,
    host: String,
    teamLabel: String,
    hostScore: Int,
    playerScore: Int,
    timeLeft: Int,
    isGroup: Boolean,
) {
    val p = LocalLxPalette.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (guesser) {
                    if (isGroup) "Kamu & tim menebak" else "Kamu menebak"
                } else {
                    "Kamu memberi petunjuk"
                },
                color = p.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text("$host $hostScore · $teamLabel $playerScore", color = p.muted, fontSize = 10.5.sp)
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
private fun LxPlayGuessCard(host: String, clue: String) {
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
        Text(
            "Petunjuk dari $host",
            color = p.muted,
            fontSize = 10.5.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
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
private fun LxPlaySecretCard(word: LxPlayWord) {
    val p = LocalLxPalette.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface)
            .padding(horizontal = 16.dp, vertical = 15.dp),
    ) {
        Text("KATA RAHASIA", color = p.faint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text(
            word.word,
            color = p.text,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.1).sp,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            "Jangan sebut ${word.forbidden.joinToString(", ")}",
            color = p.muted,
            fontSize = 11.5.sp,
            modifier = Modifier.padding(top = 5.dp),
        )
    }
}

@Composable
private fun LxPlayInput(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    val p = LocalLxPalette.current
    Row(
        Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(15.dp)).background(p.fill)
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
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(p.accent)
                .clickable(onClick = onSend),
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
private fun LxPlayFinalScore(name: String, score: Int) {
    val p = LocalLxPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(name, color = p.muted, fontSize = 11.sp)
        Text("$score", color = p.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
    }
}
