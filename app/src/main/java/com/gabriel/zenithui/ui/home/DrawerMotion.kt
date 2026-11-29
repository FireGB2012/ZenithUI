package com.gabriel.zenithui.ui.home

import androidx.compose.ui.graphics.CompositingStrategy
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The drawer's apps rising into their places as it opens: a row at a time from the top, and along
 * each row from the left, every one on the spring Motion.rise is. Worked out from one clock for the
 * whole drawer rather than an animation of each icon's own, so opening it starts one thing and
 * composes nothing: each icon reads how far it has risen while it is drawn. Plain arithmetic, so
 * the timing can be tested without a phone.
 */
object DrawerRise {

    /** How long after the row above a row of apps sets off. */
    const val ROW_TURN_MS = 46

    /** How long after the app beside it an app sets off, along its row. */
    const val ICON_TURN_MS = 14

    /**
     * How long one app takes to come to rest from its turn. Motion.rise is within a thousandth of its
     * place by then, so putting it there exactly is a step too small to see.
     */
    const val SETTLE_MS = 640

    /** Motion.rise: damped at 0.8, at a stiffness of 220. */
    private const val DAMPING = 0.8
    private const val STIFFNESS = 220.0

    /** When the app at [index] sets off, with [columns] apps to a row. */
    fun turn(index: Int, columns: Int): Int {
        val across = columns.coerceAtLeast(1)
        return (index / across) * ROW_TURN_MS + (index % across) * ICON_TURN_MS
    }

    /**
     * How far into its place an app has risen [elapsedMs] after the drawer began to open, when its
     * turn comes [turnMs] after that: 0 until its turn, then up on the spring, a touch past its place
     * and back, and exactly 1 once it has settled.
     */
    fun progress(elapsedMs: Float, turnMs: Int): Float {
        val ms = elapsedMs - turnMs
        if (ms <= 0f) return 0f
        if (ms >= SETTLE_MS) return 1f
        val t = ms / 1000.0
        val swing = sqrt(STIFFNESS)
        val damped = swing * sqrt(1.0 - DAMPING * DAMPING)
        val decay = exp(-DAMPING * swing * t)
        return (1.0 - decay * (cos(damped * t) + DAMPING * swing / damped * sin(damped * t))).toFloat()
    }

    /** How long after the drawer began to open the last of [count] apps has settled: the clock stops then. */
    fun totalMs(count: Int, columns: Int): Int = if (count <= 0) 0 else turn(count - 1, columns) + SETTLE_MS

    /**
     * Whether the apps rise in one by one as the drawer opens: not in Lite, where every one of them
     * would be drawn again on every frame of the opening, and the whole drawer with them. There they
     * come in with the drawer, already in their places, and the drawer moves as one piece
     * ([DrawerSlide]).
     */
    fun oneByOne(lite: Boolean): Boolean = !lite
}

/**
 * Something that only moves, sinks, grows or fades as one while nothing on it changes: the home
 * screen behind the drawer and the library, and in Lite the drawer sliding in ([DrawerSlide]) and a
 * page turning (PageEffects.held). While [held] it is drawn once into a picture of its own, and that
 * picture is what moves: a frame of the swipe moves one picture instead of drawing every pane of
 * glass, icon and name on it again. Its glass keeps one wallpaper meanwhile (see GlassPlace), so
 * nothing in the picture changes. Otherwise it is drawn as [otherwise] says.
 */
object HeldPicture {
    fun strategy(held: Boolean, otherwise: CompositingStrategy): CompositingStrategy =
        if (held) CompositingStrategy.Offscreen else otherwise
}

/**
 * The drawer moving as one piece, in Lite: drawn once into a picture as it sets off ([HeldPicture]),
 * and then only that picture is moved, faded or grown until it is still. Its glass shows the
 * wallpaper of where it will rest (GlassAtRest); once it is still it is drawn as it is again, its
 * glass true to where it is.
 */
object DrawerSlide {
    /** Whether the drawer is held as one picture now: in Lite, while it moves. */
    fun held(lite: Boolean, moving: Boolean): Boolean = lite && moving
}

/**
 * The home screen going out of focus behind the drawer. A blur that grows as the drawer opens has to
 * be worked out again by Android on every frame of the swipe, the whole screen over; instead one
 * blurred copy of the home screen, worked out once, comes in over the sharp one as the drawer
 * opens, which costs no more than a fade. Once the drawer is open that copy is the home screen's
 * blur, live: it follows anything that changes under it.
 */
object DrawerFrost {

    /** How far open the drawer is when the blurred copy starts to come in, and when it is all in. */
    const val FROM = 0.2f
    const val TO = 0.6f

    /** How much of the blurred copy is seen with the drawer [progress] open, 0 to 1, eased in and out. */
    fun amount(progress: Float): Float {
        val x = ((progress - FROM) / (TO - FROM)).coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    /**
     * How much of the sharp home screen is still drawn under the blurred copy, [amount] of the way in.
     * Nearly all of it at first, so the two together hardly let the wallpaper through more than
     * either alone would; none once the copy is all in, so nothing sharp shows where the blur has
     * spread an icon thin.
     */
    fun sharpAlpha(amount: Float): Float {
        val x = amount.coerceIn(0f, 1f)
        return 1f - x * x * x
    }

    /**
     * Where nothing is blurred (a theme that blurs nothing, and Lite, which Auto picks on a phone
     * like the A55), a veil of the theme's page dims the wallpaper behind the drawer and the library
     * instead: this much of it with the drawer open, as dark as it used to look. It lies over the
     * whole screen. It was drawn inside the home screen, which sinks back to 94% behind the drawer,
     * so it shrank with it and stood in from every edge: a frame round the drawer and the library.
     */
    const val VEIL = 0.2f

    /** How much of the page's veil is over the wallpaper with the blurred copy [amount] of the way in. */
    fun veil(amount: Float): Float = VEIL * amount.coerceIn(0f, 1f)

    /**
     * How much of the veil's layer is shown, its page drawn at [VEIL] in it: the same veil, faded by
     * the layer, so a frame of the swipe changes only how much of it is seen and draws nothing again.
     */
    fun veilShown(amount: Float): Float = amount.coerceIn(0f, 1f)
}
