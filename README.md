# hyper锁屏（HyperLockscreen）

HyperOS 锁屏页面外观的独立 LSPosed 模块：锁屏时钟、息屏时钟字重、快捷方式柔光玻璃、
通知堆叠位置与宽度、指纹图标、密码输入页。

> **上游仓库**：本项目是 [AritxOnly/HyperModifier](https://github.com/AritxOnly/HyperModifier)
> 的锁屏页面部分拆分出来的独立模块，hook 实现、柔光玻璃材质与设置界面范式均来自上游，
> 按 **GPL-3.0** 继续分发。上游若更新锁屏逻辑，这里需要同步。

## 功能

- **锁屏时钟**：24 小时制隐藏小时前导零、强制显示冒号、时钟渐进避让通知（AllInOne 时钟）
- **息屏时钟**：自定义 AOD 时钟字重（100–700）
- **锁屏快捷方式**：柔光玻璃容器，玻璃直径 32–96dp，54dp 外框保持原始图标尺寸
- **锁屏通知**：自定义底部距离（屏幕底边 / 快捷方式玻璃上沿）、卡片限宽（固定宽度 / 屏幕边距）、
  通知下沉到指纹图标下方
- **锁屏指纹**：隐藏指纹图标（保留指纹解锁）、息屏时显示指纹图标
- **密码输入页**：密码页下沉与指纹页切换、数字键盘柔光玻璃（额外半径与上下间距）

只影响界面层，不解绑生物识别、不改锁屏安全策略。

## 兼容性

- HyperOS 3 / 4（Android 15 及以上），SystemUI 的 keyguard 实现
- LSPosed（libxposed API 102，`scope.list` 只声明 `com.android.systemui`）
- 与「通知中心 / 状态栏 / 媒体」无关：本模块不包含这些功能的任何 hook

## 构建

```bash
./gradlew :assembleDebug      # 调试包
./gradlew :assembleRelease    # 发布包（可选 signing.local.properties 或 Gradle 属性签名）
```

需要 JDK 17+ 与 Android SDK（compileSdk 37）。签名参数与目录约定：

```properties
# signing.local.properties
storeFile=../keystore/release.jks
keyAlias=hyperlockscreen
signingPassword=******
```

## 安装

1. 安装 APK，在 LSPosed 模块列表里启用「hyper锁屏」；
2. 作用域勾选 **系统界面（com.android.systemui）**；
3. 重启系统界面（模块设置页第一项提供了「重启系统界面」入口）。

## 注意

- 本模块与上游 **HyperModifier** 里同名锁屏开关不要同时启用：两边 hook 的是同一批
  keyguard 方法（尤其 `KeyguardPINView` 与通知堆叠的尺寸改写），同时开会互相覆盖。
  迁移期间建议在 HyperModifier 里关掉锁屏相关开关，或直接停用 HyperModifier 的系统界面作用域。
- 设置写入本应用自己的 `SharedPreferences("modifier_settings")`，并经 LSPosed 远程偏好下发；
  键名与上游一致，方便后续迁移。

## 目录

```
src/main/java/com/aritxonly/
├── deadliner/                  柔光玻璃材质与导航原语
└── myhypermodifier/
    ├── runtime/                入口、运行时开关快照、锁屏 hook
    ├── runtime/systemui/       通知位置 / 限宽 / 快捷方式玻璃
    ├── settings/               精简设置模型、策略与 ContentProvider
    ├── ui/                     单页 Compose 设置界面
    └── app/                    Activity 入口
src/main/resources/META-INF/xposed/   module.prop / scope.list / java_init.list
third_party/miuix-glass/             内置的 Miuix 玻璃材质源码（Apache-2.0，见其 LICENSE）
```

## 许可证

GPL-3.0，见 [LICENSE](LICENSE)。原始版权归 [AritxOnly/HyperModifier](https://github.com/AritxOnly/HyperModifier)
及其贡献者；本仓库只做拆分与适配。

## 致谢

- [AritxOnly/HyperModifier](https://github.com/AritxOnly/HyperModifier)：锁屏 hook、柔光玻璃与设置界面
- [Miuix](https://github.com/miuix-kotlin-multiplatform/miuix)、[material-kolor](https://github.com/jordond/materialkolor) 等开源组件
