package uk.co.aaronburt.mapapp.people

import java.math.BigDecimal
import java.net.URLEncoder

fun geoLink(location: Location, label: String): String {
    val point = "${location.latitude.plain()},${location.longitude.plain()}"
    val name = URLEncoder.encode(label, "UTF-8").replace("+", "%20")
    return "geo:$point?q=$point($name)"
}

private fun Double.plain() = BigDecimal.valueOf(this).toPlainString()
