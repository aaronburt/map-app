package uk.co.aaronburt.mapapp.home

import android.security.KeyChain
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.map.MapTheme
import uk.co.aaronburt.mapapp.ui.AppTheme

@Composable
fun SignInScreen(model: SignInViewModel, openBrowser: (String) -> Unit) {
    val activity = LocalActivity.current
    var advanced by rememberSaveable { mutableStateOf(model.certificate != null) }

    val expanded = stringResource(R.string.expanded)
    val collapsed = stringResource(R.string.collapsed)

    LaunchedEffect(activity) { activity?.reportFullyDrawn() }

    AppTheme(if (isSystemInDarkTheme()) MapTheme.Midnight else MapTheme.Daylight) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 28.dp, vertical = 24.dp)) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Spacer(Modifier.height(24.dp))
                    Text(stringResource(R.string.sign_in_title), style = MaterialTheme.typography.headlineLarge)
                    Text(
                        stringResource(R.string.sign_in_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = model.address,
                        onValueChange = model::typeAddress,
                        label = { Text(stringResource(R.string.home_address)) },
                        placeholder = { Text("https://") },
                        isError = model.error != null,
                        supportingText = model.error?.let { message ->
                            {
                                Text(
                                    stringResource(message),
                                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                )
                            }
                        },
                        singleLine = true,
                        enabled = !model.busy,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                        keyboardActions = KeyboardActions(onGo = { model.signIn(openBrowser) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        onClick = { advanced = !advanced },
                        modifier = Modifier.semantics { stateDescription = if (advanced) expanded else collapsed },
                    ) {
                        Text(stringResource(R.string.advanced_settings))
                        Icon(
                            painterResource(R.drawable.ic_expand),
                            contentDescription = null,
                            modifier = Modifier.padding(start = 6.dp).size(20.dp).rotate(if (advanced) 180f else 0f),
                        )
                    }
                    AnimatedVisibility(advanced) {
                        CertificateChoice(model.certificate, enabled = !model.busy) {
                            activity?.let {
                                val server = ServerAddress.parse(model.address)
                                KeyChain.choosePrivateKeyAlias(
                                    it,
                                    model::chooseCertificate,
                                    null,
                                    null,
                                    server?.host,
                                    server?.port ?: -1,
                                    model.certificate,
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = { model.signIn(openBrowser) },
                    enabled = !model.busy && model.address.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    if (model.busy) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.sign_in))
                    }
                }
            }
        }
        model.warningFor?.let { server ->
            PlainHttpWarning(
                address = server.toString().removeSuffix("/"),
                onAccept = { model.acceptWarning(openBrowser) },
                onDismiss = model::dismissWarning,
            )
        }
    }
}

@Composable
private fun CertificateChoice(certificate: String?, enabled: Boolean, onChoose: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.client_certificate), style = MaterialTheme.typography.titleSmall)
        OutlinedButton(
            onClick = onChoose,
            enabled = enabled,
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(
                certificate ?: stringResource(R.string.no_certificate),
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(stringResource(if (certificate == null) R.string.choose else R.string.change))
        }
        Text(
            stringResource(R.string.certificate_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlainHttpWarning(address: String, onAccept: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.http_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(address)
                Text(stringResource(R.string.http_risk))
                Text(stringResource(R.string.http_vpn))
                Text(stringResource(R.string.http_once), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onAccept) { Text(stringResource(R.string.http_accept)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.go_back)) } },
    )
}
