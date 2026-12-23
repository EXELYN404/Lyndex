package com.exelyn.lyndex.ui.lyndex

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** Instagram-style mention blue, kept constant across both themes. */
val LxMentionBlue = Color(0xFF3797F0)

private val mentionPattern = Regex("(?<![A-Za-z0-9_])@([A-Za-z0-9_](?:[A-Za-z0-9_.]*[A-Za-z0-9_])?)")

/**
 * Renders post/comment text with clickable @mentions.
 *
 * [prefixUsername] is emitted first in bold, matching the author label style on
 * feed cards. Mention tags are resolved by username because post payloads do not
 * carry the mentioned account id.
 */
@Composable
fun LxRichText(
    text: String,
    onOpenAccount: (String) -> Unit,
    modifier: Modifier = Modifier,
    prefixUsername: String? = null,
    color: Color = LocalLxPalette.current.text,
    fontSize: TextUnit = 13.5.sp,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    val annotated = remember(text, prefixUsername, onOpenAccount) {
        buildAnnotatedString {
            if (!prefixUsername.isNullOrBlank()) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(prefixUsername)
                }
                append(" ")
            }
            var lastIndex = 0
            mentionPattern.findAll(text).forEach { match ->
                append(text.substring(lastIndex, match.range.first))
                val username = match.groupValues[1]
                val link = LinkAnnotation.Clickable(
                    tag = "mention:$username",
                    styles = TextLinkStyles(
                        style = SpanStyle(color = LxMentionBlue, fontWeight = FontWeight.SemiBold)
                    ),
                    linkInteractionListener = { onOpenAccount(username) },
                )
                withLink(link) { append(match.value) }
                lastIndex = match.range.last + 1
            }
            append(text.substring(lastIndex))
        }
    }
    Text(
        annotated,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        maxLines = maxLines,
        overflow = overflow,
        style = TextStyle(color = color, fontSize = fontSize, lineHeight = lineHeight),
    )
}
