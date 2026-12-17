# WearDirtyFrag

面向 `armv8l` 系统的 Wear OS 实验性 DirtyFrag 应用，主要适配**小米手表 5 系列**（设备代号：`grass`、`grasslte`），提供手表端操作界面、SU 管理器选择、内核支持分类、运行状态及日志管理。

> **风险提示：** 本项目涉及系统与内核级操作，可能造成崩溃、重启、启动异常或数据丢失。仅在你拥有或已获明确授权的测试设备上研究使用，提前备份数据并准备恢复方案。KMI 匹配、清单命中或构建成功都不代表设备上一定可用，请勿将其视为兼容性或安全性保证。

## 功能

- 使用 Wear Compose Material 3 构建手表端界面。
- 发现包含 `libksud.so` 的已安装 SU 管理器，并保存选择。
- 显示内核支持分类、运行阶段和 Root 状态。
- 提供开机自动运行、自动软重启和模块开关设置。
- 保留运行日志，支持查看、复制、保存与分享。
- 使用 AndroidX SplashScreen，启动时显示黑色背景和圆形应用图标。
- 提供英文与简体中文资源。

## 兼容性与内核清单

应用当前配置：

| 项目 | 配置 |
| --- | --- |
| 系统适配重点 | `armv8l` |
| 主要适配设备 | 小米手表 5 系列（`grass`、`grasslte`） |
| 应用 ID | `cc.star0.wear.dirtyfrag` |
| 最低 Android API | 31 |
| `compileSdk` / `targetSdk` | 37.1 / 37 |
| APK 包含的 ABI | `arm64-v8a`、`armeabi-v7a` |

内核模块由 `lkm/Makefile` 按 `arm64` 构建。APK 包含两种用户空间 ABI，不代表支持所有对应设备或 32 位内核。

当前构建矩阵包含以下八组 KMI：

```text
android12-5.10
android13-5.10
android13-5.15
android14-5.15
android14-6.1
android15-6.6
android16-6.12
android17-6.18
```

应用通过 `KernelSupport.java` 和 `app/src/main/res/values/supported_kernels.xml` 分类：

- `SUPPORTED`：KMI 在支持集合内，且内核 `release`、`version` 精确匹配资源清单中的条目。
- `UNVERIFIED`：KMI 在支持集合内，但未精确命中该清单。
- `UNSUPPORTED_KMI`：无法识别 KMI，或 KMI 不在支持集合内。

这些是代码中的分类条件，不是完整的设备实测报告。不同厂商内核、构建版本和安全补丁仍可能影响实际行为。

## 目录结构

```text
app/
  src/main/java/cc/star0/wear/dirtyfrag/  应用代码
  src/main/res/                         Android 资源
  src/main/jniLibs/                     原生源码与模块打包声明
lkm/                                   内核模块源码
tests/                                 主机侧逻辑测试
gradle/                                Wrapper 与依赖版本目录
.github/workflows/build.yml             CI 构建与发布
AGENTS.md                              仓库协作约定
```

## 构建

以下命令均在仓库根目录执行。

### 环境准备

- JDK 21，与 CI 保持一致。Java 源码兼容级别为 11，但不应据此把 Gradle 的运行环境降到 JDK 11。
- 支持项目 `compileSdk` 配置的 Android SDK、Android NDK，以及 CMake 3.22 或更高版本。
- 使用仓库内的 `./gradlew`；Wrapper 当前固定为 Gradle 9.7.1。
- 本地构建内核模块需要 Linux、GNU Make 和 Podman。模块构建镜像及版本由根 `Makefile` 与 CI 工作流定义。

通过 `ANDROID_HOME` 或未纳入版本管理的 `local.properties` 配置 Android SDK 路径，并正确设置 `JAVA_HOME`。工具版本以构建脚本为准，不要为了构建直接升级依赖。

### 准备内核模块

`app/src/main/jniLibs/CMakeLists.txt` 引用了八个真实模块文件，构建 APK 前必须将它们放到：

```text
app/src/main/jniLibs/ko/dfroot-<KMI>.ko
```

CI 的 `build-lkms` 任务会分别构建这些模块，再由应用构建任务下载并放入该目录。

本地可使用根 `Makefile` 的模块构建规则：

```sh
make app/src/main/jniLibs/ko/dfroot-android12-5.10.ko
```

**注意：** 当前这个目标的构建规则会遍历全部八组 KMI，而不只是目标名称中的那一组。需要能够访问工作流中指定的 DDK 容器镜像；生成的 `.ko` 文件不应提交到版本库。

### Debug APK

模块准备好后执行：

```sh
./gradlew :app:assembleDebug
```

输出位置：`app/build/outputs/apk/debug/WearDirtyFrag.apk`。

### Release APK

准备自己的签名文件，通过环境变量传入配置；以下路径与值需要替换为本地实际配置：

```sh
export KEYSTORE_FILE="/absolute/path/to/release.jks"
export KEYSTORE_PASSWORD="your-store-password"
export KEY_ALIAS="your-key-alias"
export KEY_PASSWORD="your-key-password"
./gradlew :app:assembleRelease
```

输出位置：`app/build/outputs/apk/release/WearDirtyFrag.apk`。

Release 开启 R8 代码压缩、混淆与资源压缩，使用 `proguard-android-optimize.txt` 及 `app/proguard-rules.pro`。不要将示例密码或构建脚本中的回退配置用于正式发布，也不要提交签名文件或真实密码。

## 主机侧测试

这些测试验证选择与分类逻辑，以及链接二维码的编码和边距，不会加载内核模块，也不验证设备上的提权结果。

### 关于页面链接二维码

需要 JDK 和 ZXing Core 3.5.4 的 JAR（Gradle 构建会下载此依赖），不需要 Android 设备或模块文件：

```sh
zxing_jar="/path/to/core-3.5.4.jar"
test_dir="$(mktemp -d)"
javac --release 11 -cp "$zxing_jar" -d "$test_dir" \
  app/src/main/java/cc/star0/wear/dirtyfrag/LinkQrCode.java \
  tests/LinkQrCodeTest.java
java -cp "$test_dir:$zxing_jar" cc.star0.wear.dirtyfrag.LinkQrCodeTest
```

测试会对三个关于页面链接在多种圆形与方形屏幕尺寸下生成图像并解码，检查与原始 URL 一致，且二维码边缘离屏幕至少两个二维码单位。屏幕亮度、常亮和浏览器错误提示仍需在设备上验证。

### 原生模块选择逻辑

需要支持 GNU C11 的主机 C 编译器，不需要 Android SDK 或实际 `.ko` 文件：

```sh
test_dir="$(mktemp -d)"
cc -std=gnu11 -Wall -Wextra -Werror -I app/src/main/jniLibs \
  tests/ko_select_test.c -o "$test_dir/ko_select_test"
"$test_dir/ko_select_test"
```

### 内核支持分类

需要 JDK，以及前面准备的八个真实模块文件：

```sh
test_dir="$(mktemp -d)"
javac --release 11 -d "$test_dir" \
  app/src/main/java/cc/star0/wear/dirtyfrag/KernelSupport.java \
  tests/KernelSupportTest.java
java -cp "$test_dir" cc.star0.wear.dirtyfrag.KernelSupportTest \
  app/src/main/res/values/supported_kernels.xml app/src/main/jniLibs/ko
```

此测试会读取 XML 内核清单、验证分类条件，并检查模块目录中的八个 KMI 文件。

## 权限与开机行为

Manifest 当前声明：

| 权限 | 用途 |
| --- | --- |
| `QUERY_ALL_PACKAGES` | 扫描可选的 SU 管理器 |
| `RECEIVE_BOOT_COMPLETED` | 在用户开启对应设置后接收开机事件 |
| `WAKE_LOCK` | 开机任务期间保持 CPU 唤醒 |
| `INTERNET` | 网络操作 |

开机接收器默认禁用，由应用设置控制启用状态。开机流程使用设备保护存储；自动运行失败时，代码会禁用该接收器，避免继续自动重试。不要在未验证的设备上贸然启用开机自动运行。

## CI 与发布

`.github/workflows/build.yml` 定义了原生选择测试、八组 KMI 模块构建、Java 分类测试和 APK 构建。

- Pull Request 构建 Debug APK。
- 非 Pull Request 构建 Release APK，需要签名 Secrets：`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`。
- 推送 `v*` 标签时，工作流将 APK 作为 GitHub Release 资源发布。

修改支持矩阵时，需同步检查 Java 分类、C 模块选择、CMake、汇编模块声明、Makefile、CI 和相关测试，不能只修改其中一处。

## 贡献与许可证

修改前请阅读 `AGENTS.md`。提交变更时说明目的、影响范围、已执行的测试和未验证事项；涉及设备兼容性时，应区分资源清单分类与真实设备验证。

许可证见 `LICENSE`（GNU GPL 第 2 版）；保留各源文件已有的许可证与版权声明。
