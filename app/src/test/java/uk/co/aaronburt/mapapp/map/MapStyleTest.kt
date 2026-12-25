package uk.co.aaronburt.mapapp.map

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MapStyleTest {
    private val layers = MapTheme.entries.associateWith { MapStyle.style(it)["layers"]!!.jsonArray.map { layer -> layer.jsonObject } }

    @Test
    fun layerIdsAreUnique() {
        layers.values.forEach { list ->
            val ids = list.map { it["id"]!!.jsonPrimitive.content }
            assertEquals(ids.size, ids.toSet().size)
        }
    }

    @Test
    fun everyDataLayerUsesTheOpenStreetMapSource() {
        layers.values.flatten()
            .filter { it["type"]!!.jsonPrimitive.content != "background" }
            .filter { it["id"]!!.jsonPrimitive.content !in setOf(MapStyle.HOME, MapStyle.PEOPLE) }
            .forEach { assertEquals(MapStyle.SOURCE, it["source"]!!.jsonPrimitive.content) }
    }

    @Test
    fun peopleAreDrawnOnTop() {
        layers.values.forEach { list ->
            assertEquals(listOf(MapStyle.HOME, MapStyle.PEOPLE), list.takeLast(2).map { it["id"]!!.jsonPrimitive.content })
        }
    }

    @Test
    fun everyFontIsBundled() {
        val fonts = layers.values.flatten()
            .mapNotNull { it["layout"]?.jsonObject?.get("text-font")?.jsonArray }
            .flatten()
            .map { it.jsonPrimitive.content }
            .toSet()
        fonts.forEach { assertTrue(it, File("src/main/assets/glyphs/$it/0-255.pbf").isFile) }
    }

    @Test
    fun unknownThemeFallsBackToTheDefault() {
        assertEquals(MapTheme.Default, MapTheme.fromId("ink"))
    }

    @Test
    fun themeIdsAreUnique() {
        assertEquals(MapTheme.entries.size, MapTheme.entries.map { it.id }.toSet().size)
    }
}
