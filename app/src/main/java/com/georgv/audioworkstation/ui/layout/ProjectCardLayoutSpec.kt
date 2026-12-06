package com.georgv.audioworkstation.ui.layout

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.georgv.audioworkstation.ui.theme.Dimens

/**
 * How many collapsed Library/Community cards should fill one measured list viewport.
 * Row height is derived from that target (plus item spacing), then clamped.
 */
const val TargetCollapsedProjectCards = 8

/**
 * Collapsed list-card height from the LazyColumn viewport so roughly
 * [targetVisibleCards] full rows fit, accounting for [itemSpacing], then clamped to
 * [minHeight]..[maxHeight] so small phones stay readable and large tablets do not grow
 * absurdly tall rows.
 */
fun collapsedProjectCardHeight(
    listViewportHeight: Dp,
    itemSpacing: Dp = Dimens.Gap,
    targetVisibleCards: Int = TargetCollapsedProjectCards,
    minHeight: Dp = Dimens.ProjectCardCollapsedMinHeight,
    maxHeight: Dp = Dimens.ProjectCardCollapsedMaxHeight,
): Dp {
    require(targetVisibleCards > 0) { "targetVisibleCards must be positive" }
    require(minHeight <= maxHeight) { "minHeight must be <= maxHeight" }
    if (listViewportHeight <= 0.dp) {
        return minHeight
    }
    val raw = (listViewportHeight - itemSpacing * (targetVisibleCards - 1)) / targetVisibleCards
    return raw.coerceIn(minHeight, maxHeight)
}
