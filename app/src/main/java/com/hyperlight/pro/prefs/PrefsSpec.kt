package com.hyperlight.pro.prefs

import androidx.annotation.StringRes
import com.hyperlight.pro.R

enum class FeatureGroup(@StringRes val titleRes: Int) {
    BLUR(R.string.group_blur),
    TRANSITION(R.string.group_transition),
    DIALOG(R.string.group_dialog),
    BUTTON(R.string.group_button),
    SCROLL(R.string.group_scroll),
    PREVIEW(R.string.group_preview),
}

data class FeatureItem(
    val key: String,
    val code: String,
    val group: FeatureGroup,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val defaultValue: Boolean = true,
    val essentialPreset: Boolean = false,
)

data class PrefsSnapshot(
    val a1GlobalBlur: Boolean = true,
    val a2SoftGlass: Boolean = true,
    val a3HazeBlur: Boolean = true,
    val b1PageBgBlur: Boolean = true,
    val b2PageBgTransform: Boolean = true,
    val b3PageBgScrim: Boolean = true,
    val b4PredictiveBack: Boolean = true,
    val c1ReplaceFloatingDialogs: Boolean = true,
    val c2ModalDialogFx: Boolean = true,
    val d1ButtonDrag: Boolean = true,
    val d2NeighborRepulsion: Boolean = true,
    val d3ButtonPressFx: Boolean = true,
    val d4SwitchBlur: Boolean = true,
    val d5TabJelly: Boolean = true,
    val d6TextScrollBlur: Boolean = true,
    val e1HomeCardStack: Boolean = true,
    val e2AboutDevStackBlur: Boolean = true,
    val e3SearchBarBlurShrink: Boolean = true,
    val e4TitleOverscrollZoom: Boolean = true,
    val e5ListOverscroll: Boolean = true,
    val f1ExemptPreviewCards: Boolean = true,
)

object PrefsSpec {
    const val TARGET_PACKAGE = "com.kiminonawa.HyperLight"
    const val TARGET_TESTED_VERSION = "1.2.4"
    const val MODULE_PACKAGE = "com.hyperlight.pro"
    const val PREFS_NAME = "hyperlight_pro_prefs"

    const val KEY_A1 = "disable_a1_global_blur"
    const val KEY_A2 = "disable_a2_soft_glass"
    const val KEY_A3 = "disable_a3_haze_blur"

    const val KEY_B1 = "disable_b1_page_bg_blur"
    const val KEY_B2 = "disable_b2_page_bg_transform"
    const val KEY_B3 = "disable_b3_page_bg_scrim"
    const val KEY_B4 = "disable_b4_predictive_back"

    const val KEY_C1 = "enable_c1_native_dialogs"
    const val KEY_C2 = "disable_c2_modal_dialog_fx"

    const val KEY_D1 = "disable_d1_button_drag"
    const val KEY_D2 = "disable_d2_neighbor_repulsion"
    const val KEY_D3 = "disable_d3_button_press_fx"
    const val KEY_D4 = "disable_d4_switch_blur"
    const val KEY_D5 = "disable_d5_tab_jelly"
    const val KEY_D6 = "disable_d6_text_scroll_blur"

    const val KEY_E1 = "disable_e1_home_card_stack"
    const val KEY_E2 = "disable_e2_about_dev_stack_blur"
    const val KEY_E3 = "disable_e3_search_bar_blur_shrink"
    const val KEY_E4 = "disable_e4_title_overscroll_zoom"
    const val KEY_E5 = "disable_e5_list_overscroll"

    const val KEY_F1 = "enable_f1_preview_exempt"

    val items: List<FeatureItem> = listOf(
        FeatureItem(KEY_A1, "A1", FeatureGroup.BLUR, R.string.feature_a1_title, R.string.feature_a1_summary, defaultValue = true, essentialPreset = true),
        FeatureItem(KEY_A2, "A2", FeatureGroup.BLUR, R.string.feature_a2_title, R.string.feature_a2_summary, defaultValue = true, essentialPreset = true),
        FeatureItem(KEY_A3, "A3", FeatureGroup.BLUR, R.string.feature_a3_title, R.string.feature_a3_summary, defaultValue = true, essentialPreset = true),

        FeatureItem(KEY_B1, "B1", FeatureGroup.TRANSITION, R.string.feature_b1_title, R.string.feature_b1_summary, defaultValue = true, essentialPreset = true),
        FeatureItem(KEY_B2, "B2", FeatureGroup.TRANSITION, R.string.feature_b2_title, R.string.feature_b2_summary, defaultValue = true, essentialPreset = true),
        FeatureItem(KEY_B3, "B3", FeatureGroup.TRANSITION, R.string.feature_b3_title, R.string.feature_b3_summary, defaultValue = true, essentialPreset = true),
        FeatureItem(KEY_B4, "B4", FeatureGroup.TRANSITION, R.string.feature_b4_title, R.string.feature_b4_summary, defaultValue = true, essentialPreset = true),

        FeatureItem(KEY_C1, "C1", FeatureGroup.DIALOG, R.string.feature_c1_title, R.string.feature_c1_summary, defaultValue = true, essentialPreset = true),
        FeatureItem(KEY_C2, "C2", FeatureGroup.DIALOG, R.string.feature_c2_title, R.string.feature_c2_summary, defaultValue = true, essentialPreset = true),

        FeatureItem(KEY_D1, "D1", FeatureGroup.BUTTON, R.string.feature_d1_title, R.string.feature_d1_summary, defaultValue = true, essentialPreset = false),
        FeatureItem(KEY_D2, "D2", FeatureGroup.BUTTON, R.string.feature_d2_title, R.string.feature_d2_summary, defaultValue = true, essentialPreset = false),
        FeatureItem(KEY_D3, "D3", FeatureGroup.BUTTON, R.string.feature_d3_title, R.string.feature_d3_summary, defaultValue = true, essentialPreset = false),
        FeatureItem(KEY_D4, "D4", FeatureGroup.BUTTON, R.string.feature_d4_title, R.string.feature_d4_summary, defaultValue = true, essentialPreset = false),
        FeatureItem(KEY_D5, "D5", FeatureGroup.BUTTON, R.string.feature_d5_title, R.string.feature_d5_summary, defaultValue = true, essentialPreset = false),
        FeatureItem(KEY_D6, "D6", FeatureGroup.BUTTON, R.string.feature_d6_title, R.string.feature_d6_summary, defaultValue = true, essentialPreset = false),

        FeatureItem(KEY_E1, "E1", FeatureGroup.SCROLL, R.string.feature_e1_title, R.string.feature_e1_summary, defaultValue = true, essentialPreset = false),
        FeatureItem(KEY_E2, "E2", FeatureGroup.SCROLL, R.string.feature_e2_title, R.string.feature_e2_summary, defaultValue = true, essentialPreset = false),
        FeatureItem(KEY_E3, "E3", FeatureGroup.SCROLL, R.string.feature_e3_title, R.string.feature_e3_summary, defaultValue = true, essentialPreset = false),
        FeatureItem(KEY_E4, "E4", FeatureGroup.SCROLL, R.string.feature_e4_title, R.string.feature_e4_summary, defaultValue = true, essentialPreset = false),
        FeatureItem(KEY_E5, "E5", FeatureGroup.SCROLL, R.string.feature_e5_title, R.string.feature_e5_summary, defaultValue = true, essentialPreset = false),

        FeatureItem(KEY_F1, "F1", FeatureGroup.PREVIEW, R.string.feature_f1_title, R.string.feature_f1_summary, defaultValue = true, essentialPreset = true),
    )

    val itemsByGroup: Map<FeatureGroup, List<FeatureItem>> = items.groupBy { it.group }
}
