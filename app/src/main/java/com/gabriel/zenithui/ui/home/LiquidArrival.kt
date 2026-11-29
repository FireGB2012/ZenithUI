package com.gabriel.zenithui.ui.home

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.GraphicsLayerScope
import com.gabriel.zenithui.data.AnimationTuning
import com.gabriel.zenithui.data.ArrivalFlips
import com.gabriel.zenithui.data.ArrivalMoves
import com.gabriel.zenithui.data.ArrivalStarts
import com.gabriel.zenithui.data.MadeArrival
import com.gabriel.zenithui.data.Tune
import com.gabriel.zenithui.ui.theme.RingStyle
import com.gabriel.zenithui.ui.theme.ringReach
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The home screen coming home like liquid. A wave runs out across the screen from where the app went
 * back into its icon, or from the middle of the screen after an unlock, and everything on the home
 * screen rises as the wave reaches it: from a little small, faint, and a little nearer where the wave
 * started, up into its place on a spring that carries it a hair past and settles it. A ring of light
 * runs with the wave ([light], sent on the home screen's one `GlassRing`), so each pane of glass
 * lights up, rim and face, and each icon gleams, as it rises.
 *
 * One wave for the whole screen, worked out once as it sets off: each thing only asks it how far on
 * it is ([LiquidSpot]), on the home screen's one arrival clock, so forty icons are still one
 * animation, and the clock ticking composes nothing.
 *
 * A way of coming home you made ([MadeArrival]) is a wave too, with a shape of its own ([made]):
 * what comes in first, where from, and how turned. Without one it is Zenith's own Liquid.
 */
@Immutable
class LiquidWave(
    /** Where it starts, on the screen in pixels. */
    val centre: Offset,
    /** How far it runs, in pixels: as far as its light does, past the farthest corner of the screen. */
    val reach: Float,
    /** The light running with it, which sets its pace: quick off the start, slowing as it spreads. */
    val light: RingStyle,
    /** The spring each thing rises on: how hard it pulls, and how soon it is still (1 stops dead). */
    val stiffness: Float,
    val damping: Float,
    /** How big each thing is as it starts to rise: 1 is its own size. */
    val from: Float,
    /** How much nearer [centre] the things farthest from it start, in pixels. */
    val pull: Float,
    /** How long before the wave's front reaches something it starts to rise, in milliseconds. */
    val leadMs: Float,
    /**
     * From the first thing setting off to the last, in milliseconds, give or take [leadMs]: as long
     * as the light takes to run all the way, unless it is a way you made that does not keep step
     * with its light.
     */
    val runMs: Float = light.durationMs,
    /** The shape of a way of coming home you made, or null for Zenith's own Liquid. */
    val made: MadeShape? = null,
) {

    /** How long one thing takes from setting off to being still, to within a hair, in milliseconds. */
    val settleMs: Float = LiquidArrival.settleMs(stiffness, damping)

    /** When everything is still, the last of it in the farthest corner: the end of the arrival. */
    val totalMs: Float = (runMs - leadMs).coerceAtLeast(0f) + settleMs

    /** How far out the front of the light is at [clockMs] on the arrival clock, in pixels. */
    fun front(clockMs: Float): Float = reach * light.spreadAt(if (light.durationMs > 0f) clockMs / light.durationMs else 1f)

    /** When something [distance] pixels from [centre] sets off, in milliseconds on the arrival clock. */
    fun delayMs(distance: Float): Float {
        val part = if (reach > 0f) distance / reach else 1f
        return (light.progressAt(part) * runMs - leadMs).coerceAtLeast(0f)
    }

    /**
     * How far from its place something that set off at [delayMs] still is at [clockMs]: 1 before it
     * sets off, 0 in its place, and a little under 0 for a moment as it rises past.
     */
    fun out(clockMs: Float, delayMs: Float): Float = 1f - LiquidArrival.rise((clockMs - delayMs) / 1000f, stiffness, damping)

    /** How much nearer [centre] something [distance] pixels from it starts: the whole of [pull] once it is far out. */
    fun pullAt(distance: Float): Float =
        if (reach <= 0f) 0f else pull * (distance / (reach * LiquidArrival.PULL_SPAN)).coerceIn(0f, 1f)

    /** How big something is [out] from its place: [from] as it sets off, its own size in its place. */
    fun scaleAt(out: Float): Float = 1f - (1f - from) * out

    /** How solid something is [out] from its place: faded in, unless it is a way you made that does not fade. */
    fun alphaOf(out: Float): Float = if (made == null || made.fade) LiquidArrival.alphaAt(out) else 1f

    /** How far round something [out] from its place is turned, in degrees: none for Liquid, none in its place. */
    fun spinAt(out: Float): Float = (made?.spin ?: 0f) * out

    /** How far it is turned over sideways, like a door (about the up and down line through its middle). */
    fun flipYAt(out: Float): Float = if (made?.flip == ArrivalFlips.SIDE) LiquidArrival.FLIP_DEGREES * out else 0f

    /** How far it is turned over forwards, like a card (about the line across its middle). */
    fun flipXAt(out: Float): Float = if (made?.flip == ArrivalFlips.FORWARD) LiquidArrival.FLIP_DEGREES * out else 0f
}

/**
 * What a way of coming home you made is, beyond what every [LiquidWave] has: worked out once as it
 * sets off, in pixels and milliseconds at the pace in use.
 */
@Immutable
class MadeShape(
    /** What comes in first: see [ArrivalStarts]. */
    val start: String,
    /** Where each thing comes from: see [ArrivalMoves]. */
    val move: String,
    /** How far, in pixels: the whole of it below, above or beside its place, and towards or away from [middle] once far enough out. */
    val distance: Float,
    /** How far round it is turned as it sets off, in degrees. */
    val spin: Float,
    /** Whether it turns over as it comes: see [ArrivalFlips]. */
    val flip: String,
    val fade: Boolean,
    /** The screen, in pixels, for coming in from its edges. */
    val screen: Size,
    /** The middle of the screen, or the icon of the app just closed: what is towards and away from. */
    val middle: Offset,
    /** How far out from [middle] something is moved the whole [distance] towards or away from it, in pixels. */
    val span: Float,
    /** Shuffled, the order this time. */
    val seed: Int,
)

/**
 * One thing on the home screen as a [LiquidWave] meets it: when it sets off, and where from, worked
 * out the first time it is asked about each wave, from where its middle is then, and kept for as
 * long as the wave runs, so nothing that moves it on the way changes when it rises.
 */
class LiquidSpot {
    private var met: LiquidWave? = null

    /** When it sets off, in milliseconds on the arrival clock. */
    var delayMs = 0f
        private set

    /** Where it sets off from, in pixels from its place: nearer where the wave started. */
    var startX = 0f
        private set
    var startY = 0f
        private set

    /** Meets [wave], with its middle at [at] on the screen, unless it already has. Somewhere not yet known is where the wave starts. */
    fun meet(wave: LiquidWave, at: () -> Offset) {
        if (met === wave) return
        met = wave
        val made = wave.made
        if (made != null) {
            meetMade(wave, made, at().takeIf { it.isSpecified } ?: made.middle)
            return
        }
        val middle = at()
        val dx = if (middle.isSpecified) middle.x - wave.centre.x else 0f
        val dy = if (middle.isSpecified) middle.y - wave.centre.y else 0f
        val distance = hypot(dx, dy)
        delayMs = wave.delayMs(distance)
        if (distance > 0.5f) {
            val pull = wave.pullAt(distance)
            startX = -dx / distance * pull
            startY = -dy / distance * pull
        } else {
            startX = 0f
            startY = 0f
        }
    }

    /** How far from its place it is at [clockMs] on the wave it last met: 0 with none met. */
    fun out(clockMs: Float): Float = met?.out(clockMs, delayMs) ?: 0f

    /** Meets a way of coming home you made, with its middle at [at]. */
    private fun meetMade(wave: LiquidWave, made: MadeShape, at: Offset) {
        val run = wave.runMs
        val screen = made.screen
        fun across(part: Float, whole: Float) = if (whole > 0f) (part / whole).coerceIn(0f, 1f) else 0f
        // Out from (or in to) the middle, or the app's icon.
        val dx = at.x - made.middle.x
        val dy = at.y - made.middle.y
        val distance = hypot(dx, dy)
        delayMs = when (made.start) {
            // As Liquid: as the light reaches it, a moment before.
            ArrivalStarts.MIDDLE -> wave.delayMs(hypot(at.x - wave.centre.x, at.y - wave.centre.y))
            // The farther out, the sooner, and the middle last.
            ArrivalStarts.EDGES -> (1f - across(distance, ringReach(made.middle, screen))) * run
            // Straight across from the edge, at an even pace.
            ArrivalStarts.TOP -> across(at.y, screen.height) * run
            ArrivalStarts.BOTTOM -> (1f - across(at.y, screen.height)) * run
            ArrivalStarts.LEFT -> across(at.x, screen.width) * run
            ArrivalStarts.RIGHT -> (1f - across(at.x, screen.width)) * run
            ArrivalStarts.SHUFFLE -> LiquidArrival.shuffled(at, made.seed) * run
            else -> 0f
        }
        // Where it sets off from. Zero is written as zero, not as a turned-round nothing.
        when (made.move) {
            ArrivalMoves.MIDDLE, ArrivalMoves.OUTSIDE -> if (distance > 0.5f) {
                val way = if (made.move == ArrivalMoves.MIDDLE) -1f else 1f
                val far = made.distance * (if (made.span > 0f) (distance / made.span).coerceIn(0f, 1f) else 1f)
                startX = way * dx / distance * far
                startY = way * dy / distance * far
            } else {
                startX = 0f
                startY = 0f
            }
            ArrivalMoves.BELOW -> { startX = 0f; startY = made.distance }
            ArrivalMoves.ABOVE -> { startX = 0f; startY = -made.distance }
            ArrivalMoves.LEFT -> { startX = -made.distance; startY = 0f }
            ArrivalMoves.RIGHT -> { startX = made.distance; startY = 0f }
            else -> { startX = 0f; startY = 0f }
        }
    }
}

/**
 * Puts something [out] from its place on [wave] on this layer, as [spot] met the wave: moved, grown
 * and faded on top of what the layer already has, and for a way you made, turned. Only the layer is
 * set, so the clock ticking composes nothing, and Liquid sets nothing it did not always set.
 */
fun GraphicsLayerScope.arriveOn(wave: LiquidWave, spot: LiquidSpot, out: Float) {
    translationX += spot.startX * out
    translationY += spot.startY * out
    val grown = wave.scaleAt(out)
    scaleX *= grown
    scaleY *= grown
    alpha *= wave.alphaOf(out)
    val made = wave.made ?: return
    if (made.spin != 0f) rotationZ += wave.spinAt(out)
    if (made.flip != ArrivalFlips.NONE) {
        rotationX += wave.flipXAt(out)
        rotationY += wave.flipYAt(out)
        // As far back as the pages turn with, so it turns over rather than looming out of the screen.
        cameraDistance = LiquidArrival.FLIP_CAMERA_DP * density
    }
}

object LiquidArrival {

    /** Coming home set to Liquid. */
    const val STYLE = "liquid"

    /** How long before the wave reaches something it starts to rise, at the pace as written. */
    const val LEAD_MS = 90f

    /** How far out, as a share of the wave's reach, something is drawn in the whole of the pull. */
    const val PULL_SPAN = 0.5f

    /** Still: nearer its place than this share of the way it came. Far under a pixel for anything on the home screen. */
    const val STILL = 0.002f

    /** However slack the spring, the arrival is over in this long. */
    const val LONGEST_SETTLE_MS = 4000f

    /** How far over something that turns over as it comes is as it sets off: edge on, unseen. */
    const val FLIP_DEGREES = 90f

    /** How far back the camera is from something turning over, in dp: as far as the page turns have it. */
    const val FLIP_CAMERA_DP = 14f

    /** However quick the spread, its light runs for at least this long, at the pace as written, so there is a moment of it to see. */
    const val LEAST_LIGHT_MS = 300f

    /** The light of the wave: across the screen in the time set, at the pace set, as bright as set. */
    fun light(tuning: AnimationTuning): RingStyle =
        RingStyle.arrive(tuning[Tune.ArriveWave] / tuning.pace, tuning[Tune.ArriveLight])

    /**
     * The wave from [centre], on the screen in pixels, as [tuning] has it, at [pxPerDp] pixels to the
     * dp. [reach] is how far its light runs from there (`GlassRing.reachFrom`), so wave and light
     * keep step the whole way.
     */
    fun wave(centre: Offset, tuning: AnimationTuning, pxPerDp: Float, reach: (RingStyle) -> Float): LiquidWave {
        val light = light(tuning)
        return LiquidWave(
            centre = centre,
            reach = reach(light),
            light = light,
            stiffness = tuning.stiffness(Tune.ArriveStiffness),
            damping = tuning[Tune.ArriveDamping],
            from = tuning[Tune.ArriveFrom],
            pull = tuning[Tune.ArrivePull] * pxPerDp,
            leadMs = LEAD_MS / tuning.pace,
        )
    }

    /**
     * The wave for [design], a way of coming home you made, from [from] (the icon of the app being
     * closed, or the middle of [screen]), at the Speed of Advanced animation settings: its times
     * divided by it and its spring stiffened by its square, as Liquid's are. [reach] is how far a
     * light of that style runs from somewhere (`GlassRing.reachFrom`). Shuffled, [seed] is the order.
     *
     * Made from Liquid's own numbers, it is Liquid exactly.
     */
    fun wave(
        design: MadeArrival,
        from: Offset,
        screen: Size,
        tuning: AnimationTuning,
        pxPerDp: Float,
        seed: Int = 0,
        reach: (Offset, RingStyle) -> Float,
    ): LiquidWave {
        val pace = tuning.pace
        val start = ArrivalStarts.of(design.start)
        val spread = design.spreadMs / pace
        val light = RingStyle.arrive(max(spread, LEAST_LIGHT_MS / pace), design.light)
        // The light runs from where it starts: the middle, the app's icon, or the middle of the edge.
        val centre = when (start) {
            ArrivalStarts.TOP -> Offset(screen.width / 2f, 0f)
            ArrivalStarts.BOTTOM -> Offset(screen.width / 2f, screen.height)
            ArrivalStarts.LEFT -> Offset(0f, screen.height / 2f)
            ArrivalStarts.RIGHT -> Offset(screen.width, screen.height / 2f)
            else -> from
        }
        val distance = design.distance * pxPerDp
        val shape = MadeShape(
            start = start,
            move = ArrivalMoves.of(design.move),
            distance = distance,
            spin = design.spin,
            flip = ArrivalFlips.of(design.flip),
            fade = design.fade,
            screen = screen,
            middle = from,
            span = reach(from, light) * PULL_SPAN,
            seed = seed,
        )
        return LiquidWave(
            centre = centre,
            reach = reach(centre, light),
            light = light,
            stiffness = design.stiffness * pace * pace,
            damping = design.damping,
            from = design.size,
            pull = distance,
            // Only the light from the middle is kept step with, a moment ahead of it, as Liquid is.
            leadMs = if (start == ArrivalStarts.MIDDLE) LEAD_MS / pace else 0f,
            runMs = if (start == ArrivalStarts.TOGETHER) 0f else spread,
            made = shape,
        )
    }

    /**
     * Shuffled, when something at [at] sets off, as a share of the spread: from where it is and
     * [seed] alone, so it is the same the whole way through one arrival and another on the next.
     */
    fun shuffled(at: Offset, seed: Int): Float {
        var h = seed * -0x61c88647 xor (at.x.roundToInt() * 73856093) xor (at.y.roundToInt() * 19349663)
        h = (h xor (h ushr 16)) * -0x7a143595
        h = (h xor (h ushr 13)) * -0x3d4d51cb
        h = h xor (h ushr 16)
        return (h ushr 8) / 16_777_216f
    }

    /** How solid something is [out] from its place: not there at all as it sets off, quickly most of the way. */
    fun alphaAt(out: Float): Float {
        val o = out.coerceIn(0f, 1f)
        return 1f - o * o
    }

    /**
     * How far a spring as stiff as [stiffness] and as damped as [damping] has risen [seconds] after
     * it was let go, from 0 at rest to 1 in its place, as Compose's own springs move (a mass of 1):
     * past 1 for a moment when [damping] is under 1, never past it otherwise.
     */
    fun rise(seconds: Float, stiffness: Float, damping: Float): Float {
        if (seconds <= 0f) return 0f
        val omega = sqrt(stiffness.coerceAtLeast(1f))
        val zeta = damping.coerceAtLeast(0.01f)
        val t = seconds
        val left = when {
            abs(zeta - 1f) < 1e-3f -> exp(-omega * t) * (1f + omega * t)
            zeta < 1f -> {
                val swing = omega * sqrt(1f - zeta * zeta)
                exp(-zeta * omega * t) * (cos(swing * t) + zeta * omega / swing * sin(swing * t))
            }
            else -> {
                val spread = omega * sqrt(zeta * zeta - 1f)
                val slow = -zeta * omega + spread
                val fast = -zeta * omega - spread
                (fast * exp(slow * t) - slow * exp(fast * t)) / (fast - slow)
            }
        }
        return 1f - left
    }

    /** How long, in milliseconds, a spring like that takes to come within [STILL] of its place and stay there. */
    fun settleMs(stiffness: Float, damping: Float): Float {
        val zeta = damping.coerceAtLeast(0.01f)
        val seconds = if (zeta < 1f - 1e-3f) {
            // Its swings die away inside exp(-ζωt) / √(1 − ζ²): once that is under a hair, so is it.
            val omega = sqrt(stiffness.coerceAtLeast(1f))
            ln(1f / (STILL * sqrt(1f - zeta * zeta))) / (zeta * omega)
        } else {
            // It comes in without passing its place, ever more slowly: the moment it is a hair away.
            fun away(at: Float) = 1f - rise(at, stiffness, damping)
            var early = 0f
            var late = 0.1f
            while (away(late) > STILL && late < LONGEST_SETTLE_MS / 1000f) late *= 2f
            repeat(32) {
                val mid = (early + late) / 2f
                if (away(mid) > STILL) early = mid else late = mid
            }
            late
        }
        return (seconds * 1000f).coerceIn(0f, LONGEST_SETTLE_MS)
    }
}
