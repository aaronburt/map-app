package uk.co.aaronburt.mapapp.lock

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import uk.co.aaronburt.mapapp.R

@Composable
fun LockScreen(security: SecurityViewModel, onSignOut: () -> Unit) {
    val activity = LocalActivity.current
    val unlock = { activity?.let { authenticate(it, security, security::unlock) } }
    var asked by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(activity) {
        if (!asked) {
            asked = true
            unlock()
        }
        onPauseOrDispose {}
    }

    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Button(onClick = { unlock() }) { Text(stringResource(R.string.unlock)) }
            TextButton(onSignOut) { Text(stringResource(R.string.sign_out)) }
        }
    }
}
