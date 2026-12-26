package uk.co.aaronburt.mapapp

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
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
import uk.co.aaronburt.mapapp.home.Session
import uk.co.aaronburt.mapapp.home.SessionStore
import uk.co.aaronburt.mapapp.home.SignInScreen
import uk.co.aaronburt.mapapp.home.SignInViewModel
import uk.co.aaronburt.mapapp.lock.LockScreen
import uk.co.aaronburt.mapapp.lock.SecurityViewModel
import uk.co.aaronburt.mapapp.lock.SignOutJob
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.map.MapScreen
import uk.co.aaronburt.mapapp.people.LocalMiles
import uk.co.aaronburt.mapapp.people.LocalPictures
import uk.co.aaronburt.mapapp.people.PeopleViewModel
import uk.co.aaronburt.mapapp.settings.SettingsScreen
import uk.co.aaronburt.mapapp.ui.AppTheme
import uk.co.aaronburt.mapapp.ui.Appearance
import uk.co.aaronburt.mapapp.ui.LocalAppearance
import uk.co.aaronburt.mapapp.update.UpdatesViewModel

class MainActivity : ComponentActivity() {
    private val signIn: SignInViewModel by viewModels()
    private val people: PeopleViewModel by viewModels()
    private val security: SecurityViewModel by viewModels()
    private val updates: UpdatesViewModel by viewModels()
    private val preferences by lazy { MapPreferences(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        secureRecents()
        setContent {
            var appearance by remember { mutableStateOf(preferences.appearance) }
            val session = signIn.session
            CompositionLocalProvider(LocalAppearance provides appearance) {
                when {
                    session == null -> SignInScreen(signIn, ::openBrowser)
                    security.locked -> AppTheme(preferences.theme) { LockScreen(security, ::signOut) }
                    else -> Home(session) {
                        preferences.appearance = it
                        appearance = it
                    }
                }
            }
        }
        if (savedInstanceState == null) receive(intent)
    }

    private fun secureRecents() {
        val hide = security.lockEnabled
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!hide)
        } else if (hide) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onPause() {
        secureRecents()
        super.onPause()
    }

    override fun onStart() {
        super.onStart()
        updates.checkIfDue()
        val session = signIn.session ?: return
        if (SessionStore(this).session == null || security.start(session.signedInAt)) signOut()
    }

    override fun onResume() {
        super.onResume()
        signIn.resumed()
    }

    override fun onStop() {
        super.onStop()
        if (signIn.session == null || isChangingConfigurations) return
        security.leave()
        SignOutJob.schedule(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    private fun receive(intent: Intent) {
        val reply = intent.data ?: return
        if (reply.scheme == BuildConfig.APPLICATION_ID && reply.host == "auth") signIn.finish(reply)
    }

    private fun signOut() {
        preferences.forgetHome()
        people.clear()
        security.forget()
        signIn.signOut()
    }

    @Composable
    private fun Home(session: Session, onAppearance: (Appearance) -> Unit) {
        var settings by rememberSaveable { mutableStateOf(false) }
        var miles by remember { mutableStateOf(preferences.miles) }
        var hidden by remember { mutableStateOf(preferences.hidden) }
        var shown by remember { mutableStateOf(preferences.shown) }
        val household = people.household?.copy(hidden = hidden, shown = shown)

        LaunchedEffect(session) {
            repeatOnLifecycle(Lifecycle.State.STARTED) { people.watch(session, signIn::signedOut) }
        }
        val addresses = people.household?.people?.mapNotNull { it.picture }
        LaunchedEffect(session, addresses, people.household?.stale, people.offline) {
            people.household?.let { people.loadPictures(session, it) }
        }
        CompositionLocalProvider(LocalMiles provides miles, LocalPictures provides people.pictures) {
            if (settings) {
                SettingsScreen(
                    preferences = preferences,
                    session = session,
                    security = security,
                    updates = updates,
                    household = household,
                    onMiles = {
                        preferences.miles = it
                        miles = it
                    },
                    onAppearance = onAppearance,
                    onShow = {
                        preferences.hidden = it.hidden
                        preferences.shown = it.shown
                        hidden = it.hidden
                        shown = it.shown
                    },
                    onCertificate = signIn::changeSessionCertificate,
                    onSignOut = ::signOut,
                    onBack = { settings = false },
                )
            } else {
                MapScreen(preferences, household, people.offline) { settings = true }
            }
        }
    }

    private fun openBrowser(address: String) {
        try {
            CustomTabsIntent.Builder().build().launchUrl(this, address.toUri())
        } catch (_: ActivityNotFoundException) {
            signIn.browserMissing()
        }
    }
}
