package com.aritxonly.myhypermodifier

import android.app.Application
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper

/** Binds the module app to LSPosed so the page can publish switches to scoped processes. */
class HyperModifierApplication : Application(), XposedServiceHelper.OnServiceListener {
    override fun onCreate() {
        super.onCreate()
        ModifierSettingsStore.ensureDiagnosticToken(this)
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        ModifierSettingsStore.onXposedServiceBound(this, service)
    }

    override fun onServiceDied(service: XposedService) {
        ModifierSettingsStore.onXposedServiceDied()
    }

    override fun onTerminate() {
        ModifierSettingsStore.onXposedServiceDied()
        super.onTerminate()
    }
}
