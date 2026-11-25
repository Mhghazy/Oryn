package com.oryn.app.shared.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.oryn.app.core.theme.OrynBrandColors

/**
 * Interactive pill chip for faith, branch, madhhab, interests, and lifestyle preferences.
 */
@Composable
fun OrynChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = if (selected) OrynBrandColors.ButtonBrown else OrynBrandColors.Ivory,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) OrynBrandColors.ButtonBrown else OrynBrandColors.OutlineWarm
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) OrynBrandColors.Ivory else OrynBrandColors.DeepOrange,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) OrynBrandColors.Ivory else OrynBrandColors.EspressoText
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrynFlowChipGroup(
    options: List<String>,
    selectedOptions: Set<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            OrynChoiceChip(
                label = option,
                selected = option in selectedOptions,
                onClick = { onToggle(option) }
            )
        }
    }
}

@Composable
fun OrynCompatibilityBadge(
    score: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = OrynBrandColors.PeachBg,
        border = BorderStroke(1.dp, OrynBrandColors.Amber.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Compatibility score",
                tint = OrynBrandColors.DeepOrange,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "$score% aligned",
                style = MaterialTheme.typography.labelSmall,
                color = OrynBrandColors.EspressoText
            )
        }
    }
}

@Composable
fun OrynVerifiedBadge(
    label: String = "Verified",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = OrynBrandColors.VerifiedSageSoft,
        border = BorderStroke(1.dp, OrynBrandColors.VerifiedSage.copy(alpha = 0.3f))
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = label,
                    tint = OrynBrandColors.VerifiedSage,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = OrynBrandColors.VerifiedSage
                )
            }
        }
    }
}

@Composable
fun OrynReasonPill(
    reason: String,
    modifier: Modifier = Modifier,
    containerColor: Color = OrynBrandColors.SoftLinen
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, OrynBrandColors.OutlineWarm)
    ) {
        Text(
            text = reason,
            style = MaterialTheme.typography.bodySmall,
            color = OrynBrandColors.EspressoText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
