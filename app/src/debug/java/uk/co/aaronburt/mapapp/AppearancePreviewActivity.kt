package uk.co.aaronburt.mapapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.settings.AppearanceScreen
import uk.co.aaronburt.mapapp.ui.AppTheme
import uk.co.aaronburt.mapapp.ui.Appearance

class AppearancePreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val theme = MapPreferences(this).theme
        setContent {
            LaunchedEffect(Unit) { reportFullyDrawn() }
            AppTheme(theme) { AppearanceScreen(Appearance(), {}, {}) }
        }
    }
}
