package uk.co.aaronburt.mapapp.lock

import android.app.Application
import android.app.KeyguardManager
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel

class SecurityViewModel(application: Application) : AndroidViewModel(application) {
    private val store = application.getSharedPreferences("security", Context.MODE_PRIVATE)
    private var leftAt: Long? = null
    var authenticating = false

    var lockEnabled by mutableStateOf(store.getBoolean("lock", false))
        private set
    var lockMinutes by mutableIntStateOf(store.getInt("lock_minutes", 0))
        private set
    var signOutDays by mutableIntStateOf(signOutDays(application))
        private set
    var locked by mutableStateOf(lockEnabled && canLock())
        private set

    fun canLock(): Boolean = getApplication<Application>().getSystemService(KeyguardManager::class.java).isDeviceSecure

    fun enableLock(enabled: Boolean) {
        lockEnabled = enabled
        locked = false
        store.edit { putBoolean("lock", enabled) }
    }

    fun chooseLockMinutes(minutes: Int) {
        lockMinutes = minutes
        store.edit { putInt("lock_minutes", minutes) }
    }

    fun chooseSignOutDays(days: Int) {
        signOutDays = days
        store.edit { putInt("sign_out_days", days) }
        SignOutJob.schedule(getApplication())
    }

    fun unlock() {
        locked = false
        leftAt = null
    }

    fun start(signedInAt: Long): Boolean {
        if (LockPolicy.signOutDue(signedInAt, System.currentTimeMillis(), signOutDays)) return true
        if (lockEnabled && canLock() && LockPolicy.lockDue(leftAt, SystemClock.elapsedRealtime(), lockMinutes)) locked = true
        if (!canLock()) locked = false
        leftAt = null
        return false
    }

    fun leave() {
        if (!locked && !authenticating) leftAt = SystemClock.elapsedRealtime()
    }

    fun forget() {
        locked = false
        leftAt = null
        SignOutJob.cancel(getApplication())
    }

    companion object {
        fun signOutDays(context: Context): Int =
            context.getSharedPreferences("security", Context.MODE_PRIVATE).getInt("sign_out_days", 0)
    }
}
