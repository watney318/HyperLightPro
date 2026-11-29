package com.hyperlight.pro.hook

import android.app.Activity
import android.os.Bundle
import com.hyperlight.pro.prefs.PrefsReader
import com.hyperlight.pro.prefs.PrefsSpec
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam
import java.lang.ref.WeakReference

class MainHook : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: LoadPackageParam) {
        when (lpparam.packageName) {
            PrefsSpec.MODULE_PACKAGE -> {
                HookUtil.safeHook("SelfCheck") {
                    val statusClass = HookUtil.findClass(lpparam.classLoader, "com.hyperlight.pro.prefs.ModuleStatus")
                        ?: return@safeHook
                    XposedHelpers.findAndHookMethod(
                        statusClass,
                        "isSelfHooked",
                        XC_MethodReplacement.returnConstant(true),
                    )
                }
            }

            PrefsSpec.TARGET_PACKAGE -> {
                if (lpparam.processName != PrefsSpec.TARGET_PACKAGE) return
                PrefsReader.reload()
                installActivityLifecycle()

                val cl = lpparam.classLoader
                PreviewGuard.install(cl)
                BlurHooks.install(cl)
                TransitionHooks.install(cl)
                DialogHooks.install(cl)
                ButtonMotionHooks.install(cl)
                ScrollHooks.install(cl)

                XposedBridge.log("[HyperLightPro] Loaded hooks for ${lpparam.packageName}")
            }
        }
    }

    private fun installActivityLifecycle() {
        HookUtil.safeHook("Activity.lifecycle") {
            XposedHelpers.findAndHookMethod(
                Activity::class.java,
                "onCreate",
                Bundle::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val activity = param.thisObject as? Activity ?: return
                        if (activity.packageName == PrefsSpec.TARGET_PACKAGE) {
                            DialogHooks.currentActivityRef = WeakReference(activity)
                            PrefsReader.reload()
                        }
                    }
                },
            )

            XposedHelpers.findAndHookMethod(
                Activity::class.java,
                "onResume",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val activity = param.thisObject as? Activity ?: return
                        if (activity.packageName == PrefsSpec.TARGET_PACKAGE) {
                            DialogHooks.currentActivityRef = WeakReference(activity)
                            PrefsReader.reload()
                        }
                    }
                },
            )

            XposedHelpers.findAndHookMethod(
                Activity::class.java,
                "onDestroy",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val activity = param.thisObject as? Activity ?: return
                        if (DialogHooks.currentActivityRef?.get() === activity) {
                            DialogHooks.currentActivityRef = null
                        }
                    }
                },
            )
        }
    }
}
