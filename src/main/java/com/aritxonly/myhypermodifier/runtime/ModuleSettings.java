package com.aritxonly.myhypermodifier;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Process-local snapshot of the standalone lockscreen module's switches.
 *
 * <p>Independent from the combined module: it reads the same key names, but only the keys that
 * feed the lockscreen page are exposed here. Values arrive either through LSPosed remote
 * preferences or through this module's own settings provider snapshot.
 */
final class ModuleSettings {
    private static final String TAG = "MHM锁屏";
    private static final String PREFS_FILE = "modifier_settings";
    private static final String KEY_MODULE_HOOKS_ENABLED = "module_hooks_enabled";
    private static final String KEY_COMPATIBILITY_MODE = "systemui_compatibility_mode";

    static volatile boolean moduleHooksEnabled = true;
    static volatile boolean systemUiCompatibilityMode;
    static volatile int deviceModeOverride = 0;
    static volatile String diagnosticToken = "";

    static volatile boolean sinkLockscreenNotificationsForFingerprint = false;
    static volatile boolean hideLockscreenFingerprintIcon = false;
    static volatile boolean showLockscreenFingerprintIconOnAod = false;
    static volatile boolean lowerLockscreenPasswordPage = false;

    static volatile boolean forceLockscreenClockColon = false;
    static volatile boolean hideLockscreenClockLeadingZero = false;
    static volatile boolean progressiveLockscreenClockAvoidance = false;
    static volatile boolean aodClockWeightEnabled = ModuleDefaultValues.AOD_CLOCK_WEIGHT_ENABLED;
    static volatile float aodClockWeight = ModuleDefaultValues.AOD_CLOCK_WEIGHT;

    static volatile boolean lockscreenShortcutSoftGlassEnabled = false;
    /** The standalone module ships no notification-shade page, so this gate is always false. */
    static volatile boolean disableShadeGlassHooks = false;
    static volatile float lockscreenShortcutGlassSize = LockscreenBottomPolicy.DEFAULT_SIZE;
    static volatile boolean lockscreenPinKeySoftGlassEnabled = false;
    static volatile float lockscreenPinKeyGlassExtraRadius = 6f;
    static volatile float lockscreenPinKeyGlassVerticalGap = 16f;

    static volatile boolean lockscreenNotificationBottomEnabled = false;
    static volatile int lockscreenNotificationBottomAnchor = LockscreenBottomPolicy.SCREEN;
    static volatile float lockscreenNotificationBottomGap = LockscreenBottomPolicy.DEFAULT_GAP;
    static volatile boolean lockscreenNotificationMaxWidthEnabled = false;
    static volatile int lockscreenNotificationWidthMode = NotificationWidthPolicy.FIXED;
    static volatile float lockscreenNotificationSideMargin = NotificationWidthPolicy.DEFAULT_MARGIN_DP;
    static volatile float lockscreenNotificationMaxWidth = NotificationWidthPolicy.DEFAULT_DP;

    private static final CopyOnWriteArrayList<Runnable> LOAD_LISTENERS =
            new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<Runnable> CHANGE_LISTENERS =
            new CopyOnWriteArrayList<>();
    private static volatile SharedPreferences preferences;
    private static volatile Map<String, ?> values = Collections.emptyMap();
    private static volatile boolean listenerRegistered;

    private ModuleSettings() {}

    static void setRemotePreferences(SharedPreferences value) {
        preferences = value;
        if (value != null) {
            apply(value);
            if (!listenerRegistered) {
                listenerRegistered = true;
                try {
                    value.registerOnSharedPreferenceChangeListener((prefs, key) -> {
                        apply(prefs);
                        notifyChange();
                    });
                } catch (Throwable error) {
                    Log.w(TAG, "remote prefs listener unavailable", error);
                }
            }
        }
    }

    static void onLoaded(Runnable listener) {
        if (listener == null) return;
        LOAD_LISTENERS.add(listener);
        if (!values.isEmpty()) listener.run();
    }

    static void onChanged(Runnable listener) {
        if (listener != null) CHANGE_LISTENERS.add(listener);
    }

    static void ensureLoaded() {
        SharedPreferences value = preferences;
        if (value != null) apply(value);
    }

    static void loadImmediately() {
        ensureLoaded();
    }

    static void markLoaded(Context context) {
        ensureLoaded();
        if (values.isEmpty()) refreshFromProvider(context);
    }

    static boolean hasValues() {
        return !values.isEmpty();
    }

    /** Fallback bridge: read this module's own provider snapshot. */
    static boolean refreshFromProvider(Context context) {
        if (context == null) return false;
        try {
            Bundle bundle = context.getContentResolver().call(
                    android.net.Uri.parse("content://" + BuildConfig.APPLICATION_ID + ".settings"),
                    "get_settings", null, null);
            if (bundle == null) return false;
            Map<String, Object> snapshot = new HashMap<>();
            for (String key : bundle.keySet()) snapshot.put(key, bundle.get(key));
            return applyValues(snapshot);
        } catch (Throwable error) {
            Log.w(TAG, "settings provider snapshot failed", error);
            return false;
        }
    }

    /** Legacy {@code XSharedPreferences} bridge used when the remote store is empty. */
    static boolean applyValues(Map<String, ?> source) {
        if (source == null || source.isEmpty()) return false;
        values = source;
        moduleHooksEnabled = bool(source, KEY_MODULE_HOOKS_ENABLED, true);
        systemUiCompatibilityMode = bool(source, KEY_COMPATIBILITY_MODE, false);
        Object mode = source.get("device_mode_override");
        deviceModeOverride = mode instanceof Number ? ((Number) mode).intValue() : 0;
        diagnosticToken = text(source, "diagnostic_token", "");
        sinkLockscreenNotificationsForFingerprint =
                bool(source, "sink_lockscreen_notifications_for_fingerprint", false);
        hideLockscreenFingerprintIcon = bool(source, "hide_lockscreen_fingerprint_icon", false);
        showLockscreenFingerprintIconOnAod =
                bool(source, "show_lockscreen_fingerprint_icon_on_aod", false);
        lowerLockscreenPasswordPage = bool(source, "lower_lockscreen_password_page", false);
        forceLockscreenClockColon = bool(source, "force_lockscreen_clock_colon", false);
        hideLockscreenClockLeadingZero = bool(source, "hide_lockscreen_clock_leading_zero", false);
        progressiveLockscreenClockAvoidance =
                bool(source, "progressive_lockscreen_clock_avoidance", false);
        aodClockWeightEnabled = bool(source, "aod_clock_weight_enabled",
                ModuleDefaultValues.AOD_CLOCK_WEIGHT_ENABLED);
        aodClockWeight = aodWeight(number(source, "aod_clock_weight",
                ModuleDefaultValues.AOD_CLOCK_WEIGHT));
        lockscreenShortcutSoftGlassEnabled =
                bool(source, "lockscreen_shortcut_soft_glass_enabled", false);
        lockscreenShortcutGlassSize = LockscreenBottomPolicy.size(
                number(source, "lockscreen_shortcut_glass_size",
                        LockscreenBottomPolicy.DEFAULT_SIZE));
        lockscreenPinKeySoftGlassEnabled =
                bool(source, "lockscreen_pin_key_soft_glass_enabled", false);
        lockscreenPinKeyGlassExtraRadius = clamp(
                number(source, "lockscreen_pin_key_glass_extra_radius", 6f), 0f, 16f);
        lockscreenPinKeyGlassVerticalGap = clamp(
                number(source, "lockscreen_pin_key_glass_vertical_gap", 16f), 0f, 32f);
        lockscreenNotificationBottomEnabled =
                bool(source, "lockscreen_notification_bottom_enabled", false);
        lockscreenNotificationBottomAnchor = LockscreenBottomPolicy.anchor(
                (int) number(source, "lockscreen_notification_bottom_anchor",
                        LockscreenBottomPolicy.SCREEN));
        lockscreenNotificationBottomGap = LockscreenBottomPolicy.gap(
                number(source, "lockscreen_notification_bottom_gap",
                        LockscreenBottomPolicy.DEFAULT_GAP));
        lockscreenNotificationMaxWidthEnabled =
                bool(source, "lockscreen_notification_max_width_enabled", false);
        lockscreenNotificationWidthMode = NotificationWidthPolicy.mode(
                (int) number(source, "lockscreen_notification_width_mode",
                        NotificationWidthPolicy.FIXED));
        lockscreenNotificationSideMargin = NotificationWidthPolicy.normalizeMargin(
                number(source, "lockscreen_notification_side_margin",
                        NotificationWidthPolicy.DEFAULT_MARGIN_DP));
        lockscreenNotificationMaxWidth = NotificationWidthPolicy.normalize(
                number(source, "lockscreen_notification_max_width",
                        NotificationWidthPolicy.DEFAULT_DP));
        notifyLoaded();
        return true;
    }

    private static void apply(SharedPreferences value) {
        Map<String, Object> snapshot = new HashMap<>();
        try {
            for (Map.Entry<String, ?> entry : value.getAll().entrySet()) {
                snapshot.put(entry.getKey(), entry.getValue());
            }
        } catch (Throwable error) {
            Log.w(TAG, "remote prefs snapshot unavailable", error);
            return;
        }
        if (snapshot.isEmpty()) return;
        applyValues(snapshot);
    }

    private static void notifyLoaded() {
        for (Runnable listener : LOAD_LISTENERS) {
            try {
                listener.run();
            } catch (Throwable error) {
                Log.w(TAG, "settings load listener failed", error);
            }
        }
    }

    private static void notifyChange() {
        for (Runnable listener : CHANGE_LISTENERS) {
            try {
                listener.run();
            } catch (Throwable error) {
                Log.w(TAG, "settings change listener failed", error);
            }
        }
    }

    private static boolean bool(Map<String, ?> source, String key, boolean fallback) {
        Object value = source.get(key);
        return value instanceof Boolean ? (Boolean) value : fallback;
    }

    private static float number(Map<String, ?> source, String key, float fallback) {
        Object value = source.get(key);
        return value instanceof Number ? ((Number) value).floatValue() : fallback;
    }

    private static String text(Map<String, ?> source, String key, String fallback) {
        Object value = source.get(key);
        return value instanceof String ? (String) value : fallback;
    }

    private static float aodWeight(float value) {
        return Float.isFinite(value) ? clamp(value, 100f, 700f) : ModuleDefaultValues.AOD_CLOCK_WEIGHT;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
