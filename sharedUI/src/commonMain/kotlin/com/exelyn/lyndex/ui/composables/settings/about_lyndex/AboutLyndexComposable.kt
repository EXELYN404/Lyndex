package com.exelyn.lyndex.ui.composables.settings.about_lyndex

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.exelyn.lyndex.ui.composables.widgets.ButtonRowElement
import com.exelyn.lyndex.ui.composables.widgets.ScreenScaffold
import com.exelyn.lyndex.ui.navigation.AppNavigator
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.about_lyndex
import lyndex.app.generated.resources.browser
import lyndex.app.generated.resources.code
import lyndex.app.generated.resources.developed_by
import lyndex.app.generated.resources.license_label
import lyndex.app.generated.resources.shield
import lyndex.app.generated.resources.version_code
import lyndex.app.generated.resources.version_commit_hash
import lyndex.app.generated.resources.version_name

private const val SOURCE_URL = "https://github.com/EXELYN404/Lyndex"
private const val WEBSITE_URL = "https://lyndex.exelyn.dev"
private const val LICENSE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"

@Composable
fun AboutLyndexComposable(
    navController: AppNavigator,
    viewModel: AboutLyndexViewModel = metroViewModel(key = "about-lyndex-viewmodel-key")
) {
    val scrollState = rememberScrollState()

    ScreenScaffold(
        title = stringResource(Res.string.about_lyndex), navController = navController
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(bottom = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 80.dp, bottom = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val icon = viewModel.appIcon.collectAsState()
                    Image(
                        painterResource(icon.value),
                        contentDescription = null,
                        Modifier.width(84.dp).height(84.dp).clip(CircleShape)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Lyndex",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Version ${stringResource(Res.string.version_name)} (${stringResource(Res.string.version_code)})",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Text(
                        text = stringResource(Res.string.version_commit_hash),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                HorizontalDivider(Modifier.padding(12.dp))

                ButtonRowElement(
                    icon = Res.drawable.code,
                    text = "Source Code",
                    smallText = SOURCE_URL,
                    onClick = { viewModel.openUrl(SOURCE_URL) })

                ButtonRowElement(
                    icon = Res.drawable.browser,
                    text = "Website",
                    smallText = WEBSITE_URL,
                    onClick = { viewModel.openUrl(WEBSITE_URL) })

                ButtonRowElement(
                    icon = Res.drawable.shield,
                    text = stringResource(Res.string.license_label),
                    smallText = "GNU General Public License v3.0",
                    onClick = { viewModel.openUrl(LICENSE_URL) })

                HorizontalDivider(Modifier.padding(12.dp))

                Text(
                    text = stringResource(Res.string.developed_by),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(12.dp, 0.dp).fillMaxWidth(),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Exelyn Research",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth(),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Lyndex is an independent, free and open-source client for the " +
                        "Fediverse. It is distributed under the GNU General Public License v3.0, " +
                        "without any warranty. Third-party components retain their respective " +
                        "licenses. The original copyright notices of the GPLv3-licensed " +
                        "Pixelix project are preserved in the LICENSE file.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
        }
    }
}
