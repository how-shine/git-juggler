package com.github.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

@Serializable
data class Preferences(
    val theme: String = "system",
    val enableHttpsCacheClean: Boolean = true
)
