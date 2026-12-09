package dev.anjelojcr.slimdroid.ui.components

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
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
    val cs = MaterialTheme.colorScheme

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
        shape = RoundedCornerShape(28.dp),
        containerColor = cs.surfaceContainerHigh,
        icon = {
            val badgeShape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(badgeShape)
                    .background(cs.primary.copy(alpha = 0.16f))
                    .border(1.dp, cs.primary.copy(alpha = 0.32f), badgeShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.updater_current_version, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant
                        )
                        if (result is UpdateCheckResult.UpdateAvailable) {
                            StatusPill(
                                label = "→ ${result.release.tagName}",
                                tone = StatusTone.ACTIVE
                            )
                        }
                    }
                }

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
                                StatusPill(
                                    label = Formatter.formatShortFileSize(context, release.apkSizeBytes),
                                    tone = StatusTone.INFO
                                )
                            }
                        }

                        if (release.changelog.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.updater_changelog_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary
                            )
                            Surface(
                                color = cs.surfaceContainerLowest,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = release.changelog,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface.copy(alpha = 0.9f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 170.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp)
                                )
                            }
                        }

                        if (release.apkDownloadUrl == null) {
                            Text(
                                text = stringResource(R.string.updater_no_apk_asset),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        }

                        if (isDownloading) {
                            val (done, total) = progressPair
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cs.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (total > 0L) {
                                        val fraction = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                        val pct = (fraction * 100f).toInt()
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${Formatter.formatShortFileSize(context, done)} / ${Formatter.formatShortFileSize(context, total)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant
                                            )
                                            Text(
                                                text = "$pct%",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.primary
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { fraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                        )
                                        Text(
                                            text = "${stringResource(R.string.updater_downloading)} ${Formatter.formatShortFileSize(context, done)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else if (isInstallingSilent) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                                Text(
                                    text = stringResource(R.string.updater_installing_silent),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary
                                )
                            }
                        }

                        actionError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        }

                        if (release.apkDownloadUrl != null) {
                            Button(
                                onClick = { downloadAndInstall(release, silent = false) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (downloadedFile?.exists() == true) {
                                        stringResource(R.string.updater_btn_install_ready)
                                    } else {
                                        stringResource(R.string.updater_btn_download_install)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (hasPrivilege) {
                                FilledTonalButton(
                                    onClick = { downloadAndInstall(release, silent = true) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = cs.tertiary.copy(alpha = 0.16f),
                                        contentColor = cs.tertiary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                ) {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(R.string.updater_btn_silent_install),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        FilledTonalButton(
                            onClick = { AppUpdater.openReleasePage(context, release.htmlUrl) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = cs.surfaceContainer,
                                contentColor = cs.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.updater_btn_open_github),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    result is UpdateCheckResult.UpToDate -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.tertiary.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = cs.tertiary
                                )
                                Text(
                                    text = stringResource(R.string.updater_up_to_date, result.currentVersion),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { AppUpdater.openReleasePage(context) },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = cs.surfaceContainer,
                                contentColor = cs.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.updater_btn_open_github))
                        }
                    }

                    result is UpdateCheckResult.Error -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.errorContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = cs.error
                                )
                                Text(
                                    text = stringResource(R.string.updater_error_prefix, result.message),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.error
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { AppUpdater.openReleasePage(context) },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = cs.surfaceContainer,
                                contentColor = cs.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.updater_btn_open_github))
                        }
                    }

                    else -> {
                        Text(
                            text = stringResource(R.string.updater_card_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!isChecking && result !is UpdateCheckResult.UpdateAvailable) {
                Button(
                    onClick = onRecheck,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(999.dp)
                ) {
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
