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
import com.exelyn.lyndex.domain.model.AppAccentColor
import com.exelyn.lyndex.domain.model.AppTextSize
import com.exelyn.lyndex.domain.model.AppThemeMode
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.model.credentialsToAccount
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.blocked
import lyndex.app.generated.resources.chevron_right
import lyndex.app.generated.resources.code
import lyndex.app.generated.resources.download
import lyndex.app.generated.resources.font_size
import lyndex.app.generated.resources.globe
import lyndex.app.generated.resources.license
import lyndex.app.generated.resources.lock
import lyndex.app.generated.resources.muted
import lyndex.app.generated.resources.notifications
import lyndex.app.generated.resources.shield
import lyndex.app.generated.resources.theme
import lyndex.app.generated.resources.user_group
import lyndex.app.generated.resources.user_switch

@Composable
fun LxSettingsScreen(
    appComponent: AppComponent,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onLogout: () -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val prefs = appComponent.preferences
    val isDark = LocalLxIsDark.current
    val uriHandler = LocalUriHandler.current
    var me by remember { mutableStateOf<Account?>(null) }
    var focusMode by remember { mutableStateOf(false) }
    var privateAccount by remember { mutableStateOf(false) }
    var activityStatus by remember { mutableStateOf(true) }
    var hideSensitive by remember { mutableStateOf(prefs.hideSensitiveContent) }
    var blurMedia by remember { mutableStateOf(prefs.blurSensitiveContent) }
    var autoplay by remember { mutableStateOf(prefs.autoplayVideo) }

    LaunchedEffect(Unit) {
        appComponent.accountService.getOwnAccount().collect {
            if (it is Resource.Success) me = it.data
        }
    }
    if (me == null) {
        appComponent.authService.getCurrentSession()?.let { me = credentialsToAccount(it) }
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
                        Text(
                            me?.displayname ?: me?.username ?: "Lyndex account",
                            color = p.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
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
                LxDivider()
                LxNavRow(Res.drawable.theme, "Accent color", "Monochrome", {
                    prefs.accentColor = AppAccentColor.LYNDEX.name
                    prefs.useDynamicColors = false
                    toast("Monochrome")
                })
                LxDivider()
                LxNavRow(
                    Res.drawable.font_size,
                    "Text size",
                    when (prefs.appTextSize) {
                        AppTextSize.SMALL -> "Small"
                        AppTextSize.LARGE -> "Large"
                        AppTextSize.EXTRA_LARGE -> "Extra large"
                        else -> "Normal"
                    },
                    {
                        prefs.appTextSize = when (prefs.appTextSize) {
                            AppTextSize.SMALL -> AppTextSize.NORMAL
                            AppTextSize.NORMAL -> AppTextSize.LARGE
                            AppTextSize.LARGE -> AppTextSize.EXTRA_LARGE
                            else -> AppTextSize.SMALL
                        }
                    },
                )
            }
        }
        item { LxGroupTitle("Content") }
        item {
            LxGroup(Modifier.padding(horizontal = 16.dp)) {
                LxSettingRow("Hide sensitive content", "Keep NSFW media behind a tap", hideSensitive) {
                    hideSensitive = it
                    prefs.hideSensitiveContent = it
                }
                LxDivider()
                LxSettingRow("Focus mode", "Hide likes and actions in the feed", focusMode) { focusMode = it }
                LxDivider()
                LxSettingRow("Blur media", "Blur photos until tapped", blurMedia) {
                    blurMedia = it
                    prefs.blurSensitiveContent = it
                }
                LxDivider()
                LxSettingRow("Autoplay videos", "Play videos as they scroll into view", autoplay) {
                    autoplay = it
                    prefs.autoplayVideo = it
                }
            }
        }
        item { LxGroupTitle("Account") }
        item {
            LxGroup(Modifier.padding(horizontal = 16.dp)) {
                LxNavRow(Res.drawable.user_group, "Edit profile", "") { toast("Edit profile") }
                LxDivider()
                LxNavRow(Res.drawable.notifications, "Notifications", "", onOpenNotifications)
                LxDivider()
                LxNavRow(Res.drawable.blocked, "Blocked profiles", "") { toast("Blocked profiles") }
                LxDivider()
                LxNavRow(Res.drawable.muted, "Muted profiles", "") { toast("Muted profiles") }
            }
        }
        item { LxGroupTitle("Privacy") }
        item {
            LxGroup(Modifier.padding(horizontal = 16.dp)) {
                LxSettingRow("Private account", "Approve new followers manually", privateAccount) { privateAccount = it }
                LxDivider()
                LxSettingRow("Activity status", "Show when you are online", activityStatus) { activityStatus = it }
            }
        }
        item { LxGroupTitle("Storage") }
        item {
            LxGroup(Modifier.padding(horizontal = 16.dp)) {
                LxNavRow(Res.drawable.download, "Storage & cache", "248 MB") { toast("Cache cleared") }
                LxDivider()
                LxNavRow(Res.drawable.user_switch, "Switch account", "@${me?.username.orEmpty()}") {
                    toast("Accounts")
                }
            }
        }
        item { LxGroupTitle("About") }
        item {
            LxGroup(Modifier.padding(horizontal = 16.dp)) {
                LxNavRow(Res.drawable.code, "About Lyndex", "0.1.0", onOpenAbout)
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
                    "Lyndex 0.1.0 · Exelyn Research · GPLv3\nNo ads, no tracking.",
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
