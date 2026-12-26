package uk.co.aaronburt.mapapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import okhttp3.HttpUrl.Companion.toHttpUrl
import uk.co.aaronburt.mapapp.home.Session
import uk.co.aaronburt.mapapp.lock.SecurityViewModel
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.people.Household
import uk.co.aaronburt.mapapp.people.Person
import uk.co.aaronburt.mapapp.settings.SettingsScreen
import uk.co.aaronburt.mapapp.update.UpdatesViewModel

class SettingsPreviewActivity : ComponentActivity() {
    private val security: SecurityViewModel by viewModels()
    private val updates: UpdatesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = MapPreferences(this)
        val session = Session("https://ha.example.com".toHttpUrl(), null, "")
        val household = Household(null, listOf(Person("person.june", "June", "home", null, 0)))
        setContent { SettingsScreen(preferences, session, security, updates, household, {}, {}, {}, {}, {}, {}) }
    }
}
