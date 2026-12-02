package com.sipun.sonora.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class SonoraWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

enum class SonoraHeightClass {
    SHORT,
    NORMAL,
}

@Immutable
data class SonoraWindowLayout(
    val widthDp: Dp,
    val heightDp: Dp,
    val widthClass: SonoraWidthClass,
    val heightClass: SonoraHeightClass,
    val isLandscape: Boolean,
) {
    val isNarrowCompact: Boolean
        get() = widthDp < 360.dp

    val useNavRail: Boolean
        get() = widthClass != SonoraWidthClass.COMPACT

    val useTwoPane: Boolean
        get() = widthDp >= 700.dp || (isLandscape && widthDp >= 560.dp)

    val useExpandedTwoPane: Boolean
        get() = widthClass == SonoraWidthClass.EXPANDED

    val isShortHeight: Boolean
        get() = heightClass == SonoraHeightClass.SHORT

    val listGridMinColumnWidth: Dp
        get() = if (widthClass == SonoraWidthClass.EXPANDED) 340.dp else 300.dp

    val cardGridMinColumnWidth: Dp
        get() = when (widthClass) {
            SonoraWidthClass.COMPACT -> 150.dp
            SonoraWidthClass.MEDIUM -> 164.dp
            SonoraWidthClass.EXPANDED -> 180.dp
        }
}

fun classifyWindowLayout(widthDp: Dp, heightDp: Dp): SonoraWindowLayout {
    val widthClass = when {
        widthDp >= 840.dp -> SonoraWidthClass.EXPANDED
        widthDp >= 600.dp -> SonoraWidthClass.MEDIUM
        else -> SonoraWidthClass.COMPACT
    }
    val heightClass = if (heightDp < 520.dp) {
        SonoraHeightClass.SHORT
    } else {
        SonoraHeightClass.NORMAL
    }
    val isLandscape = widthDp > heightDp * 1.15f
    return SonoraWindowLayout(
        widthDp = widthDp,
        heightDp = heightDp,
        widthClass = widthClass,
        heightClass = heightClass,
        isLandscape = isLandscape,
    )
}
