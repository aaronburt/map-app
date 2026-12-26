package uk.co.aaronburt.mapapp.people

import kotlin.math.roundToInt

data class Extras(
    val battery: Int? = null,
    val charging: Boolean = false,
    val activity: String? = null,
    val speed: Double? = null,
    val heading: Double? = null,
    val accuracy: Double? = null,
    val altitude: Double? = null,
    val address: String? = null,
)

data class Sensors(
    val battery: String? = null,
    val batteryState: String? = null,
    val charging: String? = null,
    val activity: String? = null,
    val address: String? = null,
)

fun compassPoint(degrees: Double): Int = (degrees / 45).roundToInt().mod(8)

fun activityName(state: String): String = state.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
