package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Visibility
import com.exelyn.lyndex.domain.model.request.NewPostRequest
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.Sfx
import com.exelyn.lyndex.utils.playSfx
import com.exelyn.lyndex.utils.getPlatformUriObject
import com.exelyn.lyndex.utils.toKmpUri
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.add_circle
import lyndex.app.generated.resources.close
import lyndex.app.generated.resources.images
import lyndex.app.generated.resources.photo

@Composable
fun LxCreateScreen(
    appComponent: AppComponent,
    onClose: () -> Unit,
    onPublished: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<List<PlatformFile>>(emptyList()) }
    var mediaIndex by remember { mutableIntStateOf(0) }
    var caption by remember { mutableStateOf("") }
    var alt by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf(Visibility.PUBLIC) }
    var sensitive by remember { mutableStateOf(false) }
    var comments by remember { mutableStateOf(true) }
    var publishing by remember { mutableStateOf(false) }
    var mentionMatches by remember { mutableStateOf<List<Account>>(emptyList()) }

    LaunchedEffect(caption) {
        val query = activeMentionQuery(caption)
        if (query.isNullOrBlank()) {
            mentionMatches = emptyList()
            return@LaunchedEffect
        }
        delay(220)
        appComponent.exploreService.search(query, limit = 6, includePosts = false).collect { result ->
            if (result is Resource.Success) mentionMatches = result.data.accounts
        }
    }

    val picker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        mode = FileKitMode.Multiple(),
        onResult = { files ->
            selected = files.orEmpty().take(10)
            mediaIndex = 0
        },
    )

    fun publish() {
        if (publishing) return
        publishing = true
        scope.launch {
            val uploadedIds = mutableListOf<String>()
            selected.forEach { picked ->
                val result = appComponent.postEditorService.uploadMedia(picked.toKmpUri()).last()
                when (result) {
                    is Resource.Success -> uploadedIds.add(result.data.id)
                    is Resource.Error -> {
                        toast(result.message.orEmpty())
                        publishing = false
                        return@launch
                    }
                    is Resource.Loading -> Unit
                }
            }
            val result = appComponent.postEditorService.createPost(
                NewPostRequest(
                    note = caption.trim(),
                    mediaIds = uploadedIds,
                    sensitive = sensitive,
                    contentWarning = null,
                    visibility = audience,
                    placeId = null,
                    commentsDisabled = !comments,
                    categoryId = null,
                    mediaAltTexts = listOf(alt.trim()),
                )
            ).last()
            when (result) {
                is Resource.Success -> {
                    playSfx(Sfx.POST)
                    publishing = false
                    onPublished()
                }
                is Resource.Error -> {
                    playSfx(Sfx.ERROR)
                    toast(result.message.orEmpty())
                    publishing = false
                }
                is Resource.Loading -> Unit
            }
        }
    }

    Column(Modifier.fillMaxSize().background(p.bg).verticalScroll(rememberScrollState()).imePadding()) {
        LxTopBar(title = "New post", onBack = onClose, actions = {
            LxButton(
                if (publishing) "Publishing…" else "Publish",
                primary = true,
                enabled = !publishing && (caption.isNotBlank() || selected.isNotEmpty()),
                onClick = ::publish,
            )
        })
        Column(Modifier.padding(horizontal = 16.dp)) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF0A0A0A), Color(0xFF3A3A3C), Color(0xFFA1A1A6))))
                    .clickable { picker.launch() },
                contentAlignment = Alignment.Center,
            ) {
                val picked = selected.getOrNull(mediaIndex)
                if (picked != null) {
                    AsyncImage(
                        model = picked.toKmpUri().getPlatformUriObject(),
                        contentDescription = alt,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            vectorResource(Res.drawable.images),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(34.dp),
                        )
                        Text("Choose a photo", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    }
                }
                Text(
                    if (alt.isBlank()) "Cover photo" else alt.uppercase(),
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                        .clip(RoundedCornerShape(999.dp)).background(Color(0x8C000000))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                selected.forEachIndexed { index, file ->
                    Box(
                        Modifier.size(54.dp).clip(RoundedCornerShape(11.dp)).background(p.fill)
                            .clickable { mediaIndex = index },
                    ) {
                        AsyncImage(
                            model = file.toKmpUri().getPlatformUriObject(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (index == mediaIndex) {
                            Box(Modifier.fillMaxSize().background(Color(0x33000000)))
                        }
                        Box(
                            Modifier.align(Alignment.TopEnd).size(18.dp).clip(RoundedCornerShape(999.dp))
                                .background(Color(0xCC000000))
                                .clickable {
                                    selected = selected.filterIndexed { i, _ -> i != index }
                                    mediaIndex = mediaIndex.coerceAtMost((selected.size - 1).coerceAtLeast(0))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                vectorResource(Res.drawable.close),
                                contentDescription = "Remove photo",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
                if (selected.size < 10) {
                    Box(
                        Modifier.size(54.dp).clip(RoundedCornerShape(11.dp)).background(p.fill)
                            .clickable { picker.launch() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(vectorResource(Res.drawable.add_circle), contentDescription = "Add photos", tint = p.faint, modifier = Modifier.size(22.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.fill)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                if (mentionMatches.isNotEmpty()) {
                    LxMentionSuggestions(
                        accounts = mentionMatches,
                        onPick = { username ->
                            caption = applyMention(caption, username)
                            mentionMatches = emptyList()
                        },
                    )
                }
                Box(Modifier.fillMaxWidth().height(82.dp)) {
                    if (caption.isEmpty()) Text("Write a caption…", color = p.faint, fontSize = 14.sp)
                    BasicTextField(
                        value = caption,
                        onValueChange = { if (it.length <= 500) caption = it },
                        textStyle = TextStyle(color = p.text, fontSize = 14.sp),
                        cursorBrush = SolidColor(p.text),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                LxDivider()
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${caption.length} / 500", color = p.faint, fontSize = 11.5.sp)
                    Text("#hashtags", color = p.faint, fontSize = 11.5.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            LxField(Res.drawable.photo, "Describe this photo", alt, { alt = it })
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(p.fill).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    Visibility.PUBLIC to "Public",
                    Visibility.UNLISTED to "Unlisted",
                    Visibility.PRIVATE to "Followers",
                ).forEach { (value, label) ->
                    Box(
                        Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (audience == value) p.accent else Color.Transparent)
                            .clickable { audience = value },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            color = if (audience == value) p.accentContrast else p.muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            LxGroup {
                LxSettingRow("Mark as sensitive", "Blur media until tapped", sensitive) { sensitive = it }
                LxDivider()
                LxSettingRow("Allow comments", "Let people reply to this post", comments) { comments = it }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
