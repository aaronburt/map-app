package uk.co.aaronburt.mapapp.people

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong

private const val EQUATOR = 40_075_016.686
private const val TILE = 512
private const val METRES_PER_FOOT = 0.3048
private const val FEET_PER_MILE = 5280

enum class DistanceUnit(val metres: Double) {
    Metre(1.0),
    Kilometre(1000.0),
    Foot(METRES_PER_FOOT),
    Mile(METRES_PER_FOOT * FEET_PER_MILE),
}

data class Distance(val value: Double, val unit: DistanceUnit) {
    val metres: Double get() = value * unit.metres

    companion object {
        fun of(metres: Double, imperial: Boolean): Distance {
            val small = if (imperial) DistanceUnit.Foot else DistanceUnit.Metre
            val large = if (imperial) DistanceUnit.Mile else DistanceUnit.Kilometre
            val step = if (imperial) 50 else 10
            val near = (metres / small.metres / step).roundToLong() * step
            if (near < 1000) return Distance(near.toDouble(), small)
            val far = metres / large.metres
            return Distance(if (far < 10) (far * 10).roundToLong() / 10.0 else far.roundToLong().toDouble(), large)
        }

        fun scale(metresPerDp: Double, maxWidth: Double, imperial: Boolean): Distance {
            val small = if (imperial) DistanceUnit.Foot else DistanceUnit.Metre
            val large = if (imperial) DistanceUnit.Mile else DistanceUnit.Kilometre
            val longest = metresPerDp * maxWidth
            val unit = if (longest >= large.metres) large else small
            val limit = longest / unit.metres
            val power = 10.0.pow(floor(log10(limit)))
            val step = listOf(5.0, 2.0, 1.0).first { it * power <= limit * (1 + 1e-9) }
            return Distance(step * power, unit)
        }

        fun metresPerDp(latitude: Double, zoom: Double): Double =
            EQUATOR * cos(Math.toRadians(latitude)) / (TILE * 2.0.pow(zoom))
    }
}
