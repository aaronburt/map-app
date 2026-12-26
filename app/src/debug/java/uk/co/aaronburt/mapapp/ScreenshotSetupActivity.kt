package uk.co.aaronburt.mapapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import okhttp3.HttpUrl.Companion.toHttpUrl
import uk.co.aaronburt.mapapp.home.Session
import uk.co.aaronburt.mapapp.home.SessionStore
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.map.MapTheme

class ScreenshotSetupActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SessionStore(this).session = Session("http://10.0.2.2:8123".toHttpUrl(), null, "screenshots")
        MapPreferences(this).apply {
            theme = MapTheme.fromId(intent.getStringExtra("theme"))
            forgetHome()
        }
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
