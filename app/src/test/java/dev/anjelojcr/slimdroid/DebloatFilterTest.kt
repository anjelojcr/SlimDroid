package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.core.DebloatFilterEngine
import dev.anjelojcr.slimdroid.data.DebloatAppInfo
import dev.anjelojcr.slimdroid.data.DebloatFilters
import dev.anjelojcr.slimdroid.data.DebloatGroup
import dev.anjelojcr.slimdroid.data.DebloatRisk
import dev.anjelojcr.slimdroid.data.DebloatState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DebloatFilterTest {

    private fun app(
        pkg: String,
        label: String = pkg,
        isSystem: Boolean = true,
        state: DebloatState = DebloatState.ACTIVE,
        risk: DebloatRisk? = DebloatRisk.RECOMMENDED,
        group: DebloatGroup? = DebloatGroup.OEM,
        isProtected: Boolean = false,
        isChanged: Boolean = false
    ) = DebloatAppInfo(
        packageName = pkg,
        label = label,
        apkPath = "/system/app/$pkg/base.apk",
        isSystemApp = isSystem,
        state = state,
        risk = risk,
        group = group,
        isProtected = isProtected,
        isRestorable = isSystem,
        isChangedByApp = isChanged,
        description = "Test package"
    )

    @Test
    fun defaultFiltersHideRemovedUnlessChangedOnly() {
        val active = app("com.example.active", state = DebloatState.ACTIVE)
        val disabled = app("com.example.disabled", state = DebloatState.DISABLED)
        val removed = app("com.example.removed", state = DebloatState.REMOVED, isChanged = false)
        val removedByApp = app("com.example.mine", state = DebloatState.REMOVED, isChanged = true)

        val defaultVisible = DebloatFilterEngine.filterApps(
            listOf(active, disabled, removed, removedByApp),
            query = "",
            filters = DebloatFilters()
        )
        assertEquals(listOf("com.example.active", "com.example.disabled"), defaultVisible.map { it.packageName })

        val changedOnly = DebloatFilterEngine.filterApps(
            listOf(active, disabled, removed, removedByApp),
            query = "",
            filters = DebloatFilters(changedOnly = true)
        )
        assertEquals(listOf("com.example.mine"), changedOnly.map { it.packageName })

        val explicitRemoved = DebloatFilterEngine.filterApps(
            listOf(active, disabled, removed, removedByApp),
            query = "",
            filters = DebloatFilters(state = DebloatState.REMOVED)
        )
        assertEquals(listOf("com.example.removed", "com.example.mine"), explicitRemoved.map { it.packageName })
    }

    @Test
    fun filtersByRiskSystemProtectedAndQuery() {
        val list = listOf(
            app("com.oem.bloat", label = "OEM Promo", risk = DebloatRisk.RECOMMENDED, isSystem = true),
            app("com.android.core", label = "Core", risk = DebloatRisk.UNSAFE, isSystem = true, isProtected = true),
            app("com.user.game", label = "Game", risk = null, isSystem = false)
        )

        val noSystem = DebloatFilterEngine.filterApps(list, "", DebloatFilters(showSystem = false))
        assertEquals(listOf("com.user.game"), noSystem.map { it.packageName })

        val hideProtected = DebloatFilterEngine.filterApps(list, "", DebloatFilters(hideProtected = true))
        assertFalse(hideProtected.any { it.isProtected })

        val searchByPkg = DebloatFilterEngine.filterApps(list, "oem.bloat", DebloatFilters())
        assertEquals(listOf("com.oem.bloat"), searchByPkg.map { it.packageName })

        val byRisk = DebloatFilterEngine.filterApps(list, "", DebloatFilters(risk = DebloatRisk.RECOMMENDED))
        assertTrue(byRisk.size == 1 && byRisk.first().packageName == "com.oem.bloat")
    }

    @Test
    fun filtersByGroup() {
        val list = listOf(
            app("com.google.android.apps.docs", group = DebloatGroup.GOOGLE),
            app("com.oem.store", group = DebloatGroup.OEM),
            app("com.carrier.app", group = DebloatGroup.CARRIER)
        )

        val googleOnly = DebloatFilterEngine.filterApps(list, "", DebloatFilters(group = DebloatGroup.GOOGLE))
        assertEquals(listOf("com.google.android.apps.docs"), googleOnly.map { it.packageName })
        assertFalse(DebloatFilters(group = DebloatGroup.GOOGLE).isDefault)
    }
}
