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

### Download & Install

Download the package for your platform from [GitHub Releases](https://github.com/how-shine/git-juggler/releases/latest):

- Windows: `Git Juggler-<version>.msi`
- macOS: `Git Juggler-<version>.dmg` (Apple Silicon / arm64 only)
- Linux: `git-juggler_<version>_amd64.deb`

This version is **not code-signed or notarized**, and no Intel Mac build is offered.

#### Unsigned installer notes

Download installers only from GitHub Releases.

- **Windows**: if SmartScreen warns about an unknown publisher, click "More info" → "Run anyway". If the MSI is blocked, right-click it → Properties → check "Unblock", then open it again.
- **macOS**: after dragging the app to Applications, if macOS says the developer cannot be verified or the app is damaged, run:
  ```bash
  xattr -dr com.apple.quarantine "/Applications/Git Juggler.app"
  ```
  Alternatively, right-click the app on first launch and choose "Open".
- **Linux**: install the `.deb` with `sudo apt install ./git-juggler_<version>_amd64.deb` or `dpkg`.

### Quick Start

1. Click `+` on the left to add a Git repository; you can also enter a repository subdirectory and the app locates the repository root automatically.
2. Click "Identities" at the bottom left to create commit identities (display name, `user.name`, `user.email`).
3. Add branch rules in the repository details to bind branches to identities; optionally set a repository default identity for unlisted branches.
4. Choose the push guard mode (block / warn only / off), and configure a Git push username if needed.
5. Use "Preview push" on the status card to inspect commits the guard would block; once everything looks right, the app does not need to stay running.

### Commit identity and push guard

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

### Identity switching

Git hooks are used uniformly:

- `post-checkout` writes the identity for the matching rule into the repository (or worktree) config on branch switch;
- `pre-push` handles the push guard;
- Branches without a matching rule use the repository default identity, or the repository's existing local or global identity if unset;
- If a branch rule or repository default identity references a deleted or disabled identity, Git Juggler does not silently fall back: switching branches leaves the current repository identity unchanged and prints a warning; the push guard blocks pushes in block mode and warns in warn mode;
- On detached HEAD, no branch rule or repository default identity is applied, and the identity is not switched automatically;
- Installing hooks or changing rules/identities applies the identity to the current branch immediately.

Install / uninstall rules:

- Only hooks marked with `git-juggler:managed` are recognized; user hooks are never deleted accidentally;
- If a hook with the same name exists, it is backed up as `<hook>.git-juggler-backup` and chained by the managed hook;
- Pre-install repository-level `user.name` / `user.email` are stored in `git-juggler.original.*` and restored when no rule matches;
- Uninstall removes managed hooks, restores backups, and restores the pre-install repository-level identity;
- When a repository has multiple worktrees, `extensions.worktreeConfig` is enabled automatically so identities are written to each worktree's own config without overwriting each other;
- Installation is refused when `core.hooksPath` points outside the repository: a shared hooks directory would make repositories overwrite each other's rules;
- `post-checkout` only acts on branch switches (file-level `git checkout -- <file>` does not rewrite the identity).

### Git push username

Each repository can optionally set a username for HTTP(S) push authentication, separate from commit identity (`user.name` / `user.email`).

Where: repository details → "Git push username" → Set.

- Supports `HTTPS` and `HTTP`; defaults to the current branch remote scheme
- Host defaults to the current branch remote host and can be edited, e.g. `github.com`, `gitlab.com`, `git.example.com`, `10.10.0.85`
- Writes the repository-local config:
  ```text
  credential.https://github.com.username
  credential.https://gitlab.com.username
  credential.http://10.10.0.85.username
  ```
- Format: `credential.<scheme>://<host>.username`
- Only affects the account selected by credential helpers for HTTP(S) pushes; does not modify global config, commit identity, or SSH pushes
- Opening the dialog pre-fills any existing push username for that scheme and host, and offers the current commit username as a one-click suggestion (names containing spaces are not suggested)
- Clearing it, changing the scheme/host, or removing the repository restores the original value

> Whether it takes effect depends on the credential helper (e.g. GCM) supporting the scheme. HTTP authentication may be sent in plain text; use it only on trusted internal networks.

### UI

Single window: the left side is the repository list (current branch, identity, remote host, status indicator); the right side shows the selected repository (status card, branch rules, push guard, Git push username). Identity management and settings are separate dialogs.

- The repository list supports searching by path, branch, or identity; right-click a repository for edit path, open folder, uninstall hooks, and remove repository
- The status card shows:
  - Expected identity and where it comes from (branch rule / repository default identity)
  - Actual identity and whether it matches (matches / name mismatch / email mismatch)
  - Effective configuration (global / repository local / worktree), managed state, config file path, and auto-update hint
  - Remote name, scheme, and host, e.g. `stzx · http://10.10.0.85`
  - Hook status
- "Preview push" on the status card lists commits that the guard would block without pushing (defaults to the same-named remote, target branch selectable; the dialog shows the actual comparison baseline such as `origin/main`, and the fix command can be copied with one click; results are based on local remote-tracking refs, so `git fetch` is recommended)
- The status card opens a diagnostics dialog where you can preview and copy the information (including hooks directory, Git version, settings path, log path, and full identity scopes)
- Identity management shows which repositories, branch rules, or repository default identities use each identity; delete/disable confirm dialogs also list the affected scope
- Adding a repository uses a built-in directory picker with a path field, up navigation, home / drive shortcuts, click-to-select / double-click-to-open, arrow-key selection / Enter to open / Backspace to go up / Space to confirm, hidden-folder toggle, and Git repository markers; entering a repository subdirectory automatically locates the nearest Git repository root and asks for confirmation
- Settings lets you switch the language (follow system / Simplified Chinese / English), taking effect after saving; non-Chinese/English systems fall back to English
- Settings includes "Sync all repositories now", open config folder, and open log (you can back up `settings.json` manually)
- Window size, position, and maximized state are saved to `settings.json` on close and restored on the next launch; if the saved position is not on any available screen, the window is centered on the primary screen
- If the repository-level identity was not written by Git Juggler, the UI warns that it may be overwritten
- The window refreshes on focus gain, and can also be refreshed manually
- Repositories support changing paths; deleting rules and uninstalling hooks require confirmation; the rule dialog lets you create a new identity at any time
- Git hook terminal output is always English

Status indicators:

| Color | Meaning |
|---|---|
| Green | Hooks present, current branch has a rule, actual identity matches |
| Gray | Current branch has no rule (uses the repository's existing local or global identity), or detached HEAD (identity not switched automatically) |
| Yellow | Hooks missing or outdated, or a rule / repository default identity references a deleted or disabled identity |
| Red | Actual identity does not match the rule (email is authoritative), or the path does not exist |

The app **does not need to stay running**: runtime behavior relies entirely on repository hooks; the app only manages configuration, status display, and one-click repair.
On startup it automatically reinstalls hooks and syncs identities and push usernames.

Failures (saving settings, installing/removing hooks, refreshing status, etc.) are shown as a Snackbar in the UI and written to `~/.git-juggler/logs/app.log` (rotated to `app.log.1` above 1 MB).

### FAQ

**Why does the source show "Repo local · managed by Git Juggler"?**

When switching branches, Git Juggler writes the selected identity into the repository's `.git/config`, so the effective value comes from repository-local config; "managed" means the value was written by Git Juggler. The config file path is shown right there.

**Why do hooks show "Not enabled" for repositories without rules?**

When a repository has no branch rules and no repository default identity, the app removes managed hooks to avoid needlessly rewriting repository config. Adding a rule or default identity installs and syncs them automatically.

**Why is `git commit` not blocked?**

Git Juggler only installs `post-checkout` and `pre-push`; commit identity is written on branch switch/sync and the push guard checks before pushing. Invalid rules/default identities warn on branch switch and block pushes in block mode.

**What should I do if the push guard blocks my push?**

Check the commits listed by "Preview push" and the expected identity. Fix history with `git commit --amend --reset-author` or rebase, or use `git push --no-verify` if you have confirmed the commits are safe.

**How do I fix a broken branch rule or repository default identity?**

Edit the rule or select a valid repository default identity in repository details → Branch rules. While broken, hooks do not silently use another identity and the UI keeps a yellow warning.

**Why does the remote show `10.10.0.85` instead of `github.com`?**

Remotes are resolved for the current branch: `branch.<branch>.remote` → same-name remote → `branch.<branch>.pushRemote` → `remote.pushDefault` → `origin` → first remote. The remote name and scheme are shown together, e.g. `stzx · http://10.10.0.85`.

**How do I completely remove Git Juggler's changes?**

Use "Remove repository" or "Uninstall hooks". The app removes managed hooks, restores backups, restores the pre-install repository-level identity, and restores managed push username config. `settings.json` and logs live in `~/.git-juggler/`.

### Known limitations

- `git config user.name/user.email` controls both author and committer, so **author and committer of a commit are always the same person**;
- `git rebase` / `git cherry-pick` / `git merge` do not switch identity; they use the identity already applied to the current branch (`rebase` preserves the original author and updates the committer, as Git defines);
- Identity switching relies on `post-checkout`, not commit hooks; `git commit --no-verify` does not affect applied identity, while `git push --no-verify` bypasses the push guard;
- The push guard only works when pushing with native git; an IDE that uses its own Git implementation may not trigger hooks;
- After rewriting history, pushing old commits may be blocked by the guard; fix with `--amend` / `rebase` as suggested, or confirm and use `--no-verify`;
- Detached HEAD (`git checkout <commit>`) has no branch, so hooks skip identity switching and do not apply the default identity;
- Running `git config --local user.name` manually overrides the managed identity until the next branch switch or rule re-apply; the UI shows a name/email mismatch;
- Windows title bars are still drawn by the OS and may stay light in dark mode.

### Development & Release

See [docs/DEVELOPMENT.en.md](docs/DEVELOPMENT.en.md) for build, test, packaging, release workflow, and app icon generation.

### License

[MIT](LICENSE)
