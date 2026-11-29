package com.aritxonly.myhypermodifier;

import android.content.SharedPreferences;
import android.util.Log;
import android.view.Choreographer;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

/**
 * LSPosed entry point of the standalone lockscreen module.
 *
 * <p>Scope: {@code com.android.systemui} only. It owns the keyguard page surface — clock, AOD clock,
 * shortcuts, notification stack and credential (PIN / password) page — and installs nothing from
 * the combined module's desktop, shade or control-centre domains.
 */
public final class MyHyperModifier extends XposedModule {
    private static final String TAG = "MHM锁屏";
    private static final String SETTINGS_FILE = "modifier_settings";
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final long FALLBACK_DELAY_MS = 10_000L;
    private static final long FRAME_SETTLE_DELAY_MS = 300L;

    private static final AtomicBoolean SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean RUNNING = new AtomicBoolean();
    private static final ScheduledExecutorService WORKER =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "HyperLockscreen-installer");
                thread.setDaemon(true);
                return thread;
            });

    @Override
    public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        String packageName = param.getPackageName();
        Log.i(TAG, "loaded " + packageName);
        if (!SYSTEM_UI.equals(packageName)) return;
        connectRemoteSettings();
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        String packageName = param.getPackageName();
        if (!SYSTEM_UI.equals(packageName)) return;
        Log.i(TAG, "ready hooks=" + ModuleSettings.moduleHooksEnabled
                + " values=" + ModuleSettings.hasValues());
        connectRemoteSettings();
        scheduleInstall(param.getClassLoader());
    }

    /**
     * Other LSPosed modules also hook {@code ClassLoader.loadClass}. Installing keyguard hooks while
     * those callbacks are nested on the startup thread can exceed Android's process-startup ANR
     * deadline, so wait for the first frame and install on our own worker.
     */
    private void scheduleInstall(ClassLoader classLoader) {
        if (classLoader == null || !SCHEDULED.compareAndSet(false, true)) return;
        Runnable install = () -> {
            if (!RUNNING.compareAndSet(false, true)) return;
            try {
                if (!ModuleSettings.moduleHooksEnabled || ModuleSettings.systemUiCompatibilityMode) {
                    Log.i(TAG, "hooks disabled, skip install");
                    return;
                }
                installHooks(classLoader);
            } catch (Throwable error) {
                log(Log.ERROR, TAG, "Could not install lockscreen hooks", error);
            }
        };
        try {
            WORKER.schedule(install, FALLBACK_DELAY_MS, TimeUnit.MILLISECONDS);
            Choreographer.getInstance().postFrameCallback(frame ->
                    WORKER.schedule(install, FRAME_SETTLE_DELAY_MS, TimeUnit.MILLISECONDS));
        } catch (Throwable error) {
            SCHEDULED.set(false);
            log(Log.WARN, TAG, "Could not schedule lockscreen hooks", error);
        }
    }

    private void installHooks(ClassLoader classLoader) {
        installSafely("息屏时钟字重", () -> AodClockWeightHooks.install(this, classLoader));
        installSafely("锁屏时钟冒号", () -> LockscreenClockColonHooks.install(this, classLoader));
        installSafely("锁屏时钟小时前导零", () -> LockscreenClockLeadingZeroHooks.install(this, classLoader));
        installSafely("锁屏时钟渐进避让通知", () -> LockscreenClockAvoidanceHooks.install(this, classLoader));
        installSafely("锁屏通知底部距离", () -> LockscreenNotificationBottomHooks.install(this, classLoader));
        installSafely("锁屏通知限宽", () -> NotificationWidthHooks.install(this, classLoader));
        installSafely("锁屏快捷方式柔光玻璃", () -> LockscreenShortcutGlassHooks.install(this, classLoader));
        installSafely("现有锁屏实例接管", () -> LockscreenTargetBootstrap.install(classLoader));
        installSafely("锁屏通知下沉", () -> lockscreenHooks().installLockscreenNotificationHooks(classLoader));
        installSafely("锁屏指纹图标", () -> lockscreenHooks().installLockscreenFingerprintHooks(classLoader));
        installSafely("锁屏密码页", () -> lockscreenHooks().installLockscreenCredentialHooks(classLoader));
        registerRefreshListeners();
        log(Log.INFO, TAG, "Installed lockscreen hooks");
    }

    /** Re-layout after a switch change without waiting for the next configuration change. */
    private void registerRefreshListeners() {
        ModuleSettings.onChanged(() -> {
            try {
                LockscreenShortcutGlassHooks.refresh();
                NotificationWidthHooks.refresh();
                LockscreenNotificationBottomHooks.refresh();
                LockscreenTargetBootstrap.request();
            } catch (Throwable error) {
                log(Log.WARN, TAG, "Could not refresh lockscreen views", error);
            }
        });
    }

    private LockscreenHooks lockscreenHooks() {
        return new LockscreenHooks(this);
    }

    @FunctionalInterface
    private interface HookInstall {
        void run() throws Throwable;
    }

    private boolean installSafely(String feature, HookInstall install) {
        try {
            install.run();
            return true;
        } catch (Throwable error) {
            if (error instanceof VirtualMachineError || error instanceof ThreadDeath) throw (Error) error;
            HookDiagnostics.failure(SYSTEM_UI, feature, error);
            log(Log.WARN, TAG, "Hook install failed: " + feature, error);
            return false;
        }
    }

    private void connectRemoteSettings() {
        try {
            SharedPreferences preferences = getRemotePreferences(SETTINGS_FILE);
            ModuleSettings.setRemotePreferences(preferences);
            if (!preferences.getAll().isEmpty()) return;
            java.util.Map<String, ?> legacy = legacyPreferences();
            if (!ModuleSettings.applyValues(legacy)) {
                ModuleSettings.applyValues(providerSnapshot());
            }
        } catch (Throwable error) {
            log(Log.WARN, TAG, "Remote settings unavailable", error);
        }
    }

    /** {@code de.robv.android.xposed.XSharedPreferences} bridge for LSPosed builds whose libxposed
     *  remote store hands hooked processes an empty snapshot. */
    private java.util.Map<String, ?> legacyPreferences() {
        try {
            Class<?> type = Class.forName("de.robv.android.xposed.XSharedPreferences");
            Object prefs = type.getConstructor(String.class, String.class)
                    .newInstance(BuildConfig.APPLICATION_ID, SETTINGS_FILE);
            try {
                type.getMethod("makeWorldReadable").invoke(prefs);
            } catch (Throwable ignored) {
            }
            Object result = type.getMethod("getAll").invoke(prefs);
            if (result instanceof java.util.Map) {
                @SuppressWarnings("unchecked")
                java.util.Map<String, ?> map = (java.util.Map<String, ?>) result;
                return map;
            }
        } catch (Throwable error) {
            Log.w(TAG, "legacy prefs unavailable", error);
        }
        return java.util.Collections.emptyMap();
    }

    private java.util.Map<String, ?> providerSnapshot() {
        try {
            Class<?> thread = Class.forName("android.app.ActivityThread");
            android.app.Application app = (android.app.Application)
                    thread.getDeclaredMethod("currentApplication").invoke(null);
            if (app == null) return java.util.Collections.emptyMap();
            android.os.Bundle bundle = app.getContentResolver().call(
                    android.net.Uri.parse("content://" + BuildConfig.APPLICATION_ID + ".settings"),
                    "get_settings", null, null);
            if (bundle == null) return java.util.Collections.emptyMap();
            java.util.Map<String, Object> values = new java.util.HashMap<>();
            for (String key : bundle.keySet()) values.put(key, bundle.get(key));
            return values;
        } catch (Throwable error) {
            Log.w(TAG, "provider snapshot unavailable", error);
            return java.util.Collections.emptyMap();
        }
    }
}
