package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.RepoHealth
import com.github.howshine.gitjuggler.model.RepoStatus

@Composable
internal fun ProjectSidebar(
    bindings: List<ProjectBinding>,
    statuses: Map<String, RepoStatus>,
    selectedPath: String?,
    onSelect: (String) -> Unit,
    onAddProject: () -> Unit,
    onManageIdentities: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    var query by rememberSaveable { mutableStateOf("") }
    var sortByName by rememberSaveable { mutableStateOf(false) }
    val filtered =
        bindings
            .filter { query.isBlank() || it.repoPath.contains(query.trim(), ignoreCase = true) }
            .let { list -> if (sortByName) list.sortedBy { it.displayName().lowercase() } else list }

    Column(
        modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.sidebar.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onAddProject, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = strings.sidebar.addProject,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        HorizontalDivider()

        if (bindings.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.sidebar.searchPlaceholder) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { sortByName = !sortByName },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text(
                        if (sortByName) strings.common.sortName else strings.common.sortAdded,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        if (bindings.isEmpty()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    strings.sidebar.empty,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (filtered.isEmpty()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    strings.sidebar.noMatches,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(filtered, key = { it.repoPath }) { binding ->
                    SidebarItem(
                        binding = binding,
                        status = statuses[binding.repoPath],
                        selected = selectedPath != null && binding.repoPath == selectedPath,
                        onClick = { onSelect(binding.repoPath) },
                    )
                }
            }
        }

        HorizontalDivider()
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(onClick = onManageIdentities, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.common.identities)
            }
            TextButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.common.settings)
            }
        }
    }
}

@Composable
private fun SidebarItem(
    binding: ProjectBinding,
    status: RepoStatus?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val strings = LocalStrings.current
    val health = status?.health ?: RepoHealth.NO_RULE
    val name = binding.displayName()
    val branch = status?.currentBranch ?: "—"
    val identity = status?.expectedIdentity?.name ?: strings.sidebar.notConfigured
    val host = status?.remoteHost ?: strings.sidebar.noRemote

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        Color.Transparent
                    },
                ).clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .padding(top = 5.dp)
                .size(8.dp)
                .background(health.statusColor(), CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "$branch · $identity",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                host,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun ProjectBinding.displayName(): String = repoPath.substringAfterLast('/').substringAfterLast('\\').ifBlank { repoPath }
