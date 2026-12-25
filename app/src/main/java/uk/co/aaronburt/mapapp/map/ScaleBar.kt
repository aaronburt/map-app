package uk.co.aaronburt.mapapp.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import uk.co.aaronburt.mapapp.people.Distance
import uk.co.aaronburt.mapapp.people.distanceText
import uk.co.aaronburt.mapapp.people.usesMiles

private const val MAX_WIDTH = 100.0

@Composable
fun ScaleBar(position: MapPosition, modifier: Modifier = Modifier) {
    val metresPerDp = Distance.metresPerDp(position.latitude, position.zoom)
    val distance = Distance.scale(metresPerDp, MAX_WIDTH, usesMiles())
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(start = 9.dp, top = 5.dp, end = 9.dp, bottom = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(distanceText(distance), style = MaterialTheme.typography.bodySmall)
            Box(
                Modifier
                    .width((distance.metres / metresPerDp).dp)
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.onSurface),
            )
        }
    }
}
