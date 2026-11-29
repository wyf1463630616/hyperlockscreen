package com.aritxonly.myhypermodifier

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aritxonly.myhypermodifier.adaptive.MiuixFloatingTabItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Single-page settings host: the lockscreen module has one visible domain. */
@Composable
fun MyHyperModifierSettingsApp() {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val materialColors = remember(dark) { MhmPresetColors.material(dark) }
    val miuixColors = remember(dark, materialColors) { MhmPresetColors.miuix(materialColors, dark) }
    var settings by remember { mutableStateOf(ModifierSettingsStore.load(context)) }
    var scrollProgress by remember { mutableFloatStateOf(0f) }
    var restartState by remember { mutableStateOf(ScopeRestartState.Ready) }
    var showRestart by remember { mutableStateOf(false) }
    fun update(value: ModifierSettings) {
        settings = value
        ModifierSettingsStore.save(context, value)
    }

    fun restartSystemUi() {
        restartState = ScopeRestartState.Restarting
        Thread {
            val completed = try {
                ModifierSettingsStore.flushRemotePreferencesSync() &&
                    ProcessBuilder("su", "-c", "killall com.android.systemui")
                        .redirectErrorStream(true).start().waitFor() == 0
            } catch (_: Exception) {
                false
            }
            Handler(Looper.getMainLooper()).post {
                restartState = if (completed) ScopeRestartState.Succeeded else ScopeRestartState.Failed
            }
        }.start()
    }

    MiuixTheme(colors = miuixColors) {
        MaterialTheme(colorScheme = materialColors) {
            DeadlinerMiuixScaffold(
                scrollProgress = scrollProgress,
                navigationItems = emptyList<MiuixFloatingTabItem>(),
                selectedKey = "lockscreen",
                bottomBar = {},
                topBar = null,
                overlay = {
                    DeadlinerMiuixDialog(
                        show = showRestart,
                        title = "重新启动",
                        summary = restartSummary(restartState),
                        onDismissRequest = {
                            if (restartState != ScopeRestartState.Restarting) showRestart = false
                        },
                    ) {
                        DialogActions(
                            state = restartState,
                            onDismiss = { showRestart = false },
                            onConfirm = ::restartSystemUi,
                        )
                    }
                },
                deviceModeOverride = settings.deviceModeOverride,
            ) { padding ->
                SettingsScrollPage(padding, { scrollProgress = it }) {
                    Text(
                        "锁屏",
                        style = MiuixTheme.textStyles.title1,
                        modifier = Modifier.padding(start = 8.dp, top = 14.dp, bottom = 10.dp),
                    )
                    SettingsSection(topLabel = "模块") {
                        SettingsSwitchItem(
                            label = "启用锁屏模块",
                            supportingText = "关闭后恢复系统原生锁屏外观；需重启系统界面",
                            checked = settings.moduleHooksEnabled,
                            onCheckedChange = { update(settings.copy(moduleHooksEnabled = it)) },
                        )
                        NavigationSettingItem(
                            title = "重启系统界面",
                            summary = "让开关立即应用到 com.android.systemui",
                            onClick = {
                                restartState = ScopeRestartState.Ready
                                showRestart = true
                            },
                        )
                    }
                    LockscreenSettingsContent(settings, ::update)
                }
            }
        }
    }
}

@Composable
internal fun NavigationSettingItem(
    title: String,
    summary: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) = SettingItem(
    headlineText = title,
    supportingText = summary,
    enabled = enabled,
    onClick = onClick,
    trailingContent = {
        androidx.compose.material3.Icon(
            painter = androidx.compose.ui.graphics.vector.rememberVectorPainter(
                top.yukonga.miuix.kmp.icon.MiuixIcons.ChevronForward,
            ),
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = if (enabled) 1f else 0.38f),
            modifier = Modifier.size(16.dp),
        )
    },
)
