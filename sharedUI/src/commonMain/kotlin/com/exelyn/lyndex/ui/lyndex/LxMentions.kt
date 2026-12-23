package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exelyn.lyndex.domain.model.Account

private val activeMentionPattern = Regex("(?:^|\\s)@([A-Za-z0-9_.]*)$")

/** Username fragment after the last unclosed @mention, or null. */
fun activeMentionQuery(text: String): String? = activeMentionPattern.find(text)?.groupValues?.get(1)

/** Replaces the trailing @fragment with a completed mention. */
fun applyMention(text: String, username: String): String {
    val match = activeMentionPattern.find(text) ?: return "$text@$username "
    val at = text.lastIndexOf('@', match.range.last)
    return text.substring(0, at) + "@$username "
}

@Composable
fun LxMentionSuggestions(
    accounts: List<Account>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalLxPalette.current
    val shape = RoundedCornerShape(999.dp)
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(accounts, key = { it.id }) { account ->
            Row(
                Modifier.clip(shape).background(p.surface2).border(1.dp, p.stroke, shape)
                    .clickable { onPick(account.username) }
                    .padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LxAvatar(account, size = 22.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    "@${account.username}",
                    color = p.text,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
