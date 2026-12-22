package com.exelyn.lyndex.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
actual fun PushPermissionRequester(onRequested: () -> Unit) {
    LaunchedEffect(Unit) {
        onRequested()
    }
}