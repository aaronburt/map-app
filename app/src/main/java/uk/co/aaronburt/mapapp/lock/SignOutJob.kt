package uk.co.aaronburt.mapapp.lock

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import java.io.IOException
import kotlin.concurrent.thread
import uk.co.aaronburt.mapapp.home.HomeAuth
import uk.co.aaronburt.mapapp.home.HomeHttp
import uk.co.aaronburt.mapapp.home.SessionStore
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.people.HouseholdCache

class SignOutJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        val store = SessionStore(this)
        val session = store.session ?: return false
        val days = SecurityViewModel.signOutDays(this)
        if (!LockPolicy.signOutDue(session.signedInAt, System.currentTimeMillis(), days)) {
            schedule(this)
            return false
        }
        thread {
            val revoked = try {
                HomeAuth(HomeHttp.client(this, session.certificate), session.server).revoke(session.refreshToken)
                true
            } catch (_: IOException) {
                false
            }
            if (revoked && store.session?.refreshToken == session.refreshToken) {
                store.session = null
                MapPreferences(this).forgetHome()
                HouseholdCache(this).clear()
            }
            jobFinished(params, !revoked)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    companion object {
        private const val ID = 1

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            val session = SessionStore(context).session
            val due = session?.let { LockPolicy.signOutAt(it.signedInAt, SecurityViewModel.signOutDays(context)) }
            if (due == null) {
                scheduler.cancel(ID)
                return
            }
            val job = JobInfo.Builder(ID, ComponentName(context, SignOutJob::class.java))
                .setMinimumLatency((due - System.currentTimeMillis()).coerceAtLeast(0))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build()
            scheduler.schedule(job)
        }

        fun cancel(context: Context) {
            context.getSystemService(JobScheduler::class.java).cancel(ID)
        }
    }
}
