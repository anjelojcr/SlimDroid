package dev.anjelojcr.slimdroid.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

enum class ThemePalette(
    val labelEs: String,
    val labelEn: String,
    val previewColorHex: Long
) {
    DYNAMIC("Material You", "Material You", 0xFF38BDF8),
    CYBER_BLUE("Azul Cyber", "Cyber Blue", 0xFF38BDF8),
    EMERALD("Esmeralda", "Emerald", 0xFF10B981),
    AMETHYST("Púrpura", "Amethyst", 0xFFA855F7),
    CRIMSON("Rojo Coral", "Crimson", 0xFFF43F5E),
    AMBER("Ámbar Oro", "Amber Gold", 0xFFF59E0B),
    ROSE("Rosa Neón", "Neon Rose", 0xFFEC4899),
    MONOCHROME("Monocromo", "Monochrome", 0xFFCBD5E1);

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

enum class HomeBgPreset(
    val labelEs: String,
    val labelEn: String,
    val startHex: Long,
    val endHex: Long
) {
    NONE("Tema base", "Default Theme", 0x00000000, 0x00000000),
    MIDNIGHT_OCEAN("Océano Nocturno", "Midnight Ocean", 0xFF0A192F, 0xFF1D4ED8),
    AURORA_GREEN("Aurora Verde", "Emerald Aurora", 0xFF052E16, 0xFF0D9488),
    CYBER_PURPLE("Neón Púrpura", "Cyber Violet", 0xFF1E103C, 0xFF7C3AED),
    SUNSET_EMBER("Atardecer Fuego", "Ember Sunset", 0xFF2B0A16, 0xFFEA580C),
    CARBON_STEEL("Acero Carbono", "Carbon Steel", 0xFF09090B, 0xFF334155),
    CUSTOM_IMAGE("Foto propia", "Custom Photo", 0xFF1E293B, 0xFF38BDF8);

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

enum class HomeSection(
    val labelEs: String,
    val labelEn: String
) {
    TELEMETRY("Estado y telemetría", "System Status & Telemetry"),
    PINNED_APPS("Mis Apps en Inicio", "Pinned Apps Launcher"),
    QUICK_CONTROLS("Controles rápidos", "Quick Controls"),
    ZERO_BG_FAVS("Cero 2do plano y Favoritos", "Zero-BG & Favorites"),
    ANIMATION_SCALES("Escalas de animación", "Animation Scales"),
    DPI_DENSITY("Densidad de pantalla (DPI)", "Display Density (DPI)"),
    PRO_SHORTCUTS("Accesos rápidos Pro", "Pro Quick Access");

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

data class HomeCustomizationConfig(
    val palette: ThemePalette = ThemePalette.DYNAMIC,
    val bgPreset: HomeBgPreset = HomeBgPreset.NONE,
    val bgDimAlpha: Float = 0.48f,
    val cardOpacity: Float = 0.88f,
    val applyBgAppWide: Boolean = false,
    val customHeaderTitle: String = "",
    val sectionOrder: List<HomeSection> = HomeSection.entries,
    val hiddenSections: Set<HomeSection> = emptySet(),
    val pinnedAppPackages: List<String> = emptyList(),
    val proToolRouteNames: List<String> = HomeCustomizationManager.defaultProRoutes
)

object HomeCustomizationManager {
    private const val PREFS_NAME = "droidforge_home_custom_v51"
    private const val KEY_CONFIG_JSON = "config_json"
    private const val BG_FILE_NAME = "custom_home_bg.jpg"
    private const val MAX_BG_EDGE_PX = 1600
    const val MAX_PINNED_APPS = 16
    const val MAX_PRO_ROUTES = 10

    val defaultProRoutes: List<String> = listOf(
        "SYSTEM_DOCTOR",
        "APK_PRE_SCANNER",
        "PRIVACY_AUDITOR",
        "LOCAL_WEB_PANEL",
        "HEALTH_SCORE",
        "HIDDEN_SETTINGS",
        "APP_FIREWALL",
        "HARDWARE_BENCHMARK"
    )

    @Volatile
    private var cachedBgKey: Long = -1L

    @Volatile
    private var cachedBgBitmap: Bitmap? = null

    internal fun normalizeSectionOrder(raw: List<HomeSection>): List<HomeSection> {
        val out = mutableListOf<HomeSection>()
        for (s in raw) {
            if (s !in out) out.add(s)
        }
        for (s in HomeSection.entries) {
            if (s !in out) out.add(s)
        }
        return out
    }

    internal fun moveSection(
        order: List<HomeSection>,
        section: HomeSection,
        delta: Int
    ): List<HomeSection> {
        val list = normalizeSectionOrder(order).toMutableList()
        val idx = list.indexOf(section)
        if (idx < 0) return list
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return list
        list.removeAt(idx)
        list.add(target, section)
        return list
    }

    internal fun togglePinnedApp(
        current: List<String>,
        pkg: String,
        maxApps: Int = MAX_PINNED_APPS
    ): List<String> {
        val clean = current.map { it.trim() }.filter { it.isNotEmpty() }.distinct().toMutableList()
        if (pkg in clean) {
            clean.remove(pkg)
        } else if (pkg.isNotBlank() && clean.size < maxApps) {
            clean.add(pkg)
        }
        return clean
    }

    internal fun serializeConfig(cfg: HomeCustomizationConfig): String {
        return JSONObject().apply {
            put("palette", cfg.palette.name)
            put("bgPreset", cfg.bgPreset.name)
            put("bgDimAlpha", cfg.bgDimAlpha.coerceIn(0.15f, 0.85f).toDouble())
            put("cardOpacity", cfg.cardOpacity.coerceIn(0.55f, 1.0f).toDouble())
            put("applyBgAppWide", cfg.applyBgAppWide)
            put("customHeaderTitle", cfg.customHeaderTitle.take(40))
            put("sectionOrder", JSONArray(normalizeSectionOrder(cfg.sectionOrder).map { it.name }))
            put("hiddenSections", JSONArray(cfg.hiddenSections.map { it.name }))
            put("pinnedAppPackages", JSONArray(cfg.pinnedAppPackages.distinct().take(MAX_PINNED_APPS)))
            put("proToolRouteNames", JSONArray(cfg.proToolRouteNames.distinct().take(MAX_PRO_ROUTES)))
        }.toString()
    }

    internal fun parseConfig(raw: String?): HomeCustomizationConfig {
        if (raw.isNullOrBlank()) return HomeCustomizationConfig()
        return runCatching {
            val o = JSONObject(raw)
            val palette = runCatching {
                ThemePalette.valueOf(o.optString("palette", ThemePalette.DYNAMIC.name))
            }.getOrDefault(ThemePalette.DYNAMIC)
            val bgPreset = runCatching {
                HomeBgPreset.valueOf(o.optString("bgPreset", HomeBgPreset.NONE.name))
            }.getOrDefault(HomeBgPreset.NONE)
            val bgDim = o.optDouble("bgDimAlpha", 0.48).toFloat().coerceIn(0.15f, 0.85f)
            val cardOp = o.optDouble("cardOpacity", 0.88).toFloat().coerceIn(0.55f, 1.0f)
            val appWide = o.optBoolean("applyBgAppWide", false)
            val title = o.optString("customHeaderTitle", "").take(40)

            val orderRaw = buildList {
                val arr = o.optJSONArray("sectionOrder")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        runCatching { HomeSection.valueOf(arr.getString(i)) }.getOrNull()?.let { add(it) }
                    }
                }
            }
            val hiddenRaw = buildSet {
                val arr = o.optJSONArray("hiddenSections")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        runCatching { HomeSection.valueOf(arr.getString(i)) }.getOrNull()?.let { add(it) }
                    }
                }
            }
            val pinnedRaw = buildList {
                val arr = o.optJSONArray("pinnedAppPackages")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val pkg = arr.optString(i).trim()
                        if (pkg.isNotEmpty() && pkg !in this) add(pkg)
                    }
                }
            }.take(MAX_PINNED_APPS)
            val proRaw = buildList {
                val arr = o.optJSONArray("proToolRouteNames")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val name = arr.optString(i).trim()
                        if (name.isNotEmpty() && name !in this) add(name)
                    }
                }
            }.take(MAX_PRO_ROUTES).ifEmpty { defaultProRoutes }

            HomeCustomizationConfig(
                palette = palette,
                bgPreset = bgPreset,
                bgDimAlpha = bgDim,
                cardOpacity = cardOp,
                applyBgAppWide = appWide,
                customHeaderTitle = title,
                sectionOrder = normalizeSectionOrder(orderRaw),
                hiddenSections = hiddenRaw,
                pinnedAppPackages = pinnedRaw,
                proToolRouteNames = proRaw
            )
        }.getOrDefault(HomeCustomizationConfig())
    }

    fun loadConfig(context: Context): HomeCustomizationConfig {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CONFIG_JSON, null)
        return parseConfig(raw)
    }

    fun saveConfig(context: Context, config: HomeCustomizationConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONFIG_JSON, serializeConfig(config))
            .apply()
        SystemSettingsManager.setDynamicColor(context, config.palette == ThemePalette.DYNAMIC)
    }

    fun resetConfig(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        runCatching { bgFile(context).delete() }
        cachedBgKey = -1L
        cachedBgBitmap = null
        SystemSettingsManager.setDynamicColor(context, true)
    }

    private fun bgFile(context: Context): File = File(context.filesDir, BG_FILE_NAME)

    fun hasCustomBackgroundFile(context: Context): Boolean {
        val f = bgFile(context)
        return f.exists() && f.length() > 0L
    }

    fun saveCustomBackground(context: Context, uri: Uri): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        } ?: return@runCatching false

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false

        var sample = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / sample > MAX_BG_EDGE_PX) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@runCatching false

        val outFile = bgFile(context)
        FileOutputStream(outFile).use { fos ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        decoded.recycle()

        cachedBgKey = -1L
        cachedBgBitmap = null

        val updated = loadConfig(context).copy(bgPreset = HomeBgPreset.CUSTOM_IMAGE)
        saveConfig(context, updated)
        true
    }.getOrDefault(false)

    fun loadCustomBackgroundBitmap(context: Context): Bitmap? {
        val file = bgFile(context)
        if (!file.exists() || file.length() == 0L) {
            cachedBgKey = -1L
            cachedBgBitmap = null
            return null
        }
        val mod = file.lastModified()
        if (mod == cachedBgKey && cachedBgBitmap?.isRecycled == false) {
            return cachedBgBitmap
        }
        val bmp = runCatching {
            BitmapFactory.decodeFile(file.absolutePath)
        }.getOrNull()
        cachedBgKey = mod
        cachedBgBitmap = bmp
        return bmp
    }

    fun clearCustomBackground(context: Context) {
        runCatching { bgFile(context).delete() }
        cachedBgKey = -1L
        cachedBgBitmap = null
        val current = loadConfig(context)
        if (current.bgPreset == HomeBgPreset.CUSTOM_IMAGE) {
            saveConfig(context, current.copy(bgPreset = HomeBgPreset.NONE))
        }
    }

    fun listLaunchableApps(context: Context): List<InstalledAppSummary> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        val seen = mutableSetOf<String>()
        val out = mutableListOf<InstalledAppSummary>()
        for (ri in resolved) {
            val ai = ri.activityInfo?.applicationInfo ?: continue
            val pkg = ai.packageName ?: continue
            if (!seen.add(pkg)) continue
            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg).ifBlank { pkg }
            val isSys = (ai.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
            out.add(
                InstalledAppSummary(
                    packageName = pkg,
                    label = label,
                    versionName = "",
                    isSystemApp = isSys,
                    apkFiles = emptyList(),
                    totalBytes = 0L
                )
            )
        }
        return out.sortedBy { it.label.lowercase() }
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ?: return@runCatching false
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
