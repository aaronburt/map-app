package uk.co.aaronburt.mapapp

import android.app.Application
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.module.http.HttpRequestUtil
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.map.TileCache

const val USER_AGENT = "MapApp/${BuildConfig.VERSION_NAME} (+https://github.com/aaronburt/map-app)"

class MapApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        TileCache.limit(this, MapPreferences(this).cacheLimit)
        HttpRequestUtil.setOkHttpClient(mapHttpClient())
    }

    private fun mapHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
            }
            .build()
    }
}
