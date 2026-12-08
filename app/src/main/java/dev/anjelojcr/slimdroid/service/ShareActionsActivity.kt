package dev.anjelojcr.slimdroid.service

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.LinkCleaner
import dev.anjelojcr.slimdroid.ui.theme.SlimDroidTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ShareActionsActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val incoming = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()

        setContent {
            SlimDroidTheme {
                var cleaned by remember { mutableStateOf(LinkCleaner.cleanUrl(incoming)) }
                var resolving by remember { mutableStateOf(false) }

                LaunchedEffect(incoming) {
                    if (incoming.startsWith("http", ignoreCase = true)) {
                        resolving = true
                        cleaned = withContext(Dispatchers.IO) { LinkCleaner.resolveAndClean(incoming) }
                        resolving = false
                    }
                }

                Surface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = getString(R.string.tool_link_cleaner),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (resolving) tr("Resolviendo redirecciones…", "Resolving redirects…") else cleaned,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val cm = getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("Clean URL", cleaned))
                                Toast.makeText(this@ShareActionsActivity, R.string.toast_copied_clipboard, Toast.LENGTH_SHORT).show()
                                finish()
                            }) {
                                Text(getString(R.string.action_copy))
                            }
                            OutlinedButton(onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, cleaned)
                                }
                                startActivity(Intent.createChooser(share, null))
                                finish()
                            }) {
                                Text(tr("Compartir", "Share"))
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
