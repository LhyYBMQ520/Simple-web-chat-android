package com.lcatapi.screensharing.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import com.lcatapi.screensharing.ui.theme.Alpha
import com.lcatapi.screensharing.ui.theme.Layout
import com.lcatapi.screensharing.ui.theme.Sizes
import com.lcatapi.screensharing.ui.theme.Spacing

/**
 * 主操作按钮组：主按钮（填充）+ 次按钮（描边）。
 *
 * - 高度 ≥48dp，满足最小点击区域；
 * - 字体放大 ≥1.5x 或可用宽度 <320dp 时自动改为纵向堆叠，避免标签被裁切；
 * - 禁用态用 70% 不透明度的标签色 + 弱描边，仍然可读（对比度 ≥5.76:1），
 *   而不是 M3 默认的 38%（几乎看不清）。
 */
@Composable
fun SharingActions(
    startLabel: String,
    startEnabled: Boolean,
    onStart: () -> Unit,
    stopLabel: String,
    stopEnabled: Boolean,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        val stacked = fontScale >= Layout.stackedActionFontScale || maxWidth < Layout.narrowActionWidth

        if (stacked) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                StartButton(startLabel, startEnabled, onStart, Modifier.fillMaxWidth())
                StopButton(stopLabel, stopEnabled, onStop, Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StartButton(startLabel, startEnabled, onStart, Modifier.weight(1f))
                StopButton(stopLabel, stopEnabled, onStop, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StartButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = Sizes.buttonMinHeight),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = Alpha.disabledContainer),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = Alpha.disabledLabel)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StopButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = Sizes.buttonMinHeight),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = Alpha.disabledLabel)
        ),
        border = BorderStroke(
            width = Sizes.border,
            color = if (enabled) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center
        )
    }
}