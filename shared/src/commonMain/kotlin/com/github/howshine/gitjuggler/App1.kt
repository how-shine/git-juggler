package com.github.howshine.gitjuggler

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.model.Settings
import com.github.howshine.gitjuggler.util.DotGitJugglerDirectoryUtils

@Composable
@Preview
fun App1() {
    MaterialTheme {
        val settings = DotGitJugglerDirectoryUtils.loadSettings()
        MainScreen(settings)


// Parameters for customization
        val drawerWidth = 240f
        val drawerTitle = "Permanent Drawer"
        val contentTitle = "Content Area"
        val numItems = 5

// State management
        var selectedItem by remember { mutableStateOf(0) }

// Create items and icons lists
        val items = listOf("Inbox", "Sent", "Drafts", "Favorites", "Trash").take(numItems)
//        val icons = listOf(
//            Icons.Default.Home,
//            Icons.Default.Email,
//            Icons.Default.Favorite,
//            Icons.Default.Face,
//            Icons.Default.Settings
//        ).take(numItems)

        PermanentNavigationDrawer(
            drawerContent = {
                PermanentDrawerSheet(Modifier.width(drawerWidth.dp)) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        drawerTitle,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(16.dp))
                    items.forEachIndexed { index, item ->
                        NavigationDrawerItem(
//                            icon = { Icon(icons[index], contentDescription = null) },
                            label = { Text(item) },
                            selected = index == selectedItem,
                            onClick = {
                                selectedItem = index
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                }
            },
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        // Add a fixed height constraint to prevent "Size out of range" error
                        .height(600.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
//                    Text(
//                        contentTitle,
//                        style = MaterialTheme.typography.headlineMedium,
//                        color = MaterialTheme.colorScheme.primary
//                    )
//                    Spacer(Modifier.height(20.dp))
//                    Text("Selected: ${items[selectedItem]}", color = MaterialTheme.colorScheme.primary)
//                    Text(GitConfigUtils.getUserConfig())

                }
            }
        )
    }
}

@Composable
fun MainScreen(settings: Settings) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Git Juggler 启动成功")
            Text("配置文件路径: ${DotGitJugglerDirectoryUtils.getSettingsPath()}")
            Text("已加载 ${settings.identities.size} 个身份")
        }
    }
}