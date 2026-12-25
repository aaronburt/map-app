package uk.co.aaronburt.mapapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.map.MapScreen

class MapPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = MapPreferences(this)
        setContent { MapScreen(preferences) }
    }
}
