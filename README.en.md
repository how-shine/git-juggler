# Git Juggler

[中文](README.md) | English

Git Juggler is a cross-platform desktop tool for managing Git commit identities and push guards. It automatically switches `user.name` / `user.email` by branch, and checks the identity of commits being pushed before `git push`, so work commits do not accidentally land in personal repositories (or vice versa).

### Screenshots

> Screenshot placeholders — add the files under `docs/screenshots/` and uncomment the images below:

| File | Content |
|---|---|
| `docs/screenshots/main-window.png` | Main window: repository list and repository details |
| `docs/screenshots/rule-dialog.png` | Branch rule dialog |
| `docs/screenshots/settings.png` | Settings dialog |

<!--
![Main window](docs/screenshots/main-window.png)
![Branch rule dialog](docs/screenshots/rule-dialog.png)
![Settings](docs/screenshots/settings.png)
-->

### Requirements

- JDK 21 (`JAVA_HOME` configured, or select a JDK 21 in your IDE)
- Windows, macOS, or Linux desktop environment

### Build & Run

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

### Release process

1. Update `appVersion` in `gradle.properties` (for example `1.0.1`) and commit the change.
2. Create and push a matching tag:
   ```powershell
   git tag v1.0.1
   git push origin v1.0.1
   ```
3. The GitHub Actions `Release` workflow verifies that the tag matches `appVersion`, runs `packageReleaseMsi` / `packageReleaseDmg` / `packageReleaseDeb` on Windows / macOS / Linux respectively, uploads MSI / DMG / DEB, and creates the GitHub Release.
4. Manually triggering `workflow_dispatch` only builds and uploads Actions artifacts; it does not create a Release.

> Windows MSI uses a fixed `upgradeUuid` so newer versions can replace older installations; do not change it after release.
> This version is not code-signed or notarized, so the OS may show a security warning on first launch. macOS builds are provided for Apple Silicon (arm64) only; no Intel Mac build is offered. If signing/notarization is added later, configure the corresponding certificates and GitHub Secrets.

#### Unsigned installer notes

Download installers only from GitHub Releases.

- **Windows**: if SmartScreen warns about an unknown publisher, click "More info" → "Run anyway". If the MSI is blocked, right-click it → Properties → check "Unblock", then open it again.
- **macOS**: after dragging the app to Applications, if macOS says the developer cannot be verified or the app is damaged, run:
  ```bash
  xattr -dr com.apple.quarantine "/Applications/Git Juggler.app"
  ```
  Alternatively, right-click the app on first launch and choose "Open".
- **Linux**: install the `.deb` with `dpkg` or your package manager.

Pre-release checklist:

- [ ] `ktlintCheck` and `:shared:jvmTest` pass
- [ ] The app has been run and the `docs/screenshots/` images have been added
- [ ] `appVersion` matches the release tag
- [ ] The Release workflow has been trial-run via `workflow_dispatch` on all three platforms
- [x] Intel Mac is not built; macOS is Apple Silicon (arm64) only
- [x] This release is unsigned/not notarized, and the README includes unsigned installer notes

### Commit identity and push guard (core features)

Each repository can bind different commit identities to different branches and choose a push guard mode.

| Mechanism | Trigger | Behavior |
|---|---|---|
| Apply identity | Branch switch (`post-checkout`) | Write the `user.name` / `user.email` bound to that branch |
| Apply identity | Install hooks / edit rule / edit identity / startup sync | Apply immediately to the current branch |
| Push guard | `git push` (`pre-push`) | Check commits being pushed; abort if an identity mismatch is found |

Guard rules:

- Only **commits being pushed** are checked, using the rule for the target branch (`git push origin HEAD:master` uses the `master` rule);
- **Repository default identity**: branches in the current repository without a matching rule use it; it is also checked by the push guard. If unset, the repository's existing local or global identity is used;
- If an author or committer matches any of **your identities** (email of any configured identity) and differs from the expected one, it is a mismatch;
- Commits from colleagues or merged upstream (unknown emails) are skipped to avoid false positives;
- **Email is authoritative**; name mismatches are only shown in messages, not blocked;
- Modes: **block** (default) / warn only / off;
- `git push --no-verify` bypasses the guard; tag pushes and branch deletion are not checked;
- If the hook itself errors, it allows the push with a warning so a tool bug never blocks all pushes.

Why no `pre-commit`: Git reads `user.name` / `user.email` at process startup, so changing the config inside `pre-commit` / `pre-merge-commit` only affects the **next** commit and cannot fix the current one (verified with Git 2.51). Git Juggler never installs these two hooks and never modifies existing hooks with the same name.

Install / uninstall rules:

- Only hooks marked with `git-juggler:managed` are recognized; user hooks are never deleted accidentally;
- If a hook with the same name exists, it is backed up as `<hook>.git-juggler-backup` and chained by the managed hook;
- Pre-install repository-level `user.name` / `user.email` are stored in `git-juggler.original.*` and restored when no rule matches;
- Uninstall removes managed hooks, restores backups, and restores the pre-install repository-level identity;
- When a repository has multiple worktrees, `extensions.worktreeConfig` is enabled automatically so identities are written to each worktree's own config without overwriting each other;
- Installation is refused when `core.hooksPath` points outside the repository: a shared hooks directory would make repositories overwrite each other's rules;
- `post-checkout` only acts on branch switches (file-level `git checkout -- <file>` does not rewrite the identity).

### Identity switching

Git hooks are used uniformly:

- `post-checkout` writes the identity for the matching rule into the repository (or worktree) config on branch switch;
- `pre-push` handles the push guard;
- Branches without a matching rule use the repository default identity, or the repository's existing local or global identity if unset;
- If a branch rule or repository default identity references a deleted or disabled identity, Git Juggler does not silently fall back: switching branches leaves the current repository identity unchanged and prints a warning; the push guard blocks pushes in block mode and warns in warn mode;
- On detached HEAD, no branch rule or repository default identity is applied, and the identity is not switched automatically;
- Installing hooks or changing rules/identities applies the identity to the current branch immediately.

### UI

Single window: the left side is the repository list (current branch, identity, remote host, status indicator); the right side shows the selected repository (status card, branch rules, push guard). Identity management and settings are separate dialogs.
The repository list supports searching by path, branch, or identity. Settings includes "Sync all repositories now".
Settings lets you switch the language (follow system / Simplified Chinese / English), taking effect after saving; non-Chinese/English systems fall back to English.
Git hook terminal output is always English.
"Preview push" on the status card lists commits that the guard would block without pushing (defaults to the same-named remote, target branch selectable; the dialog shows the actual comparison baseline such as `origin/main`, and the fix command can be copied with one click; results are based on local remote-tracking refs, so `git fetch` is recommended).
Settings lets you open the config directory and log (you can back up `settings.json` manually).
Window size, position, and maximized state are saved to `settings.json` on close and restored on the next launch; if the saved position is not on any available screen, the window is centered on the primary screen.
The status card opens a diagnostics dialog where you can preview and copy the information (including hooks directory, Git version, settings path, log path, and full identity scopes).
The status card shows where the expected identity comes from (branch rule / repository default identity), whether the actual identity matches, and the effective configuration (global / repository local / worktree), managed state, config file path, and auto-update hint.
Each repository can optionally set a Git push scheme, host, and username (such as `github.com`, `gitlab.com`, or a self-hosted Git host, supporting HTTPS / HTTP), written to the repository-local `credential.<scheme>://<host>.username` for HTTP(S) push authentication (whether it takes effect depends on the credential helper supporting that scheme); the scheme follows the current branch remote by default; opening the dialog pre-fills any existing push username for that scheme and host and offers the current commit username as a one-click suggestion (names containing spaces are not suggested); clearing it, changing the scheme/host, or removing the repository restores the original value.
Identity management shows which repositories, branch rules, or repository default identities use each identity; delete/disable confirm dialogs also list the affected scope.
If the repository-level identity was not written by Git Juggler, the UI warns that it may be overwritten.
The window refreshes on focus gain, and can also be refreshed manually.
Repositories support changing paths; deleting rules and uninstalling hooks require confirmation. The rule dialog lets you create a new identity at any time. Repository list items have a right-click context menu for editing the path, opening the folder, uninstalling hooks, and removing the repository.
Adding a repository uses a built-in directory picker with a path field, up navigation, home / drive shortcuts, click-to-select / double-click-to-open, arrow-key selection / Enter to open / Backspace to go up / Space to confirm, hidden-folder toggle, and Git repository markers; entering a repository subdirectory automatically locates the nearest Git repository root and asks for confirmation.

Status indicators:

| Color | Meaning |
|---|---|
| Green | Hooks present, current branch has a rule, actual identity matches |
| Gray | Current branch has no rule; uses the repository's existing local or global identity |
| Yellow | Hooks missing or outdated, or a rule references a deleted / disabled identity |
| Red | Actual identity does not match the rule (email is authoritative), or the path does not exist |

The app **does not need to stay running**: runtime behavior relies entirely on repository hooks; the app only manages configuration, status display, and one-click repair.
On startup it automatically reinstalls hooks and applies identities.

Failures (saving settings, installing/removing hooks, refreshing status, etc.) are shown as a Snackbar in the UI and written to `~/.git-juggler/logs/app.log` (rotated to `app.log.1` above 1 MB).

### App icon

The single source file is `desktopApp/icons/app_icon_source.svg`; a script renders it into icons for each platform:

```powershell
python tools/generate_icons.py
```

The script first rasterizes the SVG to `app_icon_source.png` (automatically using cairosvg, rsvg-convert, Inkscape, or headless Chrome/Edge), then outputs `app_icon.ico` (Windows), `app_icon.icns` (macOS), `app_icon.png` (Linux), and `desktopApp/src/main/resources/app_icon.png` (window/taskbar icon).
You can also pass another source file: `python tools/generate_icons.py path/to/icon.svg`.

### Known limitations

- `git config user.name/user.email` controls both author and committer, so **author and committer of a commit are always the same person**;
- `git rebase` / `git cherry-pick` / `git merge` do not switch identity; they use the identity already applied to the current branch (`rebase` preserves the original author and updates the committer, as Git defines);
- Identity switching does not rely on commit hooks, so `git commit --no-verify` does not affect identity switching;
- The push guard only works when pushing with native git; an IDE that uses its own Git implementation may not trigger hooks;
- After rewriting history, pushing old commits may be blocked by the guard; fix with `--amend` / `rebase` as suggested, or confirm and use `--no-verify`;
- Detached HEAD (`git checkout <commit>`) has no branch, so hooks skip identity switching;
- Running `git config --local user.name` manually overrides the managed identity until the next branch switch or rule re-apply;
- Windows title bars are still drawn by the OS and may stay light in dark mode.

### License

[MIT](LICENSE)
