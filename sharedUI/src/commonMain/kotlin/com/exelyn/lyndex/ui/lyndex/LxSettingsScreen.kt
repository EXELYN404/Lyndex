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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.AppThemeMode
import com.exelyn.lyndex.domain.model.credentialsToAccount
import com.exelyn.lyndex.domain.service.update.AppRelease
import com.exelyn.lyndex.domain.service.update.isNewerThan
import com.exelyn.lyndex.domain.service.utils.Resource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.chevron_right
import lyndex.app.generated.resources.code
import lyndex.app.generated.resources.download
import lyndex.app.generated.resources.globe
import lyndex.app.generated.resources.license
import lyndex.app.generated.resources.notifications
import lyndex.app.generated.resources.theme
import lyndex.app.generated.resources.user_group
import lyndex.app.generated.resources.version_name

@Composable
fun LxSettingsScreen(
    appComponent: AppComponent,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit,
) {
    val p = LocalLxPalette.current
    val prefs = appComponent.preferences
    val isDark = LocalLxIsDark.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var available by remember { mutableStateOf<List<Pair<String, Account>>>(emptyList()) }
    var me by remember {
        mutableStateOf<Account?>(appComponent.authService.getCurrentSession()?.let { credentialsToAccount(it) })
    }
    val currentVersion = stringResource(Res.string.version_name)
    var latestRelease by remember { mutableStateOf<AppRelease?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var installingUpdate by remember { mutableStateOf(false) }
    var installProgress by remember { mutableStateOf(0f) }
    var updateError by remember { mutableStateOf<String?>(null) }
    val updateAvailable = latestRelease?.tag?.isNewerThan(currentVersion) == true

    suspend fun checkForUpdate() {
        checkingUpdate = true
        updateError = null
        try {
            latestRelease = appComponent.updateService.latestRelease()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            updateError = error.message ?: "Could not check for updates"
        } finally {
            checkingUpdate = false
        }
    }

    fun installUpdate(release: AppRelease) {
        val apkUrl = release.apkUrl
        if (apkUrl == null) {
            updateError = "This release has no APK asset"
            return
        }
        if (installingUpdate) return
        installingUpdate = true
        installProgress = 0f
        updateError = null
        scope.launch {
            val result = appComponent.platform.installUpdate(
                url = apkUrl,
                fileName = "lyndex-${release.tag.removePrefix("v")}.apk",
            ) { installProgress = it }
            result.onFailure { updateError = it.message ?: "Could not install the update" }
            installingUpdate = false
        }
    }

    LaunchedEffect(Unit) {
        val storage = appComponent.authService.getAvailableSessions()
        available = storage.sessions
            .filterKeys { it != storage.activeKey }
            .map { (key, credentials) -> key to credentialsToAccount(credentials) }
        appComponent.accountService.getOwnAccount().collect {
            if (it is Resource.Success) me = it.data
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(p.bg),
        contentPadding = PaddingValues(bottom = 102.dp),
    ) {
        item { LxTopBar(title = "Settings", onBack = onBack) }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.fill)
                        .clickable(onClick = onOpenProfile)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LxAvatar(me, size = 48.dp)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                me?.displayname ?: me?.username ?: "Lyndex account",
                                color = p.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            LxVerifiedBadge(me?.username, 12.dp, Modifier.padding(start = 3.dp))
                        }
                        Text("@${me?.username.orEmpty()}", color = p.muted, fontSize = 11.5.sp)
                    }
                    Icon(
                        vectorResource(Res.drawable.chevron_right),
                        contentDescription = null,
                        tint = p.faint,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        item { LxGroupTitle("Preferences") }
        item {
            LxGroup(Modifier.padding(horizontal = 16.dp)) {
                LxNavRow(Res.drawable.theme, "Theme", if (isDark) "Dark" else "Light", {
                    prefs.appThemeMode = if (isDark) AppThemeMode.LIGHT else AppThemeMode.DARK
                })
            }
        }
        item { LxGroupTitle("Updates") }
        item {
            LxGroup(Modifier.padding(horizontal = 16.dp)) {
                LxNavRow(
                    Res.drawable.download,
                    "Update app",
                    when {
                        installingUpdate -> "Installing ${(installProgress * 100).toInt()}%"
                        checkingUpdate -> "Checking…"
                        updateError != null -> "Tap to retry"
                        updateAvailable -> "${latestRelease?.tag} — Install"
                        latestRelease != null -> "Up to date — check again"
                        else -> "Check for updates"
                    },
                ) {
                    val release = latestRelease
                    if (updateAvailable && release != null) {
                        installUpdate(release)
                    } else if (!checkingUpdate && !installingUpdate) {
                        scope.launch { checkForUpdate() }
                    }
                }
                if (installingUpdate) {
                    Text(
                        "Downloading the signed APK inside Lyndex. The system installer opens when it is ready.",
                        color = p.muted,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                if (updateError != null) {
                    Text(
                        updateError ?: "",
                        color = p.danger,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
        }
        item { LxGroupTitle("Account") }
        item {
            LxGroup(Modifier.padding(horizontal = 16.dp)) {
                LxNavRow(Res.drawable.user_group, "Edit profile", "", onEditProfile)
                LxDivider()
                LxNavRow(Res.drawable.notifications, "Notifications", "", onOpenNotifications)
                LxDivider()
                LxNavRow(Res.drawable.notifications, "System notifications", "Android") {
                    appComponent.platform.openAppSettings()
                }
            }
        }
        if (available.isNotEmpty()) {
            item { LxGroupTitle("Switch account") }
            item {
                LxGroup(Modifier.padding(horizontal = 16.dp)) {
                    available.forEachIndexed { index, (key, account) ->
                        if (index > 0) LxDivider()
                        LxNavRow(
                            Res.drawable.user_group,
                            account.displayname ?: account.username,
                            "@${account.username}",
                        ) {
                            scope.launch { appComponent.authService.openSessionIfExist(key) }
                        }
                    }
                }
            }
        }
        item { LxGroupTitle("About") }
        item {
            LxGroup(Modifier.padding(horizontal = 16.dp)) {
                LxNavRow(Res.drawable.code, "About Lyndex", "v$currentVersion", onOpenAbout)
                LxDivider()
                LxNavRow(Res.drawable.globe, "Source code", "GitHub") {
                    uriHandler.openUri("https://github.com/EXELYN404/Lyndex")
                }
                LxDivider()
                LxNavRow(Res.drawable.license, "License", "GPLv3") {
                    uriHandler.openUri("https://www.gnu.org/licenses/gpl-3.0.html")
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LxButton("Log out", primary = false, onClick = onLogout)
                Spacer(Modifier.height(18.dp))
                Text(
                    "Lyndex $currentVersion · Exelyn Research · GPLv3\nNo ads, no tracking.",
                    color = p.faint,
                    fontSize = 10.5.sp,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun LxGroupTitle(text: String) {
    Text(
        text.uppercase(),
        color = LocalLxPalette.current.faint,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 6.dp),
    )
}
