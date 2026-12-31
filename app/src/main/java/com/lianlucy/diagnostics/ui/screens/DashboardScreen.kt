package com.lianlucy.diagnostics.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lianlucy.diagnostics.core.formatting.DiagnosticFormatters
import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.core.model.DiagnosticCategory
import com.lianlucy.diagnostics.core.model.DiagnosticSnapshot
import com.lianlucy.diagnostics.core.model.SummaryHighlights
import com.lianlucy.diagnostics.data.repository.DiagnosticsResult
import com.lianlucy.diagnostics.ui.components.DataQualityBadge
import com.lianlucy.diagnostics.ui.components.DiagnosticCard
import com.lianlucy.diagnostics.ui.components.GaugeBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onSelectCategory: (DiagnosticCategory?) -> Unit,
    onRefreshNow: () -> Unit,
    onToggleAutoRefresh: () -> Unit,
    onOpenPermissions: () -> Unit,
) {
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }

    if (showAboutDialog) {
        AboutLimitationsDialog(onDismiss = { showAboutDialog = false })
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Column {
                        Text(
                            text = "System Diagnostics",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        val subtitle = when (val res = uiState.result) {
                            is DiagnosticsResult.Ready ->
                                "Updated ${DiagnosticFormatters.formatTimestamp(res.snapshot.collectedAtMillis)} • No root"
                            is DiagnosticsResult.Loading -> "Collecting public API metrics..."
                            is DiagnosticsResult.Error -> "Collection error"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleAutoRefresh) {
                        Icon(
                            imageVector = if (uiState.autoRefreshEnabled) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (uiState.autoRefreshEnabled) {
                                "Pause auto-refresh"
                            } else {
                                "Resume auto-refresh"
                            },
                        )
                    }
                    IconButton(onClick = onRefreshNow) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh now",
                        )
                    }
                    IconButton(onClick = onOpenPermissions) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = "Permissions and privacy",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        when (val result = uiState.result) {
            is DiagnosticsResult.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Inspecting device subsystems...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            is DiagnosticsResult.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = result.message,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onRefreshNow) {
                            Text("Retry")
                        }
                    }
                }
            }

            is DiagnosticsResult.Ready -> {
                val snapshot = result.snapshot
                val visibleSections = if (uiState.selectedCategory == null) {
                    snapshot.sections
                } else {
                    snapshot.sections.filter { it.category == uiState.selectedCategory }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (result.isRefreshing) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 28.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item(key = "provenance_banner") {
                            DataProvenanceBanner(
                                snapshot = snapshot,
                                onInfoClick = { showAboutDialog = true },
                            )
                        }

                        item(key = "highlights") {
                            HighlightsGrid(
                                highlights = snapshot.highlights,
                                onCategoryClick = { category ->
                                    onSelectCategory(
                                        if (uiState.selectedCategory == category) null else category,
                                    )
                                },
                            )
                        }

                        item(key = "filter_chips") {
                            CategoryFilterRow(
                                selectedCategory = uiState.selectedCategory,
                                onSelectCategory = onSelectCategory,
                            )
                        }

                        items(
                            items = visibleSections,
                            key = { it.category.name },
                        ) { section ->
                            DiagnosticCard(section = section)
                        }

                        item(key = "footer_tip") {
                            Text(
                                text = "Tip: Tap any metric row to inspect its Android API source. " +
                                    when {
                                        uiState.isPollingActive -> "Auto-refresh every 3s is active."
                                        uiState.autoRefreshEnabled -> "Auto-refresh resumes in foreground."
                                        else -> "Auto-refresh is paused."
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DataProvenanceBanner(
    snapshot: DiagnosticSnapshot,
    onInfoClick: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInfoClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Data Provenance Summary",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "About data provenance",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DataQualityBadge(
                    quality = DataQuality.MEASURED,
                    labelOverride = "${snapshot.totalMeasured} Measured",
                )
                DataQualityBadge(
                    quality = DataQuality.ESTIMATED,
                    labelOverride = "${snapshot.totalEstimated} Estimated",
                )
                DataQualityBadge(
                    quality = DataQuality.UNAVAILABLE,
                    labelOverride = "${snapshot.totalUnavailable} Unavailable",
                )
            }
        }
    }
}

@Composable
private fun HighlightsGrid(
    highlights: SummaryHighlights,
    onCategoryClick: (DiagnosticCategory) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HighlightTile(
                title = "RAM Used",
                value = highlights.ramSummaryValue,
                icon = Icons.Rounded.Memory,
                quality = highlights.ramQuality,
                fraction = highlights.ramUsedFraction,
                onClick = { onCategoryClick(DiagnosticCategory.RAM) },
                modifier = Modifier.weight(1f),
            )
            HighlightTile(
                title = "Storage Used",
                value = highlights.storageSummaryValue,
                icon = Icons.Rounded.Storage,
                quality = highlights.storageQuality,
                fraction = highlights.storageUsedFraction,
                onClick = { onCategoryClick(DiagnosticCategory.STORAGE) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HighlightTile(
                title = "Battery",
                value = highlights.batterySummaryValue,
                icon = Icons.Rounded.BatteryChargingFull,
                quality = highlights.batteryQuality,
                fraction = highlights.batteryLevelFraction,
                onClick = { onCategoryClick(DiagnosticCategory.BATTERY) },
                modifier = Modifier.weight(1f),
            )
            HighlightTile(
                title = "Network",
                value = highlights.networkStatusValue,
                icon = Icons.Rounded.NetworkCheck,
                quality = highlights.networkQuality,
                fraction = null,
                subtitle = highlights.networkDetailValue,
                onClick = { onCategoryClick(DiagnosticCategory.NETWORK) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HighlightTile(
    title: String,
    value: String,
    icon: ImageVector,
    quality: DataQuality,
    fraction: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    ElevatedCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DataQualityBadge(quality = quality)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            if (fraction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                GaugeBar(fraction = fraction, height = 6.dp)
            } else if (subtitle != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterRow(
    selectedCategory: DiagnosticCategory?,
    onSelectCategory: (DiagnosticCategory?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedCategory == null,
            onClick = { onSelectCategory(null) },
            label = { Text("All") },
        )
        DiagnosticCategory.entries.forEach { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onSelectCategory(category) },
                label = { Text(category.displayName) },
            )
        }
    }
}
