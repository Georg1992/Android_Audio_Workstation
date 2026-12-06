package com.georgv.audioworkstation.ui.theme

import androidx.compose.ui.unit.dp

object Dimens {
    val Gap = 10.dp

    val TileRadius = 10.dp
    val SmallRadius = 6.dp
    val MediumRadius = 8.dp

    val Stroke = 1.dp

    val TileInnerPadding = 12.dp
    val IconTileSize = 36.dp

    val AccentBarHeight = 8.dp
    val PanelPadding = 8.dp
    /** Horizontal inset of track cards from the project list; inner row padding compensates so timeline stays aligned with the scrubber. */
    val TrackCardOuterPaddingHorizontal = PanelPadding

    // top bar (content row below status bar)
    val TopBarHeight = 30.dp
    val TopBarNavIconInset = 5.dp
    val AccountBarMaxWidth = 96.dp

    // language icon
    val LangChipSize = 28.dp
    val LangChipRadius = 6.dp

    // track card (layout policy also drives project list row height — see projectTrackLayoutSpec)
    val TrackHeaderButtonSize = 28.dp
    val TrackActionLedSize = 3.dp
    val TrackActionLedInset = 3.dp
    val TrackActionIconGlowBlur = 5.dp
    val PlaceholderHeight = 56.dp
    val FaderWidth = 40.dp
    val FaderMinHeight = 100.dp
    val MenuRowMinHeight = 32.dp

    // transport
    val TransportPanelRadius = 12.dp
    val TransportPanelPadding = 6.dp
    val PanelElevation = 4.dp
    val ControlElevation = 2.dp
    val TransportButtonSize = 48.dp
    val TransportIconSize = 24.dp
    val TransportTimelineHeight = 30.dp

    // project screen (top placeholder strip)
    val PanelPlaceholderHeight = 36.dp

    // placeholder screens (Community, Library, Devices)
    val ScreenContentPadding = 16.dp
    /**
     * Collapsed Library/Community card height floor — keeps title + byline readable on small phones.
     * Actual collapsed height comes from [com.georgv.audioworkstation.ui.layout.collapsedProjectCardHeight].
     */
    val ProjectCardCollapsedMinHeight = 48.dp
    /** Collapsed card height cap — stops large tablets from growing absurdly tall rows. */
    val ProjectCardCollapsedMaxHeight = 96.dp
    /** Opened list card — fixed height so transport + identity do not stretch with content. */
    val ProjectCardOpenedHeight = 200.dp

    // main tile narrow breakpoint
    val MainTileNarrowBreakpoint = 170.dp

    // glow effect (reusable "bulb" halo around icons/buttons)
    // spacing between adjacent icons so their glows don't cross into each other
    val IconGlowSpacing = 12.dp

    // tight separators (e.g. between fader and its numeric readout)
    val TightGap = 2.dp

    // drag overlay — Material-style elevation + slight lift
    val DragOverlayElevation = 6.dp
    val DragOverlayLiftOffset = 3.dp

    // fader internals
    val FaderTrackWidth = 8.dp
    val FaderThumbWidth = 18.dp
    val FaderThumbHeight = 14.dp
    val FaderTickShortLen = 3.dp
    val FaderTickMidLen = 6.dp
    val FaderTickGap = 3.dp
}
