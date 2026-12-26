package uk.co.aaronburt.mapapp.people

import android.app.Application
import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import java.io.IOException
import java.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.home.CertificateUnavailable
import uk.co.aaronburt.mapapp.home.HomeAuth
import uk.co.aaronburt.mapapp.home.HomeHttp
import uk.co.aaronburt.mapapp.home.Session
import uk.co.aaronburt.mapapp.home.SignInExpired

class PeopleViewModel(application: Application) : AndroidViewModel(application) {
    private val cache = HouseholdCache(application)

    private val pictureCache = PictureCache(application)
    private val downloaded = mutableSetOf<String>()

    var pictures by mutableStateOf<Map<String, Bitmap>>(emptyMap())
        private set
    var household by mutableStateOf<Household?>(null)
        private set
    var offline by mutableStateOf(false)
        private set

    fun clear() {
        cache.clear()
        pictureCache.clear()
        downloaded.clear()
        pictures = emptyMap()
        household = null
        offline = false
    }

    suspend fun watch(session: Session, onSignedOut: (Int) -> Unit) {
        var http: OkHttpClient? = null
        var wait = FIRST_RETRY
        if (household == null) household = withContext(Dispatchers.IO) { cache.load() }
        while (true) {
            try {
                val client = http ?: withContext(Dispatchers.IO) { connect(session) }.also { http = it }
                val token = withContext(Dispatchers.IO) {
                    HomeAuth(client, session.server).refresh(session.refreshToken)
                }
                HouseholdSocket(client, session.server).watch(token).collect {
                    household = it
                    withContext(Dispatchers.IO) { cache.save(it) }
                    offline = false
                    wait = FIRST_RETRY
                }
            } catch (_: SignInExpired) {
                return signedOut(R.string.sign_in_expired, onSignedOut)
            } catch (_: CertificateUnavailable) {
                return signedOut(R.string.certificate_unavailable, onSignedOut)
            } catch (_: IOException) {
                offline = true
            }
            delay(wait.seconds)
            wait = (wait * 2).coerceAtMost(LAST_RETRY)
        }
    }

    suspend fun loadPictures(session: Session, household: Household) {
        val wanted = household.people.mapNotNull(Person::picture).toSet()
        val since = pictureCache.generation()
        if (!household.stale) withContext(Dispatchers.IO) { pictureCache.keep(wanted) }
        for (picture in wanted - pictures.keys) {
            val saved = withContext(Dispatchers.IO) { pictureCache.load(picture)?.let(::squarePicture) }
            if (saved != null) pictures = pictures + (picture to saved)
        }
        val missing = wanted - downloaded
        if (missing.isEmpty()) return
        try {
            val http = withContext(Dispatchers.IO) { HomeHttp.client(getApplication(), session.certificate) }
            for (picture in missing) {
                val url = pictureUrl(session.server, picture) ?: continue
                val fresh = withContext(Dispatchers.IO) {
                    downloadPicture(http, url)?.let(::squarePicture)?.also { pictureCache.save(since, picture, it.toPng()) }
                } ?: continue
                downloaded += picture
                pictures = pictures + (picture to fresh)
            }
        } catch (_: IOException) {
            return
        }
    }

    private fun connect(session: Session): OkHttpClient =
        HomeHttp.client(getApplication(), session.certificate).newBuilder()
            .pingInterval(Duration.ofSeconds(PING))
            .build()

    private fun signedOut(@StringRes reason: Int, onSignedOut: (Int) -> Unit) {
        clear()
        onSignedOut(reason)
    }

    private companion object {
        const val FIRST_RETRY = 1
        const val LAST_RETRY = 30
        const val PING = 30L
    }
}
