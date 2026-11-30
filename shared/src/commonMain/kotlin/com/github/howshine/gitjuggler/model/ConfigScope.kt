package com.github.howshine.gitjuggler.model

/**
 * Git 配置层级，按优先级从低到高。
 *
 * 同一个键在多个层级都存在时，优先级高的覆盖低的。
 */
enum class ConfigScope {
    SYSTEM,
    GLOBAL,
    LOCAL,
    WORKTREE,
    COMMAND,
    UNKNOWN,
}
