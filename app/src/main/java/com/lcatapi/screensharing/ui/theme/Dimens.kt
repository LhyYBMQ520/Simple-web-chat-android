package com.lcatapi.screensharing.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 间距体系：8dp 基准，页面边距 16dp。
 * 只用 4 / 8 / 16 / 24 / 32 五档，避免出现 12、20 这类不成体系的值。
 */
object Spacing {
    /** 4dp：图标与文字的最小内联间隙。 */
    val xs: Dp = 4.dp

    /** 8dp：同级元素之间的紧凑间距。 */
    val sm: Dp = 8.dp

    /** 16dp：页面左右边距、区块与卡片的内部内边距。 */
    val md: Dp = 16.dp

    /** 24dp：大区块之间的呼吸间距、宽屏两栏之间的间隔。 */
    val lg: Dp = 24.dp

    /** 32dp：空态等场景的大留白。 */
    val xl: Dp = 32.dp
}

/** 圆角体系，与 M3 Shapes 对齐。 */
object Radius {
    val chip: Dp = 8.dp
    val card: Dp = 12.dp
    val panel: Dp = 16.dp
    val large: Dp = 20.dp
    val pill: Dp = 28.dp
}

/** 组件尺寸。 */
object Sizes {
    /** 最小点击区域。 */
    val minTouchTarget: Dp = 48.dp

    /** 主按钮最小高度，保证 48dp 点击区域。 */
    val buttonMinHeight: Dp = 48.dp

    val iconInline: Dp = 20.dp
    val iconLarge: Dp = 32.dp
    val progressIndicator: Dp = 24.dp
    val progressStroke: Dp = 2.dp
    val statusIndicator: Dp = 10.dp
    val border: Dp = 1.dp
    val divider: Dp = 1.dp

    /** 预览区高度下限，避免极矮视口下预览被压成一条线。 */
    val previewMinHeight: Dp = 200.dp

    /** 预览区高度绝对上限，避免超大屏上画面铺满整屏。 */
    val previewMaxHeight: Dp = 480.dp
}

/**
 * 透明度 token。M3 默认禁用态文字为 38% 透明，深色/浅色下均不足 4.5:1，
 * 这里统一提到 [disabledLabel]，实测对比度 ≥5.76:1。
 */
object Alpha {
    const val disabledLabel: Float = 0.70f
    const val disabledContainer: Float = 0.10f
}

/** 布局断点与约定。 */
object Layout {
    /** 达到该宽度改用左右两栏（横屏 / 平板）。 */
    val wideBreakpoint: Dp = 600.dp

    /** 超宽屏下内容最大宽度，避免卡片被拉得过长。 */
    val contentMaxWidth: Dp = 960.dp

    /** 字体缩放超过该比例时，按钮组改为纵向堆叠，避免文字被裁切。 */
    const val stackedActionFontScale: Float = 1.5f

    /** 小于该宽度时按钮组也改为纵向堆叠。 */
    val narrowActionWidth: Dp = 320.dp

    /** 空态的宽高比（尚未有画面时使用横向比例，避免竖屏浪费半屏）。 */
    const val placeholderAspectRatio: Float = 16f / 9f

    /** 预览区高度最多占可视高度的比例，防止竖屏捕获（如 9:19.5）把预览拉成一整屏。 */
    const val previewMaxViewportFraction: Float = 0.62f
}

/** 动效时长，克制使用：只做状态反馈与页面转场。 */
object Motion {
    /** 150ms：按压 / 颜色切换等即时反馈。 */
    const val Feedback: Int = 150

    /** 200ms：内容出现与尺寸变化。 */
    const val Standard: Int = 200

    /** 250ms：页面级转场。 */
    const val Emphasized: Int = 250
}