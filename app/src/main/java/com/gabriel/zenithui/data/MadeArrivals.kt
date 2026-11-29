package com.gabriel.zenithui.data

import androidx.compose.runtime.Immutable
import org.json.JSONObject
import java.util.UUID
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sqrt

/*
 * Ways of coming home you make yourself, in the maker under Motion & feel → Coming home: what comes
 * in first, where each thing comes in from, how big and how turned it starts, the spring it rises
 * into its place on, and the light that runs with it. See
 * specs/2026-11-29-make-your-own-coming-home-design.md.
 *
 * Kept in the settings, the newest first, beside Zenith's own four; while one is in use Coming home
 * is "made:<id>". How one plays is LiquidArrival's: a made one is a liquid wave with a shape of its own.
 */

/** What comes in first, and the way it spreads from there. */
object ArrivalStarts {
    /** The middle of the screen, or the app's icon coming back from one, and out from there, as Liquid. */
    const val MIDDLE = "middle"

    /** The things farthest from the middle first, and in to it. */
    const val EDGES = "edges"
    const val TOP = "top"
    const val BOTTOM = "bottom"
    const val LEFT = "left"
    const val RIGHT = "right"

    /** In no order, and another one every time. */
    const val SHUFFLE = "shuffle"

    /** Everything together. */
    const val TOGETHER = "together"

    /** In the order the maker offers them. */
    val all = listOf(MIDDLE, EDGES, TOP, BOTTOM, LEFT, RIGHT, SHUFFLE, TOGETHER)

    fun of(key: String): String = key.takeIf { it in all } ?: MIDDLE

    /** What each is called in the maker. */
    fun name(key: String): String = when (key) {
        EDGES -> "Edges"
        TOP -> "Top"
        BOTTOM -> "Bottom"
        LEFT -> "Left"
        RIGHT -> "Right"
        SHUFFLE -> "Shuffled"
        TOGETHER -> "All at once"
        else -> "Middle"
    }

    /** Whether one edge comes in first, and the rest across the screen from it. */
    fun fromEdge(key: String): Boolean = key == TOP || key == BOTTOM || key == LEFT || key == RIGHT
}

/** Where each thing comes in from, to its place. */
object ArrivalMoves {
    /** Where it is: it only grows, turns or clears there. */
    const val PLACE = "place"

    /** Nearer the middle (the app's icon, coming back from one), the more so the farther out it is, as Liquid. */
    const val MIDDLE = "middle"

    /** Farther from the middle, the more so the farther out it is. */
    const val OUTSIDE = "outside"
    const val BELOW = "below"
    const val ABOVE = "above"
    const val LEFT = "left"
    const val RIGHT = "right"

    /** In the order the maker offers them. */
    val all = listOf(PLACE, MIDDLE, OUTSIDE, BELOW, ABOVE, LEFT, RIGHT)

    /** [key] if it is one Zenith knows, and Liquid's own (towards the middle) if not. */
    fun of(key: String): String = key.takeIf { it in all } ?: MIDDLE

    /** What each is called in the maker. */
    fun name(key: String): String = when (key) {
        MIDDLE -> "The middle"
        OUTSIDE -> "Outside"
        BELOW -> "Below"
        ABOVE -> "Above"
        LEFT -> "The left"
        RIGHT -> "The right"
        else -> "Its place"
    }
}

/** Whether each thing turns over as it comes in: not at all, sideways like a door, or forwards like a card. */
object ArrivalFlips {
    const val NONE = "none"
    const val SIDE = "side"
    const val FORWARD = "forward"

    /** In the order the maker offers them. */
    val all = listOf(NONE, SIDE, FORWARD)

    fun of(key: String): String = key.takeIf { it in all } ?: NONE

    /** What each is called in the maker. */
    fun name(key: String): String = when (key) {
        SIDE -> "Sideways"
        FORWARD -> "Forwards"
        else -> "No"
    }
}

/**
 * A way of coming home you made. The numbers as they come are Zenith's own Liquid, as it comes:
 * starting from there and changing one thing is changing that one thing.
 */
@Immutable
data class MadeArrival(
    val id: String,
    val name: String = "",
    /** What comes in first: see [ArrivalStarts]. */
    val start: String = ArrivalStarts.MIDDLE,
    /** From the first thing setting off to the last, in milliseconds. */
    val spreadMs: Float = 520f,
    /** Where each thing comes from: see [ArrivalMoves]. */
    val move: String = ArrivalMoves.MIDDLE,
    /** How far it comes from, in dp: the whole of it below, above or beside its place, and for things far out towards or away from the middle. */
    val distance: Float = 24f,
    /** How big it is as it sets off: 1 is its own size, 0 nothing at all. */
    val size: Float = 0.8f,
    /** How far round it is turned as it sets off, in degrees; less than none is the other way. */
    val spin: Float = 0f,
    /** Whether it turns over as it comes: see [ArrivalFlips]. */
    val flip: String = ArrivalFlips.NONE,
    /** Whether it comes in from clear. */
    val fade: Boolean = true,
    /** The spring it rises on: how hard it pulls, and how soon it is still (1 stops dead). */
    val stiffness: Float = MadeArrivals.BASE_STIFFNESS,
    val damping: Float = 0.8f,
    /** The wave of light the glass catches as it comes home: 0 none, 1 as bright as a tap's. */
    val light: Float = 0.6f,
) {
    /** What Coming home is while this is in use. */
    val style: String get() = MadeArrivals.styleOf(id)

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("start", start)
        put("spread", spreadMs.toDouble())
        put("move", move)
        put("dist", distance.toDouble())
        put("size", size.toDouble())
        put("spin", spin.toDouble())
        put("flip", flip)
        put("fade", fade)
        put("k", stiffness.toDouble())
        put("d", damping.toDouble())
        put("light", light.toDouble())
    }

    companion object {
        /**
         * One as it was written, put right where it is damaged rather than lost: every number inside
         * what Zenith can draw (a NaN is the number as it comes), and a word Zenith does not know is
         * Liquid's own. Null for one with no id.
         */
        fun fromJson(o: JSONObject): MadeArrival? {
            val id = o.optString("id").trim()
            if (id.isEmpty()) return null
            val d = MadeArrival(id)
            return MadeArrival(
                id = id,
                name = MadeArrivals.cleanName(o.optString("name")),
                start = ArrivalStarts.of(o.optString("start")),
                spreadMs = o.bounded("spread", d.spreadMs, 0f, MadeArrivals.MOST_SPREAD_MS),
                move = ArrivalMoves.of(o.optString("move")),
                distance = o.bounded("dist", d.distance, 0f, MadeArrivals.MOST_DISTANCE),
                size = o.bounded("size", d.size, MadeArrivals.LEAST_SIZE, MadeArrivals.MOST_SIZE),
                spin = o.bounded("spin", d.spin, -MadeArrivals.MOST_SPIN, MadeArrivals.MOST_SPIN),
                flip = ArrivalFlips.of(o.optString("flip")),
                fade = o.optBoolean("fade", d.fade),
                stiffness = o.bounded("k", d.stiffness, MadeArrivals.LEAST_STIFFNESS, MadeArrivals.MOST_STIFFNESS),
                damping = o.bounded("d", d.damping, MadeArrivals.LEAST_DAMPING, MadeArrivals.MOST_DAMPING),
                light = o.bounded("light", d.light, 0f, 1f),
            )
        }

        private fun JSONObject.bounded(key: String, default: Float, low: Float, high: Float): Float {
            val value = optDouble(key, default.toDouble())
            return if (value.isNaN()) default else value.toFloat().coerceIn(low, high)
        }
    }
}

/** The rules for the ways of coming home you make, as a whole: their names, keeping them, and which one is in use. */
object MadeArrivals {
    /** What Coming home is while one of yours is in use; its id follows. */
    const val PREFIX = "made:"

    /** Zenith's own Liquid, which is what Coming home is when one of yours goes. */
    const val LIQUID = "liquid"

    /** Zenith's own four, in the order Settings offers them (FlyIn.styles is the same list). */
    val BUILT_IN = listOf(LIQUID, "centre", "below", "cascade")

    /** As many as are kept: one row of chips in Settings, and more than there is use for. */
    const val MOST = 12
    const val MOST_NAME = 24

    /** What a new one is called, before you call it anything: "My animation", then "My animation 2". */
    const val FIRST_NAME = "My animation"

    // How far each number goes, in the maker and as it is read back.
    const val MOST_SPREAD_MS = 1500f
    const val MOST_DISTANCE = 240f
    const val LEAST_SIZE = 0f
    const val MOST_SIZE = 1.6f
    const val MOST_SPIN = 360f
    const val LEAST_STIFFNESS = 40f
    const val MOST_STIFFNESS = 1200f
    const val LEAST_DAMPING = 0.25f
    const val MOST_DAMPING = 1f

    /** The stiffness Liquid rises on: 1× on the maker's Speed. */
    const val BASE_STIFFNESS = 220f
    const val LEAST_SPEED = 0.5f
    const val MOST_SPEED = 2f

    fun styleOf(id: String): String = PREFIX + id

    fun isMade(style: String): Boolean = style.length > PREFIX.length && style.startsWith(PREFIX)

    fun idOf(style: String): String? = if (isMade(style)) style.substring(PREFIX.length) else null

    /** The one of [designs] Coming home [style] is, if it is one of yours and is still kept. */
    fun find(designs: List<MadeArrival>, style: String): MadeArrival? = idOf(style)?.let { id -> designs.firstOrNull { it.id == id } }

    /** The one of yours Zenith comes home on now, if it is one of yours and is still kept. */
    fun inUse(settings: ZenithSettings): MadeArrival? = find(settings.madeArrivals, settings.arrival)

    /**
     * Which of Zenith's own four [style] is. One of yours is none of them, and one no longer kept
     * (deleted, or another phone's, from a Look) is Liquid, as is anything this Zenith does not know.
     */
    fun builtIn(style: String): String = style.takeIf { it in BUILT_IN } ?: LIQUID

    fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(12)

    /** A name from anywhere, as one of these: one line, no longer than [MOST_NAME]. */
    fun cleanName(name: String): String = name.replace(Regex("[\\p{Cntrl}\\s]+"), " ").trim().take(MOST_NAME).trim()

    /** A name for a new one that none of [designs] has: the first free of "My animation", "My animation 2", and so on. */
    fun nextName(designs: List<MadeArrival>): String {
        val taken = designs.mapTo(HashSet()) { it.name.trim() }
        if (FIRST_NAME !in taken) return FIRST_NAME
        var n = 2
        while ("$FIRST_NAME $n" in taken) n++
        return "$FIRST_NAME $n"
    }

    fun canMakeMore(designs: List<MadeArrival>): Boolean = designs.size < MOST

    /** [designs] with [design] saved: a new one first, an old one back where it was. A new one past [MOST] is not kept. */
    fun saved(designs: List<MadeArrival>, design: MadeArrival): List<MadeArrival> {
        val at = designs.indexOfFirst { it.id == design.id }
        return when {
            at >= 0 -> designs.toMutableList().also { it[at] = design }
            !canMakeMore(designs) -> designs
            else -> listOf(design) + designs
        }
    }

    /** [settings] with [design] kept and Coming home made it; past [MOST], with nothing changed. */
    fun used(settings: ZenithSettings, design: MadeArrival): ZenithSettings {
        val kept = saved(settings.madeArrivals, design)
        if (kept.none { it.id == design.id }) return settings
        return settings.copy(madeArrivals = kept, arrival = design.style)
    }

    /** [settings] without the one [id]; coming home on it, Zenith comes home on Liquid again. */
    fun deleted(settings: ZenithSettings, id: String): ZenithSettings = settings.copy(
        madeArrivals = settings.madeArrivals.filterNot { it.id == id },
        arrival = if (settings.arrival == styleOf(id)) LIQUID else settings.arrival,
    )

    /** How far past its place a spring as damped as [damping] carries something before it settles: 0 for none, 0.16 for 16%. */
    fun overshoot(damping: Float): Float {
        val zeta = damping.coerceIn(0.01f, 1f)
        if (zeta >= 0.999f) return 0f
        return exp(-zeta * PI.toFloat() / sqrt(1f - zeta * zeta))
    }

    /** The maker's Bounce, 0 to 1, for a spring as damped as [damping]: none at 1, the most at [LEAST_DAMPING]. */
    fun bounceOf(damping: Float): Float = ((MOST_DAMPING - damping) / (MOST_DAMPING - LEAST_DAMPING)).coerceIn(0f, 1f)

    fun dampingOf(bounce: Float): Float = MOST_DAMPING - bounce.coerceIn(0f, 1f) * (MOST_DAMPING - LEAST_DAMPING)

    /** The maker's Speed for a spring as stiff as [stiffness]: 1 is Liquid's, 2 twice as quick to rise. */
    fun speedOf(stiffness: Float): Float = sqrt(stiffness.coerceAtLeast(1f) / BASE_STIFFNESS)

    fun stiffnessOf(speed: Float): Float = BASE_STIFFNESS * speed * speed
}

/**
 * The places the maker starts from: each sets every number at once, keeping the animation's id and
 * name. Liquid is Zenith's own, as it comes.
 */
enum class ArrivalStarter(val label: String) {
    LIQUID("Liquid"),
    POP("Pop"),
    RISE("Rise"),
    RAIN("Rain"),
    SPIN("Spin"),
    FLIP("Flip"),
    ZOOM("Zoom"),
    SCATTER("Scatter");

    /** This starting point, as the animation [id] called [name]. */
    fun madeAs(id: String, name: String): MadeArrival {
        val liquid = MadeArrival(id = id, name = name)
        return when (this) {
            LIQUID -> liquid
            // Out of nothing, from the middle, with a bounce.
            POP -> liquid.copy(spreadMs = 380f, move = ArrivalMoves.PLACE, size = 0f, stiffness = 380f, damping = 0.45f, light = 0.5f)
            // Up from below, the foot of the screen first.
            RISE -> liquid.copy(
                start = ArrivalStarts.BOTTOM, spreadMs = 480f, move = ArrivalMoves.BELOW, distance = 110f, size = 0.9f,
                stiffness = 260f, damping = 0.78f, light = 0f,
            )
            // Down from above, the top first, landing with a little bounce.
            RAIN -> liquid.copy(
                start = ArrivalStarts.TOP, spreadMs = 720f, move = ArrivalMoves.ABOVE, distance = 160f, size = 1f,
                stiffness = 320f, damping = 0.5f, light = 0f,
            )
            // Turning in from small, out from the middle.
            SPIN -> liquid.copy(spreadMs = 560f, move = ArrivalMoves.PLACE, size = 0.2f, spin = -180f, stiffness = 200f, damping = 0.7f)
            // Turning over like a door, from the left across.
            FLIP -> liquid.copy(
                start = ArrivalStarts.LEFT, spreadMs = 620f, move = ArrivalMoves.PLACE, size = 1f, flip = ArrivalFlips.SIDE,
                stiffness = 240f, damping = 0.6f, light = 0f,
            )
            // In from outside and from bigger, the edges first.
            ZOOM -> liquid.copy(
                start = ArrivalStarts.EDGES, spreadMs = 400f, move = ArrivalMoves.OUTSIDE, distance = 140f, size = 1.5f,
                stiffness = 300f, damping = 0.9f, light = 0.4f,
            )
            // From the middle, small and turned, in no order.
            SCATTER -> liquid.copy(
                start = ArrivalStarts.SHUFFLE, spreadMs = 650f, move = ArrivalMoves.MIDDLE, distance = 60f, size = 0.4f, spin = 40f,
                stiffness = 340f, damping = 0.5f, light = 0f,
            )
        }
    }

    companion object {
        /** The starting point [design] is, number for number, if it is one. */
        fun of(design: MadeArrival): ArrivalStarter? = entries.firstOrNull { it.madeAs(design.id, design.name) == design }
    }
}
