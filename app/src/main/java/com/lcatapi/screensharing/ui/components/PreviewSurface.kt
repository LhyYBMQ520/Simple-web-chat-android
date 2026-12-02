package com.lcatapi.screensharing.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.lcatapi.screensharing.R
import com.lcatapi.screensharing.ui.theme.Layout
import com.lcatapi.screensharing.ui.theme.Motion
import com.lcatapi.screensharing.ui.theme.Sizes
import com.lcatapi.screensharing.ui.theme.Spacing

/**
 * 预览容器，三种状态共用同一外壳：
 *  - 已有画面：[frame] 非空，按画面比例显示完整画面；
 *  - 等待画面：共享已开启但尚未拿到首帧，显示进度条；
 *  - 空态：共享未开启，显示占位图标与提示。
 *
 * 尺寸策略：预览框始终是「与画面同比例、且能放进 可用宽度 × [maxHeight] 的最大矩形」，
 * 因此在可用宽度内水平居中。竖屏捕获（如 1080×2400）时高度被 [maxHeight] 封顶，
 * 宽度按比例收窄，不会把预览拉成一整屏高，也不会出现大片灰边；
 * 横屏捕获则自然铺满宽度。没有画面时使用 16:9 占位比例，
 * 尺寸变化用 200ms 的 animateContentSize 平滑过渡。
 */
@Composable
fun PreviewSurface(
    isRunning: Boolean,
    frame: ImageBitmap?,
    emptyLabel: String,
    loadingLabel: String,
    maxHeight: Dp,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val aspectRatio = frame?.let { it.width.toFloat() / it.height.toFloat() }
            ?: Layout.placeholderAspectRatio
        val fullWidthHeight = maxWidth / aspectRatio
        val previewHeight = fullWidthHeight.coerceAtMost(maxHeight)
        val previewWidth = previewHeight * aspectRatio

        Surface(
            modifier = Modifier
                .animateContentSize(animationSpec = tween(Motion.Standard))
                .width(previewWidth)
                .height(previewHeight),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            border = BorderStroke(Sizes.border, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    frame != null -> Image(
                        bitmap = frame,
                        contentDescription = "屏幕共享预览",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )

                    isRunning -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        modifier = Modifier.padding(Spacing.md)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(Sizes.progressIndicator),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = Sizes.progressStroke
                        )
                        Text(
                            text = loadingLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }

                    else -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        modifier = Modifier.padding(Spacing.md)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sharing_screen),
                            contentDescription = null,
                            modifier = Modifier.size(Sizes.iconLarge),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = emptyLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}