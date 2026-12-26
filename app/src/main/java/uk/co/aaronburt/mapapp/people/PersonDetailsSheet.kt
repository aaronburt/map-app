package uk.co.aaronburt.mapapp.people

import android.icu.util.MeasureUnit
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import uk.co.aaronburt.mapapp.R

private const val MPH_PER_METRE_SECOND = 2.236936
private const val KMH_PER_METRE_SECOND = 3.6
private const val FEET_PER_METRE = 3.28084

private val points = listOf(
    R.string.north,
    R.string.north_east,
    R.string.east,
    R.string.south_east,
    R.string.south,
    R.string.south_west,
    R.string.west,
    R.string.north_west,
)

private class Tile(
    @StringRes val label: Int,
    val value: String,
    @DrawableRes val icon: Int,
    val level: Float? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailsSheet(person: Person, household: Household, offline: Boolean, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Face(person, Markers.colors(household).getValue(person.id), 64.dp)
                Column {
                    Text(person.name, style = MaterialTheme.typography.titleLarge)
                    val place = placeText(person)
                    val distance = homeDistanceText(person, household.home)
                    Text(
                        if (distance == null) place else stringResource(R.string.place_and_distance, place, distance),
                        style = MaterialTheme.typography.bodyMedium,
                        color = quiet,
                    )
                    Text(
                        if (offline) lastUpdatedText(person.updated) else agoText(person.updated),
                        style = MaterialTheme.typography.bodySmall,
                        color = quiet,
                    )
                }
            }
            val tiles = tiles(person.extras)
            tiles.chunked(2).forEach { pair ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { DetailTile(it, Modifier.weight(1f).fillMaxHeight()) }
                }
            }
            person.extras.address?.let {
                DetailTile(Tile(R.string.address, it, R.drawable.ic_pin), Modifier.fillMaxWidth())
            }
            if (tiles.isEmpty() && person.extras.address == null) {
                Text(stringResource(R.string.no_details), color = quiet, modifier = Modifier.padding(14.dp))
            }
        }
    }
}

@Composable
private fun tiles(extras: Extras): List<Tile> {
    val miles = usesMiles()
    val length = if (miles) MeasureUnit.FOOT else MeasureUnit.METER
    fun metres(value: Double) = if (miles) value * FEET_PER_METRE else value
    return listOfNotNull(
        extras.battery?.let {
            val text = stringResource(if (extras.charging) R.string.percent_charging else R.string.percent, it)
            Tile(R.string.battery, text, if (extras.charging) R.drawable.ic_bolt else R.drawable.ic_battery, it / 100f)
        },
        extras.activity?.let { Tile(R.string.activity, it, R.drawable.ic_walk) },
        extras.speed?.let {
            val speed = if (miles) {
                measureText(it * MPH_PER_METRE_SECOND, MeasureUnit.MILE_PER_HOUR)
            } else {
                measureText(it * KMH_PER_METRE_SECOND, MeasureUnit.KILOMETER_PER_HOUR)
            }
            Tile(R.string.speed, speed, R.drawable.ic_speed)
        },
        extras.heading?.let { Tile(R.string.heading, stringResource(points[compassPoint(it)]), R.drawable.ic_compass) },
        extras.accuracy?.let { Tile(R.string.accuracy, measureText(metres(it), length), R.drawable.ic_target) },
        extras.altitude?.let { Tile(R.string.altitude, measureText(metres(it), length), R.drawable.ic_mountain) },
    )
}

@Composable
private fun DetailTile(tile: Tile, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(colors.surfaceContainerHighest)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(painterResource(tile.icon), null, Modifier.size(16.dp), colors.onSurfaceVariant)
            Text(stringResource(tile.label), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Text(tile.value, style = MaterialTheme.typography.titleMedium)
        tile.level?.let { level ->
            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).clip(MaterialTheme.shapes.small).background(colors.outlineVariant)) {
                Box(Modifier.fillMaxWidth(level).height(4.dp).background(colors.primary))
            }
        }
    }
}
