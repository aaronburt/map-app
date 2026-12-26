package uk.co.aaronburt.mapapp.settings

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.map.MapTheme
import uk.co.aaronburt.mapapp.ui.Appearance
import uk.co.aaronburt.mapapp.ui.Look
import uk.co.aaronburt.mapapp.ui.toComposeColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(appearance: Appearance, onChange: (Appearance) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Page(R.string.appearance, onBack) {
        if (appearance.colours == null) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                Look.entries.forEachIndexed { index, look ->
                    SegmentedButton(
                        selected = appearance.look == look,
                        onClick = { onChange(appearance.copy(look = look)) },
                        shape = SegmentedButtonDefaults.itemShape(index, Look.entries.size),
                    ) { Text(stringResource(look.label)) }
                }
            }
        }
        Section(R.string.colours) {
            (listOf(null) + MapTheme.entries).forEachIndexed { index, theme ->
                if (index > 0) Divider()
                val selected = appearance.colours == theme
                Item(
                    stringResource(theme?.label ?: defaultColours()),
                    modifier = Modifier.selectable(selected, role = Role.RadioButton) {
                        onChange(appearance.copy(colours = theme))
                    },
                ) {
                    if (theme != null) Swatch(theme)
                    RadioButton(selected = selected, onClick = null)
                }
            }
        }
    }
}

internal fun defaultColours(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) R.string.wallpaper_colours else R.string.standard

@Composable
private fun Swatch(theme: MapTheme) {
    val surface = theme.ui.surface.toComposeColor()
    val accent = theme.ui.accent.toComposeColor()
    Box(
        Modifier
            .size(28.dp)
            .background(Brush.linearGradient(0.5f to surface, 0.5f to accent), CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
}
