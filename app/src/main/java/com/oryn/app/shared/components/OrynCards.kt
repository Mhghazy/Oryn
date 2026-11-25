package com.oryn.app.shared.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.oryn.app.core.theme.OrynBrandColors
import com.oryn.app.core.theme.OrynTheme

/**
 * Primary surface card with Stitch-matched 24.dp corners, subtle warm outline, and soft elevation.
 */
@Composable
fun OrynCard(
    modifier: Modifier = Modifier,
    containerColor: Color = OrynBrandColors.PureWhite,
    borderColor: Color = OrynBrandColors.OutlineWarm,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = OrynTheme.elevation.card,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(OrynTheme.spacing.cardPadding),
            content = content
        )
    }
}

/**
 * Peach-tinted callout card for highlights, AI prompt reflections, and daily insights.
 */
@Composable
fun OrynPeachCalloutCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = OrynBrandColors.PeachBg.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, OrynBrandColors.OutlineStrong.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

/**
 * Trust and privacy assurance banner shown in auth, onboarding consent, and settings.
 */
@Composable
fun OrynPrivacyAssuranceCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Shield
) {
    OrynPeachCalloutCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = OrynBrandColors.ButtonBrown,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = OrynBrandColors.EspressoText
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = OrynBrandColors.MutedBrown,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
