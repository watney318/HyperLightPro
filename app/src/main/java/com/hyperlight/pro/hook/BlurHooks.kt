package com.hyperlight.pro.hook

import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.os.Build
import android.renderscript.ScriptIntrinsicBlur
import android.view.View
import com.hyperlight.pro.prefs.PrefsReader
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

internal object BlurHooks {

    fun install(cl: ClassLoader) {
        installA1GlobalBlur(cl)
        installA2SoftGlass(cl)
        installA3HazeBlur(cl)
    }

    private fun shouldBlockBlur(effect: RenderEffect? = null): Boolean {
        val prefs = PrefsReader.snapshot
        if (!prefs.a1GlobalBlur) return false
        if (prefs.f1ExemptPreviewCards && (PreviewGuard.isInPreview() || PreviewGuard.isExemptEffect(effect))) {
            return false
        }
        return true
    }

    @Suppress("DEPRECATION")
    private fun installA1GlobalBlur(cl: ClassLoader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            HookUtil.safeHook("A1.RenderNode.setRenderEffect") {
                XposedHelpers.findAndHookMethod(
                    RenderNode::class.java,
                    "setRenderEffect",
                    RenderEffect::class.java,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val effect = param.args[0] as? RenderEffect ?: return
                            if (shouldBlockBlur(effect)) {
                                param.args[0] = null
                            }
                        }
                    },
                )
            }

            HookUtil.safeHook("A1.View.setRenderEffect") {
                XposedHelpers.findAndHookMethod(
                    View::class.java,
                    "setRenderEffect",
                    RenderEffect::class.java,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val effect = param.args[0] as? RenderEffect ?: return
                            if (shouldBlockBlur(effect)) {
                                param.args[0] = null
                            }
                        }
                    },
                )
            }
        }

        HookUtil.safeHook("A1.ScriptIntrinsicBlur") {
            XposedBridge.hookAllMethods(
                ScriptIntrinsicBlur::class.java,
                "forEach",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (shouldBlockBlur()) {
                            param.result = null
                        }
                    }
                },
            )
        }

        HookUtil.safeHook("A1.oi") {
            val oiClass = HookUtil.findClass(cl, "oi") ?: return@safeHook
            val cb = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (shouldBlockBlur()) {
                        param.result = null
                    }
                }
            }
            XposedHelpers.findAndHookMethod(oiClass, "a", java.lang.Float.TYPE, java.lang.Integer.TYPE, cb)
            XposedHelpers.findAndHookMethod(oiClass, "b", java.lang.Float.TYPE, java.lang.Integer.TYPE, cb)
        }

        HookUtil.safeHook("A1.ni") {
            val niClass = HookUtil.findClass(cl, "ni") ?: return@safeHook
            XposedHelpers.findAndHookMethod(niClass, "a", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val prefs = PrefsReader.snapshot
                    if (!prefs.a1GlobalBlur) return
                    if (prefs.f1ExemptPreviewCards &&
                        (PreviewGuard.isInPreview() || PreviewGuard.isExemptWrapper(param.thisObject))
                    ) {
                        return
                    }
                    param.result = null
                }

                override fun afterHookedMethod(param: MethodHookParam) {
                    if (PrefsReader.snapshot.f1ExemptPreviewCards &&
                        (PreviewGuard.isInPreview() || PreviewGuard.isExemptWrapper(param.thisObject))
                    ) {
                        PreviewGuard.markExemptEffect(param.result as? RenderEffect)
                    }
                }
            })
        }
    }

    private fun installA2SoftGlass(cl: ClassLoader) {
        HookUtil.safeHook("A2.kg2") {
            val kg2Class = HookUtil.findClass(cl, "kg2") ?: return@safeHook
            val zf2Class = HookUtil.findClass(cl, "zf2")
            val textureEnum = zf2Class?.let { runCatching { XposedHelpers.getStaticObjectField(it, "e") }.getOrNull() }

            XposedHelpers.findAndHookMethod(kg2Class, "c", Any::class.java, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val prefs = PrefsReader.snapshot
                    val mode = XposedHelpers.getObjectField(param.thisObject, "l")
                    val isPreviewTexture = textureEnum != null && mode === textureEnum

                    if (isPreviewTexture && prefs.f1ExemptPreviewCards) {
                        PreviewGuard.enter()
                        param.setObjectExtra("hlp_preview", java.lang.Boolean.TRUE)
                        return
                    }

                    if (prefs.a2SoftGlass) {
                        val origVe2 = XposedHelpers.getObjectField(param.thisObject, "f")
                        if (origVe2 != null) {
                            param.setObjectExtra("hlp_ve2", origVe2)
                            XposedHelpers.setObjectField(param.thisObject, "f", null)
                        }
                    }
                }

                override fun afterHookedMethod(param: MethodHookParam) {
                    if (param.getObjectExtra("hlp_preview") == java.lang.Boolean.TRUE) {
                        runCatching {
                            val ag2 = XposedHelpers.getObjectField(param.thisObject, "g")
                            val cachedEffect = ag2?.let { XposedHelpers.getObjectField(it, "b") as? RenderEffect }
                            PreviewGuard.markExemptEffect(cachedEffect)

                            val mg2 = XposedHelpers.getObjectField(param.thisObject, "n")
                            if (mg2 != null) {
                                val holderEffect = XposedHelpers.getObjectField(mg2, "e") as? RenderEffect
                                PreviewGuard.markExemptEffect(holderEffect)
                                val wrapper = XposedHelpers.getObjectField(mg2, "f")
                                PreviewGuard.markExemptWrapper(wrapper)
                            }
                        }
                        PreviewGuard.exit()
                        return
                    }

                    val origVe2 = param.getObjectExtra("hlp_ve2")
                    if (origVe2 != null) {
                        XposedHelpers.setObjectField(param.thisObject, "f", origVe2)
                    }
                }
            })
        }

        HookUtil.safeHook("A2.a00") {
            val a00Class = HookUtil.findClass(cl, "a00") ?: return@safeHook
            XposedHelpers.findAndHookMethod(
                a00Class,
                "invoke",
                Any::class.java,
                Any::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val prefs = PrefsReader.snapshot
                        if (!prefs.a2SoftGlass || prefs.f1ExemptPreviewCards) return
                        val target = XposedHelpers.getObjectField(param.thisObject, "h")
                        if (target != null && target.javaClass.name == "ve2") {
                            param.result = HookUtil.getUnit(cl) ?: Any()
                        }
                    }
                },
            )
        }
    }

    private fun installA3HazeBlur(cl: ClassLoader) {
        HookUtil.safeHook("A3.cj0") {
            val cj0Class = HookUtil.findClass(cl, "cj0") ?: return@safeHook
            val cb = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (PrefsReader.snapshot.a3HazeBlur) {
                        param.result = null
                    }
                }
            }
            XposedBridge.hookAllMethods(cj0Class, "b", cb)
            XposedBridge.hookAllMethods(cj0Class, "c", cb)
        }

        HookUtil.safeHook("A3.dz1") {
            val dz1Class = HookUtil.findClass(cl, "dz1") ?: return@safeHook
            XposedBridge.hookAllMethods(dz1Class, "d", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (PrefsReader.snapshot.a3HazeBlur) {
                        param.result = HookUtil.getUnit(cl)
                    }
                }
            })
            XposedBridge.hookAllMethods(dz1Class, "a", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (PrefsReader.snapshot.a3HazeBlur) {
                        param.result = null
                    }
                }
            })
        }
    }
}
