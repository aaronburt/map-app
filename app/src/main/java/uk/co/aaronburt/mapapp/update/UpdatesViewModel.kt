package uk.co.aaronburt.mapapp.update

import android.app.Application
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.BufferedSource
import uk.co.aaronburt.mapapp.BuildConfig
import uk.co.aaronburt.mapapp.USER_AGENT

private const val LATEST = "https://api.github.com/repos/aaronburt/map-app/releases/latest"
private const val INSTALL = "uk.co.aaronburt.mapapp.INSTALL"
private const val DAY = 24 * 60 * 60 * 1000L
private const val LARGEST = 200L * 1024 * 1024

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: Release) : UpdateState
    data class Downloading(val release: Release) : UpdateState
    data class Ready(val release: Release) : UpdateState
    data object CheckFailed : UpdateState
    data class DownloadFailed(val release: Release) : UpdateState
    data class Rejected(val release: Release) : UpdateState
    data class InstallFailed(val release: Release) : UpdateState
}

class UpdatesViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val folder = File(application.cacheDir, "updates")
    private val download = File(folder, "MapApp.apk")
    private val http = OkHttpClient.Builder()
        .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build()) }
        .build()

    var state by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set

    var automatic by mutableStateOf(preferences.getBoolean("automatic", false))
        private set

    val available: Boolean
        get() = when (state) {
            is UpdateState.Available, is UpdateState.Downloading, is UpdateState.Ready,
            is UpdateState.DownloadFailed, is UpdateState.InstallFailed,
            -> true
            else -> false
        }

    private val installer = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val release = (state as? UpdateState.Ready)?.release ?: return
            when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
                PackageInstaller.STATUS_PENDING_USER_ACTION ->
                    IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                        ?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> Unit
                else -> state = UpdateState.InstallFailed(release)
            }
        }
    }

    init {
        ContextCompat.registerReceiver(application, installer, IntentFilter(INSTALL), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onCleared() {
        getApplication<Application>().unregisterReceiver(installer)
    }

    fun setAutomaticChecks(on: Boolean) {
        automatic = on
        preferences.edit().putBoolean("automatic", on).apply()
        if (on) checkIfDue()
    }

    fun checkIfDue() {
        if (!automatic || state != UpdateState.Idle) return
        val since = System.currentTimeMillis() - preferences.getLong("checked", 0)
        if (preferences.getBoolean("pending", false) || since !in 0..DAY) check()
    }

    fun act() {
        when (val current = state) {
            UpdateState.Idle, UpdateState.UpToDate, UpdateState.CheckFailed -> check()
            is UpdateState.Available -> download(current.release)
            is UpdateState.DownloadFailed -> download(current.release)
            is UpdateState.Rejected -> download(current.release)
            is UpdateState.Ready -> install(current.release)
            is UpdateState.InstallFailed -> download(current.release)
            UpdateState.Checking, is UpdateState.Downloading -> Unit
        }
    }

    private fun check() {
        state = UpdateState.Checking
        viewModelScope.launch {
            val release = withContext(Dispatchers.IO) {
                folder.deleteRecursively()
                try {
                    Release.parse(text(LATEST, 1024 * 1024))
                } catch (_: IOException) {
                    null
                }
            }
            if (release == null) {
                state = UpdateState.CheckFailed
                return@launch
            }
            val newer = release.isNewerThan(BuildConfig.VERSION_NAME)
            preferences.edit().putLong("checked", System.currentTimeMillis()).putBoolean("pending", newer).apply()
            state = if (newer) UpdateState.Available(release) else UpdateState.UpToDate
        }
    }

    private fun download(release: Release) {
        state = UpdateState.Downloading(release)
        viewModelScope.launch {
            state = withContext(Dispatchers.IO) {
                try {
                    val expected = text(release.checksum, 1024).trim().substringBefore(' ')
                    val actual = save(release.apk, download)
                    if (actual == expected && signedLikeThisApp(download)) {
                        UpdateState.Ready(release)
                    } else {
                        download.delete()
                        UpdateState.Rejected(release)
                    }
                } catch (_: IOException) {
                    UpdateState.DownloadFailed(release)
                }
            }
        }
    }

    private fun <T> fetch(url: String, read: (BufferedSource) -> T): T =
        http.newCall(Request.Builder().url(url).build()).execute().use { response ->
            val body = response.body
            if (!response.isSuccessful || body == null) throw IOException("HTTP ${response.code}")
            read(body.source())
        }

    private fun text(url: String, limit: Long): String = fetch(url) { source ->
        if (source.request(limit + 1)) throw IOException("Too large")
        source.readUtf8()
    }

    private fun save(url: String, file: File): String = fetch(url) { source ->
        folder.mkdirs()
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        file.outputStream().use { output ->
            while (true) {
                val count = source.read(buffer)
                if (count < 0) break
                total += count
                if (total > LARGEST) throw IOException("Too large")
                digest.update(buffer, 0, count)
                output.write(buffer, 0, count)
            }
        }
        Release.hex(digest.digest())
    }

    private fun signedLikeThisApp(apk: File): Boolean {
        val application = getApplication<Application>()
        val manager = application.packageManager
        val installed = manager.getPackageInfo(application.packageName, SIGNERS)
        val update = manager.getPackageArchiveInfo(apk.path, SIGNERS) ?: return false
        val mine = certificates(installed)
        return update.packageName == application.packageName &&
            update.longVersionCode > installed.longVersionCode &&
            mine.isNotEmpty() &&
            certificates(update) == mine
    }

    @Suppress("DEPRECATION")
    private fun certificates(info: PackageInfo): Set<String> =
        (info.signingInfo?.apkContentsSigners ?: info.signatures).orEmpty()
            .map { Release.sha256(it.toByteArray()) }
            .toSet()

    private fun install(release: Release) {
        val application = getApplication<Application>()
        viewModelScope.launch {
            val started = withContext(Dispatchers.IO) {
                try {
                    val sessions = application.packageManager.packageInstaller
                    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                    params.setAppPackageName(application.packageName)
                    val id = sessions.createSession(params)
                    sessions.openSession(id).use { session ->
                        session.openWrite("MapApp.apk", 0, download.length()).use { output ->
                            download.inputStream().use { it.copyTo(output) }
                            session.fsync(output)
                        }
                        val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                        val result = PendingIntent.getBroadcast(
                            application,
                            id,
                            Intent(INSTALL).setPackage(application.packageName),
                            PendingIntent.FLAG_UPDATE_CURRENT or mutable,
                        )
                        session.commit(result.intentSender)
                    }
                    true
                } catch (_: IOException) {
                    false
                } catch (_: SecurityException) {
                    false
                }
            }
            if (!started) state = UpdateState.InstallFailed(release)
        }
    }

    private companion object {
        @Suppress("DEPRECATION")
        const val SIGNERS = PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
    }
}
