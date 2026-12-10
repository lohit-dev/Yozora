package com.king_grey.yozora.utils

import android.app.Activity
import android.os.Build

/**
 * Asks the system to run this window at the highest refresh rate the screen supports (120 Hz
 * where available). Setting only preferredRefreshRate is unreliable, so this picks the best
 * display mode at the current resolution and requests that mode by id.
 *
 * It is a request: the system can still lower it (battery saver, an OEM adaptive refresh setting,
 * thermal limits). Call it once from onCreate.
 */
fun Activity.requestHighestRefreshRate() {
    val screen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        display
    } else {
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay
    } ?: return

    val current = screen.mode
    // Same resolution only: switching mode must not change the size of the screen.
    val best = screen.supportedModes
        .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
        .maxByOrNull { it.refreshRate }
        ?: return

    window.attributes = window.attributes.apply {
        preferredDisplayModeId = best.modeId
        preferredRefreshRate = best.refreshRate
    }
}
