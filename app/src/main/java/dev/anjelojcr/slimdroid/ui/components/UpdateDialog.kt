package dev.anjelojcr.slimdroid.ui.components

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.BuildConfig
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppUpdater
import dev.anjelojcr.slimdroid.core.ReleaseInfo
import dev.anjelojcr.slimdroid.core.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateDialog(
    isChecking: Boolean,
    result: UpdateCheckResult?,
    hasPrivilege: Boolean,
    onRecheck: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isDownloading by remember { mutableStateOf(false) }
    var isInstallingSilent by remember { mutableStateOf(false) }
    var downloadedFile by remember(result) { mutableStateOf<File?>(null) }
    var actionError by remember(result) { mutableStateOf<String?>(null) }
    val progressFlow = remember(result) { MutableStateFlow(0L to 0L) }
    val progressPair by progressFlow.collectAsState()

    val isBusy = isChecking || isDownloading || isInstallingSilent

    fun launchInstallFlow(apkFile: File) {
        if (!AppUpdater.canRequestPackageInstalls(context)) {
            Toast.makeText(context, R.string.updater_allow_unknown_sources, Toast.LENGTH_LONG).show()
            AppUpdater.openUnknownSourcesSettings(context)
            return
        }
        val launched = AppUpdater.launchSystemInstaller(context, apkFile)
        if (!launched) {
            actionError = context.getString(R.string.updater_installer_error)
        }
    }

    fun downloadAndInstall(release: ReleaseInfo, silent: Boolean) {
        if (isBusy) return
        scope.launch {
            actionError = null
            var apk = downloadedFile?.takeIf { it.exists() && it.length() > 0L }
            if (apk == null) {
                isDownloading = true
                progressFlow.value = 0L to release.apkSizeBytes
                apk = withContext(Dispatchers.IO) {
                    AppUpdater.downloadApk(context, release) { done, total ->
                        progressFlow.value = done to total
                    }
                }
                isDownloading = false
                if (apk == null) {
                    actionError = context.getString(R.string.updater_download_failed)
                    return@launch
                }
                downloadedFile = apk
            }

            if (silent) {
                isInstallingSilent = true
                val ok = withContext(Dispatchers.IO) { AppUpdater.installSilently(apk) }
                isInstallingSilent = false
                if (ok) {
                    Toast.makeText(context, R.string.updater_silent_success, Toast.LENGTH_LONG).show()
                    onDismiss()
                } else {
                    Toast.makeText(context, R.string.updater_silent_failed, Toast.LENGTH_LONG).show()
                    launchInstallFlow(apk)
                }
            } else {
                launchInstallFlow(apk)
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.updater_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.updater_current_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when {
                    isChecking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = stringResource(R.string.updater_checking),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    result is UpdateCheckResult.UpdateAvailable -> {
                        val release = result.release
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(
                                label = stringResource(R.string.updater_new_version_available, release.tagName),
                                tone = StatusTone.ACTIVE
                            )
                            if (release.apkSizeBytes > 0L) {
                                Text(
                                    text = Formatter.formatShortFileSize(context, release.apkSizeBytes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (release.changelog.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.updater_changelog_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = release.changelog,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 180.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(10.dp)
                                )
                            }
                        }

                        if (release.apkDownloadUrl == null) {
                            Text(
                                text = stringResource(R.string.updater_no_apk_asset),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (isDownloading) {
                            val (done, total) = progressPair
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (total > 0L) {
                                    val fraction = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    val pct = (fraction * 100f).toInt()
                                    Text(
                                        text = "${stringResource(R.string.updater_downloading)} ${Formatter.formatShortFileSize(context, done)} / ${Formatter.formatShortFileSize(context, total)} ($pct%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    Text(
                                        text = "${stringResource(R.string.updater_downloading)} ${Formatter.formatShortFileSize(context, done)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else if (isInstallingSilent) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = stringResource(R.string.updater_installing_silent),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        actionError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (release.apkDownloadUrl != null) {
                            Button(
                                onClick = { downloadAndInstall(release, silent = false) },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (downloadedFile?.exists() == true) {
                                        stringResource(R.string.updater_btn_install_ready)
                                    } else {
                                        stringResource(R.string.updater_btn_download_install)
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (hasPrivilege) {
                                OutlinedButton(
                                    onClick = { downloadAndInstall(release, silent = true) },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        stringResource(R.string.updater_btn_silent_install),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { AppUpdater.openReleasePage(context, release.htmlUrl) },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.updater_btn_open_github))
                        }
                    }

                    result is UpdateCheckResult.UpToDate -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.updater_up_to_date, result.currentVersion),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        OutlinedButton(
                            onClick = { AppUpdater.openReleasePage(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.updater_btn_open_github))
                        }
                    }

                    result is UpdateCheckResult.Error -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = stringResource(R.string.updater_error_prefix, result.message),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        OutlinedButton(
                            onClick = { AppUpdater.openReleasePage(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.updater_btn_open_github))
                        }
                    }

                    else -> {
                        Text(
                            text = stringResource(R.string.updater_card_subtitle),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!isChecking && result !is UpdateCheckResult.UpdateAvailable) {
                Button(onClick = onRecheck, enabled = !isBusy) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.updater_btn_check_again))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
