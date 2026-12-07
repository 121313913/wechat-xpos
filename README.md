# WxMod —— 微信 LSPosed 模块骨架（libxposed API 102）

配置驱动 + 运行时 dex 定位，不写死混淆类名。和抖牛（`com.doudi.module`）同一代框架接口：
`minApiVersion=102` / `staticScope=true` / `META-INF/xposed/{module.prop,java_init.list,scope.list}`。

## 目录

```
app/src/main/
  AndroidManifest.xml
  resources/META-INF/xposed/module.prop      # minApiVersion=102, staticScope=true
  resources/META-INF/xposed/java_init.list   # dev.dsh.wxmod.WxModule
  resources/META-INF/xposed/scope.list       # com.tencent.mm
  assets/wx_hooks.json                       # 规则配置（可被 /data/local/tmp/wxmod.json 覆盖）
  java/dev/dsh/wxmod/
    WxModule.java        # 入口，onPackageReady 里判断包名
    HookConfig.java      # 配置加载（override 文件 > 自身 assets > 内置常量）
    DexHunter.java       # DexKit 按字符串常量反查方法 / 按签名反射取 Method
    HookInstaller.java   # 安装 hook，probe 模式只打印候选
```

## 设计要点

1. **类名一定会变**。微信每个版本都重排混淆名，所以定位锚点用界面文案字符串（"撤回了一条消息"），
   `DexKit`（就是模块里那个 `libdexkit.so`）直接查 dex，不依赖任何版本假设。
2. **先探针，后挂载**。默认 `probe: true`：只把候选方法的
   `类名#方法名(描述符)` 打进日志（logcat 过滤 `WxMod`），确认哪个是真正的目标；
   再把它写进 `signature` 字段、`enabled: true`、`probe: false`。
3. **两种动法**：`mode: "skip"` 不执行原方法（阻断，如撤回弹窗/广告请求）；
   `mode: "after"` 执行完改返回值。返回默认值由 `HookInstaller.defaultValue` 按类型给。
4. **改配置不用重编译**：`adb push wxmod.json /data/local/tmp/wxmod.json`，重启微信即生效（root）。

## 编译

本机（这台手机）没有 JDK / Android SDK，两条路：

**A. 云编译（推荐）**：仓库推到 GitHub，`.github/workflows/build.yml` 自动出 APK
（Java 17 + AGP 8.7.3 + setup-android，产物带 `META-INF/xposed/*` 并在日志里 `unzip -l` 自检）。

**B. 本地**：
```bash
export ANDROID_HOME=~/Android/Sdk
sdkmanager "platforms;android-35" "build-tools;35.0.0"
gradle :app:assembleRelease
```

## 装机与验证

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
# LSPosed 里启用 WxMod，作用域勾「微信」
adb shell am force-stop com.tencent.mm
adb logcat -s WxMod        # 探针候选会打在这里
```

APK 自检（和抖牛那次一样的检查项）：
```bash
unzip -l app-release.apk | grep META-INF/xposed   # 三个文件必须在
unzip -p app-release.apk META-INF/xposed/module.prop
```

## 接口风险（重要）

`io.github.libxposed:api:102` 的坐标和 `Chain` 方法名（`getArgs()` / `proceed()`）在不同小版本有过调整。
如果 `compileOnly` 拉不到 jar，去 `libxposed/api` 的 Releases 下 `api-102.jar` 丢进 `app/libs/`，
把依赖改成 `compileOnly(files("libs/api-102.jar"))`；若 `Chain` 方法名报错，按 jar 里的
`XposedInterface.Chain` 实际签名改 `HookInstaller`，逻辑不用动。

## 边界

模块只做进程内 hook：不改微信 APK、不注入服务器、不碰账号凭据。
实际功能（防撤回是否真能拦住、广告链命中哪一层）取决于探针定位结果，不承诺开箱可用。
