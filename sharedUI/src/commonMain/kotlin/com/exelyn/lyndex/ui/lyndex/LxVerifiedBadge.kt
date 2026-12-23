package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.check
import org.jetbrains.compose.resources.vectorResource

private val verifiedUsernames = setOf("exelyn404", "shiho997")
private val verifiedBlue = Color(0xFF3897F0)

fun isVerifiedUsername(username: String?): Boolean =
    username?.trim()?.removePrefix("@")?.lowercase() in verifiedUsernames

@Composable
fun LxVerifiedBadge(username: String?, size: Dp = 14.dp, modifier: Modifier = Modifier) {
    if (!isVerifiedUsername(username)) return
    Box(
        modifier.size(size).clip(CircleShape).background(verifiedBlue),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            vectorResource(Res.drawable.check),
            contentDescription = "Terverifikasi",
            tint = Color.White,
            modifier = Modifier.size((size.value * 0.62f).dp),
        )
    }
}
