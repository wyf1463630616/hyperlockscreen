package com.aritxonly.myhypermodifier

import android.content.Context
import android.os.Bundle
import android.util.Log
import io.github.libxposed.service.XposedService
import java.util.UUID

/**
 * Switches of the standalone lockscreen module.
 *
 * <p>Key names are identical to the combined module on purpose: the two APKs keep their own
 * SharedPreferences, and keeping the names lets the runtime snapshot read the same keys.
 */
data class ModifierSettings(
    val moduleHooksEnabled: Boolean = true,
    val systemUiCompatibilityMode: Boolean = false,
    val deviceModeOverride: Int = LargeScreenDevicePolicy.AUTO,
    val hideLockscreenClockLeadingZero: Boolean = false,
    val forceLockscreenClockColon: Boolean = false,
    val progressiveLockscreenClockAvoidance: Boolean = false,
    val aodClockWeightEnabled: Boolean = ModuleDefaultValues.AOD_CLOCK_WEIGHT_ENABLED,
    val aodClockWeight: Float = ModuleDefaultValues.AOD_CLOCK_WEIGHT,
    val lockscreenShortcutSoftGlassEnabled: Boolean = false,
    val lockscreenShortcutGlassSize: Float = LockscreenBottomPolicy.DEFAULT_SIZE,
    val lockscreenNotificationBottomEnabled: Boolean = false,
    val lockscreenNotificationBottomAnchor: Int = LockscreenBottomPolicy.SCREEN,
    val lockscreenNotificationBottomGap: Float = LockscreenBottomPolicy.DEFAULT_GAP,
    val lockscreenNotificationMaxWidthEnabled: Boolean = false,
    val lockscreenNotificationWidthMode: Int = NotificationWidthPolicy.FIXED,
    val lockscreenNotificationMaxWidth: Float = NotificationWidthPolicy.DEFAULT_DP,
    val lockscreenNotificationSideMargin: Float = NotificationWidthPolicy.DEFAULT_MARGIN_DP,
    val sinkLockscreenNotificationsForFingerprint: Boolean = false,
    val hideLockscreenFingerprintIcon: Boolean = false,
    val showLockscreenFingerprintIconOnAod: Boolean = false,
    val lowerLockscreenPasswordPage: Boolean = false,
    val lockscreenPinKeySoftGlassEnabled: Boolean = false,
    val lockscreenPinKeyGlassExtraRadius: Float = 6f,
    val lockscreenPinKeyGlassVerticalGap: Float = 16f,
)

object ModifierSettingsStore {
    private const val TAG = "MHM锁屏"
    const val PREFS = "modifier_settings"
    const val METHOD_GET = "get_settings"
    private const val KEY_MODULE_HOOKS_ENABLED = "module_hooks_enabled"
    private const val KEY_DEVICE_MODE_OVERRIDE = "device_mode_override"
    private const val KEY_SYSTEM_UI_COMPATIBILITY_MODE = "systemui_compatibility_mode"
    private const val KEY_DIAGNOSTIC_TOKEN = "diagnostic_token"
    private const val KEY_HIDE_CLOCK_LEADING_ZERO = "hide_lockscreen_clock_leading_zero"
    private const val KEY_FORCE_CLOCK_COLON = "force_lockscreen_clock_colon"
    private const val KEY_PROGRESSIVE_AVOIDANCE = "progressive_lockscreen_clock_avoidance"
    private const val KEY_AOD_WEIGHT_ENABLED = "aod_clock_weight_enabled"
    private const val KEY_AOD_WEIGHT = "aod_clock_weight"
    private const val KEY_SHORTCUT_GLASS_ENABLED = "lockscreen_shortcut_soft_glass_enabled"
    private const val KEY_SHORTCUT_GLASS_SIZE = "lockscreen_shortcut_glass_size"
    private const val KEY_NOTIFICATION_BOTTOM_ENABLED = "lockscreen_notification_bottom_enabled"
    private const val KEY_NOTIFICATION_BOTTOM_ANCHOR = "lockscreen_notification_bottom_anchor"
    private const val KEY_NOTIFICATION_BOTTOM_GAP = "lockscreen_notification_bottom_gap"
    private const val KEY_WIDTH_ENABLED = "lockscreen_notification_max_width_enabled"
    private const val KEY_WIDTH_MODE = "lockscreen_notification_width_mode"
    private const val KEY_WIDTH = "lockscreen_notification_max_width"
    private const val KEY_SIDE_MARGIN = "lockscreen_notification_side_margin"
    private const val KEY_SINK_NOTIFICATIONS = "sink_lockscreen_notifications_for_fingerprint"
    private const val KEY_HIDE_FINGERPRINT = "hide_lockscreen_fingerprint_icon"
    private const val KEY_FINGERPRINT_ON_AOD = "show_lockscreen_fingerprint_icon_on_aod"
    private const val KEY_LOWER_PASSWORD = "lower_lockscreen_password_page"
    private const val KEY_PIN_GLASS_ENABLED = "lockscreen_pin_key_soft_glass_enabled"
    private const val KEY_PIN_GLASS_RADIUS = "lockscreen_pin_key_glass_extra_radius"
    private const val KEY_PIN_GLASS_GAP = "lockscreen_pin_key_glass_vertical_gap"

    private val SETTINGS_URI = android.net.Uri.parse("content://${BuildConfig.APPLICATION_ID}.settings")
    @Volatile private var remoteService: XposedService? = null

    fun load(context: Context): ModifierSettings {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return ModifierSettings(
            moduleHooksEnabled = prefs.getBoolean(KEY_MODULE_HOOKS_ENABLED, true),
            systemUiCompatibilityMode = prefs.getBoolean(KEY_SYSTEM_UI_COMPATIBILITY_MODE, false),
            deviceModeOverride = LargeScreenDevicePolicy.normalizeOverride(
                prefs.getInt(KEY_DEVICE_MODE_OVERRIDE, LargeScreenDevicePolicy.AUTO),
            ),
            hideLockscreenClockLeadingZero = prefs.getBoolean(KEY_HIDE_CLOCK_LEADING_ZERO, false),
            forceLockscreenClockColon = prefs.getBoolean(KEY_FORCE_CLOCK_COLON, false),
            progressiveLockscreenClockAvoidance = prefs.getBoolean(KEY_PROGRESSIVE_AVOIDANCE, false),
            aodClockWeightEnabled = prefs.getBoolean(KEY_AOD_WEIGHT_ENABLED, ModuleDefaultValues.AOD_CLOCK_WEIGHT_ENABLED),
            aodClockWeight = normalizedWeight(prefs.getFloat(KEY_AOD_WEIGHT, ModuleDefaultValues.AOD_CLOCK_WEIGHT)),
            lockscreenShortcutSoftGlassEnabled = prefs.getBoolean(KEY_SHORTCUT_GLASS_ENABLED, false),
            lockscreenShortcutGlassSize = LockscreenBottomPolicy.size(
                prefs.getFloat(KEY_SHORTCUT_GLASS_SIZE, LockscreenBottomPolicy.DEFAULT_SIZE),
            ),
            lockscreenNotificationBottomEnabled = prefs.getBoolean(KEY_NOTIFICATION_BOTTOM_ENABLED, false),
            lockscreenNotificationBottomAnchor = LockscreenBottomPolicy.anchor(
                prefs.getInt(KEY_NOTIFICATION_BOTTOM_ANCHOR, LockscreenBottomPolicy.SCREEN),
            ),
            lockscreenNotificationBottomGap = LockscreenBottomPolicy.gap(
                prefs.getFloat(KEY_NOTIFICATION_BOTTOM_GAP, LockscreenBottomPolicy.DEFAULT_GAP),
            ),
            lockscreenNotificationMaxWidthEnabled = prefs.getBoolean(KEY_WIDTH_ENABLED, false),
            lockscreenNotificationWidthMode = NotificationWidthPolicy.mode(
                prefs.getInt(KEY_WIDTH_MODE, NotificationWidthPolicy.FIXED),
            ),
            lockscreenNotificationMaxWidth = NotificationWidthPolicy.normalize(
                prefs.getFloat(KEY_WIDTH, NotificationWidthPolicy.DEFAULT_DP),
            ),
            lockscreenNotificationSideMargin = NotificationWidthPolicy.normalizeMargin(
                prefs.getFloat(KEY_SIDE_MARGIN, NotificationWidthPolicy.DEFAULT_MARGIN_DP),
            ),
            sinkLockscreenNotificationsForFingerprint = prefs.getBoolean(KEY_SINK_NOTIFICATIONS, false),
            hideLockscreenFingerprintIcon = prefs.getBoolean(KEY_HIDE_FINGERPRINT, false),
            showLockscreenFingerprintIconOnAod = prefs.getBoolean(KEY_FINGERPRINT_ON_AOD, false),
            lowerLockscreenPasswordPage = prefs.getBoolean(KEY_LOWER_PASSWORD, false),
            lockscreenPinKeySoftGlassEnabled = prefs.getBoolean(KEY_PIN_GLASS_ENABLED, false),
            lockscreenPinKeyGlassExtraRadius = prefs.getFloat(KEY_PIN_GLASS_RADIUS, 6f).coerceIn(0f, 16f),
            lockscreenPinKeyGlassVerticalGap = prefs.getFloat(KEY_PIN_GLASS_GAP, 16f).coerceIn(0f, 32f),
        )
    }

    fun save(context: Context, value: ModifierSettings) {
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_MODULE_HOOKS_ENABLED, value.moduleHooksEnabled)
            .putBoolean(KEY_SYSTEM_UI_COMPATIBILITY_MODE, value.systemUiCompatibilityMode)
            .putInt(KEY_DEVICE_MODE_OVERRIDE, LargeScreenDevicePolicy.normalizeOverride(value.deviceModeOverride))
            .putBoolean(KEY_HIDE_CLOCK_LEADING_ZERO, value.hideLockscreenClockLeadingZero)
            .putBoolean(KEY_FORCE_CLOCK_COLON, value.forceLockscreenClockColon)
            .putBoolean(KEY_PROGRESSIVE_AVOIDANCE, value.progressiveLockscreenClockAvoidance)
            .putBoolean(KEY_AOD_WEIGHT_ENABLED, value.aodClockWeightEnabled)
            .putFloat(KEY_AOD_WEIGHT, normalizedWeight(value.aodClockWeight))
            .putBoolean(KEY_SHORTCUT_GLASS_ENABLED, value.lockscreenShortcutSoftGlassEnabled)
            .putFloat(KEY_SHORTCUT_GLASS_SIZE, LockscreenBottomPolicy.size(value.lockscreenShortcutGlassSize))
            .putBoolean(KEY_NOTIFICATION_BOTTOM_ENABLED, value.lockscreenNotificationBottomEnabled)
            .putInt(KEY_NOTIFICATION_BOTTOM_ANCHOR, LockscreenBottomPolicy.anchor(value.lockscreenNotificationBottomAnchor))
            .putFloat(KEY_NOTIFICATION_BOTTOM_GAP, LockscreenBottomPolicy.gap(value.lockscreenNotificationBottomGap))
            .putBoolean(KEY_WIDTH_ENABLED, value.lockscreenNotificationMaxWidthEnabled)
            .putInt(KEY_WIDTH_MODE, NotificationWidthPolicy.mode(value.lockscreenNotificationWidthMode))
            .putFloat(KEY_WIDTH, NotificationWidthPolicy.normalize(value.lockscreenNotificationMaxWidth))
            .putFloat(KEY_SIDE_MARGIN, NotificationWidthPolicy.normalizeMargin(value.lockscreenNotificationSideMargin))
            .putBoolean(KEY_SINK_NOTIFICATIONS, value.sinkLockscreenNotificationsForFingerprint)
            .putBoolean(KEY_HIDE_FINGERPRINT, value.hideLockscreenFingerprintIcon)
            .putBoolean(KEY_FINGERPRINT_ON_AOD, value.showLockscreenFingerprintIconOnAod)
            .putBoolean(KEY_LOWER_PASSWORD, value.lowerLockscreenPasswordPage)
            .putBoolean(KEY_PIN_GLASS_ENABLED, value.lockscreenPinKeySoftGlassEnabled)
            .putFloat(KEY_PIN_GLASS_RADIUS, value.lockscreenPinKeyGlassExtraRadius.coerceIn(0f, 16f))
            .putFloat(KEY_PIN_GLASS_GAP, value.lockscreenPinKeyGlassVerticalGap.coerceIn(0f, 32f))
        if (!editor.commit()) Log.w(TAG, "Could not persist lockscreen settings")
        // Saving is user-paced, so mirror to LSPosed immediately before the restart dialog runs.
        syncRemotePreferencesNow(context)
        context.contentResolver.notifyChange(SETTINGS_URI, null)
    }

    fun toBundle(value: ModifierSettings) = Bundle().apply {
        putBoolean(KEY_MODULE_HOOKS_ENABLED, value.moduleHooksEnabled)
        putBoolean(KEY_SYSTEM_UI_COMPATIBILITY_MODE, value.systemUiCompatibilityMode)
        putInt(KEY_DEVICE_MODE_OVERRIDE, LargeScreenDevicePolicy.normalizeOverride(value.deviceModeOverride))
        putBoolean(KEY_HIDE_CLOCK_LEADING_ZERO, value.hideLockscreenClockLeadingZero)
        putBoolean(KEY_FORCE_CLOCK_COLON, value.forceLockscreenClockColon)
        putBoolean(KEY_PROGRESSIVE_AVOIDANCE, value.progressiveLockscreenClockAvoidance)
        putBoolean(KEY_AOD_WEIGHT_ENABLED, value.aodClockWeightEnabled)
        putFloat(KEY_AOD_WEIGHT, normalizedWeight(value.aodClockWeight))
        putBoolean(KEY_SHORTCUT_GLASS_ENABLED, value.lockscreenShortcutSoftGlassEnabled)
        putFloat(KEY_SHORTCUT_GLASS_SIZE, LockscreenBottomPolicy.size(value.lockscreenShortcutGlassSize))
        putBoolean(KEY_NOTIFICATION_BOTTOM_ENABLED, value.lockscreenNotificationBottomEnabled)
        putInt(KEY_NOTIFICATION_BOTTOM_ANCHOR, LockscreenBottomPolicy.anchor(value.lockscreenNotificationBottomAnchor))
        putFloat(KEY_NOTIFICATION_BOTTOM_GAP, LockscreenBottomPolicy.gap(value.lockscreenNotificationBottomGap))
        putBoolean(KEY_WIDTH_ENABLED, value.lockscreenNotificationMaxWidthEnabled)
        putInt(KEY_WIDTH_MODE, NotificationWidthPolicy.mode(value.lockscreenNotificationWidthMode))
        putFloat(KEY_WIDTH, NotificationWidthPolicy.normalize(value.lockscreenNotificationMaxWidth))
        putFloat(KEY_SIDE_MARGIN, NotificationWidthPolicy.normalizeMargin(value.lockscreenNotificationSideMargin))
        putBoolean(KEY_SINK_NOTIFICATIONS, value.sinkLockscreenNotificationsForFingerprint)
        putBoolean(KEY_HIDE_FINGERPRINT, value.hideLockscreenFingerprintIcon)
        putBoolean(KEY_FINGERPRINT_ON_AOD, value.showLockscreenFingerprintIconOnAod)
        putBoolean(KEY_LOWER_PASSWORD, value.lowerLockscreenPasswordPage)
        putBoolean(KEY_PIN_GLASS_ENABLED, value.lockscreenPinKeySoftGlassEnabled)
        putFloat(KEY_PIN_GLASS_RADIUS, value.lockscreenPinKeyGlassExtraRadius.coerceIn(0f, 16f))
        putFloat(KEY_PIN_GLASS_GAP, value.lockscreenPinKeyGlassVerticalGap.coerceIn(0f, 32f))
    }

    fun onXposedServiceBound(context: Context, service: XposedService) {
        remoteService = service
        syncRemotePreferencesNow(context)
    }

    fun onXposedServiceDied() {
        remoteService = null
    }

    fun flushRemotePreferencesSync(): Boolean = true

    @Synchronized
    fun ensureDiagnosticToken(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getString(KEY_DIAGNOSTIC_TOKEN, null).isNullOrEmpty()) return
        if (!prefs.edit().putString(KEY_DIAGNOSTIC_TOKEN, UUID.randomUUID().toString()).commit()) {
            Log.w(TAG, "Could not initialize hook diagnostic token")
        }
    }

    fun diagnosticToken(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DIAGNOSTIC_TOKEN, "").orEmpty()

    private fun syncRemotePreferencesNow(context: Context): Boolean {
        val service = remoteService ?: return true
        return try {
            ensureDiagnosticToken(context)
            val snapshot = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all
            val remote = service.getRemotePreferences(PREFS)
            val previous = remote.all
            val removed = previous.keys - snapshot.keys
            val changed = snapshot.filter { (key, value) -> !previous.containsKey(key) || previous[key] != value }
            if (removed.isEmpty() && changed.isEmpty()) return true
            val editor = remote.edit()
            removed.forEach(editor::remove)
            changed.forEach { (key, value) -> editor.putRemoteValue(key, value) }
            editor.commit()
        } catch (throwable: Throwable) {
            Log.w(TAG, "Could not mirror lockscreen settings to LSPosed", throwable)
            false
        }
    }

    private fun android.content.SharedPreferences.Editor.putRemoteValue(key: String, value: Any?) {
        when (value) {
            is Boolean -> putBoolean(key, value)
            is Float -> putFloat(key, value)
            is Int -> putInt(key, value)
            is Long -> putLong(key, value)
            is String -> putString(key, value)
            is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
        }
    }

    private fun normalizedWeight(weight: Float): Float =
        if (weight.isFinite()) weight.coerceIn(100f, 700f) else ModuleDefaultValues.AOD_CLOCK_WEIGHT
}
