package com.github.howshine.gitjuggler.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.eclipse.jgit.lib.StoredConfig
import org.eclipse.jgit.util.SystemReader


actual object GitConfigUtils {
    actual fun getUserConfig(): String {

        // 获取用户级配置
        val userConfig: StoredConfig = SystemReader.getInstance().getUserConfig()
        userConfig.load()


        println(userConfig.toText())
        println(userConfig.sections)
        println(userConfig.toString())

        return userConfig.toText()

//        // 读取配置
//        val editor = systemConfig.getString("core", null, "editor")
//        println("System core.editor: $editor")
//
//
//        // 修改配置并保存
//        systemConfig.setString("core", null, "editor", "vim")
//        systemConfig.save()
    }

    /**
     * 获取用户级（全局）配置
     */
    actual fun getGlobalConfig(): Map<String, String> {
        val config = SystemReader.getInstance().userConfig
        return configToMap(config)
    }

    /**
     * 获取系统级配置
     */
    actual fun getSystemConfig(): Map<String, String> {
        val config = SystemReader.getInstance().systemConfig
        return configToMap(config)
    }

    /**
     * 将 JGit 的 StoredConfig 转为 Map<String, String>
     * 只读取简单键值（不含多值）
     */
    private fun configToMap(config: StoredConfig): Map<String, String> {
        val map = mutableMapOf<String, String>()
        for (section in config.sections) {
            for (name in config.getNames(section)) {
                val key = if (section.isEmpty()) name else "$section.$name"
                val value = config.getString(section, null, name)
                if (value != null) {
                    map[key] = value
                }
            }
        }
        return map
    }

    /**
     * 获取预定义的关键配置项（常用于审计展示）
     * 返回顺序列表，便于展示
     */
    actual suspend fun getKeyConfigs(): List<Triple<String, String, String>> {
        return withContext(Dispatchers.IO) {
            val global = getGlobalConfig()
            // 定义我们关心的配置项列表
            val keys = listOf(
                "user.name",
                "user.email",
                "core.editor",
                "core.autocrlf",
                "core.safecrlf",
                "http.proxy",
                "https.proxy"
            )
            return@withContext keys.map { key ->
                val value = global[key] ?: "未设置"
                Triple(key, value, "全局级")
            }
        }

    }
}

fun main(args: Array<String>) {
    GitConfigUtils.getUserConfig()
}