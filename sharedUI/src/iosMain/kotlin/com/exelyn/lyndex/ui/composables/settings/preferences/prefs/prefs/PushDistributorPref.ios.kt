package com.exelyn.lyndex.ui.composables.settings.preferences.prefs.prefs

import androidx.compose.runtime.Composable
import com.exelyn.lyndex.utils.KmpContext

@Composable
actual fun PushDistributorPrefDialog(
    distributor: String,
    setDistributor: (distributor: String) -> Unit,
    onDismiss: () -> Unit,
    context: KmpContext
) {
}