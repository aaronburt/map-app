package uk.co.aaronburt.mapapp.ui

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.toColorInt
import uk.co.aaronburt.mapapp.map.MapTheme
import android.graphics.Color as AndroidColor

fun String.toComposeColor() = Color(toColorInt())

@Composable
fun AppTheme(mapTheme: MapTheme, mapChrome: Boolean = false, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val appearance = LocalAppearance.current
    val chosen = appearance.colours
    val dark = when {
        chosen != null -> chosen.dark
        mapChrome -> mapTheme.dark
        appearance.look == Look.Phone -> isSystemInDarkTheme()
        else -> appearance.look == Look.Dark
    }
    val colors = when {
        chosen != null -> preset(chosen)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        mapChrome -> preset(mapTheme)
        else -> preset(if (dark) MapTheme.Midnight else MapTheme.Daylight)
    }
    LaunchedEffect(dark) {
        val bars = if (dark) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        (context as? ComponentActivity)?.enableEdgeToEdge(bars, bars)
    }
    MaterialTheme(colorScheme = colors, content = content)
}

private fun preset(theme: MapTheme): ColorScheme {
    val ui = theme.ui
    val surface = ui.surface.toComposeColor()
    val ink = ui.ink.toComposeColor()
    val subtle = ui.subtle.toComposeColor()
    val line = ui.line.toComposeColor()
    val accent = ui.accent.toComposeColor()
    val onAccent = ui.onAccent.toComposeColor()
    val base = if (theme.dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent,
        onPrimaryContainer = onAccent,
        secondaryContainer = line,
        onSecondaryContainer = ink,
        surface = surface,
        onSurface = ink,
        onSurfaceVariant = subtle,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        outline = subtle,
        outlineVariant = line,
    )
}
