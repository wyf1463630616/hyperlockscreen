package com.aritxonly.myhypermodifier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton

/** Minimal page container shared by the lockscreen page. */
@Composable internal fun SettingsScrollPage(
    padding: PaddingValues,
    onScroll: (Float) -> Unit,
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    content: @Composable () -> Unit,
) {
    val progress by remember(scrollState) {
        derivedStateOf { (scrollState.value / 32f).coerceIn(0f, 1f) }
    }
    LaunchedEffect(progress) { onScroll(progress) }
    Column(
        Modifier.fillMaxSize().verticalScroll(scrollState).padding(padding)
            .padding(horizontal = 16.dp).padding(bottom = 82.dp),
    ) { content() }
}

internal object SettingsItemDefaults {
    val HorizontalPadding = 24.dp
}

internal enum class ScopeRestartState { Ready, Restarting, Succeeded, Failed }

internal fun restartSummary(state: ScopeRestartState): String = when (state) {
    ScopeRestartState.Ready -> "重启系统界面后生效。"
    ScopeRestartState.Restarting -> "正在重启…"
    ScopeRestartState.Succeeded -> "重启完成。"
    ScopeRestartState.Failed -> "重启失败，请检查授权。"
}

@Composable internal fun DialogActions(
    state: ScopeRestartState,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) = Row(
    Modifier.fillMaxWidth().padding(top = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    if (state == ScopeRestartState.Ready) {
        TextButton("取消", onDismiss, modifier = Modifier.weight(1f))
        Button(
            onConfirm,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) { Text("立即重启") }
    } else {
        TextButton(
            "关闭",
            onDismiss,
            modifier = Modifier.fillMaxWidth(),
            enabled = state != ScopeRestartState.Restarting,
        )
    }
}
