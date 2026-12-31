package com.lianlucy.diagnostics.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lianlucy.diagnostics.core.model.DataQuality
import com.lianlucy.diagnostics.ui.theme.EstimatedContainerDark
import com.lianlucy.diagnostics.ui.theme.EstimatedContainerLight
import com.lianlucy.diagnostics.ui.theme.EstimatedContentDark
import com.lianlucy.diagnostics.ui.theme.EstimatedContentLight
import com.lianlucy.diagnostics.ui.theme.MeasuredContainerDark
import com.lianlucy.diagnostics.ui.theme.MeasuredContainerLight
import com.lianlucy.diagnostics.ui.theme.MeasuredContentDark
import com.lianlucy.diagnostics.ui.theme.MeasuredContentLight
import com.lianlucy.diagnostics.ui.theme.UnavailableContainerDark
import com.lianlucy.diagnostics.ui.theme.UnavailableContainerLight
import com.lianlucy.diagnostics.ui.theme.UnavailableContentDark
import com.lianlucy.diagnostics.ui.theme.UnavailableContentLight

data class QualityVisualStyle(
    val container: Color,
    val content: Color,
    val icon: ImageVector,
)

@Composable
fun qualityVisualStyle(quality: DataQuality): QualityVisualStyle {
    val isDark = isSystemInDarkTheme()
    return when (quality) {
        DataQuality.MEASURED -> QualityVisualStyle(
            container = if (isDark) MeasuredContainerDark else MeasuredContainerLight,
            content = if (isDark) MeasuredContentDark else MeasuredContentLight,
            icon = Icons.Rounded.Verified,
        )
        DataQuality.ESTIMATED -> QualityVisualStyle(
            container = if (isDark) EstimatedContainerDark else EstimatedContainerLight,
            content = if (isDark) EstimatedContentDark else EstimatedContentLight,
            icon = Icons.Rounded.Analytics,
        )
        DataQuality.UNAVAILABLE -> QualityVisualStyle(
            container = if (isDark) UnavailableContainerDark else UnavailableContainerLight,
            content = if (isDark) UnavailableContentDark else UnavailableContentLight,
            icon = Icons.Rounded.Block,
        )
    }
}

@Composable
fun DataQualityBadge(
    quality: DataQuality,
    modifier: Modifier = Modifier,
    labelOverride: String? = null,
) {
    val style = qualityVisualStyle(quality)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(style.container)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = style.icon,
            contentDescription = quality.label,
            tint = style.content,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = labelOverride ?: quality.label,
            style = MaterialTheme.typography.labelSmall,
            color = style.content,
            maxLines = 1,
        )
    }
}
