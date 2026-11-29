package com.hyperlight.pro.hook

import android.content.Context
import com.hyperlight.pro.prefs.PrefsReader
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers

internal object TransitionHooks {

    fun install(cl: ClassLoader) {
        // B1 + B2: Background blur (20dp), 0.9x shrink, and -12.5% horizontal shift
        HookUtil.safeHook("B1_B2.yv") {
            val yvClass = HookUtil.findClass(cl, "yv") ?: return@safeHook
            XposedHelpers.findAndHookMethod(yvClass, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (XposedHelpers.getIntField(param.thisObject, "d") != 1) return
                    val prefs = PrefsReader.snapshot
                    val h02 = param.args[0] ?: return
                    if (prefs.b1PageBgBlur) {
                        HookUtil.clearBlur(h02)
                    }
                    if (prefs.b2PageBgTransform) {
                        HookUtil.resetScale(h02)
                        HookUtil.resetTx(h02)
                    }
                }
            })
        }

        // B3: 50% black scrim overlay during subpage transitions
        HookUtil.safeHook("B3.j") {
            val jClass = HookUtil.findClass(cl, "j") ?: return@safeHook
            XposedHelpers.findAndHookMethod(jClass, "c", Any::class.java, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (XposedHelpers.getIntField(param.thisObject, "d") != 4) return
                    if (!PrefsReader.snapshot.b3PageBgScrim) return
                    val cv0 = param.args[0] ?: return
                    XposedHelpers.callMethod(cv0, "a")
                    param.result = HookUtil.getUnit(cl)
                }
            })
        }

        // B4: Predictive back preference override (cross-version)
        HookUtil.safeHook("B4.SafeSP") {
            val safeSpClass = HookUtil.findClass(
                cl,
                "com.kiminonawa.HyperLight.utils.datamanagement.SafeSP",
            ) ?: return@safeHook
            XposedHelpers.findAndHookMethod(
                safeSpClass,
                "getBoolean",
                Context::class.java,
                String::class.java,
                java.lang.Boolean.TYPE,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!PrefsReader.snapshot.b4PredictiveBack) return
                        if (param.args[1] == "predictive_back_enabled") {
                            param.result = java.lang.Boolean.FALSE
                        }
                    }
                },
            )
        }

        // B4: Disable dynamic predictive-back rounded-corner clipping
        HookUtil.safeHook("B4.um1") {
            val um1Class = HookUtil.findClass(cl, "um1") ?: return@safeHook
            XposedHelpers.findAndHookMethod(um1Class, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (PrefsReader.snapshot.b4PredictiveBack) {
                        HookUtil.disableClip(param.args[0])
                    }
                }
            })
        }
    }
}
