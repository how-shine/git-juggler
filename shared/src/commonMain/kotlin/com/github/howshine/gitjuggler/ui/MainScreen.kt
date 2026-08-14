package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils

/**
 * 主界面屏幕 — Material 3 版本
 *
 * 布局：永久侧边导航（Navigation Drawer）+ 主内容区域
 */
@Composable
fun MainScreen() {
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val reloadSettings = settingsContext.reloadSettings   // 取出 reload 回调

    var selectedItem by remember { mutableStateOf(NavigationItem.Dashboard) }

    Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // ---------- 永久侧边导航（M3 风格） ----------
        PermanentNavigationDrawer(
            drawerContent = {
                NavigationDrawerContent(
                    selectedItem = selectedItem,
                    onItemClick = { selectedItem = it }
                )
            }
        ) {
            // ⭐ 在导航栏和内容之间插入一条分割线
            VerticalDivider(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            // ---------- 主内容区域 ----------
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                when (selectedItem) {
                    NavigationItem.Dashboard -> DashboardContent(settings, reloadSettings) // 传入 reload
                    NavigationItem.Identities -> IdentitiesPlaceholder()
                    NavigationItem.RemoteAccounts -> RemoteAccountsPlaceholder()
                    NavigationItem.Rules -> RulesPlaceholder()
                    NavigationItem.Settings -> SettingsPlaceholder()
                }
            }
        }
    }
}

/**
 * 永久导航抽屉的内容
 */
@Composable
fun NavigationDrawerContent(
    selectedItem: NavigationItem,
    onItemClick: (NavigationItem) -> Unit
) {
    Surface(
        modifier = Modifier
            .width(240.dp)
            .fillMaxHeight(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .width(240.dp)
                .fillMaxHeight()
                .padding(vertical = 16.dp)
        ) {
            // 顶部品牌标识
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            ) {
                Text(
                    text = "Git Juggler",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp),
                thickness = DividerDefaults.Thickness,
                color = DividerDefaults.color
            )

            // 导航项列表
            NavigationItem.entries.forEach { item ->
                NavigationDrawerItem(
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label
                        )
                    },
                    label = { Text(text = item.label) },
                    selected = (item == selectedItem),
                    onClick = { onItemClick(item) },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // 底部版本信息
            Text(
                text = "v2.0 · 配置管理",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

// ---------- 内容页面 ----------

/**
 * 仪表盘页面
 */
@Composable
fun DashboardContent(settings: Settings, reloadSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "📊 配置概览",
                style = MaterialTheme.typography.headlineMedium
            )
            IconButton(onClick = reloadSettings) {
                Icon(Icons.Default.Refresh, contentDescription = "重新加载配置")
            }
        }
        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("✅ 已加载身份: ${settings.identities.size} 个")
                Text("🔑 远程账户: ${settings.remoteAccounts.size} 个")
                Text("⚙️ 分支规则: ${settings.branchRules.size} 条")
                Text("📁 配置路径: ${DotGitJugglerDirectoryUtils.getSettingsPath()}")
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Text(
                text = "💡 提示: 点击左侧导航栏管理具体配置",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

// ---------- 占位页面 ----------

@Composable
fun IdentitiesPlaceholder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("👤 身份管理页面 (Phase 2)", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun RemoteAccountsPlaceholder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("🔒 远程账户管理页面 (Phase 2)", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun RulesPlaceholder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("📐 规则引擎页面 (Phase 2)", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun SettingsPlaceholder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("⚙️ 偏好设置页面 (Phase 2)", style = MaterialTheme.typography.headlineSmall)
    }
}

// ---------- 导航枚举 ----------

enum class NavigationItem(val label: String, val icon: ImageVector) {
    Dashboard("概览", Icons.Default.Home),
    Identities("提交身份", Icons.Default.Person),
    RemoteAccounts("远程账户", Icons.Default.Lock),
    Rules("规则引擎", Icons.AutoMirrored.Filled.Rule),
    Settings("偏好设置", Icons.Default.Settings)
}