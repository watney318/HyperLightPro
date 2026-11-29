package com.hyperlight.pro.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hyperlight.pro.R
import com.hyperlight.pro.prefs.FeatureGroup
import com.hyperlight.pro.prefs.PrefsSpec
import com.hyperlight.pro.prefs.PrefsStore
import com.hyperlight.pro.ui.theme.AppTheme
import com.hyperlight.pro.ui.theme.isInDarkTheme
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.Text as MiuixText

class MainActivity : ComponentActivity() {

    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                HyperLightProScreen(resumeTick = resumeTick)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

@Composable
private fun HyperLightProScreen(resumeTick: Int) {
    val context = LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()

    var handle by remember {
        mutableStateOf(
            PrefsStore.open(context).also {
                PrefsStore.ensureInitialized(it.prefs)
            },
        )
    }
    var active by remember { mutableStateOf(PrefsStore.isModuleActive(handle)) }
    var targetVersion by remember { mutableStateOf(PrefsStore.getTargetAppVersion(context)) }
    var states by remember { mutableStateOf(PrefsStore.loadMap(handle.prefs)) }

    fun reloadStatus(showToast: Boolean = false) {
        val nextHandle = PrefsStore.open(context).also {
            PrefsStore.ensureInitialized(it.prefs)
        }
        handle = nextHandle
        active = PrefsStore.isModuleActive(nextHandle)
        targetVersion = PrefsStore.getTargetAppVersion(context)
        states = PrefsStore.loadMap(nextHandle.prefs)
        if (showToast) {
            Toast.makeText(context, R.string.toast_status_refreshed, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(resumeTick) {
        if (resumeTick > 0) {
            reloadStatus(showToast = false)
        }
    }

    val enabledCount = states.values.count { it }
    val totalCount = PrefsSpec.items.size

    Scaffold(
        popupHost = { },
        topBar = {
            TopAppBar(
                title = stringResource(R.string.app_name),
                color = MiuixTheme.colorScheme.surface,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = { reloadStatus(showToast = true) }) {
                        Icon(
                            imageVector = MiuixIcons.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = MiuixTheme.colorScheme.onBackground,
                        )
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.systemBars
            .add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        LazyColumn(
            overscrollEffect = null,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding() + 20.dp,
            ),
        ) {
            item(key = "status") {
                StatusCard(
                    active = active,
                    worldReadable = handle.isWorldReadable,
                    targetVersion = targetVersion,
                    enabledCount = enabledCount,
                    totalCount = totalCount,
                    onClick = { reloadStatus(showToast = true) },
                )
            }

            item(key = "quick_actions") {
                SmallTitle(text = stringResource(R.string.section_quick_actions))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    ArrowPreference(
                        title = stringResource(R.string.action_open_hyperlight_info),
                        summary = stringResource(R.string.action_open_hyperlight_info_summary),
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${PrefsSpec.TARGET_PACKAGE}")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }.onFailure {
                                Toast.makeText(
                                    context,
                                    R.string.action_hyperlight_not_found,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    )
                    BasicComponent(
                        title = stringResource(R.string.action_enable_all),
                        summary = stringResource(R.string.action_enable_all_summary),
                        onClick = {
                            states = PrefsStore.applyAll(handle.prefs, true)
                            Toast.makeText(context, R.string.toast_all_enabled, Toast.LENGTH_SHORT).show()
                        },
                    )
                    BasicComponent(
                        title = stringResource(R.string.action_preset_essential),
                        summary = stringResource(R.string.action_preset_essential_summary),
                        onClick = {
                            states = PrefsStore.applyEssentialPreset(handle.prefs)
                            Toast.makeText(context, R.string.toast_preset_essential, Toast.LENGTH_SHORT).show()
                        },
                    )
                    BasicComponent(
                        title = stringResource(R.string.action_disable_all),
                        summary = stringResource(R.string.action_disable_all_summary),
                        onClick = {
                            states = PrefsStore.applyAll(handle.prefs, false)
                            Toast.makeText(context, R.string.toast_all_disabled, Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }

            FeatureGroup.entries.forEach { group ->
                val groupItems = PrefsSpec.itemsByGroup[group].orEmpty()
                if (groupItems.isNotEmpty()) {
                    item(key = "group_${group.name}") {
                        SmallTitle(text = stringResource(group.titleRes))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            Column {
                                groupItems.forEach { item ->
                                    val checked = states[item.key] ?: item.defaultValue
                                    SwitchPreference(
                                        title = stringResource(item.titleRes),
                                        summary = stringResource(item.summaryRes),
                                        checked = checked,
                                        onCheckedChange = { newValue ->
                                            states = states.toMutableMap().apply {
                                                put(item.key, newValue)
                                            }
                                            PrefsStore.setBoolean(handle.prefs, item.key, newValue)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "footer") {
                MiuixText(
                    text = stringResource(R.string.footer_hint),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusCard(
    active: Boolean,
    worldReadable: Boolean,
    targetVersion: String?,
    enabledCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
) {
    val darkTheme = isInDarkTheme()
    val dynamicColor = MiuixTheme.isDynamicColor

    val statusColor = if (!active) {
        when {
            dynamicColor -> MiuixTheme.colorScheme.errorContainer
            darkTheme -> Color(0xFF3D1C1C)
            else -> Color(0xFFFDE8E8)
        }
    } else {
        when {
            dynamicColor -> MiuixTheme.colorScheme.secondaryContainer
            darkTheme -> Color(0xFF1A3825)
            else -> Color(0xFFDFFAE4)
        }
    }

    val iconTint = if (!active) {
        if (dynamicColor) MiuixTheme.colorScheme.error.copy(alpha = 0.8f) else Color(0xFFDC3545)
    } else {
        if (dynamicColor) MiuixTheme.colorScheme.primary.copy(alpha = 0.8f) else Color(0xFF36D167)
    }

    val titleText = stringResource(if (active) R.string.status_active else R.string.status_inactive)
    val targetLine = if (targetVersion != null) {
        stringResource(R.string.status_target_installed, targetVersion)
    } else {
        stringResource(R.string.status_target_missing)
    }
    val summaryText = when {
        !active -> stringResource(R.string.status_inactive_hint)
        !worldReadable -> stringResource(R.string.status_prefs_unreadable)
        else -> targetLine
    }
    val bottomLabel = stringResource(R.string.status_enabled_count, enabledCount, totalCount)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.defaultColors(color = statusColor),
            onClick = onClick,
            showIndication = true,
            pressFeedbackType = PressFeedbackType.Tilt,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(24.dp, 28.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    Image(
                        modifier = Modifier.size(104.dp),
                        painter = painterResource(if (active) R.drawable.ic_status_ok else R.drawable.ic_status_warn),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(iconTint),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    MiuixText(
                        text = titleText,
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    MiuixText(
                        text = summaryText,
                        style = MiuixTheme.textStyles.body2,
                    )
                    Spacer(Modifier.height(14.dp))
                    MiuixText(
                        text = bottomLabel,
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}
