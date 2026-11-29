package com.hyperlight.pro.prefs

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build

object PrefsStore {

    data class PrefsHandle(
        val prefs: SharedPreferences,
        val isWorldReadable: Boolean,
    )

    @Suppress("DEPRECATION")
    fun open(context: Context): PrefsHandle {
        return try {
            val prefs = context.getSharedPreferences(PrefsSpec.PREFS_NAME, Context.MODE_WORLD_READABLE)
            PrefsHandle(prefs = prefs, isWorldReadable = true)
        } catch (_: SecurityException) {
            val prefs = context.getSharedPreferences(PrefsSpec.PREFS_NAME, Context.MODE_PRIVATE)
            PrefsHandle(prefs = prefs, isWorldReadable = false)
        }
    }

    fun isModuleActive(handle: PrefsHandle): Boolean {
        return handle.isWorldReadable || ModuleStatus.isSelfHooked()
    }

    fun ensureInitialized(prefs: SharedPreferences) {
        val editor = prefs.edit()
        var dirty = false
        for (item in PrefsSpec.items) {
            if (!prefs.contains(item.key)) {
                editor.putBoolean(item.key, item.defaultValue)
                dirty = true
            }
        }
        if (dirty) {
            editor.apply()
        }
    }

    fun loadMap(prefs: SharedPreferences): Map<String, Boolean> {
        return PrefsSpec.items.associate { item ->
            item.key to prefs.getBoolean(item.key, item.defaultValue)
        }
    }

    fun setBoolean(prefs: SharedPreferences, key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun applyAll(prefs: SharedPreferences, value: Boolean): Map<String, Boolean> {
        val editor = prefs.edit()
        val result = LinkedHashMap<String, Boolean>(PrefsSpec.items.size)
        for (item in PrefsSpec.items) {
            editor.putBoolean(item.key, value)
            result[item.key] = value
        }
        editor.apply()
        return result
    }

    fun applyEssentialPreset(prefs: SharedPreferences): Map<String, Boolean> {
        val editor = prefs.edit()
        val result = LinkedHashMap<String, Boolean>(PrefsSpec.items.size)
        for (item in PrefsSpec.items) {
            val value = item.essentialPreset
            editor.putBoolean(item.key, value)
            result[item.key] = value
        }
        editor.apply()
        return result
    }

    fun getTargetAppVersion(context: Context): String? {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    PrefsSpec.TARGET_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(PrefsSpec.TARGET_PACKAGE, 0)
            }
            info.versionName
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Throwable) {
            null
        }
    }
}
