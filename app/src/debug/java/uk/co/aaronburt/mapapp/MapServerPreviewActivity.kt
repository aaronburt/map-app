package uk.co.aaronburt.mapapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.settings.MapServerScreen
import uk.co.aaronburt.mapapp.ui.AppTheme

class MapServerPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = MapPreferences(this)
        setContent {
            AppTheme(preferences.theme) { MapServerScreen(preferences) {} }
            LaunchedEffect(Unit) { reportFullyDrawn() }
        }
    }
}
