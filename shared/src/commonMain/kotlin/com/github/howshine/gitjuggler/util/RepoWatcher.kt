package com.github.howshine.gitjuggler.util

import kotlinx.coroutines.flow.Flow

/**
 * 监听这些仓库的分支/身份配置/钩子变化。
 *
 * 监听的是 gitdir 下的 `HEAD`、`config`、`config.worktree` 与 `hooks` 目录，
 * 不包括工作区文件和 refs；变更合并后发出 [Unit]。
 *
 * 只在窗口位于前台时收集；取消收集会关闭底层资源。
 * 不支持 WatchService 的文件系统上退化为 60 秒轮询。
 */
expect fun watchRepositories(repoPaths: List<String>): Flow<Unit>
