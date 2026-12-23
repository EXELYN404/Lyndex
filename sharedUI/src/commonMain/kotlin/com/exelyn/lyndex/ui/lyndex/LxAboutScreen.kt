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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.code
import lyndex.app.generated.resources.license
import lyndex.app.generated.resources.software
import lyndex.app.generated.resources.shield
import lyndex.app.generated.resources.version_name
import org.jetbrains.compose.resources.stringResource

@Composable
fun LxAboutScreen(onBack: () -> Unit) {
    val p = LocalLxPalette.current
    val uriHandler = LocalUriHandler.current
    Column(Modifier.fillMaxSize().background(p.bg).verticalScroll(rememberScrollState())) {
        LxTopBar(title = "About Lyndex", onBack = onBack)
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LxLogo(78.dp, 22.dp)
            Text(
                "Lyndex",
                color = p.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.1).sp,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text("Version ${stringResource(Res.string.version_name)}", color = p.muted, fontSize = 12.sp)
            Text(
                "by Exelyn Research",
                color = p.text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 10.dp)
                    .background(p.fill, androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            LxGroup {
                LxNavRow(Res.drawable.code, "Source code", "GitHub") {
                    uriHandler.openUri("https://github.com/EXELYN404/Lyndex")
                }
                LxDivider()
                LxNavRow(Res.drawable.license, "License", "GPLv3") {
                    uriHandler.openUri("https://www.gnu.org/licenses/gpl-3.0.html")
                }
                LxDivider()
                LxNavRow(Res.drawable.software, "Third-party licenses", "") {
                    uriHandler.openUri("https://github.com/EXELYN404/Lyndex/blob/lyndex/NOTICE")
                }
            }
        }
        Text(
            "Lyndex is an independent, free and open-source social app distributed under the GNU General Public License v3.0 without warranty. It is derived from the GPLv3-licensed Pixelix project; original copyright and attribution notices are preserved in the NOTICE file.",
            color = p.muted,
            fontSize = 12.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Made with Lyn + Compose Multiplatform\nExelyn Research",
            color = p.faint,
            fontSize = 10.5.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 28.dp),
        )
    }
}
