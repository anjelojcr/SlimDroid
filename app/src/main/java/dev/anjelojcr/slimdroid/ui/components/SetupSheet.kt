package dev.anjelojcr.slimdroid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.data.ExecutionBackend
import dev.anjelojcr.slimdroid.shell.SetupHelper
import dev.anjelojcr.slimdroid.shell.SetupStage
import dev.anjelojcr.slimdroid.shell.ShizukuEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupDialog(
    selectedBackend: ExecutionBackend,
    shizukuStage: SetupStage,
    rootAvailable: Boolean,
    isCheckingRoot: Boolean,
    onSelectBackend: (ExecutionBackend) -> Unit,
    onTestRoot: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.setup_title))
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.setup_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = stringResource(R.string.setup_backend_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ExecutionBackend.entries.forEach { backend ->
                        val label = when (backend) {
                            ExecutionBackend.AUTO -> stringResource(R.string.backend_auto)
                            ExecutionBackend.SHIZUKU -> stringResource(R.string.backend_shizuku)
                            ExecutionBackend.ROOT -> stringResource(R.string.backend_root)
                        }
                        FilterChip(
                            selected = selectedBackend == backend,
                            onClick = { onSelectBackend(backend) },
                            label = { Text(label) }
                        )
                    }
                }

                HorizontalDivider()

                // Shizuku section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.setup_shizuku_status),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        StatusPill(
                            label = when (shizukuStage) {
                                SetupStage.READY -> if (ShizukuEngine.isRunningAsRoot()) {
                                    stringResource(R.string.backend_status_shizuku_root)
                                } else {
                                    stringResource(R.string.backend_status_shizuku_adb)
                                }
                                SetupStage.NOT_AUTHORIZED -> stringResource(R.string.setup_btn_request_shizuku)
                                SetupStage.NOT_RUNNING -> stringResource(R.string.state_disabled)
                                SetupStage.NOT_INSTALLED -> stringResource(R.string.state_removed)
                            },
                            tone = when (shizukuStage) {
                                SetupStage.READY -> StatusTone.ACTIVE
                                SetupStage.NOT_AUTHORIZED -> StatusTone.INFO
                                SetupStage.NOT_RUNNING -> StatusTone.WARNING
                                SetupStage.NOT_INSTALLED -> StatusTone.DANGER
                            }
                        )
                    }

                    Text(
                        text = when (shizukuStage) {
                            SetupStage.READY -> stringResource(R.string.setup_stage_ready)
                            SetupStage.NOT_INSTALLED -> stringResource(R.string.setup_stage_not_installed)
                            SetupStage.NOT_RUNNING -> stringResource(R.string.setup_stage_not_running)
                            SetupStage.NOT_AUTHORIZED -> stringResource(R.string.setup_stage_not_authorized)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (shizukuStage) {
                            SetupStage.NOT_INSTALLED -> {
                                Button(onClick = { SetupHelper.openShizukuStore(context) }) {
                                    Text(stringResource(R.string.setup_btn_play_store))
                                }
                                OutlinedButton(onClick = { SetupHelper.openShizukuGithub(context) }) {
                                    Text(stringResource(R.string.setup_btn_github))
                                }
                            }
                            SetupStage.NOT_RUNNING -> {
                                Button(onClick = { SetupHelper.openShizukuApp(context) }) {
                                    Text(stringResource(R.string.setup_btn_open_shizuku))
                                }
                                if (SetupHelper.supportsWirelessDebugging()) {
                                    OutlinedButton(onClick = { SetupHelper.openWirelessDebugging(context) }) {
                                        Text(stringResource(R.string.setup_btn_wireless_debug))
                                    }
                                } else {
                                    OutlinedButton(onClick = { SetupHelper.openDeveloperOptions(context) }) {
                                        Text(stringResource(R.string.setup_btn_dev_options))
                                    }
                                }
                            }
                            SetupStage.NOT_AUTHORIZED -> {
                                Button(onClick = { ShizukuEngine.requestPermission() }) {
                                    Text(stringResource(R.string.setup_btn_request_shizuku))
                                }
                                OutlinedButton(onClick = { SetupHelper.openShizukuApp(context) }) {
                                    Text(stringResource(R.string.setup_btn_open_shizuku))
                                }
                            }
                            SetupStage.READY -> {
                                OutlinedButton(onClick = { SetupHelper.openShizukuApp(context) }) {
                                    Text(stringResource(R.string.setup_btn_open_shizuku))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Direct Root section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.setup_root_status),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        StatusPill(
                            label = if (rootAvailable) {
                                stringResource(R.string.backend_status_direct_root)
                            } else {
                                stringResource(R.string.state_disabled)
                            },
                            tone = if (rootAvailable) StatusTone.ACTIVE else StatusTone.WARNING
                        )
                    }
                    Text(
                        text = if (rootAvailable) {
                            stringResource(R.string.setup_root_available)
                        } else {
                            stringResource(R.string.setup_root_unavailable)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        enabled = !isCheckingRoot,
                        onClick = onTestRoot
                    ) {
                        Text(stringResource(R.string.setup_btn_test_root))
                    }
                }

                HorizontalDivider()

                // PC ADB Companion note
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setup_adb_section_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.setup_adb_section_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
