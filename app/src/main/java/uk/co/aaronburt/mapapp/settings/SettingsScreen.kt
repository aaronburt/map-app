package uk.co.aaronburt.mapapp.settings

import android.security.KeyChain
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.home.Session
import uk.co.aaronburt.mapapp.lock.SecurityViewModel
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.map.ThemeSheet
import uk.co.aaronburt.mapapp.people.Face
import uk.co.aaronburt.mapapp.people.Household
import uk.co.aaronburt.mapapp.people.Markers
import uk.co.aaronburt.mapapp.people.usesMiles
import uk.co.aaronburt.mapapp.ui.AppTheme
import uk.co.aaronburt.mapapp.ui.Appearance
import uk.co.aaronburt.mapapp.ui.LocalAppearance
import uk.co.aaronburt.mapapp.update.UpdatesViewModel

@Composable
fun SettingsScreen(
    preferences: MapPreferences,
    session: Session,
    security: SecurityViewModel,
    updates: UpdatesViewModel,
    household: Household?,
    onMiles: (Boolean) -> Unit,
    onAppearance: (Appearance) -> Unit,
    onHidden: (Set<String>) -> Unit,
    onCertificate: (String?) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    val activity = LocalActivity.current
    var theme by remember { mutableStateOf(preferences.theme) }
    var picking by rememberSaveable { mutableStateOf(false) }

    var securing by rememberSaveable { mutableStateOf(false) }
    var serving by rememberSaveable { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    var styling by rememberSaveable { mutableStateOf(false) }
    val appearance = LocalAppearance.current

    BackHandler(onBack = onBack)
    LaunchedEffect(activity) { activity?.reportFullyDrawn() }

    AppTheme(theme) {
        if (securing) {
            SecurityScreen(security, onSignOut, onBack = { securing = false })
        } else if (serving) {
            MapServerScreen(preferences, onBack = { serving = false })
        } else if (styling) {
            AppearanceScreen(appearance, onAppearance, onBack = { styling = false })
        } else if (about) {
            AboutScreen(updates, onBack = { about = false })
        } else {
            Page(R.string.settings, onBack) {
                Section(R.string.section_map) {
                    Item(stringResource(R.string.map_theme), onClick = { picking = true }) {
                        Text(stringResource(theme.label), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Divider()
                    Item(stringResource(R.string.distances)) { Units(usesMiles(), onMiles) }
                    Divider()
                    Item(stringResource(R.string.map_server), onClick = { serving = true })
                }
                if (household != null && household.people.isNotEmpty()) {
                    Section(R.string.section_show) {
                        val colors = Markers.colors(household)
                        household.people.forEachIndexed { index, person ->
                            if (index > 0) Divider()
                            val shown = person.id !in household.hidden
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .toggleable(shown, role = Role.Switch) {
                                        onHidden(if (it) household.hidden - person.id else household.hidden + person.id)
                                    }
                                    .heightIn(min = 56.dp)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Face(person, colors.getValue(person.id), 30.dp)
                                Text(person.name, Modifier.weight(1f))
                                Switch(checked = shown, onCheckedChange = null)
                            }
                        }
                    }
                }
                Section(null) {
                    Item(stringResource(R.string.appearance), onClick = { styling = true }) {
                        Text(
                            stringResource(appearance.colours?.label ?: defaultColours()),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Section(R.string.section_home_assistant) {
                    Item(stringResource(R.string.address), session.server.toString().removeSuffix("/")) {
                        TextButton(onSignOut) { Text(stringResource(R.string.change)) }
                    }
                    Divider()
                    Item(stringResource(R.string.client_certificate), session.certificate ?: stringResource(R.string.no_certificate)) {
                        TextButton(
                            onClick = {
                                activity?.let {
                                    KeyChain.choosePrivateKeyAlias(
                                        it,
                                        onCertificate,
                                        null,
                                        null,
                                        session.server.host,
                                        session.server.port,
                                        session.certificate,
                                    )
                                }
                            },
                        ) { Text(stringResource(if (session.certificate == null) R.string.choose else R.string.change)) }
                    }
                    Divider()
                    Item(stringResource(R.string.security), onClick = { securing = true })
                }
                Section(null) {
                    Item(stringResource(R.string.section_about), onClick = { about = true }) {
                        if (updates.available) {
                            Text(stringResource(R.string.update_available), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        if (picking) {
            ThemeSheet(
                selected = theme,
                onSelect = {
                    theme = it
                    preferences.theme = it
                },
                onDismiss = { picking = false },
            )
        }
    }
}

@Composable
internal fun Page(title: Int, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
                Text(
                    stringResource(title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            content()
        }
    }
}

@Composable
internal fun Section(title: Int?, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() },
            )
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
internal fun Divider() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
internal fun Item(
    title: String,
    detail: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Units(miles: Boolean, onMiles: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow {
        listOf(false to R.string.kilometres, true to R.string.miles).forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = miles == value,
                onClick = { onMiles(value) },
                shape = SegmentedButtonDefaults.itemShape(index, 2),
            ) { Text(stringResource(label)) }
        }
    }
}
