package com.exelyn.lyndex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.window.DialogProperties
import com.exelyn.lyndex.di.AppComponent

/** Legacy snackbar channel kept for screens that are still shared with the editor flows. */
val LocalSnackbarPresenter = compositionLocalOf<(String) -> Unit> { {} }

@Composable
fun App(appComponent: AppComponent, exitApp: () -> Unit) {
    com.exelyn.lyndex.ui.lyndex.App(appComponent, exitApp)
}

expect fun EdgeToEdgeDialogProperties(
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = false,
    usePlatformDefaultWidth: Boolean = false
): DialogProperties
