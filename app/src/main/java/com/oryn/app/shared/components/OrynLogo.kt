package com.oryn.app.shared.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.oryn.app.core.theme.OrynBrandColors
import com.oryn.app.core.theme.OrynTheme

/**
 * Displays the glossy peach Oryn emblem mark, either framed in its rounded peach tile or bare.
 */
@Composable
fun OrynBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    framed: Boolean = true
) {
    val drawableRes = if (framed) R.drawable.oryn_app_icon else R.drawable.oryn_logo
    val shape = RoundedCornerShape((size.value * 0.26f).dp)
    if (framed) {
        Surface(
            modifier = modifier
                .size(size)
                .shadow(OrynTheme.elevation.card, shape, clip = false),
            shape = shape,
            color = OrynBrandColors.PeachBg
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = "Oryn brand emblem",
                modifier = Modifier
                    .clip(shape)
                    .padding(4.dp)
            )
        }
    } else {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "Oryn emblem",
            modifier = modifier.size(size)
        )
    }
}

/**
 * Editorial splash / auth header combining the Oryn emblem, serif wordmark, and subtitle.
 */
@Composable
fun OrynWordmarkHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (compact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OrynBrandMark(size = 36.dp, framed = true)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = OrynBrandColors.EspressoText
                )
            }
        } else {
            OrynBrandMark(size = 76.dp, framed = true)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.displayMedium,
                color = OrynBrandColors.EspressoText,
                textAlign = TextAlign.Center
            )
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .background(OrynBrandColors.PeachBg.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrynBrandColors.MutedBrown,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
