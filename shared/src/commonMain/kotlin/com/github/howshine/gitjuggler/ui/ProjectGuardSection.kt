package com.github.howshine.gitjuggler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.howshine.gitjuggler.i18n.LocalStrings
import com.github.howshine.gitjuggler.model.GuardMode
import com.github.howshine.gitjuggler.model.ProjectBinding
import com.github.howshine.gitjuggler.model.hasIdentityConfig

@Composable
internal fun GuardSection(
    binding: ProjectBinding,
    onGuardModeChange: (GuardMode) -> Unit,
) {
    val strings = LocalStrings.current
    val enabled = binding.hasIdentityConfig()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                strings.detail.guardTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GuardMode.entries.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(enabled = enabled) { onGuardModeChange(mode) },
                    ) {
                        RadioButton(
                            selected = binding.guardMode == mode,
                            onClick = { onGuardModeChange(mode) },
                            enabled = enabled,
                        )
                        Text(strings.guardModeLabel(mode), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Text(
                strings.detail.guardDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!enabled) {
                Text(
                    strings.detail.guardNeedsRules,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
