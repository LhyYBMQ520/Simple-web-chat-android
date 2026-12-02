package com.lcatapi.screensharing.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.lcatapi.screensharing.ui.theme.Motion
import com.lcatapi.screensharing.ui.theme.Sizes
import com.lcatapi.screensharing.ui.theme.Spacing

/**
 * 状态条：用色调容器 + 状态圆点表达「共享中 / 未开启」，颜色过渡 200ms。
 *
 * 状态色只取自 colorScheme 的 tertiary（进行中）与中性 role（未开启），
 * 因此在莫奈取色下会自动跟随系统壁纸配色。
 */
@Composable
fun StatusBanner(
    active: Boolean,
    text: String,
    modifier: Modifier = Modifier
) {
    val targetContainer = if (active) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val targetContent = if (active) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val targetIndicator = if (active) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.outline
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(Motion.Standard),
        label = "statusContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = targetContent,
        animationSpec = tween(Motion.Standard),
        label = "statusContent"
    )
    val indicatorColor by animateColorAsState(
        targetValue = targetIndicator,
        animationSpec = tween(Motion.Standard),
        label = "statusIndicator"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(Sizes.statusIndicator)
                    .clip(CircleShape)
                    .background(indicatorColor)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}