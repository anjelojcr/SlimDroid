package dev.anjelojcr.slimdroid.notify

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity

class ScreenFlashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val hex = intent.getStringExtra(EXTRA_COLOR_HEX) ?: "38BDF8"
        val color = runCatching { Color.parseColor("#${hex.removePrefix("#")}") }
            .getOrDefault(Color.parseColor("#38BDF8"))

        val view = View(this).apply {
            setBackgroundColor(color)
            setOnClickListener { finish() }
        }
        setContentView(view)

        Handler(Looper.getMainLooper()).postDelayed({
            if (!isFinishing) finish()
        }, 900L)
    }

    companion object {
        const val EXTRA_COLOR_HEX = "color_hex"
    }
}
