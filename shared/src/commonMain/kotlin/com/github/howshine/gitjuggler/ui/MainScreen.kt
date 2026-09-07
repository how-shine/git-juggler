package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 导航目标枚举
 * 
 * 定义应用中的所有可导航页面
 */
sealed class Screen {
    object ProjectList : Screen()  // 项目列表（首页）
    object Identities : Screen()   // 提交人管理
    object Settings : Screen()     // 偏好设置
}

@Composable
fun MainScreen() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.ProjectList) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 顶部栏
        TopAppBar(
            title = {
                if (currentScreen is Screen.ProjectList) {
                    Text("Git Juggler")
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // 返回按钮
                        IconButton(onClick = { currentScreen = Screen.ProjectList }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                        Spacer(modifier = Modifier.width(8.dp))

                        // 页面标题
                        when (currentScreen) {
                            is Screen.Identities -> Text("提交人管理")
                            is Screen.Settings -> Text("偏好设置")
                            else -> Text("")
                        }
                    }
                }
            },
            actions = {
                // 首页快捷入口
                if (currentScreen is Screen.ProjectList) {
                    IconButton(onClick = { currentScreen = Screen.Identities }) {
                        Icon(Icons.Default.Person, contentDescription = "提交人")
                    }
                    IconButton(onClick = { currentScreen = Screen.Settings }) {
                        Icon(Icons.Default.Settings, contentDescription = "设置")
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.primary
            )
        )

        // 内容区域
        when (currentScreen) {
            is Screen.ProjectList -> ProjectListScreen()
            is Screen.Identities -> IdentitiesScreen()
            is Screen.Settings -> SettingsScreen()
        }
    }
}
