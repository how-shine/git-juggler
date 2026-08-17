package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils
import com.github.howshine.gitjuggler.util.GitConfigUtils
import com.github.howshine.gitjuggler.util.LocalSettings

@Composable
fun MainScreen() {
    val settingsContext = LocalSettings.current
    val settings = settingsContext.settings
    val reloadSettings = settingsContext.reloadSettings

    var selectedItem by remember { mutableStateOf(NavigationItem.Dashboard) }

    // 使用 Row 手动布局，彻底避免 PermanentNavigationDrawer 的约束问题
    Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // ---------- 左侧导航栏 ----------
        NavigationDrawerContent(
            selectedItem = selectedItem,
            onItemClick = { selectedItem = it }
        )

        // ---------- 分割线（让视觉更像官方组件） ----------
        VerticalDivider(
            modifier = Modifier.fillMaxHeight(),
            color = MaterialTheme.colorScheme.outlineVariant,
            thickness = 1.dp
        )

        // ---------- 右侧内容区域 ----------
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            color = MaterialTheme.colorScheme.background
        ) {
            when (selectedItem) {
                NavigationItem.Dashboard -> DashboardContent(settings, reloadSettings)
                NavigationItem.Identities -> IdentitiesScreen()
                NavigationItem.RemoteAccounts -> RemoteAccountsScreen()
                NavigationItem.Rules -> RulesScreen()
                NavigationItem.Settings -> SettingsPlaceholder()
            }
        }
    }
}

/**
 * 左侧导航抽屉内容（独立组件）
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
                .fillMaxSize()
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

@Composable
fun DashboardContent(settings: Settings, reloadSettings: () -> Unit) {
    // 审计数据状态
    var auditItems by remember { mutableStateOf<List<Triple<String, String, String>>>(emptyList()) }
    var refreshTrigger by remember { mutableStateOf(0) }

    // 加载审计数据
    LaunchedEffect(refreshTrigger) {
        val items = GitConfigUtils.getKeyConfigs()
        auditItems = items
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ===== 标题栏 + 刷新按钮 =====
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "📊 配置概览",
                style = MaterialTheme.typography.headlineMedium
            )
            IconButton(onClick = {
                reloadSettings()          // 重新加载 settings.json
                refreshTrigger++          // 重新加载审计数据
            }) {
                Icon(Icons.Default.Refresh, contentDescription = "重新加载配置")
            }
        }
        HorizontalDivider()

        // ===== 统计卡片 =====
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
                Text("🔑 远程认证: ${settings.remoteAccounts.size} 个")
                Text("🔄 自动切换规则: ${settings.branchRules.size + settings.remoteMappings.size} 条")
                Text("📁 配置路径: ${DotGitJugglerDirectoryUtils.getSettingsPath()}")
            }
        }

        // ===== 配置审计面板 =====
        Text(
            text = "🔍 当前生效配置（只读）",
            style = MaterialTheme.typography.titleMedium
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 表头
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("配置项", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                    Text("最终生效值", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                    Text("来源层级", modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.labelMedium)
                }
                HorizontalDivider()

                // 动态行
                if (auditItems.isEmpty()) {
                    Text("暂无配置数据", style = MaterialTheme.typography.bodySmall)
                } else {
                    auditItems.forEach { (key, value, source) ->
                        AuditConfigRow(key, value, source)
                    }
                }
            }
        }

        // 提示文字
        Text(
            text = "💡 这些值来自 Git 原生配置（系统/全局/项目），仅作审计参考。如需修改，请使用左侧「提交人」「远程认证」「自动切换」功能。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AuditConfigRow(key: String, value: String, source: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(key, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Text(value, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Text(source, modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.bodySmall)
    }
}

// ---------- 占位页面 ----------

@Composable
fun IdentitiesPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Text("👤 提交人管理 (Phase 2)", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun RemoteAccountsPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Text("🔑 远程认证管理 (Phase 2)", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun RulesPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Text("🔄 自动切换规则 (Phase 2)", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun SettingsPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Text("⚙️ 偏好设置 (Phase 2)", style = MaterialTheme.typography.headlineSmall)
    }
}

// ---------- 导航枚举 ----------

enum class NavigationItem(val label: String, val icon: ImageVector) {
    Dashboard("概览", Icons.Default.Home),
    Identities("提交人", Icons.Default.Person),
    RemoteAccounts("远程认证", Icons.Default.Lock),
    Rules("自动切换", Icons.AutoMirrored.Filled.Rule),
    Settings("偏好设置", Icons.Default.Settings)
}