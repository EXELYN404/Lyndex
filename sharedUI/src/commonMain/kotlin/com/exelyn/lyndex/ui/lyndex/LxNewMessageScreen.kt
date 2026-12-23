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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.service.utils.Resource
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.search

@Composable
fun LxNewMessageScreen(
    appComponent: AppComponent,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenAccount: (String, String) -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var accounts by remember { mutableStateOf<List<Account>>(emptyList()) }
    var busyId by remember { mutableStateOf<String?>(null) }
    val myId = appComponent.authService.getCurrentSession()?.accountId

    LaunchedEffect(query) {
        val term = query.trim()
        if (term.length < 2) {
            accounts = emptyList()
            return@LaunchedEffect
        }
        delay(280)
        appComponent.exploreService.search(term, limit = 20, includePosts = false).collect { result ->
            if (result is Resource.Success) accounts = result.data.accounts.filter { it.id != myId }
        }
    }

    Column(Modifier.fillMaxSize().background(p.bg)) {
        LxTopBar(title = "New message", onBack = onBack)
        LxField(
            icon = Res.drawable.search,
            placeholder = "Search people",
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        if (query.trim().length < 2) {
            LxCenteredMessage("Type at least two characters to find someone.")
        } else if (accounts.isEmpty()) {
            LxCenteredMessage("No people found.")
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(accounts, key = { it.id }) { account ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(enabled = busyId == null) {
                                if (busyId == null) {
                                    busyId = account.id
                                    scope.launch {
                                        when (val result = appComponent.directMessagesService
                                            .startConversation(listOf(account.id)).last()) {
                                            is Resource.Success -> onOpenChat(result.data.id)
                                            is Resource.Error -> toast(result.message.orEmpty())
                                            is Resource.Loading -> Unit
                                        }
                                        busyId = null
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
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
                                    fontWeight = FontWeight.Bold,
                                )
                                LxVerifiedBadge(account.username, 11.dp, Modifier.padding(start = 3.dp))
                            }
                            Text("@${account.username}", color = p.muted, fontSize = 11.5.sp)
                        }
                        if (busyId == account.id) {
                            Text("Opening…", color = p.faint, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }
}
