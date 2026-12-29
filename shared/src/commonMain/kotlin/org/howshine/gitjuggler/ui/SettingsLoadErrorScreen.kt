package org.howshine.gitjuggler.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.howshine.gitjuggler.i18n.Strings
import org.howshine.gitjuggler.util.AppLog

@Composable
internal fun SettingsLoadErrorScreen(
    loadError: String,
    strings: Strings,
    onRetry: () -> Unit,
    onReset: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Text(strings.app.loadFailedTitle, style = MaterialTheme.typography.headlineSmall)
            Text(strings.loadFailedBody(loadError), style = MaterialTheme.typography.bodyMedium)
            Text(
                strings.logPath(AppLog.path()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                strings.app.resetHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(modifier = Modifier.padding(top = 12.dp)) {
                Button(onClick = onRetry) {
                    Text(strings.common.retry)
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = onReset) {
                    Text(strings.app.resetButton)
                }
            }
        }
    }
}
