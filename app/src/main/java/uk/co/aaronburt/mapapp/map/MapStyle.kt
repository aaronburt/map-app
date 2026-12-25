package uk.co.aaronburt.mapapp.map

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import uk.co.aaronburt.mapapp.people.Markers

object MapStyle {
    const val SOURCE = "openstreetmap"
    const val TILEJSON = "https://vector.openstreetmap.org/shortbread_v1/tilejson.json"
    const val PEOPLE = "people"
    const val HOME = "home"
    const val GLYPHS = "asset://glyphs/{fontstack}/{range}.pbf"

    private val majorKinds = listOf("motorway", "trunk", "primary", "secondary")
    private val minorKinds = listOf("tertiary", "unclassified", "residential", "living_street", "pedestrian", "service")
    private val parkKinds = listOf(
        "park", "garden", "grass", "meadow", "forest", "village_green", "recreation_ground",
        "golf_course", "playground", "cemetery", "scrub", "heath", "grassland",
    )

    fun json(theme: MapTheme, tiles: String = TILEJSON): String = style(theme, tiles).toString()

    fun style(theme: MapTheme, tiles: String = TILEJSON): JsonObject = buildJsonObject {
        put("version", 8)
        put("glyphs", GLYPHS)
        putJsonObject("sources") {
            putJsonObject(SOURCE) {
                put("type", "vector")
                put("url", tiles)
            }
            putJsonObject(PEOPLE) {
                put("type", "geojson")
                put("data", Markers.geoJson(null, null, false))
            }
        }
        putJsonArray("layers") { layers(theme).forEach { add(it) } }
    }

    private fun layers(theme: MapTheme): List<JsonObject> {
        val colors = theme.map
        return listOfNotNull(
            buildJsonObject {
                put("id", "land")
                put("type", "background")
                putJsonObject("paint") { put("background-color", colors.land) }
            },
            fill("parks", "land", colors.park, filter = kindIn(parkKinds)),
            fill("ocean", "ocean", colors.water, outline = theme.waterOutline),
            fill("water", "water_polygons", colors.water, outline = theme.waterOutline),
            line("waterways", "water_lines", colors.water, width(9 to 1.0, 16 to 4.0)),
            fill("buildings", "buildings", colors.building, outline = theme.buildingOutline, minZoom = 14),
            colors.streetCasing?.let {
                line("streets-casing", "streets", it, width(12 to 1.5, 14 to 5.0, 18 to 19.0), kindIn(minorKinds), 12)
            },
            line("streets", "streets", colors.street, width(12 to 0.8, 14 to 3.5, 18 to 16.0), kindIn(minorKinds), 12),
            line("paths", "streets", colors.street, width(14 to 0.6, 18 to 3.0), kindIn(listOf("footway", "path", "cycleway", "track")), 14),
            line("major-casing", "streets", colors.majorCasing, width(6 to 1.2, 12 to 5.0, 14 to 9.0, 18 to 27.0), kindIn(majorKinds)),
            line("major", "streets", colors.major, width(6 to 0.6, 12 to 3.0, 14 to 6.5, 18 to 22.0), kindIn(majorKinds)),
            line("rail", "streets", colors.rail, width(8 to 0.6, 14 to 2.0), kindIn(listOf("rail", "light_rail", "tram", "narrow_gauge")), 8),
            label("water-labels", "water_polygons_labels", colors.waterLabel, colors.halo, "NotoSansItalic", 13),
            label("waterway-labels", "water_lines_labels", colors.waterLabel, colors.halo, "NotoSansItalic", 13, alongLine = true),
            label("street-labels", "street_labels", colors.label, colors.halo, "NotoSansRegular", 12, alongLine = true, minZoom = 13),
            label("place-labels", "place_labels", colors.label, colors.halo, "NotoSansBold", 14),
            markers(HOME, people = false),
            markers(PEOPLE, people = true),
        )
    }

    private fun JsonObjectBuilder.sourceLayer(id: String, type: String, layer: String, minZoom: Int?) {
        put("id", id)
        put("type", type)
        put("source", SOURCE)
        put("source-layer", layer)
        if (minZoom != null) put("minzoom", minZoom)
    }

    private fun fill(
        id: String,
        layer: String,
        color: String,
        filter: JsonArray? = null,
        outline: String? = null,
        minZoom: Int? = null,
    ) = buildJsonObject {
        sourceLayer(id, "fill", layer, minZoom)
        if (filter != null) put("filter", filter)
        putJsonObject("paint") {
            put("fill-color", color)
            if (outline != null) put("fill-outline-color", outline)
        }
    }

    private fun line(
        id: String,
        layer: String,
        color: String,
        width: JsonArray,
        filter: JsonArray? = null,
        minZoom: Int? = null,
    ) = buildJsonObject {
        sourceLayer(id, "line", layer, minZoom)
        if (filter != null) put("filter", filter)
        putJsonObject("layout") {
            put("line-cap", "round")
            put("line-join", "round")
        }
        putJsonObject("paint") {
            put("line-color", color)
            put("line-width", width)
        }
    }

    private fun label(
        id: String,
        layer: String,
        color: String,
        halo: String,
        font: String,
        size: Int,
        alongLine: Boolean = false,
        minZoom: Int? = null,
    ) = buildJsonObject {
        sourceLayer(id, "symbol", layer, minZoom)
        putJsonObject("layout") {
            putJsonArray("text-field") {
                add("get")
                add("name")
            }
            putJsonArray("text-font") { add(font) }
            put("text-size", size)
            if (alongLine) put("symbol-placement", "line")
        }
        putJsonObject("paint") {
            put("text-color", color)
            put("text-halo-color", halo)
            put("text-halo-width", 1.5)
        }
    }

    private fun markers(id: String, people: Boolean) = buildJsonObject {
        put("id", id)
        put("type", "symbol")
        put("source", PEOPLE)
        val isPerson = buildJsonArray { add("has"); add("person") }
        put("filter", if (people) isPerson else buildJsonArray { add("!"); add(isPerson) })
        putJsonObject("layout") {
            put("icon-image", buildJsonArray { add("get"); add("icon") })
            put("icon-allow-overlap", true)
            put("icon-ignore-placement", true)
            put("symbol-sort-key", buildJsonArray { add("get"); add("order") })
            putJsonArray("icon-offset") {
                add("array")
                add("number")
                add(2)
                add(buildJsonArray { add("get"); add("offset") })
            }
        }
    }

    private fun kindIn(kinds: List<String>): JsonArray = buildJsonArray {
        add("in")
        add(buildJsonArray { add("get"); add("kind") })
        add(buildJsonArray { add("literal"); add(JsonArray(kinds.map(::JsonPrimitive))) })
    }

    private fun width(vararg stops: Pair<Int, Double>): JsonArray = buildJsonArray {
        add("interpolate")
        add(buildJsonArray { add("exponential"); add(JsonPrimitive(1.4)) })
        add(buildJsonArray { add("zoom") })
        stops.forEach { (zoom, value) ->
            add(JsonPrimitive(zoom))
            add(JsonPrimitive(value))
        }
    }
}
