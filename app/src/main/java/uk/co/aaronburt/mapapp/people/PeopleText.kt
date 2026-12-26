package uk.co.aaronburt.mapapp.people

import android.graphics.Bitmap
import android.icu.text.MeasureFormat
import android.icu.text.NumberFormat
import android.icu.util.LocaleData
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.icu.util.ULocale
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import uk.co.aaronburt.mapapp.R

val LocalMiles = compositionLocalOf<Boolean?> { null }
val LocalPictures = compositionLocalOf<Map<String, Bitmap>> { emptyMap() }

@Composable
fun usesMiles(): Boolean = LocalMiles.current ?: regionUsesMiles()

@Composable
private fun regionUsesMiles(): Boolean {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) {
        LocaleData.getMeasurementSystem(ULocale.forLocale(locale)) != LocaleData.MeasurementSystem.SI
    }
}

@Composable
fun distanceText(distance: Distance): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) {
        val numbers = NumberFormat.getInstance(locale).apply { maximumFractionDigits = 1 }
        MeasureFormat.getInstance(ULocale.forLocale(locale), MeasureFormat.FormatWidth.SHORT, numbers)
    }
    val unit = when (distance.unit) {
        DistanceUnit.Metre -> MeasureUnit.METER
        DistanceUnit.Kilometre -> MeasureUnit.KILOMETER
        DistanceUnit.Foot -> MeasureUnit.FOOT
        DistanceUnit.Mile -> MeasureUnit.MILE
    }
    return format.format(Measure(distance.value, unit))
}

@Composable
fun placeText(person: Person): String = when (person.state) {
    "home" -> stringResource(R.string.home)
    "not_home" -> stringResource(R.string.away)
    "", "unknown", "unavailable" -> stringResource(R.string.unknown_place)
    else -> person.state
}

@Composable
fun homeDistanceText(person: Person, home: Location?): String? {
    if (person.isHome) return stringResource(R.string.here)
    val metres = person.location?.let { home?.metresTo(it) } ?: return null
    return distanceText(Distance.of(metres, usesMiles()))
}

@Composable
fun agoText(updated: Long): String {
    val now by produceState(System.currentTimeMillis(), updated) {
        while (true) {
            value = System.currentTimeMillis()
            delay(20.seconds)
        }
    }
    if (now - updated < DateUtils.MINUTE_IN_MILLIS) return stringResource(R.string.now)
    return DateUtils.getRelativeTimeSpanString(
        updated,
        now,
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()
}

@Composable
fun lastUpdatedText(updated: Long): String {
    val day = if (DateUtils.isToday(updated)) 0 else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    val time = DateUtils.formatDateTime(LocalContext.current, updated, DateUtils.FORMAT_SHOW_TIME or day)
    return stringResource(R.string.last_updated, time)
}

@Composable
fun measureText(value: Double, unit: MeasureUnit): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) {
        MeasureFormat.getInstance(ULocale.forLocale(locale), MeasureFormat.FormatWidth.SHORT)
    }
    return format.format(Measure(value.roundToLong(), unit))
}
