package io.github.ngth1010v.outgo.ui.theme

import androidx.compose.ui.MotionDurationScale
import io.github.ngth1010v.outgo.util.ThemePrefs

/**
 * How long every Compose animation of the app takes: the phone's own "animator duration scale", or
 * nothing at all (each jumps to its end) while Settings' "Disable animations" is on. MainActivity
 * gives it to the composition, so no animation has to check the setting itself.
 */
object AppMotion : MotionDurationScale {
    /** The phone's scale, read by MainActivity each time it starts. */
    var system = 1f

    override val scaleFactor get() = if (ThemePrefs.noAnimation) 0f else system
}

/** For what settles after a swipe, which stays animated either way: `scope.launch(SwipeMotion) { }`. */
object SwipeMotion : MotionDurationScale {
    override val scaleFactor get() = AppMotion.system
}
