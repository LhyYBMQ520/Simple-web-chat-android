package com.lcatapi.screensharing.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

/**
 * 形状体系：卡片 12dp、区块/预览 16dp、大容器 20dp、药丸 28dp。
 * 与 [Radius] 一一对应，组件里只允许引用 MaterialTheme.shapes 或 Radius token。
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.chip),
    small = RoundedCornerShape(Radius.card),
    medium = RoundedCornerShape(Radius.panel),
    large = RoundedCornerShape(Radius.large),
    extraLarge = RoundedCornerShape(Radius.pill)
)