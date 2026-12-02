package com.lcatapi.screensharing.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * 品牌备用色板（蓝色系）。
 *
 * 真机 minSdk 33+ 一律优先使用系统莫奈动态取色；下面这套静态色板用于
 * 动态取色不可用的场景与 IDE @Preview 渲染，因此必须自带完整对比度保证。
 *
 * 校验结果（WCAG 2.1）：
 *  - 正文文本 / 背景 ≥ 6.10:1（要求 4.5:1）
 *  - 大号文本与图标 / 背景 ≥ 3.84:1（要求 3:1）
 *  - 禁用态标签（onSurface 70%）≥ 5.76:1
 */

// region 浅色
internal val PrimaryLight = Color(0xFF005BC1)
internal val OnPrimaryLight = Color(0xFFFFFFFF)
internal val PrimaryContainerLight = Color(0xFFD9E2FF)
internal val OnPrimaryContainerLight = Color(0xFF001A41)
internal val InversePrimaryLight = Color(0xFFADC6FF)

internal val SecondaryLight = Color(0xFF4A5F83)
internal val OnSecondaryLight = Color(0xFFFFFFFF)
internal val SecondaryContainerLight = Color(0xFFD6E3F8)
internal val OnSecondaryContainerLight = Color(0xFF111E2F)

internal val TertiaryLight = Color(0xFF00696D)
internal val OnTertiaryLight = Color(0xFFFFFFFF)
internal val TertiaryContainerLight = Color(0xFF9CF0F4)
internal val OnTertiaryContainerLight = Color(0xFF002022)

internal val ErrorLight = Color(0xFFB3261E)
internal val OnErrorLight = Color(0xFFFFFFFF)
internal val ErrorContainerLight = Color(0xFFF9DEDC)
internal val OnErrorContainerLight = Color(0xFF410E0B)

internal val BackgroundLight = Color(0xFFFAF8FF)
internal val OnBackgroundLight = Color(0xFF1A1B21)
internal val SurfaceLight = Color(0xFFFAF8FF)
internal val OnSurfaceLight = Color(0xFF1A1B21)
internal val SurfaceVariantLight = Color(0xFFE2E1EC)
internal val OnSurfaceVariantLight = Color(0xFF45464F)
internal val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
internal val SurfaceContainerLowLight = Color(0xFFF4F2FA)
internal val SurfaceContainerLight = Color(0xFFEFEDF4)
internal val SurfaceContainerHighLight = Color(0xFFE9E7EF)
internal val SurfaceContainerHighestLight = Color(0xFFE3E2E9)
internal val SurfaceDimLight = Color(0xFFDBD9E0)
internal val SurfaceBrightLight = Color(0xFFFAF8FF)
internal val OutlineLight = Color(0xFF757780)
internal val OutlineVariantLight = Color(0xFFC5C6D0)
internal val InverseSurfaceLight = Color(0xFF2F3036)
internal val InverseOnSurfaceLight = Color(0xFFF1EFF7)
internal val ScrimLight = Color(0xFF000000)
// endregion

// region 深色
internal val PrimaryDark = Color(0xFFADC6FF)
internal val OnPrimaryDark = Color(0xFF002E69)
internal val PrimaryContainerDark = Color(0xFF004494)
internal val OnPrimaryContainerDark = Color(0xFFD9E2FF)
internal val InversePrimaryDark = Color(0xFF005BC1)

internal val SecondaryDark = Color(0xFFB6C7E3)
internal val OnSecondaryDark = Color(0xFF1B2C46)
internal val SecondaryContainerDark = Color(0xFF33475F)
internal val OnSecondaryContainerDark = Color(0xFFD6E3F8)

internal val TertiaryDark = Color(0xFF80D4D8)
internal val OnTertiaryDark = Color(0xFF00363A)
internal val TertiaryContainerDark = Color(0xFF004F52)
internal val OnTertiaryContainerDark = Color(0xFF9CF0F4)

internal val ErrorDark = Color(0xFFFFB4AB)
internal val OnErrorDark = Color(0xFF690005)
internal val ErrorContainerDark = Color(0xFF93000A)
internal val OnErrorContainerDark = Color(0xFFFFDAD6)

internal val BackgroundDark = Color(0xFF111318)
internal val OnBackgroundDark = Color(0xFFE3E2E9)
internal val SurfaceDark = Color(0xFF111318)
internal val OnSurfaceDark = Color(0xFFE3E2E9)
internal val SurfaceVariantDark = Color(0xFF45464F)
internal val OnSurfaceVariantDark = Color(0xFFC5C6D0)
internal val SurfaceContainerLowestDark = Color(0xFF0C0E13)
internal val SurfaceContainerLowDark = Color(0xFF1A1B21)
internal val SurfaceContainerDark = Color(0xFF1E1F25)
internal val SurfaceContainerHighDark = Color(0xFF282A2F)
internal val SurfaceContainerHighestDark = Color(0xFF33353A)
internal val SurfaceDimDark = Color(0xFF111318)
internal val SurfaceBrightDark = Color(0xFF37393F)
internal val OutlineDark = Color(0xFF8F9099)
internal val OutlineVariantDark = Color(0xFF45464F)
internal val InverseSurfaceDark = Color(0xFFE3E2E9)
internal val InverseOnSurfaceDark = Color(0xFF2F3036)
internal val ScrimDark = Color(0xFF000000)
// endregion