# Git Juggler 开发与发布

[English](DEVELOPMENT.en.md) | [返回 README](../README.md)

## 环境要求

- JDK 21（设置 `JAVA_HOME` 或使用 IDE 指定的 JDK）
- Windows / macOS / Linux 桌面环境

## 构建与运行

项目使用 Gradle Wrapper，无需单独安装 Gradle：

```powershell
# Windows
.\gradlew.bat :desktopApp:run

# macOS / Linux
./gradlew :desktopApp:run
```

常用任务：

```powershell
# 运行测试（包含 Compose UI 冒烟测试）
.\gradlew.bat :shared:jvmTest

# 代码风格检查 / 自动格式化
.\gradlew.bat ktlintCheck
.\gradlew.bat ktlintFormat

# 本地调试打包（不做 ProGuard 精简）
.\gradlew.bat :desktopApp:packageDistributionForCurrentOS

# 发布打包（ProGuard 精简，推荐用于分发；版本号读取 gradle.properties 中的 appVersion）
.\gradlew.bat :desktopApp:packageReleaseDistributionForCurrentOS
```

> 在 Linux 无显示环境运行 UI 测试时需要 `xvfb-run -a`；CI 已按平台处理。
> 调试打包输出到 `desktopApp/build/compose/binaries/main`，发布打包输出到 `desktopApp/build/compose/binaries/main-release`。

## 发布流程

1. 修改 `gradle.properties` 中的 `appVersion`（例如 `1.0.1`）并提交代码。
2. 创建并推送同版本 tag：
   ```powershell
   git tag v1.0.1
   git push origin v1.0.1
   ```
3. GitHub Actions 的 `Release` workflow 会校验 tag 与 `appVersion` 一致，在 Windows / macOS / Linux 上分别执行 `packageReleaseMsi` / `packageReleaseDmg` / `packageReleaseDeb`，上传 MSI / DMG / DEB 并创建 GitHub Release。
4. 手动触发 `workflow_dispatch` 只会打包并上传 Actions artifact，不会创建 Release，可用于发布前试跑。

> Windows MSI 使用固定的 `upgradeUuid` 支持新版本覆盖升级，发布后不要修改该值。
> 当前版本暂不提供 Windows 代码签名和 macOS 公证，首次安装可能出现系统安全提示；macOS 仅提供 Apple Silicon（arm64）构建，不提供 Intel Mac 版本。后续如需签名/公证，再配置对应证书和 GitHub Secrets。

发布前检查清单：

- [ ] `ktlintCheck` 和 `:shared:jvmTest` 通过
- [ ] 已实际运行应用并补齐 `docs/screenshots/` 截图
- [ ] `appVersion` 与待发布 tag 一致
- [ ] 已通过 `workflow_dispatch` 试跑三平台 Release workflow
- [x] 已确认不构建 Intel Mac 版本，macOS 仅提供 Apple Silicon（arm64）包
- [x] 当前版本暂不签名/公证，README 已包含未签名安装提示

## 应用图标

唯一源文件是 `desktopApp/icons/app_icon_source.svg`，由脚本渲染并生成各平台图标：

```powershell
python tools/generate_icons.py
```

脚本先把 SVG 光栅化为 `app_icon_source.png`（自动使用 cairosvg、rsvg-convert、Inkscape
或无头 Chrome/Edge 之一），再输出：`app_icon.ico`（Windows）、`app_icon.icns`（macOS）、
`app_icon.png`（Linux），以及 `desktopApp/src/main/resources/app_icon.png`（窗口/任务栏图标）。
也可以传入其他源文件：`python tools/generate_icons.py path/to/icon.svg`。
