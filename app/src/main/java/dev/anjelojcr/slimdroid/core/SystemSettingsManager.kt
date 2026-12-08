package dev.anjelojcr.slimdroid.core

import android.content.ContentResolver
import android.content.Context
import android.provider.Settings
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

data class AnimationPreset(
    val id: String,
    val name: String,
    val windowScale: Float,
    val transitionScale: Float,
    val animatorScale: Float
)

data class WidthPreset(
    val id: String,
    val name: String,
    val smallestWidthDp: Int
)

object SystemSettingsManager {
    private const val PREFS_NAME = "slimdroid_system_settings"
    private const val KEY_ANIM_PRESETS = "animation_presets"
    private const val KEY_WIDTH_PRESETS = "width_presets"
    private const val KEY_PURE_BLACK = "pure_black"
    private const val KEY_DYNAMIC_COLOR = "dynamic_color"

    const val MIN_DENSITY = 72
    const val MAX_DENSITY = 1000
    const val MIN_SMALLEST_WIDTH = 320
    const val MAX_SMALLEST_WIDTH = 1024

    fun readGlobalFloat(resolver: ContentResolver, key: String, fallback: Float = 1.0f): Float {
        return runCatching { Settings.Global.getFloat(resolver, key, fallback) }.getOrDefault(fallback)
    }

    fun readGlobalInt(resolver: ContentResolver, key: String, fallback: Int = 0): Int {
        return runCatching { Settings.Global.getInt(resolver, key, fallback) }.getOrDefault(fallback)
    }

    fun readGlobalString(resolver: ContentResolver, key: String): String? {
        return runCatching { Settings.Global.getString(resolver, key) }.getOrNull()
    }

    fun readSecureInt(resolver: ContentResolver, key: String, fallback: Int = 0): Int {
        return runCatching { Settings.Secure.getInt(resolver, key, fallback) }.getOrDefault(fallback)
    }

    fun readSecureString(resolver: ContentResolver, key: String): String? {
        return runCatching { Settings.Secure.getString(resolver, key) }.getOrNull()
    }

    fun readSystemInt(resolver: ContentResolver, key: String, fallback: Int = 0): Int {
        return runCatching { Settings.System.getInt(resolver, key, fallback) }.getOrDefault(fallback)
    }

    fun readSystemFloat(resolver: ContentResolver, key: String, fallback: Float = -1f): Float {
        return runCatching { Settings.System.getFloat(resolver, key, fallback) }.getOrDefault(fallback)
    }

    fun putSetting(namespace: String, key: String, value: String?): Boolean {
        val cmd = if (value == null) {
            arrayOf("settings", "delete", namespace, key)
        } else {
            arrayOf("settings", "put", namespace, key, value)
        }
        return CommandExecutor.execute(cmd).isSuccess
    }

    fun writeGlobalFloat(context: Context, key: String, value: Float): Boolean {
        val direct = runCatching {
            Settings.Global.putFloat(context.contentResolver, key, value)
        }.getOrDefault(false)
        if (direct) return true
        return putSetting("global", key, value.toString())
    }

    fun writeGlobalInt(context: Context, key: String, value: Int): Boolean {
        val direct = runCatching {
            Settings.Global.putInt(context.contentResolver, key, value)
        }.getOrDefault(false)
        if (direct) return true
        return putSetting("global", key, value.toString())
    }

    fun writeGlobalString(context: Context, key: String, value: String?): Boolean {
        val direct = runCatching {
            Settings.Global.putString(context.contentResolver, key, value)
        }.getOrDefault(false)
        if (direct) return true
        return putSetting("global", key, value)
    }

    fun writeSecureInt(context: Context, key: String, value: Int): Boolean {
        val direct = runCatching {
            Settings.Secure.putInt(context.contentResolver, key, value)
        }.getOrDefault(false)
        if (direct) return true
        return putSetting("secure", key, value.toString())
    }

    fun writeSecureString(context: Context, key: String, value: String?): Boolean {
        val direct = runCatching {
            Settings.Secure.putString(context.contentResolver, key, value)
        }.getOrDefault(false)
        if (direct) return true
        return putSetting("secure", key, value)
    }

    fun writeSystemInt(context: Context, key: String, value: Int): Boolean {
        val direct = runCatching {
            Settings.System.putInt(context.contentResolver, key, value)
        }.getOrDefault(false)
        if (direct) return true
        return putSetting("system", key, value.toString())
    }

    fun writeSystemFloat(context: Context, key: String, value: Float?): Boolean {
        if (value == null) return putSetting("system", key, null)
        val direct = runCatching {
            Settings.System.putFloat(context.contentResolver, key, value)
        }.getOrDefault(false)
        if (direct) return true
        return putSetting("system", key, value.toString())
    }

    // Animation scales
    fun getWindowScale(context: Context): Float =
        readGlobalFloat(context.contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, 1.0f)

    fun getTransitionScale(context: Context): Float =
        readGlobalFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1.0f)

    fun getAnimatorScale(context: Context): Float =
        readGlobalFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)

    fun applyAllScales(context: Context, window: Float, transition: Float, animator: Float): Boolean {
        val a = writeGlobalFloat(context, Settings.Global.WINDOW_ANIMATION_SCALE, window)
        val b = writeGlobalFloat(context, Settings.Global.TRANSITION_ANIMATION_SCALE, transition)
        val c = writeGlobalFloat(context, Settings.Global.ANIMATOR_DURATION_SCALE, animator)
        return a && b && c
    }

    // Display DPI / Smallest Width
    fun getCurrentSmallestWidthDp(context: Context): Int =
        context.resources.configuration.smallestScreenWidthDp

    fun getCurrentDensityDpi(context: Context): Int =
        context.resources.displayMetrics.densityDpi

    fun densityForSmallestWidth(context: Context, targetWidthDp: Int): Int {
        val clampedWidth = targetWidthDp.coerceIn(MIN_SMALLEST_WIDTH, MAX_SMALLEST_WIDTH)
        val dm = context.resources.displayMetrics
        val minPx = minOf(dm.widthPixels, dm.heightPixels)
        val computed = (minPx * 160f / clampedWidth).roundToInt()
        return computed.coerceIn(MIN_DENSITY, MAX_DENSITY)
    }

    fun applySmallestWidth(context: Context, targetWidthDp: Int): Boolean {
        val density = densityForSmallestWidth(context, targetWidthDp)
        return applyDensity(density)
    }

    fun applyDensity(densityDpi: Int): Boolean {
        val clamped = densityDpi.coerceIn(MIN_DENSITY, MAX_DENSITY)
        return CommandExecutor.execute(arrayOf("wm", "density", clamped.toString())).isSuccess
    }

    fun resetDensity(): Boolean {
        return CommandExecutor.execute(arrayOf("wm", "density", "reset")).isSuccess
    }

    fun getProp(key: String): String {
        val res = CommandExecutor.execute(arrayOf("getprop", key))
        return if (res.isSuccess) res.output.trim() else ""
    }

    fun setProp(key: String, value: String): Boolean {
        return CommandExecutor.execute(arrayOf("setprop", key, value)).isSuccess
    }

    // Theme preferences
    fun isPureBlack(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_PURE_BLACK, false)

    fun setPureBlack(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_PURE_BLACK, enabled).apply()
    }

    fun isDynamicColor(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_DYNAMIC_COLOR, true)

    fun setDynamicColor(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
    }

    // Animation Presets
    fun getAnimationPresets(context: Context): List<AnimationPreset> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ANIM_PRESETS, null)
        if (raw.isNullOrBlank()) return defaultAnimationPresets()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                AnimationPreset(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    windowScale = o.getDouble("w").toFloat(),
                    transitionScale = o.getDouble("t").toFloat(),
                    animatorScale = o.getDouble("a").toFloat()
                )
            }
        }.getOrElse { defaultAnimationPresets() }
    }

    fun saveAnimationPresets(context: Context, presets: List<AnimationPreset>) {
        val arr = JSONArray()
        presets.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("w", p.windowScale.toDouble())
                    .put("t", p.transitionScale.toDouble())
                    .put("a", p.animatorScale.toDouble())
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_ANIM_PRESETS, arr.toString()).apply()
    }

    private fun defaultAnimationPresets() = listOf(
        AnimationPreset("instant", "Instant (0x)", 0f, 0f, 0f),
        AnimationPreset("snappy", "Snappy (0.5x)", 0.5f, 0.5f, 0.5f),
        AnimationPreset("balanced", "Smooth (0.75x)", 0.75f, 0.75f, 0.75f),
        AnimationPreset("stock", "Stock (1.0x)", 1.0f, 1.0f, 1.0f),
        AnimationPreset("cinematic", "Cinematic (1.5x)", 1.5f, 1.5f, 1.5f)
    )

    // Width Presets
    fun getWidthPresets(context: Context): List<WidthPreset> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_WIDTH_PRESETS, null)
        if (raw.isNullOrBlank()) return defaultWidthPresets()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                WidthPreset(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    smallestWidthDp = o.getInt("dp")
                )
            }
        }.getOrElse { defaultWidthPresets() }
    }

    fun saveWidthPresets(context: Context, presets: List<WidthPreset>) {
        val arr = JSONArray()
        presets.forEach { p ->
            arr.put(JSONObject().put("id", p.id).put("name", p.name).put("dp", p.smallestWidthDp))
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_WIDTH_PRESETS, arr.toString()).apply()
    }

    private fun defaultWidthPresets() = listOf(
        WidthPreset("compact", "Large UI (360dp)", 360),
        WidthPreset("standard", "Standard (411dp)", 411),
        WidthPreset("dense", "Compact (460dp)", 460),
        WidthPreset("tablet", "Ultra Dense (540dp)", 540)
    )
}
