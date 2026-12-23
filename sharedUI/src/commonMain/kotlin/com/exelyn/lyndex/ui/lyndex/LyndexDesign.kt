package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Post
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.time.Clock
import kotlin.time.Instant
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.arrow_left
import lyndex.app.generated.resources.chevron_right
import lyndex.app.generated.resources.bookmark
import lyndex.app.generated.resources.heart_filled
import lyndex.app.generated.resources.lyndex_icon_dark

/** Monochrome palette shared by every Lyndex screen. */
data class LxPalette(
    val bg: Color,
    val bg2: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    val accent: Color,
    val accentContrast: Color,
    val danger: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val fill: Color,
    val stroke: Color,
)

val LxDark = LxPalette(
    bg = Color(0xFF000000),
    bg2 = Color(0xFF0A0A0B),
    text = Color(0xFFF5F5F7),
    muted = Color(0xFFA1A1A6),
    faint = Color(0xFF6E6E73),
    accent = Color(0xFFF5F5F7),
    accentContrast = Color(0xFF0A0A0A),
    danger = Color(0xFFFF453A),
    surface = Color(0xFF141416),
    surface2 = Color(0xFF1C1C1E),
    surface3 = Color(0xFF2C2C2E),
    fill = Color(0xFF232326),
    stroke = Color(0x24FFFFFF),
)

val LxLight = LxPalette(
    bg = Color(0xFFF2F2F4),
    bg2 = Color(0xFFFFFFFF),
    text = Color(0xFF0A0A0A),
    muted = Color(0xFF5C5C60),
    faint = Color(0xFF8E8E93),
    accent = Color(0xFF0A0A0A),
    accentContrast = Color(0xFFFFFFFF),
    danger = Color(0xFFD70015),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF2F2F4),
    surface3 = Color(0xFFE5E5EA),
    fill = Color(0xFFE6E6EA),
    stroke = Color(0x1A000000),
)

val LocalLxPalette = staticCompositionLocalOf { LxDark }
val LocalLxToast = staticCompositionLocalOf<(String) -> Unit> { {} }
val LocalLxIsDark = staticCompositionLocalOf { true }

@Composable
fun ProvideLxPalette(content: @Composable () -> Unit) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    CompositionLocalProvider(
        LocalLxPalette provides if (isDark) LxDark else LxLight,
        LocalLxIsDark provides isDark,
        content = content,
    )
}

@Composable
fun LxLogo(size: Dp = 30.dp, radius: Dp = 9.dp) {
    androidx.compose.foundation.Image(
        painter = painterResource(Res.drawable.lyndex_icon_dark),
        contentDescription = "Lyndex",
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(RoundedCornerShape(radius)),
    )
}

@Composable
fun LxTopBar(
    title: String? = null,
    brand: Boolean = false,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val p = LocalLxPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (onBack != null) {
            LxIconButton(Res.drawable.arrow_left, "Back", onBack)
        }
        if (brand) {
            LxLogo(30.dp, 9.dp)
            Text(
                "Lyndex",
                color = p.text,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
            )
        } else if (title != null) {
            Text(
                title,
                color = p.text,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        if (brand) Spacer(Modifier.weight(1f))
        actions()
    }
}

@Composable
fun LxIconButton(
    icon: DrawableResource,
    contentDescription: String?,
    onClick: () -> Unit,
    tint: Color = LocalLxPalette.current.text,
    size: Dp = 20.dp,
) {
    Box(
        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = vectorResource(icon),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

@Composable
fun LxAvatar(
    account: Account? = null,
    name: String? = null,
    url: String? = null,
    size: Dp = 38.dp,
    border: Dp = 0.dp,
) {
    val p = LocalLxPalette.current
    val label = name ?: account?.displayname ?: account?.username ?: ""
    val avatarUrl = url ?: account?.avatar
    val seed = account?.username ?: label
    val initials = label.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        .take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "?" }
    val palette = listOf(
        Color(0xFFD1D1D6) to Color(0xFF3A3A3C),
        Color(0xFFF5F5F7) to Color(0xFF6E6E73),
        Color(0xFFA1A1A6) to Color(0xFF1C1C1E),
        Color(0xFFE5E5EA) to Color(0xFF48484A),
        Color(0xFFC7C7CC) to Color(0xFF2C2C2E),
        Color(0xFFFFFFFF) to Color(0xFF8E8E93),
    )
    val hash = seed.fold(0) { acc, c -> (acc * 31 + c.code) and 0x7FFFFFFF }
    val colors = palette[hash % palette.size]
    Box(
        modifier = Modifier.size(size).clip(CircleShape)
            .then(if (border > 0.dp) Modifier.border(border, p.bg, CircleShape) else Modifier)
            .background(Brush.linearGradient(listOf(colors.first, colors.second))),
        contentAlignment = Alignment.Center,
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                initials,
                color = Color.White,
                fontSize = (size.value * 0.34f).sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun LxButton(
    text: String,
    primary: Boolean = true,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val p = LocalLxPalette.current
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .clip(RoundedCornerShape(15.dp))
            .background(if (primary) p.accent else p.fill)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (primary) p.accentContrast else p.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun LxChip(text: String, active: Boolean = false, onClick: () -> Unit = {}) {
    val p = LocalLxPalette.current
    Box(
        modifier = Modifier.clip(RoundedCornerShape(999.dp))
            .background(if (active) p.accent else p.fill)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text,
            color = if (active) p.accentContrast else p.text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun LxToggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalLxPalette.current
    Box(
        modifier = Modifier.width(46.dp).height(27.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (checked) p.accent else p.surface3)
            .clickable { onChange(!checked) }
            .padding(2.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier.size(23.dp).clip(CircleShape)
                .background(if (checked) p.accentContrast else p.muted),
        )
    }
}

@Composable
fun LxField(
    icon: DrawableResource?,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    singleLine: Boolean = true,
    minHeight: Dp = 48.dp,
) {
    val p = LocalLxPalette.current
    Row(
        modifier = modifier.fillMaxWidth().height(minHeight).clip(RoundedCornerShape(15.dp))
            .background(p.fill).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        if (icon != null) {
            Icon(
                vectorResource(icon),
                contentDescription = null,
                tint = p.faint,
                modifier = Modifier.size(17.dp),
            )
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, color = p.faint, fontSize = 14.sp, maxLines = 1)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(color = p.text, fontSize = 14.sp),
                cursorBrush = SolidColor(p.text),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun LxCard(
    modifier: Modifier = Modifier,
    corner: Dp = 26.dp,
    content: @Composable () -> Unit,
) {
    val p = LocalLxPalette.current
    Box(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(corner)).background(p.surface),
    ) { content() }
}

@Composable
fun LxGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    LxCard(modifier, corner = 20.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), content = content)
    }
}

@Composable
fun LxSectionTitle(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    val p = LocalLxPalette.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action,
                color = p.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(enabled = onAction != null) { onAction?.invoke() },
            )
        }
    }
}

@Composable
fun LxNavRow(
    icon: DrawableResource,
    label: String,
    value: String = "",
    onClick: (() -> Unit)? = null,
) {
    val p = LocalLxPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(p.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(vectorResource(icon), contentDescription = null, tint = p.text, modifier = Modifier.size(16.dp))
        }
        Text(label, color = p.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (value.isNotEmpty()) Text(value, color = p.muted, fontSize = 12.sp)
        Icon(
            vectorResource(Res.drawable.chevron_right),
            contentDescription = null,
            tint = p.faint,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
fun LxSettingRow(label: String, description: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalLxPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = p.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            if (!description.isNullOrBlank()) {
                Text(description, color = p.muted, fontSize = 11.5.sp)
            }
        }
        LxToggle(checked, onChange)
    }
}

@Composable
fun LxDivider() {
    val p = LocalLxPalette.current
    Box(Modifier.fillMaxWidth().height(1.dp).background(p.stroke))
}

@Composable
fun LxPostTile(
    post: Post,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLike: Boolean = false,
    showBookmark: Boolean = false,
) {
    val media = post.mediaAttachments.firstOrNull()
    var revealed by remember(post.id) { mutableStateOf(false) }
    Box(
        modifier.clip(RoundedCornerShape(7.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1C1C1E), Color(0xFF8E8E93))))
            .clickable(onClick = onClick),
    ) {
        if (media != null) {
            AsyncImage(
                model = media.previewUrl ?: media.url,
                contentDescription = media.description,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
                    .blur(if (post.sensitive && !revealed) 18.dp else 0.dp),
            )
        } else {
            Text(
                post.content.ifBlank { "Text post" }.take(90),
                color = Color.White,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxSize().padding(8.dp),
            )
        }
        if (showLike || showBookmark) {
            Icon(
                imageVector = vectorResource(
                    if (showLike) Res.drawable.heart_filled else Res.drawable.bookmark
                ),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(14.dp),
            )
        }
        if (post.sensitive && !revealed) {
            Box(
                Modifier.fillMaxSize().background(Color(0xD90A0A0A))
                    .clickable { revealed = true },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Sensitive",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun LxCenteredMessage(text: String, modifier: Modifier = Modifier) {
    val p = LocalLxPalette.current
    Box(modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        Text(text, color = p.muted, fontSize = 13.sp)
    }
}

@Composable
fun LxLoading(modifier: Modifier = Modifier) {
    val p = LocalLxPalette.current
    Box(modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = p.muted, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
    }
}

fun followButtonLabel(following: Boolean, followedBy: Boolean): String = when {
    following -> "Following"
    followedBy -> "Follow back"
    else -> "Follow"
}

fun outgoingStatusLabel(
    createdAt: String,
    deliveredAt: String?,
    readAt: String?,
    pending: Boolean = false,
    failed: Boolean = false,
): String = when {
    failed -> "Not sent · Tap to retry"
    pending -> "Sending..."
    readAt != null -> "Read"
    deliveredAt != null -> "Delivered"
    else -> {
        val age = relativeTime(createdAt)
        if (age.isBlank() || age == "now") "Sent just now" else "Sent $age ago"
    }
}

fun relativeTime(iso: String): String {
    if (iso.isBlank()) return ""
    return try {
        val then = Instant.parse(iso)
        val seconds = (Clock.System.now() - then).inWholeSeconds.coerceAtLeast(0)
        when {
            seconds < 60 -> "now"
            seconds < 3600 -> "${seconds / 60}m"
            seconds < 86400 -> "${seconds / 3600}h"
            seconds < 604800 -> "${seconds / 86400}d"
            else -> "${seconds / 604800}w"
        }
    } catch (_: Throwable) {
        ""
    }
}

@Composable
fun LxGroupAvatar(
    accounts: List<Account>,
    size: Dp = 46.dp,
    avatarUrl: String? = null,
    name: String? = null,
) {
    val p = LocalLxPalette.current
    Box(Modifier.size(size).clip(CircleShape).background(p.fill)) {
        when {
            !avatarUrl.isNullOrBlank() -> LxAvatar(name = name ?: "Group", url = avatarUrl, size = size)
            accounts.isEmpty() -> LxAvatar(name = "Group", size = size)
            accounts.size == 1 -> LxAvatar(accounts.first(), size = size)
            else -> {
                val cell = size / 2
                val slots = listOf(
                    Alignment.TopStart, Alignment.TopEnd,
                    Alignment.BottomStart, Alignment.BottomEnd,
                )
                accounts.take(4).forEachIndexed { index, account ->
                    Box(Modifier.align(slots[index])) { LxAvatar(account, size = cell) }
                }
            }
        }
    }
}
