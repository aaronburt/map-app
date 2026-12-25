package uk.co.aaronburt.mapapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.settings.UpdatesScreen
import uk.co.aaronburt.mapapp.ui.AppTheme
import uk.co.aaronburt.mapapp.update.Release
import uk.co.aaronburt.mapapp.update.UpdateState

class UpdatesPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val theme = MapPreferences(this).theme
        val release = Release("1.1", listOf("Choose your map server", "Distances in miles"), "", "")
        setContent {
            LaunchedEffect(Unit) { reportFullyDrawn() }
            AppTheme(theme) { UpdatesScreen(UpdateState.Available(release), false, {}, {}, {}) }
        }
    }
}
