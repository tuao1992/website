package com.weldrite.app.ui.components

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass

/** Content never stretches wider than this on tablets and in landscape. */
val ContentMaxWidth = 1100.dp

enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

@Composable
fun widthClass(): WidthClass {
    val sizeClass = currentWindowAdaptiveInfo().windowSizeClass
    return when {
        sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) -> WidthClass.EXPANDED
        sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> WidthClass.MEDIUM
        else -> WidthClass.COMPACT
    }
}

/** Picks a column count for the current window width. */
@Composable
fun columns(compact: Int, medium: Int, expanded: Int): Int = when (widthClass()) {
    WidthClass.COMPACT -> compact
    WidthClass.MEDIUM -> medium
    WidthClass.EXPANDED -> expanded
}
