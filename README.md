# Git Juggler

中文 | [English](README.en.md)

Git Juggler 是一个跨平台桌面工具，用来管理 Git 仓库的提交身份与推送守卫：按分支自动切换 `user.name` / `user.email`，在 `git push` 前检查本次推送的提交身份，避免把工作身份提交推到个人仓库或反之。

### 截图

> 截图占位，后续补充到 `docs/screenshots/` 后在下方展示：

| 文件 | 内容 |
|---|---|
| `docs/screenshots/main-window.png` | 主窗口：仓库列表与仓库详情 |
| `docs/screenshots/rule-dialog.png` | 分支规则配置弹窗 |
| `docs/screenshots/settings.png` | 设置弹窗 |

<!--
![主窗口](docs/screenshots/main-window.png)
![分支规则配置](docs/screenshots/rule-dialog.png)
![设置](docs/screenshots/settings.png)
-->

### 下载与安装

从 [GitHub Releases](https://github.com/how-shine/git-juggler/releases/latest) 下载对应平台的安装包：

- Windows：`Git Juggler-<版本>.msi`
- macOS：`Git Juggler-<版本>.dmg`（仅 Apple Silicon / arm64）
- Linux：`git-juggler_<版本>_amd64.deb`

当前版本**暂不提供 Windows 代码签名和 macOS 公证**，macOS 不提供 Intel Mac 构建。

#### 未签名安装包提示

请只从 GitHub Releases 下载安装包。

- **Windows**：若 SmartScreen 提示未知发布者，点击「更多信息」→「仍要运行」。如果 MSI 被拦截，可右键 MSI → 属性 → 勾选「解除锁定」后再打开。
- **macOS**：将应用拖入 Applications 后，如果提示无法验证开发者或「已损坏」，在终端执行：
  ```bash
  xattr -dr com.apple.quarantine "/Applications/Git Juggler.app"
  ```
  或首次打开时右键应用选择「打开」。
- **Linux**：使用 `sudo apt install ./git-juggler_<版本>_amd64.deb` 或 `dpkg` 安装 `.deb`。

### 快速开始

1. 点击左侧 `+` 添加一个 Git 仓库；也可以直接输入仓库子目录，应用会自动定位到仓库根目录。
2. 点击左下角「身份」创建提交身份（显示名、`user.name`、`user.email`）。
3. 在仓库详情的「分支规则」中添加规则，把分支绑定到某个身份；可选设置「仓库默认身份」作为未列出分支的默认值。
4. 在「推送守卫」选择阻止 / 仅警告 / 关闭；需要时设置「Git 推送用户名」。
5. 用状态卡片的「预检推送」确认会被拦下的提交；状态正常后，应用不需要常驻，Git 钩子会在仓库里继续工作。

### 提交身份与推送守卫

每个仓库可以为不同分支绑定不同的提交身份，并为仓库选择推送守卫模式。

| 机制 | 触发时机 | 行为 |
|---|---|---|
| 身份应用 | 切换分支（`post-checkout`） | 写入该分支绑定的 `user.name` / `user.email` |
| 身份应用 | 安装钩子 / 修改规则 / 修改身份 / 启动同步 | 立即对当前分支写入 |
| 推送守卫 | `git push`（`pre-push`） | 检查本次要推的提交，身份不符则中止推送 |

守卫的判定规则：

- 只检查**本次要推的提交**，规则按目标分支取（`git push origin HEAD:master` 用 `master` 的规则）；
- **仓库默认身份**：当前仓库未匹配任何分支规则的分支使用它，并同样接受推送守卫检查；未设置时使用仓库原有 local 或全局身份；
- 作者或提交者里只要出现「你的身份」（任一已配置身份的邮箱）且和期望不一致，就判定不符；
- 同事、上游合并进来的提交（邮箱不认识）直接跳过，避免误伤；
- **邮箱为准**；姓名不一致只在提示里标出，不阻止；
- 模式：**阻止**（默认）/ 仅警告 / 关闭；
- `git push --no-verify` 可以绕过；推 tag、删分支不检查；
- 钩子自身出错时放行并警告，避免工具 bug 把所有推送卡死。

为什么没有 `pre-commit`：git 在进程启动时就会读取 `user.name` / `user.email`，
在 `pre-commit` / `pre-merge-commit` 里再改配置只能影响**下一次**提交，无法修正当次提交
（Git 2.51 实测确认）。本工具不再安装这两个钩子，也不会改动仓库里已有的同名钩子。

### 身份切换方式

统一使用 Git 钩子：

- `post-checkout` 在切换分支时把对应规则的身份写入仓库（或 worktree）级配置；
- `pre-push` 负责推送守卫；
- 未匹配规则的分支使用仓库默认身份；未设置时使用仓库原有 local 或全局身份；
- 分支规则或仓库默认身份引用的身份被删除/禁用时不会静默回退：切分支不改写当前仓库身份并输出警告；推送守卫在阻止模式下阻止推送，仅警告模式下警告放行；
- 分离 HEAD 时不匹配分支规则、不应用仓库默认身份，也不自动切换身份；
- 安装、修改规则或身份后会立即对当前分支应用身份。

安装与卸载规则：

- 只识别带 `git-juggler:managed` 标记的钩子，不会误删用户自己的钩子；
- 安装时若已存在同名钩子，会备份为 `<hook>.git-juggler-backup`，由托管钩子链式调用；
- 安装前的仓库级 `user.name` / `user.email` 记录在 `git-juggler.original.*`，未命中规则时恢复；
- 卸载时删除托管钩子、恢复备份，并还原安装前的仓库级身份；
- 仓库存在多个 worktree 时自动启用 `extensions.worktreeConfig`，身份写入各自的 worktree 配置，互不覆盖；
- `core.hooksPath` 指向仓库外时拒绝安装：共享 hooks 目录会让多个仓库互相覆盖规则；
- `post-checkout` 只在切换分支时生效（文件级 `git checkout -- <file>` 不重复写身份）。

### Git 推送用户名

每个仓库可以单独设置用于 HTTP(S) 推送认证的用户名，和提交身份（`user.name` / `user.email`）是两件不同的事。

配置位置：仓库详情 → 「Git 推送用户名」→ 设置。

- 协议支持 `HTTPS` / `HTTP`，默认跟随当前分支远端协议
- 主机默认跟随当前分支远端 host，可手动修改，例如 `github.com`、`gitlab.com`、`git.example.com`、`10.10.0.85`
- 实际写入仓库本地配置：
  ```text
  credential.https://github.com.username
  credential.https://gitlab.com.username
  credential.http://10.10.0.85.username
  ```
- `git config` 格式为 `credential.<协议>://<主机>.username`
- 仅影响 HTTPS/HTTP 推送时凭据管理器选择账号，不修改全局配置，也不影响 SSH 推送或提交身份
- 打开设置时会自动读取该协议和主机下已有的推送用户名；也可以一键填入当前提交用户名（包含空格的姓名不会作为建议显示）
- 清除、切换协议/主机或卸载仓库时会恢复仓库原值

> 是否实际生效取决于 credential helper（如 GCM）是否支持该协议。HTTP 认证可能以明文传输，仅建议在可信内网使用。

### 界面

单窗口：左侧是仓库列表（当前分支、身份、远端 host、状态灯），右侧是选中仓库的详情
（状态卡片、分支规则、推送守卫、Git 推送用户名）。身份管理是一个弹窗，设置是另一个弹窗。

- 仓库列表支持按路径 / 分支 / 身份搜索；右键仓库项可修改路径、打开目录、卸载钩子、移除仓库
- 状态卡片显示：
  - 期望身份及来源（分支规则 / 仓库默认身份）
  - 实际身份及是否一致（一致 / 姓名不一致 / 邮箱不一致）
  - 生效配置（全局 / 仓库 local / worktree）、托管状态、配置文件路径和自动更新说明
  - 远端名、协议和主机，例如 `stzx · http://10.10.0.85`
  - 钩子状态
- 状态卡片的「预检推送」不实际 push 就能列出会被守卫拦下的提交（默认同名远端，可切换目标分支；弹窗显示实际比较基线如 `origin/main`，修复命令支持一键复制；结果基于本地远端跟踪引用，建议先 `git fetch`）
- 状态卡片可打开诊断信息弹窗，预览后一键复制（包含 hooks 目录、Git 版本、配置文件和日志路径，以及完整身份层级）
- 身份管理支持查看每个身份被哪些仓库、分支规则或仓库默认身份使用；删除/禁用身份时确认框也会列出具体影响范围
- 添加仓库时使用内置目录选择器，支持路径输入、上一级、主目录 / 磁盘快捷入口、单击选中 / 双击进入、方向键选择 / Enter 进入 / Backspace 返回上级 / 空格确认、显示隐藏文件夹，并标记检测到的 Git 仓库；输入仓库子目录时会自动定位到最近的 Git 仓库根目录并提示确认
- 设置里可切换语言（跟随系统 / 简体中文 / English），保存后立即生效；非中英系统回退英文
- 设置里支持立即同步所有仓库、打开配置目录和日志（可直接手动备份 `settings.json`）
- 窗口大小、位置和最大化状态在关闭时保存到 `settings.json`，下次启动自动恢复；如果保存的位置不在任何可用屏幕内，会回退到主屏幕居中
- 仓库级身份如果不是 Git Juggler 写入的，会提示可能被覆盖
- 窗口重新获得焦点时会自动刷新，也可手动刷新
- 仓库支持修改路径，删除规则和卸载钩子都有确认；规则弹窗支持随时新建身份
- Git 钩子在终端里的输出统一英文

状态灯：

| 颜色 | 含义 |
|---|---|
| 绿 | 钩子齐全、当前分支有规则、实际身份一致 |
| 灰 | 当前分支没有规则（使用仓库原有 local 或全局身份），或处于分离 HEAD（不自动切换身份） |
| 黄 | 钩子未安装或版本过旧，或规则 / 仓库默认身份引用的身份已删除或已禁用 |
| 红 | 实际身份和规则不一致（以邮箱为准），或路径不存在 |

应用**不需要常驻**：运行时完全依赖仓库里的钩子，app 只负责配置、状态展示和一键修复。
启动时会自动重新安装钩子并同步身份与推送用户名。

保存配置、装/卸钩子、刷新状态等操作失败时会在界面用 Snackbar 提示，并写入
`~/.git-juggler/logs/app.log`（超过 1MB 自动轮转为 `app.log.1`）。

### 常见问题

**为什么来源显示「仓库 local · Git Juggler 托管」？**

Git Juggler 在切换分支时把选中的身份写入当前仓库的 `.git/config`，因此最终生效的是仓库 local 配置；「托管」表示该值是 Git Juggler 写入的，界面还会显示对应配置文件路径。

**为什么没有规则的项目钩子显示「未启用」？**

仓库没有分支规则和仓库默认身份时，应用会卸载托管钩子，避免无意义地改写仓库配置；添加规则或默认身份后会自动安装并同步。

**为什么 `git commit` 没有被阻止？**

Git Juggler 只安装 `post-checkout` 和 `pre-push` 两个钩子，提交阶段不在钩子中改写身份；身份在切分支/同步时写入，推送时由守卫做最后检查。失效的规则/默认身份在切分支时会警告，在阻止模式下推送会被拦下。

**推送被守卫拦下怎么办？**

查看「预检推送」列出的提交和期望身份：确认身份后可用 `git commit --amend --reset-author` 或 rebase 修复历史；确认无误也可以用 `git push --no-verify` 绕过。

**失效的分支规则 / 仓库默认身份怎么修？**

到仓库详情的「分支规则」编辑对应规则或重新选择有效的仓库默认身份；失效期间钩子不会静默使用其他身份，界面会保持黄色提示。

**远端为什么显示 `10.10.0.85` 而不是 `github.com`？**

远端按当前分支选择：`branch.<当前分支>.remote` → 与当前分支同名的远端 → `branch.<当前分支>.pushRemote` → `remote.pushDefault` → `origin` → 第一个远端。远端名和协议会在状态卡片中一起显示，例如 `stzx · http://10.10.0.85`。

**如何完全卸载 Git Juggler 的影响？**

在仓库菜单执行「移除仓库」或「卸载钩子」，应用会删除托管钩子、恢复备份、还原安装前的仓库级身份，并恢复托管的推送用户名配置；`settings.json` 和日志保存在 `~/.git-juggler/`。

### 已知限制

- `git config user.name/user.email` 同时决定 author 与 committer，因此**同一提交里作者与提交人始终是同一个人**；
- `git rebase` / `git cherry-pick` / `git merge` 不切换身份，它们沿用当前分支已经应用的身份（`rebase` 会保留原 author、更新 committer，这是 Git 自身的语义）；
- 身份切换依赖 `post-checkout`，与提交钩子无关；`git commit --no-verify` 不影响已应用的身份，但 `git push --no-verify` 会绕过推送守卫；
- 推送守卫只在走原生 git 的 push 时生效；如果某个 IDE 用自己的 Git 实现推送，可能不触发钩子；
- 修改历史后推送旧提交可能被守卫拦下，按提示 `--amend` / `rebase` 修复，或确认后用 `--no-verify`；
- 分离 HEAD（`git checkout <commit>`）时没有分支，钩子跳过身份切换，不应用默认身份；
- 手动执行 `git config --local user.name` 会覆盖托管身份，直到下次切换分支或重新应用规则，界面会显示姓名/邮箱不一致；
- Windows 的标题栏仍由系统绘制，暗色模式下可能保持浅色。

### 开发与发布

构建、测试、打包、Release workflow 和应用图标生成见 [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md)。

### 许可证

[MIT](LICENSE)
