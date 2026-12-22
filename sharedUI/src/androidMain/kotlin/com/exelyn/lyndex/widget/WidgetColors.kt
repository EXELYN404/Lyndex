package com.exelyn.lyndex.widget


import androidx.compose.material3.darkColorScheme
import androidx.glance.material3.ColorProviders
import com.exelyn.lyndex.ui.theme.primaryDark
import com.exelyn.lyndex.ui.theme.secondaryDark
import com.exelyn.lyndex.ui.theme.tertiaryDark

object WidgetColors {
    val colors = ColorProviders(
        light = DarkColorScheme,
        dark = DarkColorScheme
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = primaryDark,
    secondary = secondaryDark,
    tertiary = tertiaryDark,
)