package io.github.frantica.paneui.motion

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import kotlin.math.PI

/**
 * A spring described by feel: [response] is roughly how long it takes in seconds, and
 * [damping] is how much it resists overshoot, where 1 means none.
 */
@Immutable
public data class PaneSpring(val response: Float, val damping: Float) {
    init {
        require(response > 0f) { "response must be positive" }
        require(damping > 0f) { "damping must be positive" }
    }

    /** Compose stiffness for a unit mass: (2 * pi / response) squared. */
    public val stiffness: Float
        get() {
            val omega = (2 * PI / response).toFloat()
            return omega * omega
        }

    /**
     * The same spring without overshoot, for people who ask their system for less motion: it
     * still moves, so they can follow where things go, but nothing bounces.
     */
    public fun calm(): PaneSpring = if (damping >= 1f) this else copy(damping = 1f)

    /** This spring as a Compose animation spec, for `animate*AsState` and `Animatable`. */
    public fun <T> spec(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = damping, stiffness = stiffness, visibilityThreshold = visibilityThreshold)
}

/** The five springs PaneUI uses. A component picks one by purpose and never invents its own. */
public object PaneMotion {
    /** Toggles and presses. */
    public val snap: PaneSpring = PaneSpring(response = 0.25f, damping = 0.9f)

    /** Sheets and navigation. */
    public val glide: PaneSpring = PaneSpring(response = 0.35f, damping = 0.86f)

    /** Menus and popovers growing out of their source. */
    public val emerge: PaneSpring = PaneSpring(response = 0.42f, damping = 0.78f)

    /** Glass shapes merging and splitting. */
    public val liquid: PaneSpring = PaneSpring(response = 0.5f, damping = 0.7f)

    /** Large layout changes, with no overshoot. */
    public val settle: PaneSpring = PaneSpring(response = 0.6f, damping = 1f)

    /**
     * A press stays visible at least this long. A quick tap releases before its spring has moved,
     * so without it the tap would show nothing.
     */
    public const val pressHoldMillis: Long = 150L

    /** A finger rests this long before a hold starts to show, so a tap or the start of a scroll does not. */
    public const val holdStartMillis: Long = 100L

    /** How long a toast stays when nobody touches it. */
    public const val toastMillis: Long = 4000L

    /** One turn of a spinner, and one sweep of a progress bar that can't tell how far it is. */
    public const val spinMillis: Int = 1000

    /** How long a glint takes to cross the screen. */
    public const val glintMillis: Long = 1400L

    /** How long a glint rests before the next one, and before the first. */
    public const val glintRestMillis: Long = 1600L

    /** Holding a stepper button waits this long before it starts to repeat. */
    public const val repeatDelayMillis: Long = 400L

    /** Then it steps this often while held. */
    public const val repeatMillis: Long = 80L

    /** A tooltip stays this long after the finger lifts. */
    public const val tooltipMillis: Long = 1500L

    /** A pointer rests on something this long before its tooltip shows, so passing over does nothing. */
    public const val tooltipDelayMillis: Long = 500L
}
