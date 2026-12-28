package org.howshine.gitjuggler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.howshine.gitjuggler.i18n.DirectoryPickerStrings
import org.howshine.gitjuggler.i18n.LocalStrings
import org.howshine.gitjuggler.util.DirectoryBrowserProvider
import org.howshine.gitjuggler.util.DirectoryEntry
import org.howshine.gitjuggler.util.DirectoryError
import org.howshine.gitjuggler.util.DirectorySnapshot
import org.howshine.gitjuggler.util.SystemDirectoryBrowser

internal const val DIRECTORY_PATH_FIELD_TAG = "directoryPathField"
internal const val DIRECTORY_PICKER_TAG = "directoryPickerRoot"

@Composable
internal fun DirectoryPickerDialog(
    title: String,
    initialPath: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    browser: DirectoryBrowserProvider = SystemDirectoryBrowser,
) {
    val strings = LocalStrings.current
    val picker = strings.directoryPicker
    val initialDirectory =
        remember(initialPath, browser) {
            resolveInitialDirectory(browser, initialPath)
        }
    var currentPath by remember(initialPath, browser) { mutableStateOf(initialDirectory) }
    var addressText by remember(initialPath, browser) { mutableStateOf(initialDirectory.orEmpty()) }
    var inputError by remember { mutableStateOf<String?>(null) }
    var showHidden by remember { mutableStateOf(false) }
    var selectedEntry by remember(currentPath, showHidden) { mutableStateOf<DirectoryEntry?>(null) }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()

    val snapshot by produceState<DirectorySnapshot?>(null, currentPath, showHidden, browser) {
        val path = currentPath ?: return@produceState
        value = null
        value = withContext(Dispatchers.IO) { browser.read(path, showHidden) }
    }
    val loading = currentPath != null && snapshot?.path != currentPath
    LaunchedEffect(snapshot) {
        snapshot?.takeIf { it.error == null }?.let { loaded -> addressText = loaded.path }
    }
    LaunchedEffect(selectedEntry?.path, snapshot?.path) {
        val selectedPath = selectedEntry?.path ?: return@LaunchedEffect
        val entries = snapshot?.entries ?: return@LaunchedEffect
        val index = entries.indexOfFirst { it.path == selectedPath }
        if (index >= 0) listState.animateScrollToItem(index)
    }

    fun focusList() {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
            // 弹窗尚未完成布局时忽略焦点请求。
        }
    }

    fun navigateTo(path: String) {
        inputError = null
        addressText = path
        selectedEntry = null
        currentPath = path
        focusList()
    }

    fun submitAddress() {
        val input = addressText.trim()
        if (input.isEmpty()) {
            inputError = picker.emptyPath
            return
        }
        val resolved = browser.resolvePath(input, snapshot?.path ?: currentPath)
        if (resolved == null) {
            inputError = picker.invalidPath
            return
        }
        navigateTo(resolved)
    }

    fun moveSelection(step: Int) {
        val entries = snapshot?.takeIf { it.error == null }?.entries ?: return
        if (entries.isEmpty()) {
            selectedEntry = null
            return
        }
        val currentIndex = entries.indexOfFirst { it.path == selectedEntry?.path }
        val nextIndex =
            when {
                currentIndex < 0 -> if (step > 0) 0 else entries.lastIndex
                else -> (currentIndex + step).coerceIn(0, entries.lastIndex)
            }
        selectedEntry = entries[nextIndex]
    }

    val quickLocations =
        remember(browser, picker.home) {
            buildList {
                browser.homePath()?.let { add(picker.home to it) }
                browser.rootPaths().forEach { add(it to it) }
            }
        }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.width(660.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier =
                    Modifier
                        .padding(20.dp)
                        .testTag(DIRECTORY_PICKER_TAG)
                        .focusRequester(focusRequester)
                        .focusable()
                        .onKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) {
                                false
                            } else {
                                when (event.key) {
                                    Key.DirectionDown -> {
                                        moveSelection(1)
                                        true
                                    }

                                    Key.DirectionUp -> {
                                        moveSelection(-1)
                                        true
                                    }

                                    Key.Enter -> {
                                        val selected = selectedEntry
                                        if (selected != null) {
                                            navigateTo(selected.path)
                                            true
                                        } else {
                                            val current =
                                                snapshot?.takeIf { it.error == null && it.isGitRepo }
                                            if (current != null) {
                                                onSelect(current.path)
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                    }

                                    Key.Spacebar -> {
                                        val selected = selectedEntry
                                        val loaded = snapshot?.takeIf { it.error == null }
                                        val path = selected?.path ?: loaded?.path
                                        val isRepo =
                                            if (selected != null) {
                                                selected.isGitRepo
                                            } else {
                                                loaded?.isGitRepo == true
                                            }
                                        if (path != null && isRepo) onSelect(path)
                                        true
                                    }

                                    Key.Backspace -> {
                                        val parent = snapshot?.parentPath
                                        if (parent != null) {
                                            navigateTo(parent)
                                            true
                                        } else {
                                            false
                                        }
                                    }

                                    else -> {
                                        false
                                    }
                                }
                            }
                        },
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LaunchedEffect(Unit) {
                    focusList()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        FolderOpenIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            snapshot?.parentPath?.let { parent -> navigateTo(parent) }
                        },
                        enabled = !loading && snapshot?.parentPath != null,
                    ) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = picker.up)
                    }
                    OutlinedTextField(
                        value = addressText,
                        onValueChange = {
                            addressText = it
                            inputError = null
                        },
                        label = { Text(picker.pathLabel) },
                        singleLine = true,
                        isError = inputError != null,
                        modifier =
                            Modifier
                                .weight(1f)
                                .testTag(DIRECTORY_PATH_FIELD_TAG)
                                .onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown && event.key == Key.Enter) {
                                        submitAddress()
                                        true
                                    } else {
                                        false
                                    }
                                },
                    )
                    FilledTonalButton(onClick = { submitAddress() }) {
                        Text(picker.go)
                    }
                }

                inputError?.let { message ->
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickLocations.forEach { (label, path) ->
                            AssistChip(
                                onClick = { navigateTo(path) },
                                label = { Text(label) },
                            )
                        }
                    }
                    FilterChip(
                        selected = showHidden,
                        onClick = { showHidden = !showHidden },
                        label = { Text(picker.showHidden) },
                    )
                }

                Surface(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    val loaded = snapshot
                    when {
                        loading || (loaded == null && currentPath != null) -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                            }
                        }

                        loaded?.error != null -> {
                            DirectoryMessage(
                                icon = ErrorIcon,
                                message = directoryErrorMessage(loaded.error, picker),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        loaded == null || loaded.entries.isEmpty() -> {
                            DirectoryMessage(
                                icon = FolderOpenIcon,
                                message = picker.emptyFolder,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 4.dp),
                            ) {
                                items(loaded.entries, key = { it.path }) { entry ->
                                    FolderRow(
                                        entry = entry,
                                        selected = selectedEntry?.path == entry.path,
                                        gitRepoLabel = picker.gitRepo,
                                        onClick = {
                                            selectedEntry =
                                                if (selectedEntry?.path == entry.path) null else entry
                                            focusList()
                                        },
                                        onDoubleClick = { navigateTo(entry.path) },
                                    )
                                }
                            }
                        }
                    }
                }

                val loaded = snapshot
                val targetIsRepo =
                    when {
                        selectedEntry != null -> selectedEntry?.isGitRepo == true
                        else -> loaded?.error == null && loaded?.isGitRepo == true
                    }
                val hintText =
                    when {
                        loading || loaded == null || loaded.error != null -> {
                            picker.hint
                        }

                        selectedEntry != null -> {
                            if (selectedEntry?.isGitRepo == true) picker.selectedRepo else picker.selectedNotRepo
                        }

                        loaded.isGitRepo -> {
                            picker.isRepoHint
                        }

                        else -> {
                            picker.notRepoHint
                        }
                    }
                val hintColor =
                    when {
                        selectedEntry != null && selectedEntry?.isGitRepo != true -> {
                            MaterialTheme.colorScheme.error
                        }

                        !loading && loaded?.error == null && (selectedEntry?.isGitRepo == true || loaded?.isGitRepo == true) -> {
                            MaterialTheme.colorScheme.primary
                        }

                        else -> {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        hintText,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = hintColor,
                    )
                    Spacer(Modifier.width(12.dp))
                    TextButton(onClick = onDismiss) { Text(strings.common.cancel) }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = {
                            val path = selectedEntry?.path ?: loaded?.takeIf { it.error == null }?.path
                            if (path != null) onSelect(path)
                        },
                        enabled = !loading && loaded?.error == null && targetIsRepo,
                    ) {
                        Text(picker.chooseCurrent)
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryMessage(
    icon: ImageVector,
    message: String,
    color: Color,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = color)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderRow(
    entry: DirectoryEntry,
    selected: Boolean,
    gitRepoLabel: String,
    onClick: () -> Unit,
    onDoubleClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val shape = RoundedCornerShape(8.dp)
    val background =
        when {
            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            hovered -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            else -> Color.Transparent
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 1.dp)
                .background(background, shape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onDoubleClick = onDoubleClick,
                ).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            FolderOpenIcon,
            contentDescription = null,
            tint =
                if (selected || entry.isGitRepo) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            entry.name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (entry.isGitRepo) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (entry.isGitRepo) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(
                    gitRepoLabel,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

private fun directoryErrorMessage(
    error: DirectoryError,
    picker: DirectoryPickerStrings,
): String =
    when (error) {
        DirectoryError.NOT_FOUND -> picker.notFound
        DirectoryError.NOT_DIRECTORY -> picker.notDirectory
        DirectoryError.UNREADABLE -> picker.unreadable
    }

private fun resolveInitialDirectory(
    browser: DirectoryBrowserProvider,
    initialPath: String?,
): String? {
    val resolved = initialPath?.takeIf { it.isNotBlank() }?.let { browser.resolvePath(it, null) }
    resolved?.let { path ->
        nearestExistingDirectory(browser, path)?.let { existing -> return existing }
    }
    val home = browser.homePath()
    if (home != null && browser.isDirectory(home)) return home
    return browser.rootPaths().firstOrNull { browser.isDirectory(it) } ?: home ?: browser.rootPaths().firstOrNull()
}

private fun nearestExistingDirectory(
    browser: DirectoryBrowserProvider,
    path: String,
): String? {
    var current = path
    repeat(64) {
        if (browser.isDirectory(current)) return current
        val parent = browser.parentPath(current) ?: return null
        if (parent == current) return null
        current = parent
    }
    return null
}
