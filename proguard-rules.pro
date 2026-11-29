# Keep the Xposed entry point and every class it reflects into by name.
-keep class com.aritxonly.myhypermodifier.MyHyperModifier { *; }
-keep class com.aritxonly.myhypermodifier.ModuleSettings { *; }
-keep class com.aritxonly.myhypermodifier.HookDiagnostics { *; }
-keep class com.aritxonly.myhypermodifier.LockscreenShortcutGlassHooks { *; }
-keepclassmembers class * {
    @io.github.libxposed.api.annotations.* <methods>;
}
