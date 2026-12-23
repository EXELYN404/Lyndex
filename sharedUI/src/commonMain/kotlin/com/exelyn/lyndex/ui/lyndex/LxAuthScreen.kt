package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.di.AppComponent
import kotlinx.coroutines.launch
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.lock
import lyndex.app.generated.resources.mail
import lyndex.app.generated.resources.user_group

@Composable
fun LxAuthScreen(appComponent: AppComponent) {
    val p = LocalLxPalette.current
    val scope = rememberCoroutineScope()
    var registering by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().background(p.bg)
            .verticalScroll(rememberScrollState()).imePadding()
            .padding(horizontal = 24.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LxLogo(78.dp, 23.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Lyndex",
            color = p.text,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.4).sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (registering) "Create your account and start sharing quiet, beautiful moments."
            else "A calmer way to share photos. Sign in to your Lyndex account.",
            color = p.muted,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        )
        Spacer(Modifier.height(24.dp))

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (registering) {
                LxField(Res.drawable.user_group, "Username", username, { username = it })
                if (username.isNotBlank() && !username.trim().removePrefix("@")
                        .lowercase().matches(Regex("^[a-z0-9_.]{3,30}$"))
                ) {
                    Text(
                        "Use 3-30 letters, numbers, dots, or underscores.",
                        color = p.danger,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                LxField(Res.drawable.user_group, "Display name", displayName, { displayName = it })
            }
            LxField(
                Res.drawable.mail,
                "Email",
                email,
                { email = it },
                keyboardType = KeyboardType.Email,
            )
            LxField(
                Res.drawable.lock,
                "Password",
                password,
                { password = it },
                keyboardType = KeyboardType.Password,
                password = true,
            )
            LxButton(
                text = if (loading) "Please wait…" else if (registering) "Create account" else "Log in",
                modifier = Modifier.fillMaxWidth(),
                enabled = !loading && email.isNotBlank() && password.isNotBlank() &&
                    (!registering || username.trim().removePrefix("@").lowercase()
                        .matches(Regex("^[a-z0-9_.]{3,30}$"))),
                onClick = {
                    if (loading) return@LxButton
                    loading = true
                    error = null
                    scope.launch {
                        val result = runCatching {
                            if (registering) {
                                appComponent.authService.register(
                                    email = email.trim(),
                                    password = password,
                                    username = username.trim().removePrefix("@").lowercase(),
                                    displayName = displayName.trim().ifBlank {
                                        username.trim().removePrefix("@")
                                    },
                                )
                            } else {
                                appComponent.authService.login(email.trim(), password)
                            }
                        }
                        result.onFailure {
                            error = it.message?.takeIf { msg -> msg.isNotBlank() } ?: "Authentication failed"
                        }
                        loading = false
                    }
                },
            )
            if (error != null) {
                Text(
                    error!!,
                    color = p.danger,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f).height(1.dp).background(p.stroke))
            Text(
                "or",
                color = p.faint,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Box(Modifier.weight(1f).height(1.dp).background(p.stroke))
        }
        Spacer(Modifier.height(16.dp))
        LxButton(
            text = if (registering) "I already have an account" else "Create new account",
            primary = false,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                registering = !registering
                error = null
            },
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(26.dp))
        Text(
            "One Lyndex account works everywhere you install Lyndex. Free software under the GNU GPLv3. No tracking, no ads.",
            color = p.faint,
            fontSize = 11.sp,
            lineHeight = 16.5.sp,
            textAlign = TextAlign.Center,
        )
    }
}
