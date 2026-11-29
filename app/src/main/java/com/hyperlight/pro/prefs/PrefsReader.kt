package com.hyperlight.pro.prefs

import de.robv.android.xposed.XSharedPreferences
import de.robv.android.xposed.XposedBridge

object PrefsReader {

    @Volatile
    private var xPrefs: XSharedPreferences? = null

    @Volatile
    var snapshot: PrefsSnapshot = PrefsSnapshot()
        private set

    @Synchronized
    fun reload() {
        val prefs = obtainPrefs() ?: return
        runCatching {
            prefs.reload()
            snapshot = PrefsSnapshot(
                a1GlobalBlur = prefs.getBoolean(PrefsSpec.KEY_A1, true),
                a2SoftGlass = prefs.getBoolean(PrefsSpec.KEY_A2, true),
                a3HazeBlur = prefs.getBoolean(PrefsSpec.KEY_A3, true),
                b1PageBgBlur = prefs.getBoolean(PrefsSpec.KEY_B1, true),
                b2PageBgTransform = prefs.getBoolean(PrefsSpec.KEY_B2, true),
                b3PageBgScrim = prefs.getBoolean(PrefsSpec.KEY_B3, true),
                b4PredictiveBack = prefs.getBoolean(PrefsSpec.KEY_B4, true),
                c1ReplaceFloatingDialogs = prefs.getBoolean(PrefsSpec.KEY_C1, true),
                c2ModalDialogFx = prefs.getBoolean(PrefsSpec.KEY_C2, true),
                d1ButtonDrag = prefs.getBoolean(PrefsSpec.KEY_D1, true),
                d2NeighborRepulsion = prefs.getBoolean(PrefsSpec.KEY_D2, true),
                d3ButtonPressFx = prefs.getBoolean(PrefsSpec.KEY_D3, true),
                d4SwitchBlur = prefs.getBoolean(PrefsSpec.KEY_D4, true),
                d5TabJelly = prefs.getBoolean(PrefsSpec.KEY_D5, true),
                d6TextScrollBlur = prefs.getBoolean(PrefsSpec.KEY_D6, true),
                e1HomeCardStack = prefs.getBoolean(PrefsSpec.KEY_E1, true),
                e2AboutDevStackBlur = prefs.getBoolean(PrefsSpec.KEY_E2, true),
                e3SearchBarBlurShrink = prefs.getBoolean(PrefsSpec.KEY_E3, true),
                e4TitleOverscrollZoom = prefs.getBoolean(PrefsSpec.KEY_E4, true),
                e5ListOverscroll = prefs.getBoolean(PrefsSpec.KEY_E5, true),
                f1ExemptPreviewCards = prefs.getBoolean(PrefsSpec.KEY_F1, true),
            )
        }.onFailure {
            XposedBridge.log("[HyperLightPro] Failed to reload XSharedPreferences: ${it.message}")
        }
    }

    private fun obtainPrefs(): XSharedPreferences? {
        xPrefs?.let { return it }
        return runCatching {
            XSharedPreferences(PrefsSpec.MODULE_PACKAGE, PrefsSpec.PREFS_NAME).also { prefs ->
                prefs.makeWorldReadable()
                xPrefs = prefs
            }
        }.onFailure {
            XposedBridge.log("[HyperLightPro] Failed to open XSharedPreferences: ${it.message}")
        }.getOrNull()
    }
}
