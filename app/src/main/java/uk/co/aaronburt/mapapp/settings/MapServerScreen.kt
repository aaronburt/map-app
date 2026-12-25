package uk.co.aaronburt.mapapp.settings

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.USER_AGENT
import uk.co.aaronburt.mapapp.map.MapPreferences
import uk.co.aaronburt.mapapp.map.TileCache
import uk.co.aaronburt.mapapp.map.TileCheck
import uk.co.aaronburt.mapapp.map.TileServer

@Composable
fun MapServerScreen(preferences: MapPreferences, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var custom by remember { mutableStateOf(preferences.customTiles) }
    var address by remember { mutableStateOf(preferences.tilesAddress) }
    var credit by remember { mutableStateOf(preferences.tilesCredit) }
    var result by remember { mutableStateOf<Int?>(null) }
    var testing by remember { mutableStateOf(false) }
    var used by remember { mutableStateOf(TileCache.usedBytes(context)) }
    var limit by remember { mutableIntStateOf(preferences.cacheLimit) }

    BackHandler(onBack = onBack)

    fun choose(value: Boolean) {
        custom = value
        preferences.customTiles = value
    }

    fun test() {
        val url = TileServer.parse(address)
        if (url == null) {
            result = R.string.address_invalid
            return
        }
        testing = true
        result = null
        scope.launch {
            val check = withContext(Dispatchers.IO) {
                val http = OkHttpClient.Builder()
                    .addInterceptor { it.proceed(it.request().newBuilder().header("User-Agent", USER_AGENT).build()) }
                    .build()
                TileServer.check(http, url)
            }
            result = when (check) {
                TileCheck.Connected -> R.string.connected
                TileCheck.Unreachable -> R.string.unreachable
                TileCheck.NotShortbread -> R.string.not_shortbread
            }
            testing = false
        }
    }

    Page(R.string.map_server, onBack) {
        Section(null) {
            Column(Modifier.selectableGroup()) {
                Server(R.string.openstreetmap, R.string.standard, !custom) { choose(false) }
                Divider()
                Server(R.string.own_server, R.string.needs_shortbread, custom) { choose(true) }
            }
        }
        if (custom) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        preferences.tilesAddress = it
                        result = null
                    },
                    label = { Text(stringResource(R.string.server_address)) },
                    placeholder = { Text("https://") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = credit,
                    onValueChange = {
                        credit = it
                        preferences.tilesCredit = it
                    },
                    label = { Text(stringResource(R.string.credit_on_map)) },
                    supportingText = { Text(stringResource(R.string.optional)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = ::test, enabled = !testing, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.test))
                }
                result?.let {
                    Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                Text(
                    stringResource(R.string.server_sees),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Section(R.string.saved_map) {
            Item(stringResource(R.string.space_used), Formatter.formatShortFileSize(context, used)) {
                TextButton({ TileCache.clear(context) { used = TileCache.usedBytes(context) } }) {
                    Text(stringResource(R.string.clear))
                }
            }
            Divider()
            Choice(
                R.string.size_limit,
                TileCache.limits,
                limit,
                { stringResource(R.string.megabytes, it) },
            ) {
                limit = it
                preferences.cacheLimit = it
                TileCache.limit(context, it) { used = TileCache.usedBytes(context) }
            }
        }
    }
}

@Composable
private fun Server(title: Int, detail: Int, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Column {
            Text(stringResource(title))
            Text(
                stringResource(detail),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
