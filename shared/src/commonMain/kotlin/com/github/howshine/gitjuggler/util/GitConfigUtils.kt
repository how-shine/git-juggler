package com.github.howshine.gitjuggler.util

expect object GitConfigUtils {
    fun getUserConfig(): String
    fun getGlobalConfig(): Map<String, String>
    fun getSystemConfig(): Map<String, String>
    suspend fun getKeyConfigs(): List<Triple<String, String, String>>
}