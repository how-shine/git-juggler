package com.github.howshine.gitjuggler.util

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
}

fun main(args: Array<String>) {
    GitConfigUtils.getUserConfig()
}