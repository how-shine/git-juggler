This is a Kotlin Multiplatform project targeting Desktop (JVM).

* [/shared](./shared/src) is for code that will be shared across your Compose Multiplatform applications. It contains
  several subfolders:
    - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
    - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name. For
      example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
      the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls. Similarly, if you want
      to edit the Desktop (JVM) specific part, the [jvmMain](./shared/src/jvmMain/kotlin)
      folder is the appropriate location.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and
options:

- Desktop app:
    - Hot reload: `./gradlew :desktopApp:hotRun --auto`
    - Standard run: `./gradlew :desktopApp:run`

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Desktop tests: `./gradlew :shared:jvmTest`

---

### 提交身份与推送守卫（核心功能）

每个项目可以为不同分支绑定不同的提交身份，并为项目选择推送守卫模式。

| 机制 | 触发时机 | 行为 |
|---|---|---|
| 身份应用 | 切换分支（`post-checkout`） | 写入该分支绑定的 `user.name` / `user.email` |
| 身份应用 | 安装钩子 / 修改规则 / 修改身份 / 启动同步 | 立即对当前分支写入 |
| 推送守卫 | `git push`（`pre-push`） | 检查本次要推的提交，身份不符则中止推送 |

守卫的判定规则：

- 只检查**本次要推的提交**，规则按目标分支取（`git push origin HEAD:master` 用 `master` 的规则）；
- 项目可设置**兜底身份**：未匹配任何分支规则的分支使用它，并同样接受推送守卫检查；未设置时回退仓库原有 local / 全局身份；
- 作者或提交者里只要出现「你的身份」（任一已配置身份的邮箱）且和期望不一致，就判定不符；
- 同事、上游合并进来的提交（邮箱不认识）直接跳过，避免误伤；
- **邮箱为准**；姓名不一致只在提示里标出，不阻止；
- 模式：**阻止**（默认）/ 仅警告 / 关闭；
- `git push --no-verify` 可以绕过；推 tag、删分支不检查；
- 钩子自身出错时放行并警告，避免工具 bug 把所有推送卡死。

为什么没有 `pre-commit`：git 在进程启动时就会读取 `user.name` / `user.email`，
在 `pre-commit` / `pre-merge-commit` 里再改配置只能影响**下一次**提交，无法修正当次提交
（Git 2.51 实测确认）。本工具不会再安装这两个钩子，也不会改动仓库里已有的同名钩子。

安装与卸载规则：

- 只识别带 `git-juggler:managed` 标记的钩子，不会误删用户自己的钩子；
- 安装时若已存在同名钩子，会备份为 `<hook>.git-juggler-backup`，由托管钩子链式调用；
- 安装前的仓库级 `user.name` / `user.email` 记录在 `git-juggler.original.*`，未命中规则时恢复；
- 卸载时删除托管钩子、恢复备份，并还原安装前的仓库级身份；
- 仓库存在多个 worktree 时自动启用 `extensions.worktreeConfig`，身份写入各自的 worktree 配置，互不覆盖。
- `core.hooksPath` 指向仓库外时拒绝安装：共享 hooks 目录会让多个仓库互相覆盖规则；
- `post-checkout` 只在切换分支时生效（文件级 `git checkout -- <file>` 不重复写身份）。

### 身份切换方式

每个项目可单独选择：

- **Git 钩子（默认）**：`post-checkout` 在切换分支时写入身份；`pre-push` 负责推送守卫。
- **原生 includeIf（需要 Git 2.36+）**：在仓库 local 配置末尾写入托管块，用
  `includeIf "onbranch:<branch>"` 指向 `~/.git-juggler/include/<repo-id>/` 下的身份片段；
  不再安装 `post-checkout`，推送守卫仍使用 `pre-push`。
  - 未匹配规则的分支和分离 HEAD 回退到兜底身份或安装前的原有 local 身份（都没有则回退全局）；
  - 托管块以 `# >>> git-juggler:includeIf (managed) >>>` 起止，切换回钩子模式或卸载时自动移除；
  - 片段包含兜底身份或原有 local 身份（`default.gitconfig`，优先项目兜底身份）和各分支规则（`rule-N.gitconfig`）。

#### 远端 URL 规则（仅原生 includeIf 模式）

- 项目可配置「远端 URL 规则」：把 Git 的 `hasconfig:remote.*.url:<pattern>` 写进 local includeIf 块；
- URL 匹配模式支持 Git glob（`*`、`?`、`**`），例如 `git@github.com:my-company/**`；
  弹窗里可从当前仓库的 remote URL 快捷填入；
- 优先级：分支规则 > 远端 URL 规则（多条同时匹配时靠后的覆盖靠前）> 兜底身份 > 原有 local / 全局身份；
- 匹配到的远端规则同样参与期望身份展示、推送预检和 `pre-push` 守卫；
- 切换回 Git 钩子模式后，远端规则保留但不生效。

### 界面

单窗口：左侧是项目列表（当前分支、身份、远端 host、状态灯），右侧是选中项目的详情
（状态卡片、分支规则、推送守卫）。身份管理是一个弹窗，设置是另一个弹窗。
项目列表支持按路径搜索，并可在「添加顺序 / 名称」之间切换；设置里有「立即同步所有项目」；
设置里可切换语言（跟随系统 / 简体中文 / English），切换即时生效；非中英系统回退英文；
Git 钩子在终端里的输出统一英文；
状态卡片的「预检推送」不实际 push 就能列出会被守卫拦下的提交（默认同名远端，可切换目标分支；
弹窗显示实际比较基线如 `origin/main`，修复命令支持一键复制；结果基于本地远端跟踪引用，建议先 `git fetch`）；
设置里支持配置导出 / 导入（导入前确认并自动备份）以及打开配置目录、日志；
诊断弹窗可一键复制诊断信息；
身份行会显示配置来源（全局 / 仓库 local / worktree），可展开查看各层级；
仓库级身份如果不是 Git Juggler 写入的，会提示可能被覆盖；
窗口重新获得焦点时会自动刷新；在前台时通过 WatchService 监听 `.git/HEAD`、`config`、`config.worktree` 和 `hooks` 自动更新（不可用时退化为 60 秒轮询，可在设置关闭）；详情页的“更新于 x 分钟前”每 30 秒刷新，后台刷新失败只写日志；
项目支持修改路径，删除规则和卸载钩子都有确认；
诊断弹窗会显示 hooks 目录、Git 版本、配置文件和日志路径。

状态灯：

| 颜色 | 含义 |
|---|---|
| 绿 | 钩子齐全、当前分支有规则、实际身份一致 |
| 灰 | 当前分支没有规则，会回退到全局身份 |
| 黄 | 钩子未安装或版本过旧，或规则引用的身份已删除 / 已禁用 |
| 红 | 实际身份和规则不一致（以邮箱为准），或路径不存在 |

应用**不需要常驻**：运行时完全依赖仓库里的钩子，app 只负责配置、状态展示和一键修复。
启动时会按设置里的「启动时自动同步」重新安装钩子并应用身份。

保存配置、装/卸钩子、刷新状态等操作失败时会在界面用 Snackbar 提示，并写入
`~/.git-juggler/logs/app.log`（超过 1MB 自动轮转为 `app.log.1`）。

### 应用图标

唯一源文件是 `desktopApp/icons/app_icon_source.svg`，由脚本渲染并生成各平台图标：

```powershell
python tools/generate_icons.py
```

脚本先把 SVG 光栅化为 `app_icon_source.png`（自动使用 cairosvg、rsvg-convert、Inkscape
或无头 Chrome/Edge 之一），再输出：`app_icon.ico`（Windows）、`app_icon.icns`（macOS）、
`app_icon.png`（Linux），以及 `desktopApp/src/main/resources/app_icon.png`（窗口/任务栏图标）。
也可以传入其他源文件：`python tools/generate_icons.py path/to/icon.svg`。

### 已知限制

- `git config user.name/user.email` 同时决定 author 与 committer，因此**同一提交里作者与提交人始终是同一个人**；
- `git rebase` / `git cherry-pick` / `git merge` 不切换身份，它们沿用当前分支已经应用的身份
  （`rebase` 会保留原 author、更新 committer，这是 Git 自身的语义）；
- 身份不依赖提交钩子，`git commit --no-verify` 不会影响身份切换；
- 推送守卫只在走原生 git 的 push 时生效；如果某个 IDE 用自己的 Git 实现推送，可能不触发钩子；
- 修改历史后推送旧提交可能被守卫拦下，按提示 `--amend` / `rebase` 修复，或确认后用 `--no-verify`；
- 分离 HEAD（`git checkout <commit>`）时无法确定分支，钩子会跳过身份切换；
- 手动执行 `git config --local user.name` 会覆盖托管身份，直到下次切换分支或重新应用规则；
- Windows 的标题栏仍由系统绘制，暗色模式下可能保持浅色。

---

Learn more
about [Kotlin Multiplatform](https://www.jetbrains.com.cn/en-us/help/kotlin-multiplatform-dev/get-started.html)…