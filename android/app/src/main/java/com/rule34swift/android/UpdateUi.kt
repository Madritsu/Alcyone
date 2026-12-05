package com.rule34swift.android

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rule34swift.android.data.AppUpdate
import com.rule34swift.android.data.UpdateConfig
import com.rule34swift.android.data.UpdateFailure
import com.rule34swift.android.data.UpdateManager
import com.rule34swift.android.data.UpdateState
import com.rule34swift.android.ui.AppSectionCard

@Composable
private fun failureText(failure: UpdateFailure, detail: String?): String {
    val base = when (failure) {
        UpdateFailure.Network -> stringResource(R.string.update_err_network)
        UpdateFailure.NoRelease -> stringResource(R.string.update_err_no_release)
        UpdateFailure.NoAsset -> stringResource(R.string.update_err_no_asset)
        UpdateFailure.Checksum -> stringResource(R.string.update_err_checksum)
        UpdateFailure.Install -> stringResource(R.string.update_err_install)
    }
    return if (detail.isNullOrBlank() || failure == UpdateFailure.NoRelease || failure == UpdateFailure.NoAsset || failure == UpdateFailure.Checksum) base else "$base\n$detail"
}

/** Starts the update. Android asks once to allow installing apps from this app. */
private fun startUpdate(context: android.content.Context, update: AppUpdate) {
    if (!UpdateManager.canInstallPackages(context)) {
        Toast.makeText(context, R.string.update_allow_installs, Toast.LENGTH_LONG).show()
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return
    }
    UpdateManager.downloadAndInstall(context, update)
}

/** Settings card: current version, manual check and the automatic check switch. */
@Composable
fun UpdateSettingsCard() {
    val context = LocalContext.current
    val state by UpdateManager.state.collectAsState()
    var auto by remember { mutableStateOf(UpdateManager.autoCheckEnabled(context)) }

    AppSectionCard {
        SectionHeader(
            Icons.Rounded.SystemUpdate,
            stringResource(R.string.update_title),
            stringResource(R.string.update_version, UpdateManager.currentVersion(context))
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.update_auto), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.update_auto_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = auto, onCheckedChange = { auto = it; UpdateManager.setAutoCheck(context, it) })
        }
        FilledTonalButton(onClick = { UpdateManager.check(context, manual = true) }, enabled = !UpdateManager.isBusy) {
            if (state is UpdateState.Checking) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp))
            }
            Spacer(Modifier.size(8.dp))
            Text(stringResource(if (state is UpdateState.Checking) R.string.update_checking else R.string.update_check))
        }
    }
}

/** Dialog that follows the update: checking → available → downloading → system installer. */
@Composable
fun UpdatePrompt() {
    val context = LocalContext.current
    val visible by UpdateManager.promptVisible.collectAsState()
    val state by UpdateManager.state.collectAsState()

    // Quiet check at launch (once per 12 hours, only if enabled).
    LaunchedEffect(Unit) { UpdateManager.checkOnLaunch(context) }
    if (!visible) return

    val openReleases = {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${UpdateConfig.REPOSITORY}/releases")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    when (val s = state) {
        is UpdateState.Idle, is UpdateState.Checking -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_checking)) },
            text = { LinearProgressIndicator(Modifier.fillMaxWidth()) },
            confirmButton = {}
        )

        is UpdateState.UpToDate -> AlertDialog(
            onDismissRequest = { UpdateManager.dismiss() },
            title = { Text(stringResource(R.string.update_up_to_date)) },
            text = { Text(stringResource(R.string.update_latest_version, UpdateManager.currentVersion(context))) },
            confirmButton = { TextButton(onClick = { UpdateManager.dismiss() }) { Text(stringResource(R.string.ok)) } }
        )

        is UpdateState.Available -> AlertDialog(
            onDismissRequest = { UpdateManager.dismiss() },
            icon = { Icon(Icons.Rounded.SystemUpdate, null) },
            title = { Text(stringResource(R.string.update_available, s.update.version)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.update_current_size, UpdateManager.currentVersion(context), Formatter.formatShortFileSize(context, s.update.size)),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (s.update.notes.isNotEmpty()) {
                        Text(s.update.notes, Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState()), style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(stringResource(R.string.update_android_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { UpdateManager.skip(context, s.update) }) { Text(stringResource(R.string.update_skip)) }
                }
            },
            confirmButton = { TextButton(onClick = { startUpdate(context, s.update) }) { Text(stringResource(R.string.update_install)) } },
            dismissButton = { TextButton(onClick = { UpdateManager.dismiss() }) { Text(stringResource(R.string.update_later)) } }
        )

        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_downloading, s.update.version)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                    Text("${(s.progress * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {}
        )

        is UpdateState.Installing -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_installing)) },
            text = { Text(stringResource(R.string.update_confirm_system)) },
            confirmButton = {}
        )

        is UpdateState.Failed -> AlertDialog(
            onDismissRequest = { UpdateManager.dismiss() },
            title = { Text(stringResource(R.string.update_failed)) },
            text = { Text(failureText(s.failure, s.detail)) },
            confirmButton = { TextButton(onClick = { UpdateManager.dismiss() }) { Text(stringResource(R.string.close)) } },
            dismissButton = { TextButton(onClick = openReleases) { Text(stringResource(R.string.update_open_releases)) } }
        )
    }
}
