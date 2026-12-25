package uk.co.aaronburt.mapapp

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import uk.co.aaronburt.mapapp.home.SignInScreen
import uk.co.aaronburt.mapapp.home.SignInViewModel
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.map.MapScreen

class MainActivity : ComponentActivity() {
    private val signIn: SignInViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = MapPreferences(this)
        setContent {
            if (signIn.session == null) SignInScreen(signIn, ::openBrowser) else MapScreen(preferences)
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
