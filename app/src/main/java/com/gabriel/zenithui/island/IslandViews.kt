package com.gabriel.zenithui.island

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.boundingRect
import androidx.compose.ui.geometry.translate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.gabriel.zenithui.data.BatteryLook
import com.gabriel.zenithui.data.IslandKind
import com.gabriel.zenithui.data.IslandMoment
import com.gabriel.zenithui.data.IslandRules
import com.gabriel.zenithui.data.NotchCard
import com.gabriel.zenithui.data.NotchFit
import com.gabriel.zenithui.data.NotchStatus
import com.gabriel.zenithui.data.NotchStyle
import com.gabriel.zenithui.data.NotificationDots
import com.gabriel.zenithui.data.Playing
import com.gabriel.zenithui.ui.common.LocalMotionLevel
import com.gabriel.zenithui.ui.common.Motion
import com.gabriel.zenithui.ui.common.pressBounce
import com.gabriel.zenithui.ui.theme.GlassColours
import com.gabriel.zenithui.data.GlassTuning
import com.gabriel.zenithui.ui.theme.LocalGlassTuning
import com.gabriel.zenithui.ui.theme.LocalTheme
import com.gabriel.zenithui.ui.theme.drawNotchGlass
import com.gabriel.zenithui.ui.theme.glassColours
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.delay

/**
 * Where this phone's camera is, and everything the island is sized from: in dp, from the top left
 * of the screen. The island is the camera stretched, so all of it follows from the camera, and then
 * from how it was made to fit ([fit]): a little wider or taller, and nudged a few dp at most.
 */
@Immutable
data class IslandGeometry(
    /** The camera's width; 0 on a phone with no camera in the screen. */
    val hole: Dp,
    val holeX: Dp,
    val holeY: Dp,
    val statusBar: Dp,
    val width: Dp,
    val fit: NotchFit = NotchFit(),
) {
    /** The island's height: the camera and a hair round it, so the two read as one thing; then as tall as asked. */
    val height: Dp get() = ((if (hole > 0.dp) (hole + 3.dp).coerceIn(22.dp, 34.dp) else 26.dp) * fit.height).coerceIn(18.dp, 46.dp)

    /**
     * Its top: centred on the camera, or in the middle of the status bar on a phone with none; then
     * nudged as asked, but never off the top of the screen.
     */
    val top: Dp get() = ((if (hole > 0.dp) holeY - height / 2 else ((statusBar - height) / 2).coerceAtLeast(2.dp)) + fit.y.dp).coerceAtLeast(0.dp)

    /** Its middle: the camera's, nudged as asked, and never so far that it leaves the screen. */
    val centreX: Dp get() = ((if (hole > 0.dp) holeX else width / 2) + fit.x.dp).coerceIn(height, (width - height).coerceAtLeast(height))

    /** Kept clear in the middle, for the camera: it, and a little either side of it. */
    val gap: Dp get() = if (hole > 0.dp) hole + 10.dp else 8.dp

    /** An icon or a picture round the camera: the island's height, less a hair at top and bottom. */
    val item: Dp get() = height - 8.dp

    /** From each end to what is in it: what puts an icon in the middle of the island's rounded end. */
    val end: Dp get() = (height - item) / 2

    /** At rest it is the camera and nothing more. */
    val rest: Dp get() = hole

    /** The short pill round the camera that an open card hangs from. */
    val root: Dp get() = gap + height

    /** Where an open card hangs: under the status bar, so none of the phone's own is under it. */
    val cardTop: Dp get() = max(statusBar, top + height) + 7.dp

    val cardWidth: Dp get() = min(width - 20.dp, 420.dp)

    /**
     * The widest the island grows round the camera: a little under half the screen, which leaves
     * the clock on one side and the status icons on the other clear of it, as they sit above it.
     */
    val widest: Dp get() = (max(width * 0.46f, root + height * 2) * fit.width).coerceAtMost((width - 24.dp).coerceAtLeast(root))

    /** The most room words have in one of the island's ends; a longer name is cut short. */
    val words: Dp get() = (widest - gap) / 2 - end - 7.dp

    /**
     * Whether a finger can reach the Notch itself. Android's status bar sits over every app's
     * window and keeps every touch that lands on it; where it reaches below the Notch's middle (on
     * most phones with a camera in the screen it covers all of it: the Galaxy A55's ends 6 dp under
     * its foot), a tap on the Notch goes to the status bar and never to it.
     */
    val reachable: Boolean get() = top + height / 2 >= statusBar + REACH

    /**
     * Where the Notch cannot be reached ([reachable]), a drop hangs from its middle to just under the
     * status bar, for a finger to land on: [DROP] across, its middle [DROP_BELOW] under the status
     * bar's foot, joined to the Notch round the camera by a neck, so the camera stays in the middle
     * of the Notch and the drop is what is tapped. Null where the Notch itself takes a tap.
     */
    val drop: NotchDrop? get() = if (reachable) null else NotchDrop(x = centreX, y = statusBar + DROP_BELOW, size = DROP, statusBar = statusBar)

    companion object {
        /** How far below the status bar the Notch's middle has to be for a finger to reach it. */
        val REACH = 4.dp

        /** The drop: how wide it is, and how far under the status bar's foot its middle is. */
        val DROP = 22.dp
        val DROP_BELOW = 3.dp

        /** A phone like most: a camera of 24 dp in the middle of a status bar of 32 dp. */
        fun typical(width: Dp = 392.dp) = IslandGeometry(hole = 24.dp, holeX = width / 2, holeY = 20.dp, statusBar = 32.dp, width = width)
    }
}

/**
 * The drop that hangs from the Notch where the status bar keeps its taps ([IslandGeometry.drop]),
 * in dp from the top left of the screen: its middle, [x] and [y], and how wide it is, [size].
 */
@Immutable
data class NotchDrop(val x: Dp, val y: Dp, val size: Dp, val statusBar: Dp) {
    val top: Dp get() = y - size / 2
    val foot: Dp get() = y + size / 2

    /**
     * Where a tap lands on it: from the status bar's foot, which keeps every touch above it, to
     * [AROUND] round it, and nowhere else, so the app under it keeps every other touch.
     */
    val tapTop: Dp get() = statusBar
    val tapFoot: Dp get() = foot + AROUND
    val tapWidth: Dp get() = size + AROUND * 2

    companion object {
        /** How far round the drop a tap still lands on it. */
        val AROUND = 10.dp
    }
}

/**
 * The camera's hole, in pixels from the top left of the screen: how wide it is, and where its
 * middle is. Android says where the cut-out round it is in two ways. One is a box round it, which on
 * many phones is looser than the hole: reaching up to the screen's edge, or down to the status bar's
 * foot, so that its middle is not the hole's. The other, from Android 12, is the cut-out's own
 * outline, which is the hole itself. The outline wins whenever it is round, as a camera's hole is,
 * and in the box's place; otherwise the box, with the hole as wide as its narrower side.
 */
@Immutable
data class CameraHole(val size: Float, val x: Float, val y: Float) {
    companion object {
        fun of(outline: Rect?, box: Rect?): CameraHole? {
            val solid = box?.takeIf { it.width > 0f && it.height > 0f }
            val round = outline?.takeIf {
                it.width > 0f && it.height > 0f &&
                    kotlin.math.max(it.width, it.height) <= kotlin.math.min(it.width, it.height) * ROUND &&
                    (solid == null || it.overlaps(solid))
            }
            val hole = round ?: solid ?: return null
            return CameraHole(kotlin.math.min(hole.width, hole.height), hole.center.x, hole.center.y)
        }

        /** How much longer than wide a hole can be and still be taken for round. */
        private const val ROUND = 1.2f
    }
}

/** The camera's hole, from what Android says of [cutout]: its own outline where it gives one, see [CameraHole.of]. */
fun cameraHole(cutout: android.view.DisplayCutout?): CameraHole? {
    if (cutout == null) return null
    val box = cutout.boundingRectTop.takeIf { !it.isEmpty }?.let { Rect(it.left.toFloat(), it.top.toFloat(), it.right.toFloat(), it.bottom.toFloat()) }
    val outline = if (Build.VERSION.SDK_INT >= 31) {
        cutout.cutoutPath?.let { path ->
            val bounds = android.graphics.RectF()
            @Suppress("DEPRECATION")
            path.computeBounds(bounds, true)
            Rect(bounds.left, bounds.top, bounds.right, bounds.bottom)
        }
    } else {
        null
    }
    return CameraHole.of(outline, box)
}

/** This phone's camera and status bar, as the app's own window reports them. */
@Composable
fun rememberIslandGeometry(): IslandGeometry {
    val view = LocalView.current
    val density = LocalDensity.current
    val width = LocalConfiguration.current.screenWidthDp.dp
    var geometry by remember { mutableStateOf(IslandGeometry.typical(width)) }
    LaunchedEffect(view, width) {
        val insets = view.rootWindowInsets ?: return@LaunchedEffect
        val hole = cameraHole(insets.displayCutout)
        val bar = if (Build.VERSION.SDK_INT >= 30) insets.getInsets(android.view.WindowInsets.Type.statusBars()).top else @Suppress("DEPRECATION") insets.systemWindowInsetTop
        geometry = with(density) {
            IslandGeometry(
                hole = (hole?.size ?: 0f).toDp(),
                holeX = hole?.x?.toDp() ?: (width / 2),
                holeY = hole?.y?.toDp() ?: 0.dp,
                statusBar = bar.toDp(),
                width = width,
            )
        }
    }
    return geometry
}

/** Everything the island draws from, at one moment. [kind] null: at rest, the camera alone. */
@Immutable
data class IslandState(
    val kind: IslandKind?,
    val moment: IslandMoment? = null,
    val music: Playing? = null,
    /** A colour from the cover, for the bars and the progress: the music's own. */
    val musicColour: Color? = null,
    val live: NotificationDots.Live? = null,
    /** The running clock, as it reads now. */
    val liveText: String = "",
    /** How full the battery is, in percent. */
    val level: Int = 0,
    /** On the charger: the battery at rest is green. */
    val charging: Boolean = false,
    /** The status icons beside the camera at rest: see [IslandRules.status]. */
    val status: List<NotchStatus> = emptyList(),
    /** The icon and name of the app a notification or a running clock is from. */
    val appIcon: ImageBitmap? = null,
    val appName: String = "",
    /** What goes on beside it, in a bubble split off from it. */
    val secondary: IslandKind? = null,
    /** The icon of what is in the bubble, when it is a running clock. */
    val secondaryIcon: ImageBitmap? = null,
    /** For the status card: the flashlight on, the ringer ("ring", "vibrate", "silent"), how long to full on the charger (-1: not known), battery saver on. */
    val torch: Boolean = false,
    val ringer: String = "ring",
    val fullIn: Long = -1L,
    val saver: Boolean = false,
)

/** What the island's parts do when they are touched. */
class IslandActions(
    val close: () -> Unit = {},
    val openNotification: () -> Unit = {},
    val openLive: () -> Unit = {},
    val openMusic: () -> Unit = {},
    val playPause: () -> Unit = {},
    val next: () -> Unit = {},
    val previous: () -> Unit = {},
    /** The status card's: the flashlight on or off, the ringer on to the next, Android's battery page. */
    val torch: () -> Unit = {},
    val sound: () -> Unit = {},
    val battery: () -> Unit = {},
)

private val INK = Color.White
private val QUIET = Color.White.copy(alpha = 0.6f)
private val ISLAND = Color.Black

val ISLAND_GREEN = Color(0xFF30D158)
val ISLAND_ORANGE = Color(0xFFFF9F0A)
val ISLAND_RED = Color(0xFFFF453A)

/** The music's colour when a song gives none: white, since the island is black in Light and in Dark. */
private val MUSIC_PLAIN = Color.White

/**
 * The island's type: the phone's own sans, as the status bar beside it is set in, whatever font
 * the launcher is in — the island belongs to the phone more than to the home screen.
 */
private val ISLAND_FONT = FontFamily.SansSerif

/** What all words on the island start from: that sans, set close, at its natural line height. */
private val ISLAND_TEXT = TextStyle(fontFamily = ISLAND_FONT, letterSpacing = 0.sp)

/** A message read on its card; measured in the same style, so the card is as tall as it needs. */
private val READ_TEXT = TextStyle(fontFamily = ISLAND_FONT, fontSize = 14.sp, lineHeight = 19.sp, letterSpacing = 0.sp)

/** The card's room beside a message: its edges, the app's icon, and the space after it. */
private val READ_SIDES = 86.dp

/** Words round the camera: small and firm, with figures all one width, so a clock does not shuffle. */
@Composable
private fun sideText(): TextStyle = TextStyle(
    fontFamily = ISLAND_FONT,
    fontSize = 12.5.sp,
    fontWeight = FontWeight.SemiBold,
    fontFeatureSettings = "tnum",
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

/** The island's spring: quick, and just enough past its mark to feel alive. */
private fun <T> islandSpring(stiff: Float = 230f, damping: Float = 0.78f) = spring<T>(dampingRatio = damping, stiffness = stiff)

/** The colour of a running clock: a call's green, anything else's orange. */
private fun liveColour(live: NotificationDots.Live?): Color = if (live?.call == true) ISLAND_GREEN else ISLAND_ORANGE

/** The ringer's words and colour. */
private fun ringerLook(mode: String): Pair<String, Color> = when (mode) {
    "silent" -> "Silent" to ISLAND_RED
    "vibrate" -> "Vibrate" to INK
    else -> "Ring" to INK
}

// ---------------------------------------------------------------------- round the camera

/**
 * What the Notch's windows share as it moves, so that what is drawn half in one and half in another
 * is one shape: how wide and tall the pill is now, how far the drop has run out of it, and whether
 * the card's window is drawing all of it ([covered]). The pill's window moves them; the drop's
 * window and the card follow them.
 */
@Stable
class NotchMotion {
    var width by mutableStateOf(0.dp)
    var height by mutableStateOf(0.dp)

    /** How far the drop has run out of the Notch: 0, not at all; 1, hanging where it hangs. */
    var drip by mutableFloatStateOf(0f)

    /** The card is up, in a window of its own, and draws the Notch with it: the others keep out of sight. */
    var covered by mutableStateOf(false)

    /** A finger is on the drop. */
    var pressed by mutableStateOf(false)

    /** How much a finger on it has pressed it in: 1, not at all. The pill and the drop both give. */
    var squeeze by mutableFloatStateOf(1f)
}

/** [px] made even, so a window that wide sits exactly in the middle of a screen an even number of pixels wide. */
private fun even(px: Int): Int = px + (px and 1)

/** The Notch's window's top, in pixels: where the pill's top is. */
internal fun IslandGeometry.topPx(density: Float): Int = (top.value * density).roundToInt()

/**
 * In pixels, where the Notch's own window ends and the drop's begins: the status bar's foot, which
 * keeps every touch above it, or the pill's, if that is lower. Each window draws the part of the
 * Notch on its side of it, so the two never draw the same pixel twice.
 */
internal fun IslandGeometry.splitPx(density: Float): Int =
    kotlin.math.max((statusBar.value * density).roundToInt(), ((top + height).value * density).roundToInt())

/** The drop's window: how wide, in pixels, even, as the Notch's own is. */
internal fun NotchDrop.windowWidthPx(density: Float): Int = even((tapWidth.value * density).roundToInt())

/** The drop's window: how tall, in pixels, from where the Notch's own window ends. */
internal fun NotchDrop.windowHeightPx(geometry: IslandGeometry, density: Float): Int =
    ((tapFoot.value * density).roundToInt() - geometry.splitPx(density)).coerceAtLeast(1)

/**
 * The Notch as one shape, in pixels: the pill round the camera, and, if there is one, the drop
 * hanging from its middle, joined to it by a neck that widens into each with a curve, the way a
 * drop of water hangs from a tap. x is from the camera's middle, y from the top of the screen, so
 * each of the Notch's windows, drawing the part of it that is theirs, draws the same shape.
 */
@Immutable
internal data class NotchFigure(val pill: RoundRect, val drop: Offset?, val dropRadius: Float, val fillet: Float, val lit: Rect) {

    fun outline(): Path {
        val shape = Path().apply { addRoundRect(pill) }
        if (drop == null || dropRadius < 0.5f) return shape
        val round = Path().apply { addOval(Rect(drop, dropRadius)) }
        val joined = Path().apply { op(shape, round, PathOperation.Union) }
        val neck = neck(drop) ?: return joined
        return Path().apply { op(joined, neck, PathOperation.Union) }
    }

    /**
     * Where the drop meets the pill's foot: a curve of [fillet] on each side, touching the pill's
     * foot and the drop's round, so the two run into each other as water does.
     */
    private fun neck(at: Offset): Path? {
        val foot = pill.bottom
        val reach = dropRadius + fillet
        val below = at.y - (foot + fillet)
        if (fillet < 0.5f || below >= reach || below <= -reach) return null
        val dx = sqrt(reach * reach - below * below)
        // The curves have to meet the pill where its foot is flat.
        if (dx > pill.width / 2f - pill.height / 2f) return null
        val k = dropRadius / reach
        val body = Path().apply {
            moveTo(at.x - dx, foot - 1f)
            lineTo(at.x + dx, foot - 1f)
            lineTo(at.x + dx * k, at.y - below * k)
            lineTo(at.x, kotlin.math.max(at.y, foot + 1f))
            lineTo(at.x - dx * k, at.y - below * k)
            close()
        }
        val curves = Path().apply {
            addOval(Rect(Offset(at.x - dx, foot + fillet), fillet))
            addOval(Rect(Offset(at.x + dx, foot + fillet), fillet))
        }
        return Path().apply { op(body, curves, PathOperation.Difference) }
    }
}

/**
 * The Notch's shape for [geometry], its pill [width] by [height] now, and its drop [drip] of the way
 * out: see [NotchFigure]. The drop runs out of the pill's foot, growing as it falls to where it hangs.
 * [squeeze] below 1 is a finger pressing it: the pill and the drop give a little, each round its middle.
 */
internal fun notchFigure(geometry: IslandGeometry, width: Dp, height: Dp, drip: Float, density: Density, squeeze: Float = 1f): NotchFigure = with(density) {
    val top = geometry.topPx(this.density).toFloat() + ((geometry.height - height * squeeze) / 2).toPx()
    val half = width.toPx() * squeeze / 2f
    val tall = height.toPx() * squeeze
    val pill = RoundRect(-half, top, half, top + tall, CornerRadius(tall / 2f))
    val drop = geometry.drop
    if (drop == null || drip <= 0.001f) return NotchFigure(pill, null, 0f, 0f, pill.boundingRect)
    // Lit as one pane with the drop, reaching down as it runs out, so the light never jumps.
    val lit = Rect(-half, top, half, top + tall + (drop.foot.toPx() - (top + tall)).coerceAtLeast(0f) * drip.coerceIn(0f, 1f))
    val radius = drop.size.toPx() / 2f * drip * squeeze
    // From inside the pill's foot, where it is out of sight, to where it hangs.
    val from = pill.bottom - radius
    val y = from + (drop.y.toPx() - from) * drip
    val gap = y - radius - pill.bottom
    val fillet = kotlin.math.max(DROP_FILLET.toPx() * drip.coerceIn(0f, 1f), gap / 2f * 1.1f)
    NotchFigure(pill, Offset((drop.x - geometry.centreX).toPx(), y), radius, fillet, lit)
}

/** The curve where the drop meets the Notch, at its least. */
private val DROP_FILLET = 5.dp

/**
 * Draws [figure] in [style]: the camera's own black, or dark glass lit at its edge in the theme's
 * light (see drawNotchGlass), with a well round the camera at [camera], [cameraRadius] across. In
 * the figure's own space: the caller moves it to where its window is.
 */
internal fun DrawScope.drawNotch(
    figure: NotchFigure,
    style: NotchStyle,
    colours: GlassColours,
    tuning: GlassTuning,
    camera: Offset?,
    cameraRadius: Float,
    smoke: Float = NOTCH_SMOKE,
) {
    val outline = figure.outline()
    when (style) {
        NotchStyle.BLACK -> drawPath(outline, ISLAND)
        NotchStyle.GLASS -> drawNotchGlass(outline, figure.lit, smoke, colours, tuning, camera, cameraRadius, shadow = 1f)
    }
}

/** How dark the glass Notch's face is: the app under it shows through, faintly; the card's, over more words, a little less. */
internal const val NOTCH_SMOKE = 0.76f
internal const val CARD_SMOKE = 0.88f

/** A small arrow pointing down, in the drop: it opens. */
private fun DrawScope.drawChevron(at: Offset, colour: Color) {
    val w = 4.dp.toPx()
    val h = 2.2.dp.toPx()
    val path = Path().apply {
        moveTo(at.x - w, at.y - h / 2f)
        lineTo(at.x, at.y + h / 2f)
        lineTo(at.x + w, at.y - h / 2f)
    }
    drawPath(path, colour, style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * The island round the camera, in a window over every app. At rest it is exactly the camera, black
 * on black, so it is not there, or, with the pill at rest on, a small pill round it with the battery
 * and a status icon or two; for what is going on it grows out of it, wider and a hair taller, with
 * what it shows in its two rounded ends, either side of the camera, and nothing over it.
 *
 * Where the phone's status bar keeps the taps on it ([IslandGeometry.drop]), [drop] lets a drop run
 * out of its middle to just under the status bar, for a finger to land on; the camera stays in the
 * middle of the pill. The drop's own window (see [IslandDrop]) draws the part of it below the status
 * bar and takes its taps; this one draws the rest. They share how it moves in [motion].
 *
 * Its window keeps one size while it moves: it grows at once and shrinks only once the pill has
 * settled, so it is not laid out again on every frame of a spring.
 */
@Composable
fun IslandCompact(
    state: IslandState,
    geometry: IslandGeometry,
    motion: NotchMotion,
    onTap: () -> Unit,
    onHold: () -> Unit,
    modifier: Modifier = Modifier,
    onBubble: () -> Unit = onTap,
    style: NotchStyle = NotchStyle.BLACK,
    drop: Boolean = false,
    visible: Boolean = true,
) {
    val reduced = LocalMotionLevel.current.reduced
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val text = sideText()
    fun wide(words: String): Dp = with(density) { measurer.measure(words, text, maxLines = 1).size.width.toDp() }
    val kind = state.kind
    val item = geometry.item
    // How wide each end has to be for what is in it; the island is as wide as both, either side
    // of the camera, so it stays centred on it.
    val (lead, trail) = when (kind) {
        IslandKind.MUSIC -> item to item
        IslandKind.LIVE -> item to wide(state.liveText)
        IslandKind.NOTIFICATION -> item to min(wide(sender(state)), geometry.words)
        IslandKind.RINGER -> item to wide(ringerLook(state.moment?.text.orEmpty()).first)
        IslandKind.PLUGGED -> wide("Charging") to (BATTERY_WIDE + 5.dp + wide("${state.moment?.level ?: state.level}%"))
        IslandKind.IDLE -> statusWidth(state.status, item) to RESTING_BATTERY_WIDE
        else -> 0.dp to 0.dp
    }
    val side = min(geometry.end + max(lead, trail) + 7.dp, (geometry.widest - geometry.gap) / 2)
    val natural = when (kind) {
        // At rest, as small as the battery and the status icons let it be.
        IslandKind.IDLE -> max(geometry.gap + side * 2, max(geometry.root + geometry.height * 0.6f, geometry.height * 2.6f))
        else -> geometry.gap + side * 2
    }
    val targetW = when (kind) {
        null -> geometry.rest
        // As wide as it was made to fit, but never so narrow that what is in its ends is cut.
        else -> min(max(natural * geometry.fit.width, geometry.gap + (geometry.end + max(lead, trail)) * 2), geometry.widest)
    }
    val targetH = if (kind == null) geometry.rest else geometry.height
    val width by animateDpAsState(targetW, if (reduced) tween(Motion.REDUCED_MS) else islandSpring(230f, 0.76f), label = "islandWidth")
    val height by animateDpAsState(targetH, if (reduced) tween(Motion.REDUCED_MS) else islandSpring(300f, 0.86f), label = "islandHeight")
    val hangs = drop && geometry.drop != null && kind != null
    val drip by animateFloatAsState(
        if (hangs) 1f else 0f,
        if (reduced) tween(Motion.REDUCED_MS) else if (hangs) islandSpring(210f, 0.62f) else spring(dampingRatio = 1f, stiffness = 520f),
        label = "islandDrip",
    )
    var pressed by remember { mutableStateOf(false) }
    // A finger on the pill, or on the drop in its own window: the Notch gives a little, all of it.
    val squeeze by animateFloatAsState(if (pressed || motion.pressed) 0.94f else 1f, Motion.press(), label = "islandPress")
    // Handed to the drop's window and the card, which draw the same shape from them. Read here, so
    // each frame of any of them comes back through here and is handed on before it is drawn.
    val nowWidth = width
    val nowHeight = height
    val nowDrip = drip
    val nowSqueeze = squeeze
    SideEffect {
        motion.width = nowWidth
        motion.height = nowHeight
        motion.drip = nowDrip
        motion.squeeze = nowSqueeze
    }
    val bubble by animateFloatAsState(
        if (state.secondary != null) 1f else 0f,
        if (reduced) tween(Motion.REDUCED_MS) else islandSpring(260f, 0.66f),
        label = "islandBubble",
    )
    val bubbleSide = (geometry.height + 6.dp) * bubble
    val tap by rememberUpdatedState(onTap)
    val hold by rememberUpdatedState(onHold)
    val bubbleTap by rememberUpdatedState(onBubble)
    val colours = LocalTheme.current.glassColours()
    val tuning = LocalGlassTuning.current

    // The window keeps one size while the pill moves inside it: as wide as it is about to be at once,
    // and narrower only once it has settled there.
    val wants = targetW + if (state.secondary != null) (geometry.height + 6.dp) * 2 else 0.dp
    var frame by remember { mutableStateOf(wants) }
    LaunchedEffect(wants) {
        if (wants >= frame) {
            frame = wants
        } else {
            delay(FRAME_SETTLE_MS)
            frame = wants
        }
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(tween(220)), exit = fadeOut(tween(180)), modifier = modifier) {
      CompositionLocalProvider(LocalTextStyle provides ISLAND_TEXT) {
        Box(
            Modifier
                .layout { measurable, _ ->
                    // A little room either side, inside the status bar, for the glass's shadow.
                    val wide = even((frame + NOTCH_ROOM * 2).roundToPx())
                    val tall = if (geometry.drop != null) {
                        geometry.splitPx(density.density) - geometry.topPx(density.density)
                    } else {
                        geometry.height.roundToPx()
                    }.coerceAtLeast(1)
                    val placeable = measurable.measure(Constraints.fixed(wide, tall))
                    layout(wide, tall) { placeable.place(0, 0) }
                }
                // What is below it is the drop's window's to draw: as a window clips, so does this,
                // in Settings' preview, where the two are in one.
                .clipToBounds()
                .drawBehind {
                    if (motion.covered) return@drawBehind
                    val figure = notchFigure(geometry, motion.width, motion.height, motion.drip, this, motion.squeeze)
                    translate(size.width / 2f, -geometry.topPx(density.density).toFloat()) {
                        val camera = Offset((geometry.holeX - geometry.centreX).toPx(), geometry.holeY.toPx())
                        drawNotch(figure, style, colours, tuning, camera.takeIf { geometry.hole > 0.dp }, geometry.hole.toPx() / 2f)
                    }
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            Row(verticalAlignment = Alignment.Top, modifier = Modifier.graphicsLayer { alpha = if (motion.covered) 0f else 1f }) {
                // As wide as the bubble on the right, so the island itself stays on the camera.
                Spacer(Modifier.width(bubbleSide))
                Box(
                    Modifier
                        .padding(top = ((geometry.height - height) / 2).coerceAtLeast(0.dp))
                        .size(width, height)
                        .graphicsLayer {
                            scaleX = squeeze
                            scaleY = squeeze
                        }
                        .clip(RoundedCornerShape(50))
                        .pointerInput(kind != null) {
                            if (kind == null) return@pointerInput
                            detectTapGestures(
                                onPress = {
                                    pressed = true
                                    tryAwaitRelease()
                                    pressed = false
                                },
                                onTap = { tap() },
                                onLongPress = { hold() },
                            )
                        }
                        .semantics {
                            if (kind != null) {
                                role = Role.Button
                                contentDescription = "Zenith Notch: open"
                            }
                        },
                ) {
                    AnimatedContent(
                        targetState = kind,
                        transitionSpec = {
                            if (reduced) {
                                fadeIn(tween(Motion.REDUCED_MS)) togetherWith fadeOut(tween(Motion.REDUCED_MS))
                            } else {
                                // In once the island has made room for it; out before it shrinks.
                                (fadeIn(tween(200, delayMillis = 110)) + scaleIn(tween(320, delayMillis = 80), initialScale = 0.82f)) togetherWith fadeOut(tween(100))
                            }
                        },
                        label = "islandSides",
                    ) { what ->
                        val blur by transition.animateDp(label = "islandSidesBlur") { if (it == EnterExitState.Visible || reduced) 0.dp else 6.dp }
                        Box(Modifier.fillMaxSize().blur(blur)) {
                            Sides(what, state, geometry)
                        }
                    }
                }
                Box(Modifier.width(bubbleSide).height(geometry.height), contentAlignment = Alignment.CenterEnd) {
                    if (bubble > 0.01f) {
                        Box(
                            Modifier
                                .graphicsLayer {
                                    scaleX = bubble
                                    scaleY = bubble
                                    // Out of the island's side, as if it had come away from it.
                                    translationX = -(1f - bubble) * geometry.height.toPx()
                                    alpha = bubble.coerceIn(0f, 1f)
                                }
                                .size(geometry.height)
                                .drawBehind {
                                    val ball = RoundRect(0f, 0f, size.width, size.height, CornerRadius(size.width / 2f))
                                    val figure = NotchFigure(ball, null, 0f, 0f, ball.boundingRect)
                                    drawNotch(figure, style, colours, tuning, null, 0f)
                                }
                                .pointerInput(state.secondary) {
                                    // The bubble opens what is in it.
                                    if (state.secondary == null) return@pointerInput
                                    detectTapGestures(onTap = { bubbleTap() })
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            when (state.secondary) {
                                IslandKind.MUSIC -> Bars(state.musicColour ?: MUSIC_PLAIN, state.music?.playing == true, geometry.item * 0.62f)
                                IslandKind.LIVE -> LiveMark(state.live, state.secondaryIcon, geometry.item * 0.82f)
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
      }
    }
}

/** How long the Notch's window waits, once the pill is smaller, before it is made smaller too. */
private const val FRAME_SETTLE_MS = 700L

/** Room either side of the pill in its window, for the glass's soft shadow. */
private val NOTCH_ROOM = 8.dp

/**
 * The drop that hangs from the Notch where the phone's status bar keeps the taps on the Notch for
 * itself (see [IslandGeometry.drop]), in a small window of its own just under the status bar: it
 * draws the part of the Notch's shape that is below the status bar, a small arrow in the drop, and
 * takes the taps that land on it or a little round it, and no others. It follows the pill's window
 * in [motion]: how far it has run out, and how wide the pill is.
 */
@Composable
fun IslandDrop(
    geometry: IslandGeometry,
    motion: NotchMotion,
    onTap: () -> Unit,
    onHold: () -> Unit,
    modifier: Modifier = Modifier,
    style: NotchStyle = NotchStyle.BLACK,
    visible: Boolean = true,
) {
    val drop = geometry.drop ?: return
    val density = LocalDensity.current
    // Out of sight with the Notch's own window, at the same pace (see IslandCompact).
    val seen by animateFloatAsState(if (visible) 1f else 0f, tween(if (visible) 220 else 180), label = "dropSeen")
    val colours = LocalTheme.current.glassColours()
    val tuning = LocalGlassTuning.current
    val tap by rememberUpdatedState(onTap)
    val hold by rememberUpdatedState(onHold)
    val lit by animateFloatAsState(if (motion.pressed) 1f else 0f, tween(if (motion.pressed) 60 else 280), label = "dropLit")
    fun ready() = motion.drip > 0.6f && !motion.covered
    Box(
        modifier
            .layout { measurable, _ ->
                val wide = drop.windowWidthPx(density.density)
                val tall = drop.windowHeightPx(geometry, density.density)
                val placeable = measurable.measure(Constraints.fixed(wide, tall))
                layout(wide, tall) { placeable.place(0, 0) }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        if (!ready()) return@detectTapGestures
                        motion.pressed = true
                        tryAwaitRelease()
                        motion.pressed = false
                    },
                    onTap = { if (ready()) tap() },
                    onLongPress = { if (ready()) hold() },
                )
            }
            .semantics {
                role = Role.Button
                contentDescription = "Zenith Notch: open"
            }
            .clipToBounds()
            .graphicsLayer { alpha = seen }
            .drawBehind {
                if (motion.covered || motion.drip <= 0.001f) return@drawBehind
                val figure = notchFigure(geometry, motion.width, motion.height, motion.drip, this, motion.squeeze)
                translate(size.width / 2f, -geometry.splitPx(density.density).toFloat()) {
                    drawNotch(figure, style, colours, tuning, null, 0f)
                    val at = figure.drop ?: return@translate
                    val ink = if (style == NotchStyle.GLASS) 0.78f else 0.55f
                    drawChevron(Offset(at.x, at.y + 0.5.dp.toPx()), Color.White.copy(alpha = ((ink + (1f - ink) * lit) * motion.drip.coerceIn(0f, 1f))))
                }
            },
    )
}

/** Who a notification is from, as short as it goes. */
private fun sender(state: IslandState): String = state.moment?.title.orEmpty().ifBlank { state.appName }

/** What is in the island's two ends, for [kind]. */
@Composable
private fun Sides(kind: IslandKind?, state: IslandState, geometry: IslandGeometry) {
    val item = geometry.item
    val style = sideText()
    Box(Modifier.fillMaxSize().padding(horizontal = geometry.end)) {
        val start = Modifier.align(Alignment.CenterStart)
        val end = Modifier.align(Alignment.CenterEnd)
        when (kind) {
            IslandKind.MUSIC -> {
                Box(start) { Cover(state.music?.art, item, item * 0.3f, state.musicColour ?: MUSIC_PLAIN) }
                Box(end.padding(end = 2.dp)) { Bars(state.musicColour ?: MUSIC_PLAIN, state.music?.playing == true, item * 0.86f) }
            }
            IslandKind.LIVE -> {
                Box(start) { LiveMark(state.live, state.appIcon, item) }
                Text(state.liveText, style = style, color = liveColour(state.live), maxLines = 1, modifier = end.padding(end = 3.dp))
            }
            IslandKind.NOTIFICATION -> {
                Box(start) { AppMark(state.appIcon, item) }
                Text(
                    sender(state),
                    style = style,
                    color = INK,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = end.padding(end = 3.dp).widthIn(max = geometry.words),
                )
            }
            IslandKind.RINGER -> {
                val (word, colour) = ringerLook(state.moment?.text.orEmpty())
                Box(start) { Bell(state.moment?.text.orEmpty(), colour, item * 0.82f) }
                Text(word, style = style, color = colour, maxLines = 1, modifier = end.padding(end = 3.dp))
            }
            IslandKind.PLUGGED -> {
                val level = state.moment?.level ?: state.level
                Text("Charging", style = style, color = INK, maxLines = 1, modifier = start.padding(start = 3.dp))
                Row(end.padding(end = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$level%", style = style, color = ISLAND_GREEN, maxLines = 1)
                    Spacer(Modifier.width(5.dp))
                    Battery(level, ISLAND_GREEN)
                }
            }
            IslandKind.IDLE -> {
                // At rest: the status icons on the camera's left, the battery on its right.
                Row(start.padding(start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    state.status.forEachIndexed { index, which ->
                        if (index > 0) Spacer(Modifier.width(STATUS_GAP))
                        StatusIcon(which, item * STATUS_SHARE)
                    }
                }
                Box(end.padding(end = 3.dp)) {
                    RestingBattery(state.level, batteryColour(IslandRules.battery(state.level, state.charging)))
                }
            }
            else -> Unit
        }
    }
}

// ---------------------------------------------------------------------- the card it opens into

/**
 * A card opened from the island: it grows out of the Notch as it was ([motion]: the pill, and the
 * drop if one hung from it) and drops below the status bar, still joined to it by a neck — one shape,
 * as if it had run out of the camera — with what is in it coming into focus once there is room. A
 * tap on the card opens what it is about; anywhere else closes it. [open] false folds it back into
 * the Notch as it is, and then [onClosed].
 *
 * It is drawn in a window of its own. Until that window is on screen it draws nothing and says so
 * with [onReady]; from the frame the Notch's own windows hand it the Notch ([NotchMotion.covered]),
 * it draws all of it and they draw none, so the two are never seen at once: glass, which the app
 * shows through, would show a darker patch with two rims.
 */
@Composable
fun IslandCard(
    state: IslandState,
    geometry: IslandGeometry,
    motion: NotchMotion,
    open: Boolean,
    actions: IslandActions,
    onClosed: () -> Unit,
    modifier: Modifier = Modifier,
    style: NotchStyle = NotchStyle.BLACK,
    onReady: () -> Unit = {},
) {
    val reduced = LocalMotionLevel.current.reduced
    val progress = remember { Animatable(0f) }
    val closed by rememberUpdatedState(onClosed)
    val ready by rememberUpdatedState(onReady)
    LaunchedEffect(Unit) {
        // Two frames: the window is on screen, and has drawn.
        withFrameNanos { }
        withFrameNanos { }
        ready()
    }
    val shown = motion.covered
    LaunchedEffect(open, shown) {
        if (open && !shown) return@LaunchedEffect
        if (reduced) {
            progress.animateTo(if (open) 1f else 0f, tween(Motion.REDUCED_MS))
        } else {
            progress.animateTo(if (open) 1f else 0f, if (open) islandSpring(220f, 0.8f) else spring(dampingRatio = 1f, stiffness = 420f))
        }
        if (!open) closed()
    }
    val kind = state.kind
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val colours = LocalTheme.current.glassColours()
    val tuning = LocalGlassTuning.current
    val message = if (kind == IslandKind.NOTIFICATION) state.moment?.text.orEmpty() else ""
    val lines = remember(message, geometry.cardWidth, density) {
        if (message.isBlank()) {
            0
        } else {
            val room = with(density) { (geometry.cardWidth - READ_SIDES).roundToPx() }.coerceAtLeast(1)
            measurer.measure(message, READ_TEXT, maxLines = 3, constraints = Constraints(maxWidth = room)).lineCount
        }
    }
    val height = when (kind?.card) {
        NotchCard.MUSIC -> 158.dp
        NotchCard.LIVE -> 100.dp
        NotchCard.READ -> max(72.dp, 68.dp + 19.dp * lines)
        NotchCard.STATUS -> 96.dp
        null -> 132.dp
    }
    val cardW = geometry.cardWidth
    val left = (geometry.centreX - cardW / 2).coerceIn(10.dp, (geometry.width - 10.dp - cardW).coerceAtLeast(10.dp))
    val target = DpRect(left, geometry.cardTop, left + cardW, geometry.cardTop + height)
    val p = progress.value
    val content = ((p - 0.5f) / 0.5f).coerceIn(0f, 1f)

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(target) {
                // Anywhere but the card closes it, the island included.
                detectTapGestures { at ->
                    val inside = with(density) { at.x in target.left.toPx()..target.right.toPx() && at.y in target.top.toPx()..target.bottom.toPx() }
                    if (!inside) actions.close()
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (!motion.covered) return@Canvas
            val centre = geometry.centreX.toPx()
            // Where it starts: the Notch as it is, drawn as its own windows draw it.
            val start = notchFigure(geometry, motion.width, motion.height, motion.drip, this, motion.squeeze)
            val camera = Offset((geometry.holeX - geometry.centreX).toPx(), geometry.holeY.toPx()).takeIf { geometry.hole > 0.dp }
            translate(left = centre) {
                if (p <= 0.0005f) {
                    drawNotch(start, style, colours, tuning, camera, geometry.hole.toPx() / 2f)
                    return@translate
                }
                val card = cardBody(start, target, centre, p, this)
                val rootW = mix(start.pill.width, geometry.root.toPx(), p.coerceIn(0f, 1f))
                val rootH = mix(start.pill.height, geometry.height.toPx(), p.coerceIn(0f, 1f))
                val rootTop = geometry.topPx(density.density) + (geometry.height.toPx() - rootH) / 2f
                val root = RoundRect(-rootW / 2f, rootTop, rootW / 2f, rootTop + rootH, CornerRadius(rootH / 2f))
                val shape = silhouette(root, card, geometry.hole.toPx(), this)
                val lift = p.coerceIn(0f, 1f)
                when (style) {
                    NotchStyle.BLACK -> {
                        // A soft shadow under the card lifts it off a pale app; a hairline at its
                        // edge marks it on a dark one, in every theme: the Notch is the camera's black.
                        for (step in 1..4) {
                            val spread = step * 3.dp.toPx()
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.07f * lift / step),
                                topLeft = Offset(card.left - spread, card.top - spread + step * 2.dp.toPx()),
                                size = Size(card.width + spread * 2, card.height + spread * 2),
                                cornerRadius = CornerRadius(card.topLeftCornerRadius.x + spread),
                            )
                        }
                        drawPath(shape, ISLAND)
                        drawPath(shape, Color.White.copy(alpha = 0.09f * lift), style = Stroke(1.dp.toPx()))
                    }
                    NotchStyle.GLASS -> {
                        val lit = Rect(kotlin.math.min(root.left, card.left), root.top, kotlin.math.max(root.right, card.right), kotlin.math.max(root.bottom, card.bottom))
                        drawNotchGlass(shape, lit, mix(NOTCH_SMOKE, CARD_SMOKE, lift), colours, tuning, camera, geometry.hole.toPx() / 2f, shadow = 1f + lift)
                    }
                }
            }
        }
        // What is in the card, at its full size, seen only inside the card as it grows.
        CompositionLocalProvider(LocalTextStyle provides ISLAND_TEXT) {
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (!motion.covered || p <= 0.0005f) return@drawWithContent
                    // Seen through the card's own shape as it grows: the one the canvas draws.
                    val centre = geometry.centreX.toPx()
                    val start = notchFigure(geometry, motion.width, motion.height, motion.drip, this, motion.squeeze)
                    val clip = Path().apply { addRoundRect(cardBody(start, target, centre, p, this@drawWithContent).translate(Offset(centre, 0f))) }
                    clipPath(clip) { this@drawWithContent.drawContent() }
                },
        ) {
            Box(
                Modifier
                    .offset(target.left, target.top)
                    .size(target.right - target.left, height)
                    .graphicsLayer {
                        alpha = content
                        val scale = 0.95f + 0.05f * content
                        scaleX = scale
                        scaleY = scale
                    }
                    .blur(10.dp * (1f - content)),
            ) {
                when (kind?.card) {
                    NotchCard.MUSIC -> MusicCard(state, actions)
                    NotchCard.LIVE -> LiveCard(state, actions)
                    NotchCard.READ -> ReadCard(state, actions)
                    NotchCard.STATUS -> StatusCard(state, actions)
                    null -> Unit
                }
            }
        }
        }
    }
}

/** A rectangle in dp. */
@Immutable
private data class DpRect(val left: Dp, val top: Dp, val right: Dp, val bottom: Dp)

private fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/**
 * The card's own body [p] of the way open, in the Notch's figure space (see [NotchFigure]): from the
 * drop if one hung from the Notch, or else from the pill, to [target], its corners rounding from the
 * one's to the card's.
 */
private fun cardBody(start: NotchFigure, target: DpRect, centre: Float, p: Float, density: androidx.compose.ui.unit.Density): RoundRect = with(density) {
    val from = start.drop?.let { Rect(it, start.dropRadius) } ?: start.pill.boundingRect
    val fromCorner = start.drop?.let { start.dropRadius } ?: (start.pill.height / 2f)
    val to = Rect(target.left.toPx() - centre, target.top.toPx(), target.right.toPx() - centre, target.bottom.toPx())
    val body = Rect(mix(from.left, to.left, p), mix(from.top, to.top, p), mix(from.right, to.right, p), mix(from.bottom, to.bottom, p))
    val corner = mix(fromCorner, 30.dp.toPx(), p.coerceIn(0f, 1f))
    RoundRect(body, CornerRadius(corner.coerceAtMost(body.height / 2f).coerceAtLeast(0f)))
}

/**
 * The open island as one shape: the short pill round the camera ([root]), the [card] below it, and,
 * once the card has dropped clear, a neck joining them that widens into each with a curve, the way
 * a drop of water hangs from a tap. [hole] is the camera's width, which the neck is at its least.
 */
private fun silhouette(root: RoundRect, card: RoundRect, hole: Float, density: androidx.compose.ui.unit.Density): Path = with(density) {
    val cx = (root.left + root.right) / 2f
    val rootBottom = root.bottom
    val rootPath = Path().apply { addRoundRect(root) }
    val body = Path().apply { addRoundRect(card) }
    var shape = Path().apply { op(rootPath, body, PathOperation.Union) }
    val cardTop = card.top
    val gap = cardTop - rootBottom
    if (gap > 0.5f) {
        val half = kotlin.math.min(hole.coerceAtLeast(root.height * 0.6f), card.width * 0.6f) / 2f
        val r = (gap / 2f).coerceAtMost(6.dp.toPx())
        val neck = Path().apply {
            addRect(Rect(cx - half, rootBottom - 1f, cx + half, cardTop + 1f))
            // The curves where the neck meets the card, and where it meets the pill.
            for ((x, y, sx, sy) in listOf(
                Quad(cx - half, cardTop, -1f, -1f), Quad(cx + half, cardTop, 1f, -1f),
                Quad(cx - half, rootBottom, -1f, 1f), Quad(cx + half, rootBottom, 1f, 1f),
            )) {
                val box = Path().apply {
                    addRect(Rect(minOf(x, x + sx * r), minOf(y, y + sy * r), maxOf(x, x + sx * r), maxOf(y, y + sy * r)))
                }
                val round = Path().apply { addOval(Rect(Offset(x + sx * r, y + sy * r), r)) }
                val fillet = Path().apply { op(box, round, PathOperation.Difference) }
                op(this, fillet, PathOperation.Union)
            }
        }
        shape = Path().apply { op(shape, neck, PathOperation.Union) }
    }
    shape
}

private data class Quad(val a: Float, val b: Float, val c: Float, val d: Float)

/** Music, opened: the cover, the song, how far through, and the three buttons. */
@Composable
private fun MusicCard(state: IslandState, actions: IslandActions) {
    val music = state.music
    val colour = state.musicColour ?: MUSIC_PLAIN
    Column(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { actions.openMusic() }) {
                Cover(music?.art, 52.dp, 12.dp, colour)
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(music?.title.orEmpty().ifEmpty { "Nothing playing" }, color = INK, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(1.dp))
                Text(music?.artist.orEmpty(), color = QUIET, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Bars(colour, music?.playing == true, 20.dp)
        }
        Spacer(Modifier.height(14.dp))
        Progress(music, colour)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Control(Icons.Rounded.SkipPrevious, "Back", music?.canGoBack != false, actions.previous, 30.dp)
            Spacer(Modifier.width(34.dp))
            Control(if (music?.playing == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (music?.playing == true) "Pause" else "Play", true, actions.playPause, 40.dp)
            Spacer(Modifier.width(34.dp))
            Control(Icons.Rounded.SkipNext, "Next", music?.canSkip != false, actions.next, 30.dp)
        }
    }
}

/** How far through the song: a thin line in the music's colour, and the time gone and the time left. */
@Composable
private fun Progress(music: Playing?, colour: Color) {
    val along by produceState(0L, music) {
        while (true) {
            value = music?.positionNow() ?: 0L
            if (music?.playing != true) break
            delay(500)
        }
    }
    val length = music?.duration ?: 0L
    val share = if (length > 0L) (along.toFloat() / length).coerceIn(0f, 1f) else 0f
    Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        drawRoundRect(Color.White.copy(alpha = 0.18f), size = size, cornerRadius = CornerRadius(size.height / 2f))
        drawRoundRect(colour, size = Size(size.width * share, size.height), cornerRadius = CornerRadius(size.height / 2f))
    }
    Spacer(Modifier.height(5.dp))
    Row(Modifier.fillMaxWidth()) {
        val style = TextStyle(fontSize = 11.sp, fontFeatureSettings = "tnum", color = QUIET, fontFamily = ISLAND_FONT)
        Text(minutes(along), style = style)
        Spacer(Modifier.weight(1f))
        Text(if (length > 0L) "−" + minutes(length - along) else "", style = style)
    }
}

private fun minutes(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0L)) / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
private fun Control(icon: androidx.compose.ui.graphics.vector.ImageVector, said: String, enabled: Boolean, onClick: () -> Unit, size: Dp) {
    Box(
        Modifier
            .size(size + 14.dp)
            .pressBounce(enabled = enabled)
            .clip(CircleShape)
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = said, tint = if (enabled) INK else INK.copy(alpha = 0.3f), modifier = Modifier.size(size))
    }
}

/** A running clock, opened: whose it is, and the time, large. A tap opens the app. */
@Composable
private fun LiveCard(state: IslandState, actions: IslandActions) {
    val live = state.live
    Row(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { actions.openLive() }
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiveMark(live, state.appIcon, 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                live?.title.orEmpty().ifBlank { state.appName },
                color = QUIET,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                state.liveText,
                color = liveColour(live),
                fontSize = 34.sp,
                fontWeight = FontWeight.Light,
                fontFamily = ISLAND_FONT,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
            )
        }
    }
}

/** A notification, opened to read: the app, who it is from, and what it says. A tap opens it. */
@Composable
private fun ReadCard(state: IslandState, actions: IslandActions) {
    val moment = state.moment
    Row(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { actions.openNotification() }
            .padding(start = 16.dp, end = 18.dp, top = 16.dp, bottom = 14.dp),
    ) {
        AppMark(state.appIcon, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.appName, color = QUIET, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("now", color = QUIET, fontSize = 12.sp)
            }
            Spacer(Modifier.height(2.dp))
            Text(moment?.title.orEmpty(), color = INK, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!moment?.text.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(moment?.text.orEmpty(), style = READ_TEXT, color = INK.copy(alpha = 0.86f), maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * The Notch at rest, the charger and the ringer, opened: the battery, large, with how it is doing in
 * words (a tap opens Android's battery page), and two round buttons a launcher can work without
 * asking for anything more: the flashlight, and the ringer.
 */
@Composable
private fun StatusCard(state: IslandState, actions: IslandActions) {
    val look = IslandRules.battery(state.level, state.charging)
    Row(
        Modifier.fillMaxSize().padding(start = 20.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .weight(1f)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { actions.battery() }
                .semantics(mergeDescendants = true) { role = Role.Button },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${state.level}%",
                    color = if (look == BatteryLook.NORMAL) INK else batteryColour(look),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = ISLAND_FONT,
                    style = TextStyle(fontFeatureSettings = "tnum", platformStyle = PlatformTextStyle(includeFontPadding = false)),
                    maxLines = 1,
                )
                Spacer(Modifier.width(9.dp))
                Battery(state.level, batteryColour(look))
            }
            Spacer(Modifier.height(3.dp))
            Text(
                IslandRules.batteryWords(state.level, state.charging, state.fullIn, state.saver),
                color = QUIET,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        RoundButton(
            said = if (state.torch) "Flashlight, on" else "Flashlight, off",
            lit = state.torch,
            onClick = actions.torch,
        ) { tint -> Icon(Icons.Rounded.FlashlightOn, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(10.dp))
        val (word, colour) = ringerLook(state.ringer)
        RoundButton(said = "Ringer: $word", lit = false, onClick = actions.sound) { tint ->
            Bell(state.ringer, if (state.ringer == "silent") colour else tint, 22.dp)
        }
    }
}

/**
 * A round button on a card, 48 dp across: a soft white disc, lit white with a black glyph while
 * what it works is on, as the phone's own quick settings light theirs.
 */
@Composable
private fun RoundButton(said: String, lit: Boolean, onClick: () -> Unit, glyph: @Composable (Color) -> Unit) {
    val fill by animateColorAsState(if (lit) Color.White else Color.White.copy(alpha = 0.14f), tween(180), label = "roundFill")
    Box(
        Modifier
            .size(48.dp)
            .pressBounce()
            .clip(CircleShape)
            .background(fill)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = said
            },
        contentAlignment = Alignment.Center,
    ) {
        glyph(if (lit) Color.Black else INK)
    }
}

// ---------------------------------------------------------------------- small pieces

@Composable
private fun Cover(art: ImageBitmap?, size: Dp, corner: Dp, colour: Color) {
    if (art != null) {
        Image(art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size).clip(RoundedCornerShape(corner)))
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(corner)).background(colour.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = colour, modifier = Modifier.size(size * 0.62f))
        }
    }
}

/**
 * Four bars in the music's colour, rising and falling out of step while it plays and resting low
 * when it stops. The one thing on the island that moves by itself: it is the music moving it.
 */
@Composable
private fun Bars(colour: Color, playing: Boolean, size: Dp) {
    val reduced = LocalMotionLevel.current.reduced
    val beat = rememberInfiniteTransition(label = "bars")
    val levels = (0 until 4).map { index ->
        if (!playing || reduced) {
            listOf(0.35f, 0.6f, 0.45f, 0.3f)[index]
        } else {
            beat.animateFloat(
                initialValue = 0.22f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(380 + 90 * index, delayMillis = listOf(0, 160, 300, 80)[index], easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "bar$index",
            ).value
        }
    }
    val settle by animateFloatAsState(if (playing) 1f else 0.55f, tween(300), label = "barsRest")
    Canvas(Modifier.size(width = size, height = size * 0.78f)) {
        val bar = size.toPx() / 7f
        val step = (this.size.width - bar) / 3f
        levels.forEachIndexed { index, level ->
            val tall = (this.size.height * level * settle).coerceAtLeast(bar)
            drawRoundRect(
                color = colour,
                topLeft = Offset(index * step, (this.size.height - tall) / 2f),
                size = Size(bar, tall),
                cornerRadius = CornerRadius(bar / 2f),
            )
        }
    }
}

/** The app a notification is from: its icon, rounded like an icon on the home screen. */
@Composable
private fun AppMark(icon: ImageBitmap?, size: Dp) {
    if (icon != null) {
        Image(icon, contentDescription = null, modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)))
    } else {
        Box(Modifier.size(size).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = INK, modifier = Modifier.size(size * 0.6f))
        }
    }
}

/** Whose running clock it is: a green phone for a call, else the app's icon. */
@Composable
private fun LiveMark(live: NotificationDots.Live?, icon: ImageBitmap?, size: Dp) {
    if (live?.call == true || icon == null) {
        Box(Modifier.size(size).clip(CircleShape).background(liveColour(live)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.58f))
        }
    } else {
        AppMark(icon, size)
    }
}

/** The ringer's bell, giving a little shake as it changes, slashed for silent. */
@Composable
private fun Bell(mode: String, colour: Color, size: Dp) {
    val reduced = LocalMotionLevel.current.reduced
    val shake = remember { Animatable(0f) }
    LaunchedEffect(mode) {
        if (!reduced) {
            shake.animateTo(0f, keyframes {
                durationMillis = 560
                -18f at 70
                15f at 170
                -10f at 270
                6f at 370
                0f at 560
            })
        }
    }
    val icon = when (mode) {
        "silent" -> Icons.Rounded.NotificationsOff
        "vibrate" -> Icons.Rounded.Vibration
        else -> Icons.Rounded.Notifications
    }
    Icon(icon, contentDescription = null, tint = colour, modifier = Modifier.size(size).graphicsLayer { rotationZ = shake.value })
}

private val BATTERY_WIDE = 23.dp

/** A status icon at rest is this share of the island's icon size, and this far from the next. */
private const val STATUS_SHARE = 0.72f
private val STATUS_GAP = 4.dp

/** How wide [status] icons stand side by side, for icons [item] across. */
private fun statusWidth(status: List<NotchStatus>, item: Dp): Dp =
    if (status.isEmpty()) 0.dp else item * STATUS_SHARE * status.size + STATUS_GAP * (status.size - 1)

/** The battery's colour at rest: green on the charger, red when low, else the island's ink. */
private fun batteryColour(look: BatteryLook): Color = when (look) {
    BatteryLook.CHARGING -> ISLAND_GREEN
    BatteryLook.LOW -> ISLAND_RED
    BatteryLook.NORMAL -> INK
}

private val RESTING_BATTERY_WIDE = 29.dp

/**
 * The battery at rest, as an iPhone draws it with its percentage on: a battery in outline filled in
 * [colour] as far as it is charged, with the number in it, cut out of the fill where they cross.
 */
@Composable
private fun RestingBattery(level: Int, colour: Color) {
    val measurer = rememberTextMeasurer()
    val style = TextStyle(
        fontFamily = ISLAND_FONT,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    Canvas(
        Modifier
            .size(width = RESTING_BATTERY_WIDE, height = 13.dp)
            // Drawn on a layer of its own, so the number can cut through the fill to the black under it.
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen },
    ) {
        val nub = 2.dp.toPx()
        val body = Size(size.width - nub - 1.dp.toPx(), size.height)
        val stroke = 1.1.dp.toPx()
        drawRoundRect(
            Color.White.copy(alpha = 0.4f),
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(body.width - stroke, body.height - stroke),
            cornerRadius = CornerRadius(3.5.dp.toPx()),
            style = Stroke(stroke),
        )
        drawRoundRect(
            Color.White.copy(alpha = 0.4f),
            topLeft = Offset(body.width + 1.dp.toPx(), size.height * 0.33f),
            size = Size(nub, size.height * 0.34f),
            cornerRadius = CornerRadius(1.dp.toPx()),
        )
        val inset = 2.dp.toPx()
        drawRoundRect(
            colour,
            topLeft = Offset(inset, inset),
            size = Size((body.width - inset * 2) * (level / 100f).coerceIn(0f, 1f), body.height - inset * 2),
            cornerRadius = CornerRadius(1.8.dp.toPx()),
        )
        val number = measurer.measure("$level", style)
        drawText(
            number,
            color = Color.White,
            topLeft = Offset((body.width - number.size.width) / 2f, (size.height - number.size.height) / 2f),
            blendMode = androidx.compose.ui.graphics.BlendMode.Xor,
        )
    }
}

/** One status icon at rest: a moon for Do Not Disturb, the ringer struck through or vibrating. */
@Composable
private fun StatusIcon(which: NotchStatus, size: Dp) {
    val (icon, colour) = when (which) {
        NotchStatus.QUIET -> Icons.Rounded.DarkMode to Color(0xFFBF5AF2)
        NotchStatus.SILENT -> Icons.Rounded.NotificationsOff to ISLAND_RED
        NotchStatus.VIBRATE -> Icons.Rounded.Vibration to INK
    }
    Icon(icon, contentDescription = null, tint = colour, modifier = Modifier.size(size))
}

/** A battery in outline, filled in [colour] as far as it is charged. */
@Composable
private fun Battery(level: Int, colour: Color) {
    val fill = remember { Animatable(0f) }
    val reduced = LocalMotionLevel.current.reduced
    LaunchedEffect(level) { fill.animateTo(level / 100f, if (reduced) tween(Motion.REDUCED_MS) else tween(700, easing = FastOutSlowInEasing)) }
    Canvas(Modifier.size(width = BATTERY_WIDE, height = 11.dp)) {
        val nub = 2.dp.toPx()
        val body = Size(size.width - nub - 1.dp.toPx(), size.height)
        val stroke = 1.2.dp.toPx()
        drawRoundRect(Color.White.copy(alpha = 0.45f), topLeft = Offset(stroke / 2, stroke / 2), size = Size(body.width - stroke, body.height - stroke), cornerRadius = CornerRadius(3.dp.toPx()), style = Stroke(stroke))
        drawRoundRect(Color.White.copy(alpha = 0.45f), topLeft = Offset(body.width + 1.dp.toPx(), size.height * 0.33f), size = Size(nub, size.height * 0.34f), cornerRadius = CornerRadius(1.dp.toPx()))
        val inset = 2.2.dp.toPx()
        drawRoundRect(
            colour,
            topLeft = Offset(inset, inset),
            size = Size((body.width - inset * 2) * fill.value, body.height - inset * 2),
            cornerRadius = CornerRadius(1.6.dp.toPx()),
        )
    }
}
