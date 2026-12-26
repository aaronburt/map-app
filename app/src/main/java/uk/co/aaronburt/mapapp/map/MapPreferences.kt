package uk.co.aaronburt.mapapp.map

import android.content.Context
import androidx.core.content.edit
import uk.co.aaronburt.mapapp.ui.Appearance
import uk.co.aaronburt.mapapp.ui.Look

data class MapPosition(val latitude: Double, val longitude: Double, val zoom: Double)

class MapPreferences(context: Context) {
    private val store = context.getSharedPreferences("map", Context.MODE_PRIVATE)

    var theme: MapTheme
        get() = MapTheme.fromId(store.getString("theme", null))
        set(value) = store.edit { putString("theme", value.id) }

    var appearance: Appearance
        get() = Appearance(
            colours = MapTheme.entries.firstOrNull { it.id == store.getString("colours", null) },
            look = Look.entries.firstOrNull { it.name == store.getString("look", null) } ?: Look.Phone,
        )
        set(value) = store.edit {
            putString("colours", value.colours?.id)
            putString("look", value.look.name)
        }

    var customTiles: Boolean
        get() = store.getBoolean("custom_tiles", false)
        set(value) = store.edit { putBoolean("custom_tiles", value) }

    var tilesAddress: String
        get() = store.getString("tiles_address", null).orEmpty()
        set(value) = store.edit { putString("tiles_address", value) }

    var tilesCredit: String
        get() = store.getString("tiles_credit", null).orEmpty()
        set(value) = store.edit { putString("tiles_credit", value) }

    var cacheLimit: Int
        get() = store.getInt("cache_limit", 100)
        set(value) = store.edit { putInt("cache_limit", value) }

    val tileJson: String
        get() = tilesAddress.takeIf { customTiles }?.let(TileServer::parse)?.toString() ?: MapStyle.TILEJSON

    var miles: Boolean?
        get() = if (store.contains("miles")) store.getBoolean("miles", false) else null
        set(value) = store.edit { if (value == null) remove("miles") else putBoolean("miles", value) }

    var hidden: Set<String>
        get() = store.getStringSet("hidden", null).orEmpty()
        set(value) = store.edit { putStringSet("hidden", value) }

    var shown: Set<String>
        get() = store.getStringSet("shown", null).orEmpty()
        set(value) = store.edit { putStringSet("shown", value) }

    fun forgetHome() = store.edit {
        remove("latitude")
        remove("longitude")
        remove("zoom")
        remove("hidden")
        remove("shown")
    }

    val hasPosition: Boolean get() = store.contains("zoom")

    var position: MapPosition
        get() = MapPosition(
            latitude = store.getFloat("latitude", 54.0f).toDouble(),
            longitude = store.getFloat("longitude", -2.5f).toDouble(),
            zoom = store.getFloat("zoom", 4.5f).toDouble(),
        )
        set(value) = store.edit {
            putFloat("latitude", value.latitude.toFloat())
            putFloat("longitude", value.longitude.toFloat())
            putFloat("zoom", value.zoom.toFloat())
        }
}
