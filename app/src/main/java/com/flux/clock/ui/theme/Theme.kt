package com.flux.clock.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import com.flux.clock.R
import com.flux.clock.data.Repo

val Figtree =
    FontFamily(
        Font(R.font.figtree_400),
        Font(R.font.figtree_500, FontWeight.Medium),
        Font(R.font.figtree_600, FontWeight.SemiBold),
        Font(R.font.figtree_700, FontWeight.Bold),
        Font(R.font.figtree_800, FontWeight.ExtraBold),
        Font(R.font.figtree_900, FontWeight.Black),
    )
val Bg
    @Composable get() = MaterialTheme.colorScheme.surface
val Surf
    @Composable get() = MaterialTheme.colorScheme.surfaceContainer
val Slate
    @Composable get() = MaterialTheme.colorScheme.primary
val OnSlate
    @Composable get() = MaterialTheme.colorScheme.onPrimary
val Navy
    @Composable get() = MaterialTheme.colorScheme.primaryContainer
val NavyTxt
    @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer
val Muted
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val PillBg
    @Composable get() = MaterialTheme.colorScheme.secondaryContainer
val NavBg
    @Composable get() = MaterialTheme.colorScheme.surfaceContainerLow
val Track
    @Composable get() = MaterialTheme.colorScheme.surfaceContainerHighest
val Ink
    @Composable get() = MaterialTheme.colorScheme.onSurface

@Composable
fun FluxTheme(forceDark: Boolean = false, content: @Composable () -> Unit) {
    val dark = forceDark || Repo.theme == 1 || (Repo.theme == 0 && isSystemInDarkTheme())
    val c = LocalContext.current
    val colors =
        when {
            Build.VERSION.SDK_INT >= 31 && Repo.dynamic -> fluxPalette(c, dark)
            dark ->
                darkColorScheme(
                    primary = Color(0xFFC3CAD2),
                    onPrimary = Color(0xFF1D2630),
                    primaryContainer = Color(0xFF1F2A44),
                    onPrimaryContainer = Color(0xFFB4C0DC),
                    secondaryContainer = Color(0xFF3C4147),
                    onSecondaryContainer = Color(0xFFE6E8EA),
                    surface = Color(0xFF1A1C1E),
                    surfaceContainer = Color(0xFF2A2D30),
                    surfaceContainerLow = Color(0xFF1F2123),
                    surfaceContainerHighest = Color(0xFF3A3F45),
                    onSurface = Color(0xFFE6E8EA),
                    onSurfaceVariant = Color(0xFFAAB0B6),
                )
            else ->
                lightColorScheme(
                    primary = Color(0xff405977),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xffd5e4ff),
                    onPrimaryContainer = Color(0xff162c48),
                    surface = Color(0xfff7f9ff),
                    surfaceContainer = Color(0xffe9eef6),
                    surfaceContainerLow = Color(0xffeff3fa),
                    surfaceContainerHighest = Color(0xffd5dde8),
                    secondaryContainer = Color(0xffc9dcfa),
                    onSecondaryContainer = Color(0xff193150),
                )
        }
    MaterialTheme(colorScheme = colors, content = content)
}

@androidx.annotation.RequiresApi(31)
private fun fluxPalette(c: android.content.Context, dark: Boolean): ColorScheme {
    fun tone(d: Int, l: Int) = Color(c.getColor(if (dark) d else l))
    val bg =
        c.getColor(
            if (dark) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_10
        )
    val card =
        c.getColor(
            if (dark) android.R.color.system_neutral2_800 else android.R.color.system_neutral2_100
        )
    val nav =
        Color(
            android.graphics.Color.rgb(
                (android.graphics.Color.red(bg) + android.graphics.Color.red(card)) / 2,
                (android.graphics.Color.green(bg) + android.graphics.Color.green(card)) / 2,
                (android.graphics.Color.blue(bg) + android.graphics.Color.blue(card)) / 2,
            )
        )
    val fill =
        if (Build.VERSION.SDK_INT >= 34)
            tone(
                android.R.color.system_secondary_container_dark,
                android.R.color.system_secondary_container_light,
            )
        else tone(android.R.color.system_accent2_700, android.R.color.system_accent2_100)
    val icon =
        if (Build.VERSION.SDK_INT >= 34)
            tone(
                android.R.color.system_on_secondary_container_dark,
                android.R.color.system_on_secondary_container_light,
            )
        else tone(android.R.color.system_accent2_100, android.R.color.system_accent2_900)
    val base = if (dark) dynamicDarkColorScheme(c) else dynamicLightColorScheme(c)
    return base.copy(
        primary = tone(android.R.color.system_accent1_200, android.R.color.system_accent1_600),
        onPrimary = tone(android.R.color.system_accent1_800, android.R.color.system_accent1_0),
        primaryContainer =
            tone(android.R.color.system_accent3_800, android.R.color.system_accent3_100),
        onPrimaryContainer =
            tone(android.R.color.system_accent3_100, android.R.color.system_accent3_900),
        background = Color(bg),
        surface = Color(bg),
        surfaceContainer = Color(card),
        surfaceContainerLow = nav,
        surfaceContainerHighest =
            tone(android.R.color.system_neutral2_700, android.R.color.system_neutral2_200),
        onSurface = if (dark) Color(0xfff2f3f6) else Color(0xff16191d),
        onSurfaceVariant = if (dark) Color(0xffc1c7ce) else Color(0xff464b54),
        secondaryContainer = fill,
        onSecondaryContainer = icon,
    )
}
