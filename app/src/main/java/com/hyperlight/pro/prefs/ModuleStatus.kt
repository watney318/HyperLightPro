package com.hyperlight.pro.prefs

/**
 * Self-hook marker used as a secondary check for Xposed activation.
 * Primary activation status comes from LSPosed granting MODE_WORLD_READABLE
 * access via xposedsharedprefs=true.
 */
object ModuleStatus {
    @JvmStatic
    fun isSelfHooked(): Boolean = false
}
