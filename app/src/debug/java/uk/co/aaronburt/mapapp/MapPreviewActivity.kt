package uk.co.aaronburt.mapapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.map.MapScreen
import uk.co.aaronburt.mapapp.people.Household
import uk.co.aaronburt.mapapp.people.Location
import uk.co.aaronburt.mapapp.people.Person

class MapPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = MapPreferences(this)
        val offline = intent.getBooleanExtra("offline", false)
        val household = sample(System.currentTimeMillis())
        setContent { MapScreen(preferences, household, offline, {}, {}) }
    }

    private fun sample(now: Long): Household {
        val home = Location(51.4545, -2.5879)
        return Household(
            home,
            listOf(
                Person("person.june", "June", "home", home, now - 12 * MINUTE),
                Person("person.maya", "Maya", "Library", Location(51.4631, -2.5952), now - 3 * MINUTE),
                Person("person.theo", "Theo", "Harbour Gym", Location(51.4481, -2.5983), now - MINUTE),
            ),
        )
    }

    private companion object {
        const val MINUTE = 60_000L
    }
}
