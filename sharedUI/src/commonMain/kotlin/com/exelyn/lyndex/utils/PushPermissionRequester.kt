package com.exelyn.lyndex.utils

import androidx.compose.runtime.Composable

@Composable
expect fun PushPermissionRequester(onRequested: () -> Unit)