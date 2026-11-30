package com.github.howshine.gitjuggler.model

/** 某个配置层级里 user.name / user.email 的值。 */
data class IdentityLayer(
    val scope: ConfigScope,
    val name: String?,
    val email: String?,
    /** 配置来源，例如 `.git/config`；老版本 Git 回退时可能为空。 */
    val origin: String? = null,
)
