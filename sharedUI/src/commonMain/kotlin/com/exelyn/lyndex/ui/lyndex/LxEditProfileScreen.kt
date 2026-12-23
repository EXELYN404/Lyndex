package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.ui.composables.edit_profile.EditProfileViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.website

@Composable
fun LxEditProfileScreen(
    appComponent: AppComponent,
    onBack: () -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val viewModel: EditProfileViewModel = metroViewModel(key = "edit-profile-viewmodel-key")
    var saveRequested by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.accountState) {
        val state = viewModel.accountState
        if (saveRequested && !state.isLoading && state.error.isEmpty() && state.account != null && !viewModel.isEdited) {
            saveRequested = false
            toast("Profile updated")
            onBack()
        }
    }
    LaunchedEffect(viewModel.accountState.error) {
        if (viewModel.accountState.error.isNotEmpty()) {
            saveRequested = false
            toast(viewModel.accountState.error)
        }
    }

    Column(Modifier.fillMaxSize().background(p.bg)) {
        LxTopBar(
            title = "Edit profile",
            onBack = onBack,
            actions = {
                LxButton(
                    text = if (viewModel.accountState.isLoading) "Saving…" else "Save",
                    primary = true,
                    enabled = viewModel.firstLoaded && viewModel.isEdited && !viewModel.accountState.isLoading,
                    onClick = {
                        if (!saveRequested) {
                            saveRequested = true
                            viewModel.save()
                        }
                    },
                )
            },
        )
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            val account = viewModel.accountState.account
            if (account == null) {
                LxLoading()
                return@Column
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Profile details",
                color = p.muted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(8.dp))
            LxGroup {
                Column(Modifier.padding(vertical = 10.dp)) {
                    Text("Display name", color = p.muted, fontSize = 11.5.sp)
                    Spacer(Modifier.height(6.dp))
                    LxField(
                        icon = null,
                        placeholder = "Your name",
                        value = viewModel.displayName.text,
                        onValueChange = { viewModel.displayName = TextFieldValue(it) },
                    )
                }
                LxDivider()
                Column(Modifier.padding(vertical = 10.dp)) {
                    Text("Bio", color = p.muted, fontSize = 11.5.sp)
                    Spacer(Modifier.height(6.dp))
                    LxField(
                        icon = null,
                        placeholder = "Tell people about you",
                        value = viewModel.note.text,
                        onValueChange = { viewModel.updateNote(TextFieldValue(it)) },
                        singleLine = false,
                        minHeight = 104.dp,
                    )
                }
                LxDivider()
                Column(Modifier.padding(vertical = 10.dp)) {
                    Text("Website", color = p.muted, fontSize = 11.5.sp)
                    Spacer(Modifier.height(6.dp))
                    LxField(
                        icon = Res.drawable.website,
                        placeholder = "your.site",
                        value = viewModel.website.text,
                        onValueChange = { viewModel.website = TextFieldValue(it) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LxGroup {
                LxSettingRow(
                    "Private profile",
                    "Approve new followers manually",
                    viewModel.privateProfile,
                ) { viewModel.privateProfile = it }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "Avatar and header uploads are not supported by the Lyndex backend yet.",
                color = p.faint,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
