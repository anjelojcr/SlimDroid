package dev.anjelojcr.slimdroid.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.data.ExecutionBackend
import dev.anjelojcr.slimdroid.shell.SetupHelper
import dev.anjelojcr.slimdroid.shell.SetupStage
import dev.anjelojcr.slimdroid.shell.ShizukuEngine
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import dev.anjelojcr.slimdroid.ui.theme.SlimDroidTheme

@OptIn(ExperimentalMaterial3Api::class)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                width = 36.dp,
                height = 4.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
            )
        }
    ) {
        SetupSheetContent(
            selectedBackend = selectedBackend,
            shizukuStage = shizukuStage,
            rootAvailable = rootAvailable,
            isCheckingRoot = isCheckingRoot,
            onSelectBackend = onSelectBackend,
            onTestRoot = onTestRoot,
            onDismiss = onDismiss
        )
    }
}

@Composable
internal fun SetupSheetContent(
    selectedBackend: ExecutionBackend,
    shizukuStage: SetupStage,
    rootAvailable: Boolean,
    isCheckingRoot: Boolean,
    onSelectBackend: (ExecutionBackend) -> Unit,
    onTestRoot: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. SHEET HEADER
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SetupIconBox(
                    icon = Icons.Filled.AdminPanelSettings,
                    accent = cs.primary,
                    size = 48.dp,
                    iconSize = 25.dp,
                    withBorder = true
                )
                Text(
                    text = stringResource(R.string.setup_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.setup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant
            )
        }

        // 2. EXECUTION ENGINE 3-COLUMN TACTILE SELECTOR
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.setup_backend_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = cs.primary,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EngineOptionTile(
                    icon = Icons.Filled.Bolt,
                    label = tr("Auto", "Auto"),
                    selected = selectedBackend == ExecutionBackend.AUTO,
                    onClick = { onSelectBackend(ExecutionBackend.AUTO) },
                    modifier = Modifier.weight(1f)
                )
                EngineOptionTile(
                    icon = Icons.Filled.Shield,
                    label = "Shizuku",
                    selected = selectedBackend == ExecutionBackend.SHIZUKU,
                    onClick = { onSelectBackend(ExecutionBackend.SHIZUKU) },
                    modifier = Modifier.weight(1f)
                )
                EngineOptionTile(
                    icon = Icons.Filled.Terminal,
                    label = "Root (su)",
                    selected = selectedBackend == ExecutionBackend.ROOT,
                    onClick = { onSelectBackend(ExecutionBackend.ROOT) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. SHIZUKU STATUS HERO CARD
        val shizukuAccent = when (shizukuStage) {
            SetupStage.READY -> cs.tertiary
            SetupStage.NOT_AUTHORIZED -> cs.primary
            SetupStage.NOT_RUNNING -> CategoryAccents.Automation
            SetupStage.NOT_INSTALLED -> cs.error
        }
        val shizukuPillLabel = when (shizukuStage) {
            SetupStage.READY -> if (!isPreview && ShizukuEngine.isRunningAsRoot()) {
                stringResource(R.string.backend_status_shizuku_root)
            } else {
                stringResource(R.string.backend_status_shizuku_adb)
            }
            SetupStage.NOT_AUTHORIZED -> tr("Sin autorizar", "Unauthorized")
            SetupStage.NOT_RUNNING -> tr("Detenido", "Stopped")
            SetupStage.NOT_INSTALLED -> tr("No instalado", "Not installed")
        }
        val shizukuBody = when (shizukuStage) {
            SetupStage.READY -> stringResource(R.string.setup_stage_ready)
            SetupStage.NOT_INSTALLED -> stringResource(R.string.setup_stage_not_installed)
            SetupStage.NOT_RUNNING -> stringResource(R.string.setup_stage_not_running)
            SetupStage.NOT_AUTHORIZED -> stringResource(R.string.setup_stage_not_authorized)
        }
        val shizukuShape = RoundedCornerShape(24.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shizukuShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            cs.surfaceContainerHigh,
                            cs.surfaceContainer,
                            cs.surfaceContainer
                        )
                    )
                )
                .border(1.dp, shizukuAccent.copy(alpha = 0.28f), shizukuShape)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SetupIconBox(
                        icon = Icons.Filled.VerifiedUser,
                        accent = shizukuAccent,
                        size = 44.dp,
                        iconSize = 23.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Shizuku",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        SetupDotPill(label = shizukuPillLabel, accent = shizukuAccent)
                    }
                }

                Text(
                    text = shizukuBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurface.copy(alpha = 0.90f)
                )

                when (shizukuStage) {
                    SetupStage.READY -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { SetupHelper.openShizukuApp(context) },
                                shape = RoundedCornerShape(999.dp),
                                colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                    containerColor = cs.surfaceContainerHighest,
                                    contentColor = cs.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.setup_btn_open_shizuku),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Surface(
                                onClick = { SetupHelper.openWirelessDebugging(context) },
                                shape = CircleShape,
                                color = cs.surfaceContainerHighest,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.WifiTethering,
                                        contentDescription = stringResource(R.string.setup_btn_wireless_debug),
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    SetupStage.NOT_AUTHORIZED -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { ShizukuEngine.requestPermission() },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.setup_btn_request_shizuku),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                onClick = { SetupHelper.openShizukuApp(context) },
                                shape = CircleShape,
                                color = cs.surfaceContainerHighest,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = stringResource(R.string.setup_btn_open_shizuku),
                                        tint = cs.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    SetupStage.NOT_RUNNING -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { SetupHelper.openShizukuApp(context) },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.setup_btn_open_shizuku),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (SetupHelper.supportsWirelessDebugging()) {
                                        SetupHelper.openWirelessDebugging(context)
                                    } else {
                                        SetupHelper.openDeveloperOptions(context)
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                    containerColor = cs.surfaceContainerHighest,
                                    contentColor = cs.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Filled.WifiTethering, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (SetupHelper.supportsWirelessDebugging()) {
                                        tr("ADB Wi-Fi", "Wireless ADB")
                                    } else {
                                        tr("Desarrollador", "Developer")
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    SetupStage.NOT_INSTALLED -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { SetupHelper.openShizukuStore(context) },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tr("Play Store", "Play Store"),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = { SetupHelper.openShizukuGithub(context) },
                                shape = RoundedCornerShape(999.dp),
                                colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                    containerColor = cs.surfaceContainerHighest,
                                    contentColor = cs.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text(
                                    text = "GitHub",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(Modifier.width(5.dp))
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // 4. DIRECT ROOT (su) CARD
        val rootAccent = if (rootAvailable) cs.tertiary else cs.error
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SetupIconBox(
                        icon = Icons.Filled.Terminal,
                        accent = if (rootAvailable) cs.tertiary else CategoryAccents.Apps,
                        size = 44.dp,
                        iconSize = 23.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tr("Root directo (su)", "Direct Root (su)"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        SetupDotPill(
                            label = if (rootAvailable) {
                                stringResource(R.string.backend_status_direct_root)
                            } else {
                                tr("Inactivo", "Inactive")
                            },
                            accent = rootAccent
                        )
                    }
                }

                Text(
                    text = if (rootAvailable) {
                        stringResource(R.string.setup_root_available)
                    } else {
                        stringResource(R.string.setup_root_unavailable)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = onTestRoot,
                    enabled = !isCheckingRoot,
                    shape = RoundedCornerShape(999.dp),
                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                        containerColor = cs.surfaceContainerHigh,
                        contentColor = cs.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    if (isCheckingRoot) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(17.dp),
                            strokeWidth = 2.dp,
                            color = cs.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isCheckingRoot) {
                            tr("Verificando su…", "Checking su…")
                        } else {
                            stringResource(R.string.setup_btn_test_root)
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 5. PC ADB COMPANION MODE CARD
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.24f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SetupIconBox(
                        icon = Icons.Filled.Usb,
                        accent = cs.primary,
                        size = 40.dp,
                        iconSize = 21.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setup_adb_section_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Text(
                            text = stringResource(R.string.setup_adb_section_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    onClick = { SetupHelper.openDeveloperOptions(context) },
                    shape = RoundedCornerShape(999.dp),
                    color = cs.surfaceContainerHighest,
                    modifier = Modifier.padding(start = 52.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setup_btn_dev_options),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 6. BOTTOM PRIMARY ACTION
        Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = tr("Listo", "Done"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EngineOptionTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) cs.primary.copy(alpha = 0.14f) else cs.surfaceContainerHigh,
        label = "engineTileBg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.24f),
        label = "engineTileBorder"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.8.dp else 1.dp, border),
        modifier = modifier.height(102.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                )
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (selected) cs.primary.copy(alpha = 0.22f) else cs.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) cs.primary else cs.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SetupIconBox(
    icon: ImageVector,
    accent: Color,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    withBorder: Boolean = false
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(accent.copy(alpha = 0.16f))
            .then(
                if (withBorder) Modifier.border(1.dp, accent.copy(alpha = 0.34f), shape) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun SetupDotPill(
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(name = "Setup Sheet - Shizuku Ready", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
private fun SetupSheetReadyPreview() {
    SlimDroidTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            SetupSheetContent(
                selectedBackend = ExecutionBackend.AUTO,
                shizukuStage = SetupStage.READY,
                rootAvailable = false,
                isCheckingRoot = false,
                onSelectBackend = {},
                onTestRoot = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "Setup Sheet - Shizuku Not Running", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
private fun SetupSheetNotRunningPreview() {
    SlimDroidTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            SetupSheetContent(
                selectedBackend = ExecutionBackend.SHIZUKU,
                shizukuStage = SetupStage.NOT_RUNNING,
                rootAvailable = true,
                isCheckingRoot = false,
                onSelectBackend = {},
                onTestRoot = {},
                onDismiss = {}
            )
        }
    }
}
