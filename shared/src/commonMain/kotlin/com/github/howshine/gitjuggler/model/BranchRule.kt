package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/**
 * 分支规则 (Branch Rule)
 *
 * 核心职责：当用户执行 `git commit` 时，根据当前所在的分支名，动态决定使用哪个 `Identity`。
 *
 * 🔧 底层生效机制（无需工具接管 `git commit`）：
 * 工具会在项目 `.git/hooks/pre-commit` 中生成脚本，该脚本读取当前分支名，
 * 匹配此规则，并导出 `GIT_AUTHOR_NAME` 和 `GIT_AUTHOR_EMAIL` 环境变量。
 * Git 原生命令会优先读取环境变量，从而覆盖项目本地配置。
 */
@Serializable
data class BranchRule(
    val id: String,
    /**
     * 限定的仓库路径（可选）
     * - 若为 null：表示该规则为全局规则，适用于所有仓库。
     * - 若指定具体路径（如 "D:/projects/company-core"）：仅对该仓库生效。
     *
     * 💡 设计意图：同一个开发者，在不同的项目中，对分支的命名习惯可能不同，
     * 允许按仓库隔离规则，避免误匹配。
     */
    val repoPath: String? = null,

    /**
     * 分支匹配模式（支持通配符）
     * - 精确匹配："main", "develop"
     * - 通配符："feature/ *", "hotfix/ *"
     * - 多选："main|release/ *"
     *
     * ⚠️ 优先级：规则按列表顺序从上到下匹配，命中第一个即停止。
     */
    val branchPattern: String,

    /**
     * 匹配后使用的提交身份 ID（引用 `Identity.id`）
     */
    val identityId: String
)