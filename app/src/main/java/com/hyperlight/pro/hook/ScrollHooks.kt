package com.hyperlight.pro.hook

import com.hyperlight.pro.prefs.PrefsReader
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

internal object ScrollHooks {

    fun install(cl: ClassLoader) {
        // E1: Home card stack Gaussian blur + clip shape
        HookUtil.safeHook("E1.vh2") {
            val vh2Class = HookUtil.findClass(cl, "vh2") ?: return@safeHook
            XposedHelpers.findAndHookMethod(vh2Class, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (!PrefsReader.snapshot.e1HomeCardStack) return
                    val h02 = param.args[0] ?: return
                    HookUtil.clearBlur(h02)
                    HookUtil.disableClip(h02)
                }
            })
        }

        // E2: About page developer 3-card stack drag motion blur
        HookUtil.safeHook("E2.m") {
            val mClass = HookUtil.findClass(cl, "m") ?: return@safeHook
            XposedHelpers.findAndHookMethod(mClass, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (XposedHelpers.getIntField(param.thisObject, "d") == 0 && PrefsReader.snapshot.e2AboutDevStackBlur) {
                        HookUtil.clearBlur(param.args[0])
                    }
                }
            })
        }

        // E3: Home search bar scroll-away blur (12dp) and 0.8x shrink
        HookUtil.safeHook("E3.tv") {
            val tvClass = HookUtil.findClass(cl, "tv") ?: return@safeHook
            XposedHelpers.findAndHookMethod(tvClass, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val d = XposedHelpers.getIntField(param.thisObject, "d")
                    if (d !in 0..2 && PrefsReader.snapshot.e3SearchBarBlurShrink) {
                        val h02 = param.args[0] ?: return
                        HookUtil.resetScale(h02)
                        HookUtil.clearBlur(h02)
                    }
                }
            })
        }

        // E4: Large header title overscroll 1.16x zoom -> 1.0f
        HookUtil.safeHook("E4.x") {
            val xClass = HookUtil.findClass(cl, "x") ?: return@safeHook
            XposedHelpers.findAndHookMethod(xClass, "a", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (XposedHelpers.getIntField(param.thisObject, "d") != 0 && PrefsReader.snapshot.e4TitleOverscrollZoom) {
                        param.result = 1.0f
                    }
                }
            })
        }

        // E5: Custom elastic list overscroll modifier
        HookUtil.safeHook("E5.zl1") {
            val zl1Class = HookUtil.findClass(cl, "zl1") ?: return@safeHook
            XposedBridge.hookAllMethods(zl1Class, "a", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.size == 2 && PrefsReader.snapshot.e5ListOverscroll) {
                        param.result = param.args[0]
                    }
                }
            })
        }
    }
}
