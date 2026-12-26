package uk.co.aaronburt.mapapp.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import uk.co.aaronburt.mapapp.R

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Page(R.string.privacy_policy, onBack) {
        Section(null) {
            Text(
                stringResource(R.string.privacy_summary),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
            )
        }
        Section(R.string.privacy_shared) {
            Item(stringResource(R.string.privacy_home), stringResource(R.string.privacy_home_data))
            Divider()
            Item(stringResource(R.string.privacy_map), stringResource(R.string.privacy_map_data))
            Divider()
            Item(stringResource(R.string.privacy_github), stringResource(R.string.privacy_github_data))
        }
        Text(stringResource(R.string.privacy_rest), Modifier.padding(horizontal = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Section(R.string.questions) {
            Item(
                stringResource(R.string.ask_on_github),
                onClick = { uriHandler.openUri("https://github.com/aaronburt/map-app/issues") },
            )
        }
        Text(
            stringResource(R.string.privacy_updated),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
