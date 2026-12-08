package dev.anjelojcr.slimdroid.service

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.LinkCleaner
import dev.anjelojcr.slimdroid.tools.SaveToDeviceManager
import dev.anjelojcr.slimdroid.ui.theme.SlimDroidTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ShareActionsActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    @Suppress("DEPRECATION")
    private fun extractSharedUris(intent: Intent): List<Uri> {
        val list = mutableListOf<Uri>()
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val u = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (u != null) list.add(u)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val arr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                if (arr != null) list.addAll(arr)
            }
        }
        return list
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val incomingText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val sharedUris = extractSharedUris(intent)
        val hasUrl = incomingText.contains("http://", true) || incomingText.contains("https://", true)

        setContent {
            val scope = rememberCoroutineScope()
            SlimDroidTheme {
                var cleaned by remember { mutableStateOf(if (hasUrl) LinkCleaner.cleanUrl(incomingText) else incomingText) }
                var resolving by remember { mutableStateOf(false) }
                var saving by remember { mutableStateOf(false) }

                LaunchedEffect(incomingText) {
                    if (hasUrl) {
                        resolving = true
                        cleaned = withContext(Dispatchers.IO) { LinkCleaner.resolveAndClean(incomingText) }
                        resolving = false
                    }
                }

                Surface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (sharedUris.isNotEmpty()) {
                                tr("Guardar en el dispositivo", "Save to Device")
                            } else {
                                tr("Acciones de SlimDroid", "SlimDroid Share Actions")
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        if (sharedUris.isNotEmpty()) {
                            val folder = SaveToDeviceManager.folderDisplayName(SaveToDeviceManager.getDefaultFolderUri(this@ShareActionsActivity))
                            Text(
                                text = tr(
                                    "${sharedUris.size} archivo(s) listo(s) para guardar en: $folder",
                                    "${sharedUris.size} file(s) ready to save to: $folder"
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else if (incomingText.isNotBlank()) {
                            Text(
                                text = if (resolving) tr("Resolviendo redirecciones…", "Resolving redirects…") else cleaned,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = !saving && (sharedUris.isNotEmpty() || incomingText.isNotBlank()),
                                onClick = {
                                    scope.launch {
                                        saving = true
                                        val saved = withContext(Dispatchers.IO) {
                                            SaveToDeviceManager.saveShared(this@ShareActionsActivity, sharedUris, incomingText)
                                        }
                                        saving = false
                                        Toast.makeText(
                                            this@ShareActionsActivity,
                                            AppLocaleManager.tr(
                                                this@ShareActionsActivity,
                                                if (saved > 0) "Guardado ($saved archivo/s)" else "No se pudo guardar",
                                                if (saved > 0) "Saved ($saved item/s)" else "Failed to save"
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        finish()
                                    }
                                }
                            ) {
                                Text(tr("Guardar", "Save"))
                            }

                            if (incomingText.isNotBlank()) {
                                OutlinedButton(onClick = {
                                    val cm = getSystemService(ClipboardManager::class.java)
                                    cm?.setPrimaryClip(ClipData.newPlainText("Clean URL", cleaned))
                                    Toast.makeText(this@ShareActionsActivity, R.string.toast_copied_clipboard, Toast.LENGTH_SHORT).show()
                                    finish()
                                }) {
                                    Text(getString(R.string.action_copy))
                                }
                            }

                            TextButton(onClick = { finish() }) {
                                Text(getString(R.string.action_close))
                            }
                        }
                    }
                }
            }
        }
    }
}
