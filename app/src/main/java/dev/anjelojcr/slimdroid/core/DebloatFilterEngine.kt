package dev.anjelojcr.slimdroid.core

import dev.anjelojcr.slimdroid.data.DebloatAppInfo
import dev.anjelojcr.slimdroid.data.DebloatFilters
import dev.anjelojcr.slimdroid.data.DebloatState

object DebloatFilterEngine {

    fun filterApps(
        apps: List<DebloatAppInfo>,
        query: String,
        filters: DebloatFilters
    ): List<DebloatAppInfo> {
        val trimmedQuery = query.trim()
        return apps.asSequence()
            .filter { filters.risk == null || it.risk == filters.risk }
            .filter { filters.group == null || it.group == filters.group }
            .filter { matchesState(it, filters) }
            .filter { filters.showSystem || !it.isSystemApp }
            .filter { !(filters.hideProtected && it.isProtected) }
            .filter { !filters.changedOnly || it.isChangedByApp }
            .filter { app ->
                trimmedQuery.isEmpty() ||
                    app.label.contains(trimmedQuery, ignoreCase = true) ||
                    app.packageName.contains(trimmedQuery, ignoreCase = true)
            }
            .toList()
    }

    fun matchesState(app: DebloatAppInfo, filters: DebloatFilters): Boolean {
        if (filters.state != null) {
            return app.state == filters.state
        }
        return filters.changedOnly || app.state != DebloatState.REMOVED
    }
}
