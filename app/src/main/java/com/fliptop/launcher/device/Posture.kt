package com.fliptop.launcher.device

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

/** The three shapes a Z Flip takes, and the three home screens FLIP TOP draws. */
enum class Posture {
    /** Closed. The 4.1" cover screen. */
    COVER,

    /** Half open, standing on a desk. The hinge splits the inner screen. */
    FLEX,

    /** Fully open. The 6.9" inner screen. */
    OPEN,
}

/** Follows the hinge through [WindowInfoTracker] and exposes it to Compose. */
class FoldTracker {

    var halfOpened by mutableStateOf(false)
        private set

    /** Hinge bounds in window pixels; both zero when there is no hinge. */
    var hingeTopPx by mutableStateOf(0f)
        private set

    var hingeBottomPx by mutableStateOf(0f)
        private set

    suspend fun track(activity: Activity) {
        WindowInfoTracker.getOrCreate(activity)
            .windowLayoutInfo(activity)
            .collect { info ->
                val fold = info.displayFeatures
                    .filterIsInstance<FoldingFeature>()
                    .firstOrNull { it.orientation == FoldingFeature.Orientation.HORIZONTAL }
                halfOpened = fold != null && fold.state == FoldingFeature.State.HALF_OPENED
                hingeTopPx = fold?.bounds?.top?.toFloat() ?: 0f
                hingeBottomPx = fold?.bounds?.bottom?.toFloat() ?: 0f
            }
    }
}

/**
 * Picks the posture from the window the launcher was given. The cover screen is
 * nearly square (948 x 1048), the inner screen is 21:9, so the aspect ratio
 * separates them on any Z Flip without hard-coding a resolution.
 */
fun postureFor(widthDp: Float, heightDp: Float, halfOpened: Boolean): Posture {
    val ratio = if (widthDp <= 0f) 2f else heightDp / widthDp
    return when {
        ratio < COVER_MAX_RATIO && heightDp < COVER_MAX_HEIGHT_DP -> Posture.COVER
        halfOpened -> Posture.FLEX
        else -> Posture.OPEN
    }
}

private const val COVER_MAX_RATIO = 1.6f
private const val COVER_MAX_HEIGHT_DP = 700f
