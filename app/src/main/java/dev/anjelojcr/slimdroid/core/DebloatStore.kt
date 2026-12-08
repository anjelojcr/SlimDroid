package dev.anjelojcr.slimdroid.core

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

class DebloatStore(context: Context) {

    data class Record(
        val packageName: String,
        val label: String,
        val removed: Boolean,
        val atMs: Long
    )

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun all(): List<Record> {
        val map = readMap()
        val records = ArrayList<Record>()
        val keys = map.keys()
        while (keys.hasNext()) {
            val pkg = keys.next()
            val entry = map.optJSONObject(pkg) ?: continue
            val rawLabel = entry.optString(FIELD_LABEL)
            val label = rawLabel.takeIf { it.isNotBlank() } ?: pkg
            records.add(
                Record(
                    packageName = pkg,
                    label = label,
                    removed = entry.optBoolean(FIELD_REMOVED, true),
                    atMs = entry.optLong(FIELD_AT, 0L)
                )
            )
        }
        return records
    }

    @Synchronized
    fun labelFor(packageName: String): String? {
        val entry = readMap().optJSONObject(packageName) ?: return null
        return entry.optString(FIELD_LABEL).takeIf { it.isNotBlank() }
    }

    @Synchronized
    fun record(packageName: String, label: String, removed: Boolean) {
        val map = readMap()
        val entry = JSONObject()
            .put(FIELD_LABEL, label)
            .put(FIELD_REMOVED, removed)
            .put(FIELD_AT, System.currentTimeMillis())
        map.put(packageName, entry)
        writeMap(map)
    }

    @Synchronized
    fun forget(packageName: String) {
        val map = readMap()
        map.remove(packageName)
        writeMap(map)
    }

    private fun readMap(): JSONObject {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return JSONObject()
        return runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
    }

    private fun writeMap(map: JSONObject) {
        prefs.edit().putString(KEY_ENTRIES, map.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "debloater_state"
        private const val KEY_ENTRIES = "entries"
        private const val FIELD_LABEL = "label"
        private const val FIELD_REMOVED = "removed"
        private const val FIELD_AT = "at"
    }
}
