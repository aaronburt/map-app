package uk.co.aaronburt.mapapp.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.lock.LockPolicy
import uk.co.aaronburt.mapapp.lock.SecurityViewModel
import uk.co.aaronburt.mapapp.lock.authenticate

@Composable
fun SecurityScreen(security: SecurityViewModel, onSignOut: () -> Unit, onBack: () -> Unit) {
    val activity = LocalActivity.current
    val canLock = security.canLock()

    BackHandler(onBack = onBack)

    Page(R.string.security, onBack) {
        Section(null) {
            val toggle = {
                val enable = !security.lockEnabled
                activity?.let { authenticate(it, security) { security.enableLock(enable) } }
                Unit
            }
            Item(
                stringResource(R.string.app_lock),
                stringResource(if (canLock) R.string.app_lock_detail else R.string.app_lock_unavailable),
                onClick = toggle.takeIf { canLock },
            ) { Switch(checked = security.lockEnabled && canLock, onCheckedChange = null) }
            if (security.lockEnabled && canLock) {
                Divider()
                Choice(
                    R.string.lock_after,
                    LockPolicy.lockMinutes,
                    security.lockMinutes,
                    { lockText(it) },
                    security::chooseLockMinutes,
                )
            }
            Divider()
            Choice(
                R.string.sign_out_automatically,
                LockPolicy.signOutDays,
                security.signOutDays,
                { signOutText(it) },
                security::chooseSignOutDays,
            )
        }
        Section(null) { Item(stringResource(R.string.sign_out), onClick = onSignOut) }
    }
}

@Composable
private fun Choice(
    title: Int,
    options: List<Int>,
    selected: Int,
    label: @Composable (Int) -> String,
    onChoose: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Item(stringResource(title), label(selected), onClick = { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = {
                        open = false
                        onChoose(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun lockText(minutes: Int): String =
    if (minutes == 0) stringResource(R.string.immediately) else pluralStringResource(R.plurals.minutes, minutes, minutes)

@Composable
private fun signOutText(days: Int): String =
    if (days == 0) stringResource(R.string.never) else pluralStringResource(R.plurals.after_days_unused, days, days)
