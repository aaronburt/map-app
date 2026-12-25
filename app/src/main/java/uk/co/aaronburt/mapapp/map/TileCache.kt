package uk.co.aaronburt.mapapp.map

import android.content.Context
import org.maplibre.android.offline.OfflineManager

object TileCache {
    val limits = listOf(50, 100, 250, 500)

    private const val DATABASE = "mbgl-offline.db"
    private const val MEGABYTE = 1024L * 1024

    fun limit(context: Context, megabytes: Int, done: () -> Unit = {}) {
        OfflineManager.getInstance(context).setMaximumAmbientCacheSize(megabytes * MEGABYTE, callback(done))
    }

    fun clear(context: Context, done: () -> Unit) {
        OfflineManager.getInstance(context).clearAmbientCache(callback(done))
    }

    fun usedBytes(context: Context): Long =
        context.filesDir.listFiles { file -> file.name.startsWith(DATABASE) }.orEmpty().sumOf { it.length() }

    private fun callback(done: () -> Unit) = object : OfflineManager.FileSourceCallback {
        override fun onSuccess() = done()

        override fun onError(message: String) = done()
    }
}
