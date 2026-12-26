package uk.co.aaronburt.mapapp.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.map.MapTheme

enum class Look(@StringRes val label: Int) {
    Phone(R.string.same_as_phone),
    Light(R.string.light),
    Dark(R.string.dark),
}

data class Appearance(val colours: MapTheme? = null, val look: Look = Look.Phone)

val LocalAppearance = staticCompositionLocalOf { Appearance() }
