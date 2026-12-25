package uk.co.aaronburt.mapapp.map

import androidx.annotation.StringRes
import uk.co.aaronburt.mapapp.R

data class MapColors(
    val land: String,
    val water: String,
    val park: String,
    val building: String,
    val street: String,
    val streetCasing: String?,
    val major: String,
    val majorCasing: String,
    val rail: String,
    val label: String,
    val halo: String,
    val waterLabel: String,
)

data class UiColors(
    val surface: String,
    val ink: String,
    val subtle: String,
    val line: String,
    val accent: String,
    val onAccent: String,
)

enum class MapTheme(
    val id: String,
    @StringRes val label: Int,
    val dark: Boolean,
    val map: MapColors,
    val ui: UiColors,
    val buildingOutline: String? = null,
    val waterOutline: String? = null,
) {
    Daylight(
        id = "daylight",
        label = R.string.theme_daylight,
        dark = false,
        map = MapColors(
            land = "#E3EAEE", water = "#A9CFE6", park = "#C3E0C6", building = "#D0DAE1",
            street = "#FFFFFF", streetCasing = null, major = "#FFFFFF", majorCasing = "#B9C6D0",
            rail = "#8696A5", label = "#14233B", halo = "#FFFFFF", waterLabel = "#1F5878",
        ),
        ui = UiColors("#FFFFFF", "#14233B", "#475569", "#D5DEE6", "#2446D8", "#FFFFFF"),
    ),
    Midnight(
        id = "midnight",
        label = R.string.theme_midnight,
        dark = true,
        map = MapColors(
            land = "#141D30", water = "#0A1020", park = "#17322F", building = "#1E2A42",
            street = "#2C3B58", streetCasing = null, major = "#5B74A3", majorCasing = "#141D30",
            rail = "#46597E", label = "#E4EBF8", halo = "#0E1526", waterLabel = "#86A5D6",
        ),
        ui = UiColors("#1B2640", "#F1F5FC", "#AEBCD6", "#33425F", "#9DB8FF", "#101A2E"),
    ),
    Terrain(
        id = "terrain",
        label = R.string.theme_terrain,
        dark = false,
        map = MapColors(
            land = "#DDE3C4", water = "#7FB4C4", park = "#A9C98C", building = "#8C8467",
            street = "#F6F5E6", streetCasing = null, major = "#C9532C", majorCasing = "#F6F5E6",
            rail = "#4A4634", label = "#2C2A1B", halo = "#EEF0DC", waterLabel = "#123F50",
        ),
        ui = UiColors("#F5F6E9", "#26291A", "#555A40", "#CDD2B4", "#37602C", "#FFFFFF"),
        waterOutline = "#3F7C90",
    ),
    Atlas(
        id = "atlas",
        label = R.string.theme_atlas,
        dark = false,
        map = MapColors(
            land = "#F0EEF5", water = "#8CCBF0", park = "#9BD8A0", building = "#D9D3E4",
            street = "#FFFFFF", streetCasing = "#8E879E", major = "#FFCB2E", majorCasing = "#4F4210",
            rail = "#1D1D1D", label = "#17131F", halo = "#FFFFFF", waterLabel = "#0B466B",
        ),
        ui = UiColors("#FFFFFF", "#17131F", "#554F63", "#D8D2E2", "#A3195B", "#FFFFFF"),
        waterOutline = "#2F7FB2",
    ),
    Blueprint(
        id = "blueprint",
        label = R.string.theme_blueprint,
        dark = true,
        map = MapColors(
            land = "#154A9C", water = "#0F3A80", park = "#1B57B0", building = "#154A9C",
            street = "#154A9C", streetCasing = "#8FB8F5", major = "#154A9C", majorCasing = "#FFFFFF",
            rail = "#FFFFFF", label = "#FFFFFF", halo = "#154A9C", waterLabel = "#CFE2FF",
        ),
        ui = UiColors("#0D3474", "#FFFFFF", "#C2D7F8", "#3A67AE", "#FFFFFF", "#0D3474"),
        buildingOutline = "#86AEEA",
        waterOutline = "#BBD6FF",
    );

    companion object {
        val Default = Daylight

        fun fromId(id: String?): MapTheme = entries.firstOrNull { it.id == id } ?: Default
    }
}
