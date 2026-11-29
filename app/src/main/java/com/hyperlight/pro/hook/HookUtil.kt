package com.hyperlight.pro.hook

import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.Collections
import java.util.WeakHashMap

internal object HookUtil {
    private const val TAG = "[HyperLightPro]"
    private val unitCache = Collections.synchronizedMap(WeakHashMap<ClassLoader, Any>())

    fun safeHook(name: String, block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            XposedBridge.log("$TAG Hook [$name] failed: ${t.javaClass.simpleName}: ${t.message}")
        }
    }

    fun findClass(cl: ClassLoader, name: String): Class<*>? {
        return XposedHelpers.findClassIfExists(name, cl)
    }

    fun getUnit(cl: ClassLoader): Any? {
        unitCache[cl]?.let { return it }
        val unitClass = findClass(cl, "zs2") ?: return null
        val instance = runCatching { XposedHelpers.getStaticObjectField(unitClass, "a") }.getOrNull()
        if (instance != null) {
            unitCache[cl] = instance
        }
        return instance
    }

    fun clearBlur(h02: Any?) {
        if (h02 == null) return
        if (XposedHelpers.getObjectField(h02, "w") != null) {
            XposedHelpers.setObjectField(h02, "w", null)
            val flags = XposedHelpers.getIntField(h02, "d")
            XposedHelpers.setIntField(h02, "d", flags or 131072)
        }
    }

    fun resetScale(h02: Any?) {
        if (h02 == null) return
        XposedHelpers.callMethod(h02, "n", 1.0f)
        XposedHelpers.callMethod(h02, "o", 1.0f)
    }

    fun resetTx(h02: Any?) {
        if (h02 == null) return
        XposedHelpers.callMethod(h02, "z", 0.0f)
    }

    fun resetTy(h02: Any?) {
        if (h02 == null) return
        XposedHelpers.callMethod(h02, "B", 0.0f)
    }

    fun resetAlpha(h02: Any?) {
        if (h02 == null) return
        XposedHelpers.callMethod(h02, "d", 1.0f)
    }

    fun disableClip(h02: Any?) {
        if (h02 == null) return
        XposedHelpers.callMethod(h02, "h", false)
    }

    fun resetRotation(h02: Any?) {
        if (h02 == null) return
        XposedHelpers.callMethod(h02, "k", 0.0f)
        XposedHelpers.callMethod(h02, "m", 0.0f)
    }
}
