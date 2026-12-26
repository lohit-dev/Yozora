package com.king_grey.yozora.ui.theme

import androidx.compose.ui.unit.dp

/** The spacing every screen shares, so Home, Library and Airing line up and a change here moves all of them. */
object Space {
    /** Left and right margin of a screen. */
    val Page = 20.dp

    /** Gap between one section of a scrolling screen and the next. */
    val Section = 20.dp

    /** Gap between a section header and the content it introduces. */
    val Header = 10.dp

    /** Gap between neighbouring cards in a shelf or grid. */
    val Gap = 12.dp

    /** Padding under the last item of a scrolling screen. */
    val ScreenBottom = 24.dp
}

/** Shared radii. Nested surfaces use the outer radius minus their inset so their curves stay concentric. */
object Corners {
    /** Main cards and sheets. */
    val Card = 20.dp

    /** Controls and small standalone panels. */
    val Control = 12.dp

    /** Compact labels and overlays, including 8 dp inset poster badges. */
    val Compact = 6.dp

    /** Poster frame. */
    val Poster = 14.dp

    /** Top corners of modal sheets. */
    val Sheet = 26.dp
}
