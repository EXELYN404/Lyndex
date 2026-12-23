package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attafitamim.krop.core.crop.AspectRatio
import com.attafitamim.krop.core.crop.CropResult
import com.attafitamim.krop.core.crop.CropState
import com.attafitamim.krop.core.crop.cropperStyle
import com.attafitamim.krop.core.crop.rememberImageCropper
import com.attafitamim.krop.core.images.ImageBitmapSrc
import com.attafitamim.krop.ui.CropperPreview
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.ui.composables.edit_profile.EditProfileViewModel
import coil3.compose.AsyncImage
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.util.toImageBitmap
import kotlinx.coroutines.launch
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
    val scope = rememberCoroutineScope()
    val avatarCropper = rememberImageCropper()
    val headerCropper = rememberImageCropper()
    val avatarPicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        mode = FileKitMode.Single,
    ) { file ->
        file ?: return@rememberFilePickerLauncher
        scope.launch {
            runCatching {
                val result = avatarCropper.crop { ImageBitmapSrc(file.toImageBitmap()) }
                if (result is CropResult.Success) {
                    viewModel.avatarState = viewModel.avatarState.copy(newImage = result.bitmap)
                }
            }.onFailure { toast(it.message ?: "Could not open that image") }
        }
    }
    val headerPicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        mode = FileKitMode.Single,
    ) { file ->
        file ?: return@rememberFilePickerLauncher
        scope.launch {
            runCatching {
                val result = headerCropper.crop { ImageBitmapSrc(file.toImageBitmap()) }
                if (result is CropResult.Success) {
                    viewModel.headerState = viewModel.headerState.copy(newImage = result.bitmap)
                }
            }.onFailure { toast(it.message ?: "Could not open that image") }
        }
    }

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

    Box(Modifier.fillMaxSize()) {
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
            Box(
                Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(20.dp))
                    .background(p.fill).clickable { headerPicker.launch() },
            ) {
                val newHeader = viewModel.headerState.newImage
                if (newHeader != null) {
                    Image(
                        bitmap = newHeader,
                        contentDescription = "New header",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (!account.headerUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = account.headerUrl,
                        contentDescription = "Header",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Text(
                    "Change header",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                        .clip(RoundedCornerShape(999.dp)).background(Color(0x99000000))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val newAvatar = viewModel.avatarState.newImage
                if (newAvatar != null) {
                    Image(
                        bitmap = newAvatar,
                        contentDescription = "New profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(78.dp).clip(androidx.compose.foundation.shape.CircleShape),
                    )
                } else {
                    LxAvatar(account, size = 78.dp)
                }
                Column {
                    LxButton("Change profile photo", primary = false, onClick = { avatarPicker.launch() })
                    Text("Square photos work best", color = p.faint, fontSize = 10.5.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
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
            Spacer(Modifier.height(24.dp))
        }
    }
    avatarCropper.cropState?.let { LxImageCropOverlay(it, AspectRatio(1, 1)) }
    headerCropper.cropState?.let { LxImageCropOverlay(it, AspectRatio(3, 1)) }
    }
}

@Composable
internal fun LxImageCropOverlay(state: CropState, aspect: AspectRatio) {
    val p = LocalLxPalette.current
    val style = cropperStyle(aspects = listOf(aspect))
    LaunchedEffect(state) {
        state.setInitialState(style)
        state.aspectLock = true
    }
    val transform = state.transform
    val scale = transform.scale.x.coerceIn(1f, 5f)
    fun setScale(value: Float) {
        val next = value.coerceIn(1f, 5f)
        state.transform = state.transform.copy(scale = Offset(next, next))
    }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            CropperPreview(state = state, modifier = Modifier.fillMaxSize())
        }
        Text(
            "Pinch to zoom, then drag to reposition",
            color = p.muted,
            fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp),
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "−",
                color = p.text,
                fontSize = 22.sp,
                modifier = Modifier.clip(RoundedCornerShape(10.dp))
                    .clickable { setScale(scale * 0.85f) }
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
            Slider(
                value = scale,
                onValueChange = { setScale(it) },
                valueRange = 1f..5f,
                colors = SliderDefaults.colors(
                    thumbColor = p.accent,
                    activeTrackColor = p.accent,
                ),
                modifier = Modifier.weight(1f),
            )
            Text(
                "+",
                color = p.text,
                fontSize = 22.sp,
                modifier = Modifier.clip(RoundedCornerShape(10.dp))
                    .clickable { setScale(scale * 1.15f) }
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
            Text(
                "Rotate",
                color = p.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(9.dp))
                    .clickable {
                        state.transform = state.transform.copy(
                            angleDeg = (state.transform.angleDeg + 90) % 360
                        )
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LxButton(
                "Cancel",
                primary = false,
                modifier = Modifier.weight(1f),
                onClick = { state.done(accept = false) },
            )
            LxButton(
                "Use photo",
                primary = true,
                modifier = Modifier.weight(1f),
                onClick = { state.done(accept = true) },
            )
        }
    }
}
