package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Story
import com.exelyn.lyndex.domain.model.StoryGroup
import com.exelyn.lyndex.domain.service.utils.Resource
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.add
import lyndex.app.generated.resources.close

@Composable
fun LxStoriesRow(
    appComponent: AppComponent,
    me: Account?,
    onOpenAccount: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalLxPalette.current
    val toast = LocalLxToast.current
    val scope = rememberCoroutineScope()
    var groups by remember { mutableStateOf<List<StoryGroup>>(emptyList()) }
    var viewing by remember { mutableStateOf<StoryGroup?>(null) }
    var publishing by remember { mutableStateOf(false) }

    suspend fun refresh() {
        appComponent.storyService.getStories().collect { result ->
            if (result is Resource.Success) {
                groups = result.data.groupBy { it.author.id }
                    .map { (_, stories) -> StoryGroup(stories.first().author, stories) }
            }
        }
    }
    LaunchedEffect(Unit) { refresh() }

    val picker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        file ?: return@rememberFilePickerLauncher
        scope.launch {
            publishing = true
            try {
                appComponent.storyService.publishStory(
                    uri = appComponent.platform.toSafeUri(file),
                    caption = ""
                ).collect { result ->
                    when (result) {
                        is Resource.Success -> {
                            toast("Story published · visible for 24 hours")
                            refresh()
                        }
                        is Resource.Error -> toast(result.message.orEmpty())
                        is Resource.Loading -> Unit
                    }
                }
            } catch (error: Throwable) {
                toast(error.message ?: "Could not publish story")
            } finally {
                publishing = false
            }
        }
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(66.dp).clickable(enabled = !publishing) { picker.launch() },
            ) {
                Box(Modifier.size(62.dp)) {
                    Box(
                        Modifier.fillMaxSize().clip(CircleShape)
                            .background(p.surface3)
                            .border(1.dp, p.stroke, CircleShape)
                    ) {
                        LxAvatar(me, name = me?.username ?: "You", size = 62.dp)
                    }
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(21.dp).clip(CircleShape)
                            .background(p.accent).border(2.dp, p.bg, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            vectorResource(Res.drawable.add),
                            contentDescription = "Add story",
                            tint = p.accentContrast,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    if (publishing) "Uploading…" else "Your story",
                    color = p.muted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        items(groups, key = { it.author.id }) { group ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(66.dp).clickable { viewing = group },
            ) {
                Box(
                    Modifier.size(62.dp).clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (group.allSeen) listOf(p.surface3, p.surface3)
                                else listOf(p.accent, p.accent.copy(alpha = 0.42f))
                            )
                        ).padding(2.5.dp),
                ) {
                    Box(Modifier.fillMaxSize().clip(CircleShape).background(p.bg).padding(2.dp)) {
                        LxAvatar(group.author, size = 52.dp)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    group.author.username,
                    color = if (group.allSeen) p.muted else p.text,
                    fontSize = 10.sp,
                    fontWeight = if (group.allSeen) FontWeight.Medium else FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    viewing?.let { group ->
        Dialog(
            onDismissRequest = {
                viewing = null
                scope.launch { refresh() }
            },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        ) {
            LxStoryViewer(
                appComponent = appComponent,
                group = group,
                onDismiss = {
                    viewing = null
                    scope.launch { refresh() }
                },
                onOpenAccount = onOpenAccount,
            )
        }
    }
}

@Composable
private fun LxStoryViewer(
    appComponent: AppComponent,
    group: StoryGroup,
    onDismiss: () -> Unit,
    onOpenAccount: (String, String) -> Unit,
) {
    val p = LocalLxPalette.current
    var index by remember(group) { mutableIntStateOf(0) }
    val story = group.stories.getOrNull(index) ?: return
    LaunchedEffect(group, index) {
        appComponent.storyService.markViewed(story.id).collect {}
        delay(if (story.mediaType == "video") 15_000 else 6_000)
        if (index < group.stories.lastIndex) index++ else onDismiss()
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AsyncImage(
            model = story.mediaUrl,
            contentDescription = story.caption.ifBlank { "Story" },
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                group.stories.forEachIndexed { i, _ ->
                    Box(
                        Modifier.weight(1f).height(2.5.dp).clip(CircleShape)
                            .background(if (i <= index) Color.White else Color.White.copy(alpha = 0.3f))
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.clip(CircleShape).clickable {
                        onDismiss()
                        onOpenAccount(group.author.id, group.author.username)
                    }
                ) {
                    LxAvatar(group.author, size = 32.dp)
                }
                Spacer(Modifier.width(9.dp))
                Column(
                    Modifier.weight(1f).clickable {
                        onDismiss()
                        onOpenAccount(group.author.id, group.author.username)
                    },
                ) {
                    Text(
                        group.author.displayname ?: group.author.username,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        relativeTime(story.createdAt),
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 10.sp,
                    )
                }
                LxIconButton(Res.drawable.close, "Close story", onDismiss, tint = Color.White)
            }
        }
        if (story.caption.isNotBlank()) {
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))))
                    .padding(horizontal = 22.dp, vertical = 30.dp)
            ) {
                Text(story.caption, color = Color.White, fontSize = 14.sp)
            }
        }
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxSize().clickable {
                if (index > 0) index-- else onDismiss()
            })
            Box(Modifier.weight(1f).fillMaxSize().clickable {
                if (index < group.stories.lastIndex) index++ else onDismiss()
            })
        }
        Box(
            Modifier.align(Alignment.BottomEnd).padding(18.dp)
                .clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text("${story.viewCount} views", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
        }
    }
}
