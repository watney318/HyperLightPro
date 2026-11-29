package com.hyperlight.pro.hook

import com.hyperlight.pro.prefs.PrefsReader
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

internal object ButtonMotionHooks {

    fun install(cl: ClassLoader) {
        // D1 + D3: vu1.j(drag offset/stretch) & vu1.g(press downscale)
        HookUtil.safeHook("D1_D3.vu1") {
            val vu1Class = HookUtil.findClass(cl, "vu1") ?: return@safeHook
            XposedHelpers.findAndHookMethod(
                vu1Class,
                "j",
                java.lang.Float.TYPE,
                java.lang.Float.TYPE,
                java.lang.Long.TYPE,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (PrefsReader.snapshot.d1ButtonDrag) {
                            param.result = null
                        }
                    }
                },
            )
            XposedHelpers.findAndHookMethod(
                vu1Class,
                "g",
                java.lang.Long.TYPE,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (PrefsReader.snapshot.d3ButtonPressFx) {
                            param.result = null
                        }
                    }
                },
            )
        }

        // D1: Drag blur & elastic tx/ty offset
        HookUtil.safeHook("D1.bu1") {
            val bu1Class = HookUtil.findClass(cl, "bu1") ?: return@safeHook
            XposedHelpers.findAndHookMethod(bu1Class, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (!PrefsReader.snapshot.d1ButtonDrag) return
                    val d = XposedHelpers.getIntField(param.thisObject, "d")
                    val h02 = param.args[0] ?: return
                    if (d == 0) {
                        HookUtil.clearBlur(h02)
                    } else if (d != 1) {
                        HookUtil.resetTx(h02)
                        HookUtil.resetTy(h02)
                    }
                }
            })
        }

        // D2: Neighbor repulsion ripple
        HookUtil.safeHook("D2.ru1") {
            val ru1Class = HookUtil.findClass(cl, "ru1") ?: return@safeHook
            val cancelRepulsion = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (PrefsReader.snapshot.d2NeighborRepulsion) {
                        param.result = null
                    }
                }
            }
            XposedBridge.hookAllMethods(ru1Class, "b", cancelRepulsion)
            XposedBridge.hookAllMethods(ru1Class, "c", cancelRepulsion)
        }

        // D3 (case 1 glow) + E2 (case 0 About 18dp background blur) on y.c
        HookUtil.safeHook("D3_E2.y") {
            val yClass = HookUtil.findClass(cl, "y") ?: return@safeHook
            XposedHelpers.findAndHookMethod(yClass, "c", Any::class.java, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val d = XposedHelpers.getIntField(param.thisObject, "d")
                    if (d != 0 && PrefsReader.snapshot.d3ButtonPressFx) {
                        param.result = HookUtil.getUnit(cl)
                    }
                }

                override fun afterHookedMethod(param: MethodHookParam) {
                    val d = XposedHelpers.getIntField(param.thisObject, "d")
                    if (d == 0 && PrefsReader.snapshot.e2AboutDevStackBlur) {
                        HookUtil.clearBlur(param.args[0])
                    }
                }
            })
        }

        // D3 (case 10 press tilt) + E4 (case 6 large title blur) on hb.c
        HookUtil.safeHook("D3_E4.hb") {
            val hbClass = HookUtil.findClass(cl, "hb") ?: return@safeHook
            XposedHelpers.findAndHookMethod(hbClass, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val d = XposedHelpers.getIntField(param.thisObject, "d")
                    val prefs = PrefsReader.snapshot
                    val h02 = param.args[0] ?: return
                    if (d == 10 && prefs.d3ButtonPressFx) {
                        HookUtil.resetRotation(h02)
                        HookUtil.resetScale(h02)
                    } else if (d == 6 && prefs.e4TitleOverscrollZoom) {
                        HookUtil.clearBlur(h02)
                    }
                }
            })
        }

        // D4: Switch directional slide blur, fade, and Y jitter
        HookUtil.safeHook("D4.m40") {
            val m40Class = HookUtil.findClass(cl, "m40") ?: return@safeHook
            XposedHelpers.findAndHookMethod(m40Class, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (XposedHelpers.getIntField(param.thisObject, "d") != 2) return
                    if (!PrefsReader.snapshot.d4SwitchBlur) return
                    val h02 = param.args[0] ?: return
                    HookUtil.resetAlpha(h02)
                    HookUtil.resetTy(h02)
                    HookUtil.clearBlur(h02)
                }
            })
        }

        // D5: Segmented tab active pill jelly stretch
        HookUtil.safeHook("D5.uv") {
            val uvClass = HookUtil.findClass(cl, "uv") ?: return@safeHook
            XposedHelpers.findAndHookMethod(uvClass, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (PrefsReader.snapshot.d5TabJelly) {
                        HookUtil.resetScale(param.args[0])
                    }
                }
            })
        }

        // D6 (case 2 rolling counter/text blur) + E1 (case 5 Home card stack) on n.c & w02.c
        HookUtil.safeHook("D6_E1.n") {
            val nClass = HookUtil.findClass(cl, "n") ?: return@safeHook
            XposedHelpers.findAndHookMethod(nClass, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val d = XposedHelpers.getIntField(param.thisObject, "d")
                    val prefs = PrefsReader.snapshot
                    val h02 = param.args[0] ?: return
                    if (d == 2 && prefs.d6TextScrollBlur) {
                        HookUtil.clearBlur(h02)
                    } else if (d !in 0..4 && prefs.e1HomeCardStack) {
                        HookUtil.resetScale(h02)
                        HookUtil.resetTy(h02)
                    }
                }
            })
        }

        HookUtil.safeHook("D6.w02") {
            val w02Class = HookUtil.findClass(cl, "w02") ?: return@safeHook
            XposedHelpers.findAndHookMethod(w02Class, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (XposedHelpers.getIntField(param.thisObject, "d") == 0 && PrefsReader.snapshot.d6TextScrollBlur) {
                        HookUtil.clearBlur(param.args[0])
                    }
                }
            })
        }
    }
}
