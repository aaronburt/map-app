package uk.co.aaronburt.mapapp.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import uk.co.aaronburt.mapapp.BuildConfig
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.update.UpdateState
import uk.co.aaronburt.mapapp.update.UpdatesViewModel

@Composable
internal fun AboutScreen(updates: UpdatesViewModel, onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    var updating by rememberSaveable { mutableStateOf(false) }
    var reading by rememberSaveable { mutableStateOf(false) }

    BackHandler(onBack = onBack)
    if (updating) {
        BackHandler { updating = false }
        UpdatesScreen(updates.state, updates.automatic, updates::act, updates::setAutomaticChecks) { updating = false }
    } else if (reading) {
        BackHandler { reading = false }
        PrivacyScreen { reading = false }
    } else {
        Page(R.string.section_about, onBack) {
            Section(null) {
                Item(stringResource(R.string.updates), onClick = { updating = true }) {
                    if (updates.available) {
                        Text(stringResource(R.string.update_available), color = MaterialTheme.colorScheme.primary)
                    }
                }
                Divider()
                Item(stringResource(R.string.privacy_policy), onClick = { reading = true })
                Divider()
                Item(stringResource(R.string.map_credits), onClick = { uriHandler.openUri("https://www.openstreetmap.org/copyright") })
            }
            Text(
                stringResource(R.string.version, BuildConfig.VERSION_NAME),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
fun UpdatesScreen(
    state: UpdateState,
    automatic: Boolean,
    onAction: () -> Unit,
    onAutomatic: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val version = BuildConfig.VERSION_NAME
    val release = when (state) {
        is UpdateState.Available -> state.release
        is UpdateState.Downloading -> state.release
        is UpdateState.Ready -> state.release
        is UpdateState.DownloadFailed -> state.release
        is UpdateState.Rejected -> state.release
        is UpdateState.InstallFailed -> state.release
        else -> null
    }
    val title = when (state) {
        UpdateState.Idle, UpdateState.Checking -> stringResource(R.string.version, version)
        UpdateState.UpToDate -> stringResource(R.string.up_to_date)
        is UpdateState.Available, is UpdateState.Downloading -> stringResource(R.string.version_available, release!!.version)
        is UpdateState.Ready -> stringResource(R.string.ready_to_install)
        UpdateState.CheckFailed -> stringResource(R.string.check_failed)
        is UpdateState.DownloadFailed -> stringResource(R.string.download_failed)
        is UpdateState.Rejected -> stringResource(R.string.update_rejected)
        is UpdateState.InstallFailed -> stringResource(R.string.install_failed)
    }
    val detail = when (state) {
        UpdateState.Idle, UpdateState.Checking -> stringResource(R.string.check_hint)
        is UpdateState.Ready -> stringResource(R.string.android_will_confirm)
        is UpdateState.Rejected -> stringResource(R.string.not_installed)
        else -> stringResource(R.string.you_have, version)
    }
    val action = when (state) {
        UpdateState.Idle -> R.string.check_for_updates
        UpdateState.Checking -> R.string.checking
        UpdateState.UpToDate -> R.string.check_again
        is UpdateState.Available -> R.string.download_update
        is UpdateState.Downloading -> R.string.downloading
        is UpdateState.Ready -> R.string.install_update
        UpdateState.CheckFailed, is UpdateState.DownloadFailed, is UpdateState.Rejected, is UpdateState.InstallFailed -> R.string.try_again
    }

    Page(R.string.updates, onBack) {
        Section(null) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                    Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (release != null && release.notes.isNotEmpty()) {
                    Column {
                        Text(stringResource(R.string.whats_new), style = MaterialTheme.typography.titleMedium)
                        release.notes.forEach { Text("• $it") }
                    }
                }
                Button(
                    onClick = onAction,
                    enabled = state != UpdateState.Checking && state !is UpdateState.Downloading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(action)) }
            }
        }
        Section(null) {
            Item(
                stringResource(R.string.check_automatically),
                stringResource(R.string.once_a_day),
                modifier = Modifier.toggleable(automatic, role = Role.Switch, onValueChange = onAutomatic),
            ) { Switch(checked = automatic, onCheckedChange = null) }
            Divider()
            Item(
                stringResource(R.string.all_versions),
                "github.com/aaronburt/map-app",
                onClick = { uriHandler.openUri("https://github.com/aaronburt/map-app/releases") },
            )
        }
    }
}
