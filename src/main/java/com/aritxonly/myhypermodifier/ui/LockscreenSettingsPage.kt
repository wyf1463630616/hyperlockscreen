package com.aritxonly.myhypermodifier

import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference

/**
 * Lockscreen page of the standalone module: keyguard clock, AOD clock, shortcut glass,
 * notification stack and credential page. The music-cover extension stays in the combined module.
 */
@Composable
internal fun LockscreenSettingsContent(
    settings: ModifierSettings,
    update: (ModifierSettings) -> Unit,
) {
    SettingsSection(topLabel = "锁屏时钟") {
        SettingsSwitchItem(
            "24 小时制隐藏小时前导零",
            "适用于 AllInOne 时钟，09:03 显示为 9:03；分钟仍保留两位",
            settings.hideLockscreenClockLeadingZero,
            { update(settings.copy(hideLockscreenClockLeadingZero = it)) },
        )
        SettingsSwitchItem(
            "24 小时制显示时钟冒号",
            "",
            settings.forceLockscreenClockColon,
            { update(settings.copy(forceLockscreenClockColon = it)) },
        )
        SettingsSwitchItem(
            "时钟渐进避让通知",
            "适用于 AllInOne 时钟，保留音乐封面模式",
            settings.progressiveLockscreenClockAvoidance,
            { update(settings.copy(progressiveLockscreenClockAvoidance = it)) },
            enabled = android.os.Build.VERSION.SDK_INT >= 34,
        )
    }
    SettingsSection(topLabel = "息屏时钟") {
        SettingsSwitchItem(
            "自定义息屏时钟字重",
            "",
            settings.aodClockWeightEnabled,
            { update(settings.copy(aodClockWeightEnabled = it)) },
        )
        SettingsSliderItemWithLabel(
            label = "息屏时钟字重",
            value = settings.aodClockWeight,
            valueRange = 100f..700f,
            onValueChange = { update(settings.copy(aodClockWeight = it)) },
            steps = 23,
            valueText = { it.toInt().toString() },
            enabled = settings.aodClockWeightEnabled,
        )
    }
    SettingsSection(topLabel = "锁屏快捷方式") {
        SettingsSwitchItem(
            "锁屏快捷方式柔光玻璃",
            "54dp 外框保留原始图标大小，其他尺寸等比缩放",
            settings.lockscreenShortcutSoftGlassEnabled,
            { update(settings.copy(lockscreenShortcutSoftGlassEnabled = it)) },
        )
        SettingsSliderItemWithLabel(
            "玻璃直径",
            settings.lockscreenShortcutGlassSize,
            32f..96f,
            { update(settings.copy(lockscreenShortcutGlassSize = it)) },
            steps = 63,
            enabled = settings.lockscreenShortcutSoftGlassEnabled,
        )
    }
    SettingsSection(topLabel = "锁屏通知") {
        SettingsSwitchItem(
            "自定义通知底部距离",
            "调整通知堆叠与滚动边界，受系统容器可用范围限制",
            settings.lockscreenNotificationBottomEnabled,
            { update(settings.copy(lockscreenNotificationBottomEnabled = it)) },
        )
        WindowDropdownPreference(
            title = "底部距离基准",
            summary = if (settings.lockscreenNotificationBottomAnchor == LockscreenBottomPolicy.SHORTCUTS &&
                !settings.lockscreenShortcutSoftGlassEnabled
            ) "快捷方式玻璃未开启，当前保留系统边界" else "",
            items = listOf("屏幕底边", "快捷方式玻璃上沿"),
            selectedIndex = LockscreenBottomPolicy.anchor(settings.lockscreenNotificationBottomAnchor),
            onSelectedIndexChange = { update(settings.copy(lockscreenNotificationBottomAnchor = it)) },
            enabled = settings.lockscreenNotificationBottomEnabled,
        )
        SettingsSliderItemWithLabel(
            "底部间距",
            settings.lockscreenNotificationBottomGap,
            0f..480f,
            { update(settings.copy(lockscreenNotificationBottomGap = it)) },
            steps = 95,
            enabled = settings.lockscreenNotificationBottomEnabled,
        )

        NotificationWidthSettings(
            enabled = settings.lockscreenNotificationMaxWidthEnabled,
            mode = settings.lockscreenNotificationWidthMode,
            width = settings.lockscreenNotificationMaxWidth,
            margin = settings.lockscreenNotificationSideMargin,
            onEnabled = { update(settings.copy(lockscreenNotificationMaxWidthEnabled = it)) },
            onMode = { update(settings.copy(lockscreenNotificationWidthMode = it)) },
            onWidth = { update(settings.copy(lockscreenNotificationMaxWidth = it)) },
            onMargin = { update(settings.copy(lockscreenNotificationSideMargin = it)) },
        )
        SettingsSwitchItem(
            "锁屏通知下沉",
            "移至指纹图标下方",
            settings.sinkLockscreenNotificationsForFingerprint,
            { update(settings.copy(sinkLockscreenNotificationsForFingerprint = it)) },
        )
    }
    SettingsSection(topLabel = "锁屏指纹") {
        SettingsSwitchItem(
            "隐藏锁屏指纹图标",
            "保留指纹解锁，不影响支付与应用锁",
            settings.hideLockscreenFingerprintIcon,
            { update(settings.copy(hideLockscreenFingerprintIcon = it)) },
        )
        SettingsSwitchItem(
            "息屏时显示指纹图标",
            "",
            settings.showLockscreenFingerprintIconOnAod,
            { update(settings.copy(showLockscreenFingerprintIconOnAod = it)) },
            enabled = settings.hideLockscreenFingerprintIcon,
        )
    }
    SettingsSection(topLabel = "密码输入界面") {
        SettingsSwitchItem(
            "密码页下沉与指纹切换",
            "密码页与指纹页可通过底部按钮或滑动切换",
            settings.lowerLockscreenPasswordPage,
            { update(settings.copy(lowerLockscreenPasswordPage = it)) },
        )
        SettingsSwitchItem(
            "数字按钮柔光玻璃",
            "",
            settings.lockscreenPinKeySoftGlassEnabled,
            { update(settings.copy(lockscreenPinKeySoftGlassEnabled = it)) },
        )
        SettingsSliderItemWithLabel(
            label = "按钮额外半径",
            value = settings.lockscreenPinKeyGlassExtraRadius,
            valueRange = 0f..16f,
            onValueChange = { update(settings.copy(lockscreenPinKeyGlassExtraRadius = it)) },
            steps = 15,
            valueText = { "${it.toInt()} dp" },
            enabled = settings.lockscreenPinKeySoftGlassEnabled,
        )
        SettingsSliderItemWithLabel(
            label = "按钮上下间距",
            value = settings.lockscreenPinKeyGlassVerticalGap,
            valueRange = 0f..32f,
            onValueChange = { update(settings.copy(lockscreenPinKeyGlassVerticalGap = it)) },
            steps = 31,
            valueText = { "${it.toInt()} dp" },
            enabled = settings.lockscreenPinKeySoftGlassEnabled,
        )
    }
}
