package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.service.utils.Resource
import kotlinx.coroutines.launch
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.arrow_left
import lyndex.app.generated.resources.check
import org.jetbrains.compose.resources.vectorResource

@Composable
fun LxNewGroupScreen(
    appComponent: AppComponent,
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
    onOpenAccount: (String, String) -> Unit,
) {
    val p = LocalLxPalette.current
    val scope = rememberCoroutineScope()
    var candidates by remember { mutableStateOf<List<Account>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var title by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        appComponent.directMessagesService.getGroupCandidates().collect {
            when (it) {
                is Resource.Success -> candidates = it.data
                is Resource.Error -> error = it.message
                is Resource.Loading -> Unit
            }
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().background(p.bg)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LxIconButton(Res.drawable.arrow_left, "Back", onBack)
            Text("New group", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        LxDivider()
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(p.fill),
                contentAlignment = Alignment.Center,
            ) {
                Text("👥", fontSize = 20.sp)
            }
            Column(Modifier.weight(1f)) {
                BasicTextField(
                    value = title,
                    onValueChange = { title = it.take(50) },
                    singleLine = true,
                    textStyle = TextStyle(color = p.text, fontSize = 14.sp),
                    cursorBrush = SolidColor(p.accent),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (title.isEmpty()) {
                            Text("Group name", color = p.faint, fontSize = 14.sp)
                        }
                        inner()
                    },
                )
                Text(
                    if (selected.isEmpty()) "Choose mutual followers" else "${selected.size} selected",
                    color = p.muted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        LxDivider()
        if (loading) {
            LxLoading()
        } else if (candidates.isEmpty()) {
            LxCenteredMessage("Follow people who follow you back to start a group.")
        } else {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                items(candidates, key = { it.id }) { account ->
                    val checked = account.id in selected
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable {
                                selected = if (checked) selected - account.id else selected + account.id
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.clip(CircleShape).clickable {
                                onOpenAccount(account.id, account.username)
                            }
                        ) {
                            LxAvatar(account, size = 42.dp)
                        }
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    account.displayname ?: account.username,
                                    color = p.text,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                LxVerifiedBadge(account.username, 11.dp, Modifier.padding(start = 3.dp))
                            }
                            Text(
                                "@${account.username}",
                                color = p.muted,
                                fontSize = 11.5.sp,
                            )
                        }
                        Box(
                            Modifier.size(23.dp).clip(CircleShape)
                                .background(if (checked) p.accent else p.bg)
                                .border(1.5.dp, if (checked) p.accent else p.faint, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (checked) {
                                Icon(
                                    vectorResource(Res.drawable.check),
                                    contentDescription = null,
                                    tint = p.accentContrast,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        error?.let {
            Text(it, color = p.danger, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 18.dp))
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            LxButton(
                if (busy) "Creating…" else "Create group",
                primary = true,
                enabled = !busy && title.isNotBlank() && selected.size >= 2,
                onClick = {
                    if (busy) return@LxButton
                    busy = true
                    error = null
                    scope.launch {
                        appComponent.directMessagesService
                            .createGroupConversation(title.trim(), selected.toList())
                            .collect { result ->
                                when (result) {
                                    is Resource.Success -> onCreated(result.data.id)
                                    is Resource.Error -> error = result.message
                                    is Resource.Loading -> Unit
                                }
                            }
                        busy = false
                    }
                },
            )
        }
    }
}
