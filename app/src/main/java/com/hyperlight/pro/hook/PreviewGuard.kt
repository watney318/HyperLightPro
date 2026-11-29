package com.hyperlight.pro.hook

import android.graphics.RenderEffect
import com.hyperlight.pro.prefs.PrefsReader
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import java.util.Collections
import java.util.WeakHashMap

internal object PreviewGuard {
    private val depth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }

    private val exemptEffects = Collections.synchronizedMap(WeakHashMap<RenderEffect, Boolean>())
    private val exemptWrappers = Collections.synchronizedMap(WeakHashMap<Any, Boolean>())

    fun enter() {
        depth.set((depth.get() ?: 0) + 1)
    }

    fun exit() {
        val current = depth.get() ?: 0
        depth.set(if (current > 1) current - 1 else 0)
    }

    fun isInPreview(): Boolean = (depth.get() ?: 0) > 0

    fun markExemptEffect(effect: RenderEffect?) {
        if (effect != null) {
            exemptEffects[effect] = java.lang.Boolean.TRUE
        }
    }

    fun markExemptWrapper(wrapper: Any?) {
        if (wrapper != null) {
            exemptWrappers[wrapper] = java.lang.Boolean.TRUE
        }
    }

    fun isExemptEffect(effect: RenderEffect?): Boolean {
        return effect != null && exemptEffects.containsKey(effect)
    }

    fun isExemptWrapper(wrapper: Any?): Boolean {
        return wrapper != null && exemptWrappers.containsKey(wrapper)
    }

    fun install(cl: ClassLoader) {
        installPreviewLambda(cl, "fi1")
        installPreviewLambda(cl, "nh1")
    }

    private fun installPreviewLambda(cl: ClassLoader, className: String) {
        HookUtil.safeHook("F1.$className") {
            val clazz = HookUtil.findClass(cl, className) ?: return@safeHook
            XposedHelpers.findAndHookMethod(clazz, "c", Any::class.java, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (PrefsReader.snapshot.f1ExemptPreviewCards) {
                        enter()
                        param.setObjectExtra("hlp_entered", java.lang.Boolean.TRUE)
                    }
                }

                override fun afterHookedMethod(param: MethodHookParam) {
                    if (param.getObjectExtra("hlp_entered") == java.lang.Boolean.TRUE) {
                        runCatching {
                            val h02 = param.args.firstOrNull()
                            if (h02 != null) {
                                val wrapper = XposedHelpers.getObjectField(h02, "w")
                                if (wrapper != null) {
                                    markExemptWrapper(wrapper)
                                    val effect = XposedHelpers.getObjectField(wrapper, "a") as? RenderEffect
                                    markExemptEffect(effect)
                                }
                            }
                        }
                        exit()
                    }
                }
            })
        }
    }
}
