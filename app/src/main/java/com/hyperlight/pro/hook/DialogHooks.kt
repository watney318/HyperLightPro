package com.hyperlight.pro.hook

import android.app.Activity
import android.app.AlertDialog
import com.hyperlight.pro.prefs.PrefsReader
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

internal object DialogHooks {

    private data class OptionItem(
        val label: String,
        val onClick: Any?,
    )

    private data class PopupMenuSpec(
        val title: String?,
        val options: List<OptionItem>,
    )

    private data class ModalDialogSpec(
        val title: String?,
        val options: List<OptionItem>,
        val showBottomButton: Boolean,
        val bottomLabel: String?,
        val bottomAction: Any?,
    )

    private data class SpinnerSpec(
        val title: String?,
        val labels: List<String>,
        val selectedIndex: Int,
        val callbackState: Any?,
    )

    @Volatile
    var currentActivityRef: WeakReference<Activity>? = null

    private val listTitles = Collections.synchronizedMap(WeakHashMap<Any, String?>())
    private val popupMenuSpecs = Collections.synchronizedMap(WeakHashMap<Any, PopupMenuSpec>())
    private val spinnerTitles = Collections.synchronizedMap(WeakHashMap<Any, String?>())
    private val spinnerSpecs = Collections.synchronizedMap(WeakHashMap<Any, SpinnerSpec>())
    private val modalSpecs = Collections.synchronizedMap(WeakHashMap<Any, ModalDialogSpec>())

    private val activeStates: MutableSet<Any> = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<Any, Boolean>()),
    )

    fun install(cl: ClassLoader) {
        installC1FloatingPopups(cl)
        installC1Spinners(cl)
        installC1ModalDialogs(cl)
        installC1AnchorBlur(cl)
        installC2ModalFx(cl)
    }

    private fun currentActivity(): Activity? {
        val activity = currentActivityRef?.get() ?: return null
        return if (activity.isFinishing || activity.isDestroyed) null else activity
    }

    private fun isStateTrue(xd1: Any?): Boolean {
        if (xd1 == null) return false
        return runCatching { XposedHelpers.callMethod(xd1, "getValue") == java.lang.Boolean.TRUE }.getOrDefault(false)
    }

    private fun resetStateFalse(xd1: Any?) {
        if (xd1 == null) return
        runCatching { XposedHelpers.callMethod(xd1, "setValue", java.lang.Boolean.FALSE) }
    }

    private fun parseDialogOptions(rawList: List<*>?): List<OptionItem> {
        if (rawList.isNullOrEmpty()) return emptyList()
        val result = ArrayList<OptionItem>(rawList.size)
        for (item in rawList) {
            if (item == null || item.javaClass.name != "u20") return emptyList()
            val label = (XposedHelpers.getObjectField(item, "a") as? String).orEmpty()
            val onClick = XposedHelpers.getObjectField(item, "b")
            result.add(OptionItem(label, onClick))
        }
        return result
    }

    private fun invokeQd0(qd0: Any?) {
        if (qd0 == null) return
        runCatching { XposedHelpers.callMethod(qd0, "a") }
    }

    private fun installC1FloatingPopups(cl: ClassLoader) {
        // Associate list -> title during br2.c composition
        HookUtil.safeHook("C1.br2.c") {
            val br2Class = HookUtil.findClass(cl, "br2") ?: return@safeHook
            XposedBridge.hookAllMethods(br2Class, "c", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.size < 5) return
                    val list = param.args[4] as? List<*> ?: return
                    val title = (param.args[2] as? String)?.takeIf { it.isNotBlank() }
                        ?: (param.args[1] as? String)?.takeIf { it.isNotBlank() }
                    listTitles[list] = title
                }
            })
        }

        // Associate internal popup showState -> PopupMenuSpec during br2.a composition
        HookUtil.safeHook("C1.br2.a") {
            val br2Class = HookUtil.findClass(cl, "br2") ?: return@safeHook
            XposedBridge.hookAllMethods(br2Class, "a", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.size < 3) return
                    val xd1 = param.args[0] ?: return
                    val rawList = param.args[2] as? List<*> ?: return
                    val options = parseDialogOptions(rawList)
                    if (options.isNotEmpty()) {
                        popupMenuSpecs[xd1] = PopupMenuSpec(listTitles[rawList], options)
                    }
                }
            })
        }

        // Intercept TopBar popup button click lambda k91(d=2) before opening glass popup
        HookUtil.safeHook("C1.k91") {
            val k91Class = HookUtil.findClass(cl, "k91") ?: return@safeHook
            XposedHelpers.findAndHookMethod(k91Class, "a", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val d = XposedHelpers.getIntField(param.thisObject, "d")
                    if (d == 0 || d == 1) return
                    if (!PrefsReader.snapshot.c1ReplaceFloatingDialogs) return
                    val activity = currentActivity() ?: return

                    val internalState = XposedHelpers.getObjectField(param.thisObject, "e")
                    val externalState = XposedHelpers.getObjectField(param.thisObject, "f")
                    val popupSpec = internalState?.let { popupMenuSpecs[it] }
                    val modalSpec = externalState?.let { modalSpecs[it] }

                    if (popupSpec == null && modalSpec == null) return

                    // Trigger button haptic feedback
                    runCatching {
                        val haptics = XposedHelpers.getObjectField(param.thisObject, "h")
                        if (haptics != null) {
                            XposedHelpers.callMethod(haptics, "c", Integer.valueOf(6))
                        }
                    }

                    if (popupSpec != null && internalState != null) {
                        showPopupMenuDialog(activity, internalState, popupSpec)
                    } else if (modalSpec != null && externalState != null) {
                        showModalDialog(activity, externalState, modalSpec)
                    }
                    param.result = HookUtil.getUnit(cl)
                }
            })
        }

        // Safety fallback if e60.a is ever triggered directly while state == true
        HookUtil.safeHook("C1.e60.a") {
            val e60Class = HookUtil.findClass(cl, "e60") ?: return@safeHook
            XposedBridge.hookAllMethods(e60Class, "a", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.isEmpty()) return
                    if (!PrefsReader.snapshot.c1ReplaceFloatingDialogs) return
                    val xd1 = param.args[0] ?: return
                    if (!isStateTrue(xd1)) return
                    val activity = currentActivity() ?: return

                    val popupSpec = popupMenuSpecs[xd1]
                    if (popupSpec != null) {
                        resetStateFalse(xd1)
                        showPopupMenuDialog(activity, xd1, popupSpec)
                        return
                    }
                    val spinSpec = spinnerSpecs[xd1]
                    if (spinSpec != null) {
                        resetStateFalse(xd1)
                        showSpinnerDialog(activity, xd1, spinSpec)
                    }
                }
            })
        }
    }

    private fun installC1Spinners(cl: ClassLoader) {
        // Capture preference title from p6.c(..., lr(dh0), ...)
        HookUtil.safeHook("C1.p6.c") {
            val p6Class = HookUtil.findClass(cl, "p6") ?: return@safeHook
            XposedBridge.hookAllMethods(p6Class, "c", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.size < 6) return
                    val title = (param.args[0] as? String)?.takeIf { it.isNotBlank() } ?: return
                    val lrObj = param.args[5] ?: return
                    if (lrObj.javaClass.name != "lr") return
                    val inner = XposedHelpers.getObjectField(lrObj, "f") ?: return
                    if (inner.javaClass.name == "dh0") {
                        val xd1 = XposedHelpers.getObjectField(inner, "f") ?: return
                        spinnerTitles[xd1] = title
                    }
                }
            })
        }

        // Record spinner entries/selection/callback during dh0.b composition
        HookUtil.safeHook("C1.dh0") {
            val dh0Class = HookUtil.findClass(cl, "dh0") ?: return@safeHook
            XposedHelpers.findAndHookMethod(
                dh0Class,
                "b",
                Any::class.java,
                Any::class.java,
                Any::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val xd1 = XposedHelpers.getObjectField(param.thisObject, "f") ?: return
                        val rawEntries = XposedHelpers.getObjectField(param.thisObject, "j") as? List<*> ?: return
                        if (rawEntries.isEmpty()) return
                        val labels = List(rawEntries.size) { index ->
                            val entry = rawEntries[index]
                            if (entry != null && entry.javaClass.name == "ah2") {
                                (XposedHelpers.getObjectField(entry, "a") as? String).orEmpty()
                            } else {
                                entry?.toString().orEmpty()
                            }
                        }
                        val selectedIndex = XposedHelpers.getIntField(param.thisObject, "k")
                        val callbackState = XposedHelpers.getObjectField(param.thisObject, "m")
                        val spec = SpinnerSpec(
                            title = spinnerTitles[xd1],
                            labels = labels,
                            selectedIndex = selectedIndex,
                            callbackState = callbackState,
                        )
                        spinnerSpecs[xd1] = spec

                        if (PrefsReader.snapshot.c1ReplaceFloatingDialogs && isStateTrue(xd1)) {
                            val activity = currentActivity()
                            if (activity != null) {
                                resetStateFalse(xd1)
                                showSpinnerDialog(activity, xd1, spec)
                            }
                        }
                    }
                },
            )
        }

        // Intercept spinner row click bh0.a() directly before Compose popup state toggles
        HookUtil.safeHook("C1.bh0") {
            val bh0Class = HookUtil.findClass(cl, "bh0") ?: return@safeHook
            XposedHelpers.findAndHookMethod(bh0Class, "a", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!PrefsReader.snapshot.c1ReplaceFloatingDialogs) return
                    val enabled = XposedHelpers.getBooleanField(param.thisObject, "d")
                    if (!enabled) return
                    val xd1 = XposedHelpers.getObjectField(param.thisObject, "e") ?: return
                    val spec = spinnerSpecs[xd1] ?: return
                    val activity = currentActivity() ?: return

                    runCatching {
                        val ui0 = XposedHelpers.getObjectField(param.thisObject, "g")
                        if (ui0 != null) {
                            XposedHelpers.callMethod(ui0, "a", 6)
                        }
                    }

                    showSpinnerDialog(activity, xd1, spec)
                    param.result = HookUtil.getUnit(cl)
                }
            })
        }
    }

    private fun installC1ModalDialogs(cl: ClassLoader) {
        HookUtil.safeHook("C1.p6.k") {
            val p6Class = HookUtil.findClass(cl, "p6") ?: return@safeHook
            XposedBridge.hookAllMethods(p6Class, "k", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.size < 11) return
                    val xd1 = param.args[0] ?: return
                    val lrObj = param.args[10] ?: return
                    if (lrObj.javaClass.name != "lr") return
                    val un0Obj = XposedHelpers.getObjectField(lrObj, "f") ?: return
                    if (un0Obj.javaClass.name != "un0") return

                    val customContent = XposedHelpers.getObjectField(un0Obj, "e")
                    if (customContent != null) {
                        modalSpecs.remove(xd1)
                        return
                    }

                    val options = parseDialogOptions(XposedHelpers.getObjectField(un0Obj, "f") as? List<*>)
                    val showBottom = XposedHelpers.getBooleanField(un0Obj, "g")
                    if (options.isEmpty() && !showBottom) return

                    val spec = ModalDialogSpec(
                        title = (XposedHelpers.getObjectField(un0Obj, "d") as? String)?.takeIf { it.isNotBlank() },
                        options = options,
                        showBottomButton = showBottom,
                        bottomLabel = (XposedHelpers.getObjectField(un0Obj, "h") as? String)?.takeIf { it.isNotBlank() },
                        bottomAction = XposedHelpers.getObjectField(un0Obj, "i"),
                    )
                    modalSpecs[xd1] = spec

                    if (PrefsReader.snapshot.c1ReplaceFloatingDialogs && isStateTrue(xd1)) {
                        val activity = currentActivity() ?: return
                        resetStateFalse(xd1)
                        showModalDialog(activity, xd1, spec)
                    }
                }
            })
        }
    }

    private fun installC1AnchorBlur(cl: ClassLoader) {
        HookUtil.safeHook("C1.fh0") {
            val fh0Class = HookUtil.findClass(cl, "fh0") ?: return@safeHook
            XposedHelpers.findAndHookMethod(fh0Class, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val d = XposedHelpers.getIntField(param.thisObject, "d")
                    if ((d == 0 || d == 4) && PrefsReader.snapshot.c1ReplaceFloatingDialogs) {
                        val h02 = param.args[0] ?: return
                        HookUtil.resetAlpha(h02)
                        HookUtil.clearBlur(h02)
                    }
                }
            })
        }
    }

    private fun installC2ModalFx(cl: ClassLoader) {
        HookUtil.safeHook("C2.yj0") {
            val yj0Class = HookUtil.findClass(cl, "yj0") ?: return@safeHook
            XposedHelpers.findAndHookMethod(yj0Class, "c", Any::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val d = XposedHelpers.getIntField(param.thisObject, "d")
                    if ((d == 2 || d == 3) && PrefsReader.snapshot.c2ModalDialogFx) {
                        val h02 = param.args[0] ?: return
                        HookUtil.resetScale(h02)
                        HookUtil.clearBlur(h02)
                    }
                }
            })
        }
    }

    private fun showPopupMenuDialog(activity: Activity, stateKey: Any, spec: PopupMenuSpec) {
        if (!activeStates.add(stateKey)) return
        val labels = Array<CharSequence>(spec.options.size) { spec.options[it].label }
        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) {
                activeStates.remove(stateKey)
                return@runOnUiThread
            }
            val builder = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            spec.title?.let { builder.setTitle(it) }
            builder.setItems(labels) { _, which ->
                invokeQd0(spec.options.getOrNull(which)?.onClick)
            }
            builder.setNegativeButton(android.R.string.cancel, null)
            builder.setOnDismissListener { activeStates.remove(stateKey) }
            runCatching { builder.show() }.onFailure { activeStates.remove(stateKey) }
        }
    }

    private fun showSpinnerDialog(activity: Activity, stateKey: Any, spec: SpinnerSpec) {
        if (!activeStates.add(stateKey)) return
        val labels = Array<CharSequence>(spec.labels.size) { spec.labels[it] }
        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) {
                activeStates.remove(stateKey)
                return@runOnUiThread
            }
            val builder = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            spec.title?.let { builder.setTitle(it) }
            val checked = spec.selectedIndex.coerceIn(-1, labels.lastIndex)
            builder.setSingleChoiceItems(labels, checked) { dialog, which ->
                val be0 = spec.callbackState?.let {
                    runCatching { XposedHelpers.callMethod(it, "getValue") }.getOrNull()
                }
                if (be0 != null) {
                    runCatching { XposedHelpers.callMethod(be0, "c", Integer.valueOf(which)) }
                }
                dialog.dismiss()
            }
            builder.setNegativeButton(android.R.string.cancel, null)
            builder.setOnDismissListener { activeStates.remove(stateKey) }
            runCatching { builder.show() }.onFailure { activeStates.remove(stateKey) }
        }
    }

    private fun showModalDialog(activity: Activity, stateKey: Any, spec: ModalDialogSpec) {
        if (!activeStates.add(stateKey)) return
        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) {
                activeStates.remove(stateKey)
                return@runOnUiThread
            }
            val builder = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            if (spec.options.size == 1 && spec.showBottomButton) {
                spec.title?.let { builder.setMessage(it) }
                val single = spec.options[0]
                if (spec.bottomLabel != null) {
                    builder.setNegativeButton(single.label) { _, _ -> invokeQd0(single.onClick) }
                    builder.setPositiveButton(spec.bottomLabel) { _, _ -> invokeQd0(spec.bottomAction) }
                } else {
                    builder.setPositiveButton(single.label) { _, _ -> invokeQd0(single.onClick) }
                    builder.setNegativeButton(android.R.string.cancel) { _, _ -> invokeQd0(spec.bottomAction) }
                }
            } else {
                spec.title?.let { builder.setTitle(it) }
                if (spec.options.isNotEmpty()) {
                    val labels = Array<CharSequence>(spec.options.size) { spec.options[it].label }
                    builder.setItems(labels) { _, which ->
                        invokeQd0(spec.options.getOrNull(which)?.onClick)
                    }
                }
                if (spec.showBottomButton) {
                    val label = spec.bottomLabel ?: activity.getString(android.R.string.cancel)
                    builder.setNegativeButton(label) { _, _ -> invokeQd0(spec.bottomAction) }
                }
            }
            builder.setOnDismissListener { activeStates.remove(stateKey) }
            runCatching { builder.show() }.onFailure { activeStates.remove(stateKey) }
        }
    }
}
