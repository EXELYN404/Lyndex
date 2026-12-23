package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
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
import com.exelyn.lyndex.domain.model.Chat
import com.exelyn.lyndex.domain.service.utils.Resource
import kotlinx.coroutines.launch
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.arrow_left

@Composable
fun LxGroupInfoScreen(
    appComponent: AppComponent,
    conversationId: String,
    onBack: () -> Unit,
    onOpenAccount: (String, String) -> Unit,
) {
    val p = LocalLxPalette.current
    val scope = rememberCoroutineScope()
    var chat by remember { mutableStateOf<Chat?>(null) }
    var title by remember { mutableStateOf("") }
    var candidates by remember { mutableStateOf<List<Account>>(emptyList()) }
    var showAdd by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        appComponent.directMessagesService.getChatMessages(conversationId).collect {
            if (it is Resource.Success) {
                chat = it.data
                if (title.isBlank()) title = it.data.name
            }
        }
    }

    LaunchedEffect(conversationId) {
        load()
        appComponent.directMessagesService.getGroupCandidates().collect {
            if (it is Resource.Success) candidates = it.data
        }
    }

    val current = chat
    val myId = appComponent.authService.getCurrentSession()?.accountId
    val canManage = current?.currentUserRole in listOf("owner", "admin")

    Column(Modifier.fillMaxSize().background(p.bg)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LxIconButton(Res.drawable.arrow_left, "Back", onBack)
            Text("Group info", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        LxDivider()
        if (current == null) {
            LxLoading()
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(76.dp).clip(CircleShape).background(p.fill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("👥", fontSize = 30.sp)
                    }
                    if (canManage) {
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it.take(50) },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = p.text,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            cursorBrush = SolidColor(p.accent),
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    } else {
                        Text(
                            current.name,
                            color = p.text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                    Text(
                        "Group · ${current.memberCount} members",
                        color = p.muted,
                        fontSize = 11.5.sp,
                    )
                    if (canManage && title.trim() != current.name) {
                        LxButton(
                            "Save name",
                            primary = true,
                            enabled = !busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    appComponent.directMessagesService
                                        .updateGroup(conversationId, title.trim(), null)
                                        .collect { result ->
                                            if (result is Resource.Error) error = result.message
                                        }
                                    load()
                                    busy = false
                                }
                            },
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
                LxDivider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Members",
                        color = p.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (canManage) {
                        Text(
                            if (showAdd) "Cancel" else "Add",
                            color = p.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                showAdd = !showAdd
                                selected = emptySet()
                            },
                        )
                    }
                }
            }
            if (showAdd) {
                val memberIds = current.accounts.map { it.id }.toSet()
                val available = candidates.filter { it.id !in memberIds }
                if (available.isEmpty()) {
                    item { LxCenteredMessage("No mutual followers left to add.") }
                } else {
                    items(available, key = { "c-${it.id}" }) { account ->
                        val checked = account.id in selected
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - account.id else selected + account.id
                                }
                                .padding(horizontal = 18.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LxAvatar(account, size = 34.dp)
                            Text(
                                account.displayname ?: account.username,
                                color = p.text,
                                fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (checked) "Selected" else "Add",
                                color = if (checked) p.accent else p.muted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
                            LxButton(
                                "Add ${selected.size}",
                                primary = true,
                                enabled = selected.isNotEmpty() && !busy,
                                onClick = {
                                    busy = true
                                    scope.launch {
                                        appComponent.directMessagesService
                                            .addGroupMembers(conversationId, selected.toList())
                                            .collect { result ->
                                                if (result is Resource.Error) error = result.message
                                            }
                                        showAdd = false
                                        selected = emptySet()
                                        load()
                                        busy = false
                                    }
                                },
                            )
                        }
                    }
                }
            }
            items(current.accounts, key = { "m-${it.id}" }) { account ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { onOpenAccount(account.id, account.username) }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    LxAvatar(account, size = 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            account.displayname ?: account.username,
                            color = p.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text("@${account.username}", color = p.muted, fontSize = 11.sp)
                    }
                    if (canManage && account.id != myId) {
                        Text(
                            "Remove",
                            color = p.danger,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable {
                                scope.launch {
                                    appComponent.directMessagesService
                                        .removeGroupMember(conversationId, account.id)
                                        .collect { result ->
                                            if (result is Resource.Error) error = result.message
                                        }
                                    load()
                                }
                            },
                        )
                    }
                }
            }
            item {
                Box(Modifier.padding(vertical = 8.dp)) { LxDivider() }
                Text(
                    "Leave group",
                    color = p.danger,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().clickable {
                        scope.launch {
                            appComponent.directMessagesService.leaveGroup(conversationId)
                                .collect { result ->
                                    if (result is Resource.Success) onBack()
                                    if (result is Resource.Error) error = result.message
                                }
                        }
                    }.padding(horizontal = 18.dp, vertical = 14.dp),
                )
            }
            error?.let {
                item {
                    Text(
                        it,
                        color = p.danger,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
