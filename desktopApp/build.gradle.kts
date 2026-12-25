import org.jetbrains.compose.desktop.application.dsl.TargetFormat

val appVersion = providers.gradleProperty("appVersion").getOrElse("1.0.0")

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.coroutinesSwing)
}

compose.desktop {
    application {
        mainClass = "org.howshine.gitjuggler.MainKt"

        nativeDistributions {
            // 1. 指定要生成的安装包格式（必填）
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            // 2. 应用程序名称（显示在安装向导、开始菜单、快捷方式上）
            packageName = "Git Juggler"

            // 3. 应用程序版本号（Windows 下必须为 主版本.次版本.修订号 的数字格式）
            packageVersion = appVersion

            // 4. 应用程序描述
            description = "Git commit identity manager and push guard"

            // 5. 供应商/作者名称
            vendor = "How Shine"

            // 6. 许可证文件路径（可选）
            licenseFile.set(rootProject.file("LICENSE"))

            // Windows 专属配置
            windows {
                // 应用图标（必须是 .ico 格式）
                iconFile.set(project.file("icons/app_icon.ico"))

                // 是否创建桌面快捷方式
                shortcut = true

                // 是否创建开始菜单项
                menu = true

                // 是否为当前用户安装（false 则需管理员权限进行全局安装）
                perUserInstall = true

                // 是否显示控制台窗口（调试时设为 true 可查看日志）
                console = false

                // 允许用户在安装时选择安装目录
                dirChooser = true

                // 固定的升级标识，发布后不要修改，用于新版本覆盖升级旧版本
                upgradeUuid = "41621a21-1e5f-442e-83ab-6212d34e0ad3"
            }

            // macOS 专属配置
            macOS {
                // 应用图标（必须是 .icns 格式）
                iconFile.set(project.file("icons/app_icon.icns"))

                // 应用包标识符（遵循反向域名格式）
                bundleID = "org.howshine.gitjuggler"
            }

            // Linux 专属配置
            linux {
                // 应用图标（必须是 .png 格式）
                iconFile.set(project.file("icons/app_icon.png"))

                // Debian 包名（小写、稳定）
                packageName = "git-juggler"

                // 软件包维护者邮箱
                debMaintainer = "hello@howshine.org"
            }
        }
    }
}
