package dev.anjelojcr.slimdroid.data

enum class DebloatState {
    ACTIVE,
    DISABLED,
    REMOVED
}

enum class DebloatRisk {
    RECOMMENDED,
    ADVANCED,
    EXPERT,
    UNSAFE
}

enum class DebloatGroup {
    GOOGLE,
    OEM,
    CARRIER,
    PARTNER,
    SYSTEM
}

enum class ExecutionBackend {
    AUTO,
    SHIZUKU,
    ROOT
}

enum class BackendStatus {
    SHIZUKU_ADB,
    SHIZUKU_ROOT,
    DIRECT_ROOT,
    ADB_ONLY
}

enum class AdbCommandMode {
    REMOVE,
    DISABLE,
    RESTORE
}

data class DebloatAppInfo(
    val packageName: String,
    val label: String,
    val apkPath: String?,
    val isSystemApp: Boolean,
    val state: DebloatState,
    val risk: DebloatRisk?,
    val group: DebloatGroup?,
    val isProtected: Boolean,
    val isRestorable: Boolean,
    val isChangedByApp: Boolean,
    val description: String?
)

data class DebloatFilters(
    val risk: DebloatRisk? = null,
    val state: DebloatState? = null,
    val group: DebloatGroup? = null,
    val showSystem: Boolean = true,
    val hideProtected: Boolean = false,
    val changedOnly: Boolean = false
) {
    val isDefault: Boolean
        get() = risk == null && state == null && group == null && showSystem && !hideProtected && !changedOnly
}

enum class DebloatOutcome {
    UNINSTALLED,
    FORCE_UNINSTALLED,
    FORCE_DISABLED_HIDDEN,
    DISABLED,
    RESTORED,
    BLOCKED_CRITICAL,
    FAILED
}

data class DebloatActionResult(
    val packageName: String,
    val label: String,
    val outcome: DebloatOutcome,
    val methodUsed: String = "",
    val detail: String = ""
) {
    val isSuccess: Boolean
        get() = outcome == DebloatOutcome.UNINSTALLED ||
            outcome == DebloatOutcome.FORCE_UNINSTALLED ||
            outcome == DebloatOutcome.FORCE_DISABLED_HIDDEN ||
            outcome == DebloatOutcome.DISABLED ||
            outcome == DebloatOutcome.RESTORED
}

data class DebloatConfirmation(
    val apps: List<DebloatAppInfo>,
    val disableOnly: Boolean,
    val forceRemove: Boolean = false
)
