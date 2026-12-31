# Git Juggler Development & Release

[中文](DEVELOPMENT.md) | [Back to README](../README.en.md)

## Requirements

- JDK 21 (`JAVA_HOME` configured, or select a JDK 21 in your IDE)
- Windows, macOS, or Linux desktop environment

## Build & Run

The project ships with the Gradle Wrapper, so no separate Gradle installation is needed:

```powershell
# Windows
.\gradlew.bat :desktopApp:run

# macOS / Linux
./gradlew :desktopApp:run
```

Common tasks:

```powershell
# Run tests (including Compose UI smoke tests)
.\gradlew.bat :shared:jvmTest

# Lint / format
.\gradlew.bat ktlintCheck
.\gradlew.bat ktlintFormat

# Local debug package (no ProGuard shrinking)
.\gradlew.bat :desktopApp:packageDistributionForCurrentOS

# Release package (ProGuard-shrunk, recommended for distribution; version comes from appVersion in gradle.properties)
.\gradlew.bat :desktopApp:packageReleaseDistributionForCurrentOS
```

> Running UI tests on headless Linux requires `xvfb-run -a`; CI handles this per platform.
> Debug packages go to `desktopApp/build/compose/binaries/main`; release packages go to `desktopApp/build/compose/binaries/main-release`.

## Release process

1. Update `appVersion` in `gradle.properties` (for example `1.0.1`) and commit the change.
2. Create and push a matching tag:
   ```powershell
   git tag v1.0.1
   git push origin v1.0.1
   ```
3. The GitHub Actions `Release` workflow verifies that the tag matches `appVersion`, runs `packageReleaseMsi` / `packageReleaseDmg` / `packageReleaseDeb` on Windows / macOS / Linux respectively, uploads MSI / DMG / DEB, and creates the GitHub Release.
4. Manually triggering `workflow_dispatch` only builds and uploads Actions artifacts and does not create a Release; use it for trial runs before release.

> Windows MSI uses a fixed `upgradeUuid` so newer versions can replace older installations; do not change it after release.
> This version is not code-signed or notarized, so the OS may show a security warning on first launch. macOS builds are provided for Apple Silicon (arm64) only; no Intel Mac build is offered. If signing/notarization is added later, configure the corresponding certificates and GitHub Secrets.

Pre-release checklist:

- [ ] `ktlintCheck` and `:shared:jvmTest` pass
- [ ] The app has been run and the `docs/screenshots/` images have been added
- [ ] `appVersion` matches the release tag
- [ ] The Release workflow has been trial-run via `workflow_dispatch` on all three platforms
- [x] Intel Mac is not built; macOS is Apple Silicon (arm64) only
- [x] This release is unsigned/not notarized, and the README includes unsigned installer notes

## App icon

The single source file is `desktopApp/icons/app_icon_source.svg`; a script renders it into icons for each platform:

```powershell
python tools/generate_icons.py
```

The script first rasterizes the SVG to `app_icon_source.png` (automatically using cairosvg, rsvg-convert, Inkscape, or headless Chrome/Edge), then outputs `app_icon.ico` (Windows), `app_icon.icns` (macOS), `app_icon.png` (Linux), and `desktopApp/src/main/resources/app_icon.png` (window/taskbar icon).
You can also pass another source file: `python tools/generate_icons.py path/to/icon.svg`.
