package uk.co.aaronburt.mapapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import okhttp3.HttpUrl.Companion.toHttpUrl
import uk.co.aaronburt.mapapp.home.Session
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.people.Household
import uk.co.aaronburt.mapapp.people.Person
import uk.co.aaronburt.mapapp.settings.SettingsScreen

class SettingsPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = MapPreferences(this)
        val session = Session("https://ha.example.com".toHttpUrl(), null, "")
        val household = Household(null, listOf(Person("person.june", "June", "home", null, 0)))
        setContent { SettingsScreen(preferences, session, household, {}, {}, {}, {}, {}) }
    }
}
