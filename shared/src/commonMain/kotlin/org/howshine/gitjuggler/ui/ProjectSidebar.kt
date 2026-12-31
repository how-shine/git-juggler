package org.howshine.gitjuggler.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.model.ProjectBinding
import org.howshine.gitjuggler.model.RepoHealth
import org.howshine.gitjuggler.model.RepoStatus

@Composable
internal fun ProjectSidebar(
    bindings: List<ProjectBinding>,
    statuses: Map<String, RepoStatus>,
    selectedPath: String?,
    onSelect: (String) -> Unit,
    onAddProject: () -> Unit,
    onManageIdentities: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditProjectPath: (ProjectBinding) -> Unit = {},
    onOpenProjectFolder: (ProjectBinding) -> Unit = {},
    onUninstallProjectHooks: (ProjectBinding) -> Unit = {},
    onRemoveProject: (ProjectBinding) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    var query by rememberSaveable { mutableStateOf("") }
    val normalizedQuery = query.trim()
    val ambiguousNames =
        bindings
            .groupingBy { it.baseName() }
            .eachCount()
            .filterValues { it > 1 }
            .keys
    val filtered =
        bindings.filter { binding ->
            if (normalizedQuery.isEmpty()) {
                true
            } else {
                val status = statuses[binding.repoPath]
                val expected = status?.expectedIdentity
                binding.repoPath.contains(normalizedQuery, ignoreCase = true) ||
                    status?.currentBranch?.contains(normalizedQuery, ignoreCase = true) == true ||
                    expected?.name?.contains(normalizedQuery, ignoreCase = true) == true ||
                    expected?.userName?.contains(normalizedQuery, ignoreCase = true) == true ||
                    expected?.userEmail?.contains(normalizedQuery, ignoreCase = true) == true ||
                    status?.actualName?.contains(normalizedQuery, ignoreCase = true) == true ||
                    status?.actualEmail?.contains(normalizedQuery, ignoreCase = true) == true
            }
        }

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
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.sidebar.searchPlaceholder) },
                trailingIcon =
                    if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = strings.common.clear,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
            )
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
                        title = binding.sidebarTitle(binding.baseName() in ambiguousNames),
                        status = statuses[binding.repoPath],
                        selected = selectedPath != null && binding.repoPath == selectedPath,
                        onClick = { onSelect(binding.repoPath) },
                        onSelect = { onSelect(binding.repoPath) },
                        onEditProjectPath = onEditProjectPath,
                        onOpenProjectFolder = onOpenProjectFolder,
                        onUninstallProjectHooks = onUninstallProjectHooks,
                        onRemoveProject = onRemoveProject,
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
    title: String,
    status: RepoStatus?,
    selected: Boolean,
    onClick: () -> Unit,
    onSelect: () -> Unit,
    onEditProjectPath: (ProjectBinding) -> Unit,
    onOpenProjectFolder: (ProjectBinding) -> Unit,
    onUninstallProjectHooks: (ProjectBinding) -> Unit,
    onRemoveProject: (ProjectBinding) -> Unit,
) {
    val strings = LocalStrings.current
    var contextMenuOpen by remember(binding.repoPath) { mutableStateOf(false) }
    var contextMenuOffset by remember(binding.repoPath) { mutableStateOf(DpOffset.Zero) }
    val density = LocalDensity.current
    val health = status?.health ?: RepoHealth.NO_RULE
    val branch =
        status?.currentBranch
            ?: if (status?.valid == true) strings.detail.detachedHead else "—"
    val expected = status?.expectedIdentity
    val expectedName = expected?.name
    val identity =
        when {
            expectedName != null -> expectedName
            status?.ruleBroken == true -> strings.detail.stateIdentityMissing
            else -> strings.sidebar.notConfigured
        }
    val actualDetail =
        status
            ?.actualName
            ?.takeIf { it.isNotBlank() }
            ?.takeIf { expected == null || !status.nameMatches || !status.emailMatches }
    val remoteHost = status?.remoteHost
    val host =
        remoteHost?.let { value ->
            status.remoteName?.takeIf { it.isNotBlank() }?.let { name -> "$name · $value" } ?: value
        } ?: strings.sidebar.noRemote

    Box {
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
                    ).pointerInput(binding.repoPath) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                    event.changes.forEach { it.consume() }
                                    event.changes.firstOrNull()?.let { change ->
                                        contextMenuOffset =
                                            with(density) {
                                                DpOffset(change.position.x.toDp(), change.position.y.toDp())
                                            }
                                    }
                                    onSelect()
                                    contextMenuOpen = true
                                }
                            }
                        }
                    }.clickable(onClick = onClick)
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
                    title,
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
                val details =
                    if (actualDetail != null) {
                        "${strings.sidebar.actualIdentity}: $actualDetail · ${remoteHost ?: strings.sidebar.noRemote}"
                    } else {
                        host
                    }
                Text(
                    details,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        DropdownMenu(
            expanded = contextMenuOpen,
            onDismissRequest = { contextMenuOpen = false },
            offset = contextMenuOffset,
        ) {
            DropdownMenuItem(
                text = { Text(strings.detail.editPath) },
                leadingIcon = {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                onClick = {
                    contextMenuOpen = false
                    onEditProjectPath(binding)
                },
            )
            DropdownMenuItem(
                text = { Text(strings.detail.openFolder) },
                leadingIcon = {
                    Icon(FolderOpenIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                onClick = {
                    contextMenuOpen = false
                    onOpenProjectFolder(binding)
                },
            )
            DropdownMenuItem(
                text = { Text(strings.detail.uninstallHooks) },
                leadingIcon = {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                onClick = {
                    contextMenuOpen = false
                    onUninstallProjectHooks(binding)
                },
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Text(
                        strings.detail.removeProject,
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                },
                onClick = {
                    contextMenuOpen = false
                    onRemoveProject(binding)
                },
            )
        }
    }
}

internal fun ProjectBinding.baseName(): String =
    repoPath
        .trimEnd('/', '\\')
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .ifBlank { repoPath }

internal fun ProjectBinding.sidebarTitle(ambiguous: Boolean): String {
    val base = baseName()
    if (!ambiguous) return base
    val parent =
        repoPath
            .trimEnd('/', '\\')
            .substringBeforeLast('/', "")
            .substringBeforeLast('\\', "")
            .substringAfterLast('/')
            .substringAfterLast('\\')
    return if (parent.isBlank()) base else "$parent/$base"
}
