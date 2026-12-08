package dev.anjelojcr.slimdroid.core

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import dev.anjelojcr.slimdroid.data.DebloatGroup
import dev.anjelojcr.slimdroid.data.DebloatRisk
import org.json.JSONObject
import java.io.File

object DebloatRemoteList {
    private const val TAG = "DebloatRemoteList"
    private const val PREFS_NAME = "debloater_list"
    private const val FILE_NAME = "uad_lists.json"
    private const val KEY_ETAG = "etag"
    private const val KEY_COUNT = "entry_count"
    private const val KEY_UPDATED_AT = "updated_at"
    private const val MAX_BYTES = 16L * 1024L * 1024L

    const val SOURCE_URL =
        "https://raw.githubusercontent.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/main/resources/assets/uad_lists.json"

    enum class DownloadResult {
        UPDATED,
        UNCHANGED,
        FAILED
    }

    data class Entry(
        val risk: DebloatRisk,
        val group: DebloatGroup,
        val description: String?
    )

    private data class Loaded(
        val stamp: Long,
        val packages: Set<String>,
        val entries: Map<String, Entry>
    )

    @Volatile
    private var lastLoaded: Loaded? = null

    private fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun file(context: Context): File {
        return File(context.applicationContext.filesDir, FILE_NAME)
    }

    fun isAvailable(context: Context): Boolean = file(context).exists()

    fun entryCount(context: Context): Int {
        return if (isAvailable(context)) prefs(context).getInt(KEY_COUNT, 0) else 0
    }

    fun updatedAtMs(context: Context): Long {
        return if (isAvailable(context)) prefs(context).getLong(KEY_UPDATED_AT, 0L) else 0L
    }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
        lastLoaded = null
        prefs(context).edit().clear().apply()
    }

    fun download(context: Context): DownloadResult {
        val localFile = file(context)
        val knownEtag = if (localFile.exists()) {
            prefs(context).getString(KEY_ETAG, null)
        } else {
            null
        }

        val response = ConditionalDownload.fetch(
            url = SOURCE_URL,
            knownEtag = knownEtag,
            maxBytes = MAX_BYTES,
            tag = TAG
        ) ?: return DownloadResult.FAILED

        val body = response.body
        if (body == null) {
            prefs(context).edit()
                .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
                .apply()
            return DownloadResult.UNCHANGED
        }

        return try {
            val parsed = JSONObject(body)
            if (parsed.length() == 0) {
                return DownloadResult.FAILED
            }
            localFile.writeText(body, Charsets.UTF_8)
            lastLoaded = null
            prefs(context).edit()
                .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
                .putInt(KEY_COUNT, parsed.length())
                .putString(KEY_ETAG, response.etag)
                .apply()
            DownloadResult.UPDATED
        } catch (e: Exception) {
            Log.e(TAG, "Downloaded UAD-ng catalog is not valid JSON", e)
            DownloadResult.FAILED
        }
    }

    fun load(context: Context, packages: Set<String>): Map<String, Entry> {
        val source = file(context)
        if (!source.exists() || packages.isEmpty()) {
            return emptyMap()
        }

        val stamp = source.lastModified()
        val cached = lastLoaded
        if (cached != null && cached.stamp == stamp && cached.packages == packages) {
            return cached.entries
        }

        return try {
            val root = JSONObject(source.readText(Charsets.UTF_8))
            val entries = HashMap<String, Entry>()
            for (pkg in packages) {
                val obj = root.optJSONObject(pkg) ?: continue
                val risk = riskOf(obj.optString("removal")) ?: continue
                val group = groupOf(obj.optString("list"))
                val desc = obj.optString("description").takeIf { it.isNotBlank() }
                entries[pkg] = Entry(risk = risk, group = group, description = desc)
            }
            lastLoaded = Loaded(stamp = stamp, packages = packages.toSet(), entries = entries)
            entries
        } catch (e: Exception) {
            Log.e(TAG, "Stored UAD-ng list is unreadable", e)
            emptyMap()
        }
    }

    internal fun riskOf(removal: String?): DebloatRisk? {
        return when (removal) {
            "Recommended" -> DebloatRisk.RECOMMENDED
            "Advanced" -> DebloatRisk.ADVANCED
            "Expert" -> DebloatRisk.EXPERT
            "Unsafe" -> DebloatRisk.UNSAFE
            else -> null
        }
    }

    internal fun groupOf(list: String?): DebloatGroup {
        return when (list) {
            "Google" -> DebloatGroup.GOOGLE
            "Oem" -> DebloatGroup.OEM
            "Carrier" -> DebloatGroup.CARRIER
            "Aosp" -> DebloatGroup.SYSTEM
            else -> DebloatGroup.PARTNER
        }
    }
}
