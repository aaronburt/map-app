package uk.co.aaronburt.mapapp

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import uk.co.aaronburt.mapapp.home.SignInScreen
import uk.co.aaronburt.mapapp.home.SignInViewModel
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.map.MapScreen
import uk.co.aaronburt.mapapp.people.LocalMiles
import uk.co.aaronburt.mapapp.people.PeopleViewModel
import uk.co.aaronburt.mapapp.settings.SettingsScreen

class MainActivity : ComponentActivity() {
    private val signIn: SignInViewModel by viewModels()
    private val people: PeopleViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = MapPreferences(this)
        setContent {
            val session = signIn.session
            if (session == null) {
                SignInScreen(signIn, ::openBrowser)
            } else {
                LaunchedEffect(session) {
                    repeatOnLifecycle(Lifecycle.State.STARTED) { people.watch(session, signIn::signedOut) }
                }
                var settings by rememberSaveable { mutableStateOf(false) }
                var miles by remember { mutableStateOf(preferences.miles) }
                var hidden by remember { mutableStateOf(preferences.hidden) }
                val household = people.household?.copy(hidden = hidden)
                val signOut = {
                    settings = false
                    miles = preferences.miles
                    hidden = emptySet()
                    preferences.forgetHome()
                    people.clear()
                    signIn.signOut()
                }
                CompositionLocalProvider(LocalMiles provides miles) {
                    if (settings) {
                        SettingsScreen(
                            preferences = preferences,
                            session = session,
                            household = household,
                            onMiles = {
                                preferences.miles = it
                                miles = it
                            },
                            onHidden = {
                                preferences.hidden = it
                                hidden = it
                            },
                            onCertificate = signIn::changeSessionCertificate,
                            onSignOut = signOut,
                            onBack = { settings = false },
                        )
                    } else {
                        MapScreen(preferences, household, people.offline, { settings = true }, signOut)
                    }
                }
            }
        }
        if (savedInstanceState == null) receive(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    private fun receive(intent: Intent) {
        val reply = intent.data ?: return
        if (reply.scheme == BuildConfig.APPLICATION_ID && reply.host == "auth") signIn.finish(reply)
    }

    private fun openBrowser(address: String) {
        try {
            CustomTabsIntent.Builder().build().launchUrl(this, address.toUri())
        } catch (_: ActivityNotFoundException) {
            signIn.browserMissing()
        }
    }
}
