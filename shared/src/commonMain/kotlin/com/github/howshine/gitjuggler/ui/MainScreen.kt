package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.util.LocalSettings

sealed class Screen {
    object ProjectList : Screen()
    object Identities : Screen()
    object RemoteAccounts : Screen()
    object Rules : Screen()
    object Settings : Screen()
}

@Composable
fun MainScreen() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.ProjectList) }

    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部栏
        TopAppBar(
            title = {
                if (currentScreen is Screen.ProjectList) {
                    Text("Git Juggler")
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { currentScreen = Screen.ProjectList }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        when (currentScreen) {
                            is Screen.Identities -> Text("提交人管理")
                            is Screen.RemoteAccounts -> Text("远程认证管理")
                            is Screen.Rules -> Text("匹配规则")
                            is Screen.Settings -> Text("偏好设置")
                            else -> Text("")
                        }
                    }
                }
            },
            actions = {
                if (currentScreen is Screen.ProjectList) {
                    IconButton(onClick = { currentScreen = Screen.Identities }) {
                        Icon(Icons.Default.Person, contentDescription = "提交人")
                    }
                    IconButton(onClick = { currentScreen = Screen.RemoteAccounts }) {
                        Icon(Icons.Default.Lock, contentDescription = "远程认证")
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

        // 内容
        when (currentScreen) {
            is Screen.ProjectList -> ProjectListScreen()
            is Screen.Identities -> IdentitiesScreen()
            is Screen.RemoteAccounts -> RemoteAccountsScreen()
            is Screen.Rules -> RulesScreen()
            is Screen.Settings -> SettingsScreen()
            else -> ProjectListScreen()
        }
    }
}
