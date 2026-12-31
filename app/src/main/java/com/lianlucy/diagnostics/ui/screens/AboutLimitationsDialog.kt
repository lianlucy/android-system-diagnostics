package com.lianlucy.diagnostics.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.ui.components.DataQualityBadge

@Composable
fun AboutLimitationsDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Data Provenance & API Limits")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DataQuality.entries.forEach { quality ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DataQualityBadge(quality = quality)
                        Text(
                            text = quality.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Android restricts /proc/stat (CPU %), CPU die temperature, and some firmware counters for non-root apps. Rather than guessing, this tool labels restricted items as Unavailable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it")
            }
        },
    )
}
