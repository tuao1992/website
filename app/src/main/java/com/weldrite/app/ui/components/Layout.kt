package com.weldrite.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass

/** Content never stretches wider than this on tablets and in landscape. */
val ContentMaxWidth = 1100.dp

enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

@Composable
fun widthClass(): WidthClass {
    val sizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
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

/**
 * A simple grid for content inside a scrolling column: rows of [columns] equal-width cells.
 * (FlowRow with weights wraps children that fill their width, so it can't make even grids.)
 */
@Composable
fun <T> GridRows(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    spacing: Dp = 12.dp,
    cell: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    val perRow = columns.coerceAtLeast(1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        items.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { item -> cell(item, Modifier.weight(1f)) }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
