package com.lianlucy.diagnostics.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.core.model.DiagnosticCategory
import com.lianlucy.diagnostics.core.model.DiagnosticSection

fun DiagnosticCategory.icon(): ImageVector = when (this) {
    DiagnosticCategory.CPU -> Icons.Rounded.DeveloperBoard
    DiagnosticCategory.RAM -> Icons.Rounded.Memory
    DiagnosticCategory.BATTERY -> Icons.Rounded.BatteryChargingFull
    DiagnosticCategory.STORAGE -> Icons.Rounded.Storage
    DiagnosticCategory.NETWORK -> Icons.Rounded.NetworkCheck
    DiagnosticCategory.DEVICE -> Icons.Rounded.PhoneAndroid
}

@Composable
fun DiagnosticCard(
    section: DiagnosticSection,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = section.category.icon(),
                        contentDescription = section.title,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = section.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (section.measuredCount > 0) {
                    DataQualityBadge(
                        quality = DataQuality.MEASURED,
                        labelOverride = "${section.measuredCount} Measured",
                    )
                }
                if (section.estimatedCount > 0) {
                    DataQualityBadge(
                        quality = DataQuality.ESTIMATED,
                        labelOverride = "${section.estimatedCount} Est.",
                    )
                }
                if (section.unavailableCount > 0) {
                    DataQualityBadge(
                        quality = DataQuality.UNAVAILABLE,
                        labelOverride = "${section.unavailableCount} N/A",
                    )
                }
            }

            val usageFraction = section.primaryUsageFraction
            if (usageFraction != null && section.primaryUsageLabel != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = section.primaryUsageLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    section.primaryUsageQuality?.let { q ->
                        DataQualityBadge(quality = q)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val barColor = when {
                    section.category == DiagnosticCategory.BATTERY && usageFraction < 0.2f ->
                        MaterialTheme.colorScheme.error
                    section.category == DiagnosticCategory.BATTERY ->
                        MaterialTheme.colorScheme.secondary
                    usageFraction >= 0.85f ->
                        MaterialTheme.colorScheme.error
                    usageFraction >= 0.7f ->
                        MaterialTheme.colorScheme.tertiary
                    else ->
                        MaterialTheme.colorScheme.primary
                }
                GaugeBar(fraction = usageFraction, fillColor = barColor)
            }

            if (section.disclaimer != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = section.disclaimer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            section.metrics.forEachIndexed { index, metric ->
                MetricRow(
                    metric = metric,
                    showDivider = index < section.metrics.lastIndex,
                )
            }
        }
    }
}
