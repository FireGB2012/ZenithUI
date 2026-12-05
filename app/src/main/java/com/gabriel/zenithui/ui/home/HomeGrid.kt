package com.gabriel.zenithui.ui.home

import androidx.compose.runtime.CompositionLocalProvider
import com.gabriel.zenithui.ui.common.WideAppIcon
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.zIndex
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputScope
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import com.gabriel.zenithui.data.AppCell
import com.gabriel.zenithui.data.AppInfo
import com.gabriel.zenithui.data.DropPlanner
import com.gabriel.zenithui.data.FolderCell
import com.gabriel.zenithui.data.FolderGrid
import com.gabriel.zenithui.data.FolderPour
import com.gabriel.zenithui.data.HomeGeometry
import com.gabriel.zenithui.data.HomeItem
import com.gabriel.zenithui.data.PxRect
import com.gabriel.zenithui.data.ROW_UNITS
import com.gabriel.zenithui.data.Reshape
import com.gabriel.zenithui.data.HostedWidgetCell
import com.gabriel.zenithui.data.ShortcutCell
import com.gabriel.zenithui.data.StackCell
import com.gabriel.zenithui.data.WidgetCell
import com.gabriel.zenithui.data.WidgetLooks
import com.gabriel.zenithui.data.MadeWidgets
import com.gabriel.zenithui.data.Widgets
import com.gabriel.zenithui.data.ZenithSettings
import com.gabriel.zenithui.data.IconStyles
import com.gabriel.zenithui.ui.common.AppIcon
import com.gabriel.zenithui.ui.common.LocalIconStyle
import com.gabriel.zenithui.ui.theme.ringGleam
import com.gabriel.zenithui.ui.common.IconBadge
import com.gabriel.zenithui.ui.common.IconLabel
import com.gabriel.zenithui.ui.common.LocalBadges
import com.gabriel.zenithui.ui.common.LocalLabelStyle
import com.gabriel.zenithui.ui.common.LocalMotionLevel
import com.gabriel.zenithui.ui.common.Motion
import com.gabriel.zenithui.ui.common.appearIn
import com.gabriel.zenithui.ui.common.LocalHomePlaces
import com.gabriel.zenithui.ui.common.homePlace
import com.gabriel.zenithui.ui.common.launchOrigin
import com.gabriel.zenithui.ui.common.labelShadow
import com.gabriel.zenithui.ui.common.pressBounce
import com.gabriel.zenithui.ui.common.staggerDelay
import com.gabriel.zenithui.ui.theme.GlassMaterial
import com.gabriel.zenithui.ui.theme.GlassMovedBy
import com.gabriel.zenithui.ui.theme.IconOutlineShape
import com.gabriel.zenithui.ui.theme.LocalOnWallpaper
import com.gabriel.zenithui.ui.theme.LocalPalette
import com.gabriel.zenithui.ui.theme.LocalParallax
import com.gabriel.zenithui.ui.theme.LocalTheme
import com.gabriel.zenithui.ui.theme.PressLight
import com.gabriel.zenithui.data.HoldTuning
import com.gabriel.zenithui.ui.theme.TiltRest
import com.gabriel.zenithui.ui.theme.ZenithShapes
import com.gabriel.zenithui.ui.theme.glass
import com.gabriel.zenithui.ui.theme.isGlass
import com.gabriel.zenithui.ui.theme.wallPaneInk
import androidx.compose.ui.unit.round
import com.gabriel.zenithui.ui.theme.withAccent
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/** One hold on one thing: where the finger is on screen, and whether the thing has been picked up yet. */
private class HoldRun {
    var at = Offset.Zero
    var carrying = false
}

/** How far a finger moves on something that is being edited before it is picked up. */
private val EDIT_SLOP = 6.dp

/**
 * A touch on something while the home screen is edited. Moved, the thing is picked up at once, with
 * no hold to wait for ([onPickUp], with where the finger is inside it). Held still for [holdMs], its
 * menu comes as it always does ([onHold]). Either way every move after that is reported ([onMove]:
 * where the finger is inside the thing, and how far it has just come) and taken, so that the page
 * does not turn under it, and the lift is [onEnd]. A touch that lifts before either is a tap, and is
 * left for whoever takes taps.
 */
private suspend fun PointerInputScope.dragAtOnce(
    holdMs: Long,
    slop: Float,
    onPickUp: (Offset) -> Unit,
    onHold: (Offset) -> Unit,
    onMove: (Offset, Offset) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var at = down.position
        var lifted = false
        var movedOff = false
        withTimeoutOrNull(holdMs) {
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                    lifted = true
                    break
                }
                at = change.position
                if ((at - down.position).getDistance() > slop) {
                    movedOff = true
                    change.consume()
                    break
                }
            }
        }
        if (lifted) return@awaitEachGesture
        if (movedOff) onPickUp(at) else onHold(at)
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
            if (change == null) {
                onCancel()
                return@awaitEachGesture
            }
            if (!change.pressed) {
                change.consume()
                onEnd()
                return@awaitEachGesture
            }
            val came = change.positionChange()
            change.consume()
            onMove(change.position, came)
        }
    }
}

/** The room a name takes under its icon or widget, which a held thing's menu stands clear of. */
private val NAME_ROOM = 26.dp

/** How much a held thing grows while its menu is beside it: an icon more than a widget, big as that already is. */
private fun holdLift(item: HomeItem): Float =
    if (item.isWidgetLike || (item is AppCell && !item.isPlainIcon)) HoldTuning.LIFT_WIDGET else HoldTuning.LIFT_ICON

/** Everything the drag-and-drop interaction needs to know, hoisted above the pager. */
@Stable
class HomeDragState {
    var item by mutableStateOf<HomeItem?>(null)
        private set
    var pointer by mutableStateOf(Offset.Zero)
    var grab by mutableStateOf(Offset.Zero)
    /** The icon the finger happens to be over. */
    var hoverCandidateId by mutableStateOf<String?>(null)

    /**
     * The icon a folder would actually be made with. You have to rest on a neighbour before it
     * counts, so carrying an icon across a full page never swallows it into a folder by accident.
     */
    var hoverItemId by mutableStateOf<String?>(null)
    /** The bin's own rectangle. The pointer has to be over it or straight above it, not merely
     *  above its bottom edge — widgets live at the top of the page, so a whole top strip cannot be
     *  a trapdoor. See [overRemove]. */
    var removeZone by mutableStateOf(Rect.Zero)

    /**
     * Where each page's grid is laid out, by page, and which page's grid things are carried over:
     * the page in view at rest. Where that grid is on the screen is worked out when it is asked
     * for, rather than written down on every frame the pages move: a swipe, the drawer and the
     * home screen sinking behind an app all move it, and writing it down each time cost a frame
     * something for nothing.
     */
    internal val grids = HashMap<Int, LayoutCoordinates>()
    internal var gridPage = 0
    val gridOrigin: Offset
        get() = grids[gridPage]?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero
    var cellWidth by mutableStateOf(0f)
    var cellHeight by mutableStateOf(0f)
    /** The icon size the live page settled on, so the ghost is drawn at exactly that size. */
    var iconSize by mutableStateOf(48.dp)

    /** The same in pixels, for telling how close to an icon's middle the carried one is. */
    var iconSizePx by mutableStateOf(0f)

    /** Where everything sits on the live page, so the ghost and the dock are cut to the same lines. */
    var geometry by mutableStateOf<HomeGeometry?>(null)

    /**
     * What has stepped aside for the carried item while it rests over a spot, as a phone's launcher
     * shows it: the page, and the plan it is for. Letting go there does exactly this.
     */
    var preview by mutableStateOf<DropPreview?>(null)

    /** The item last let go and where its grey copy was, so it lands from under your finger. */
    var landing by mutableStateOf<Landing?>(null)

    /** The grey copy as it was let go into the bin, the dock or a folder, so it is seen going there. */
    var sent by mutableStateOf<Sent?>(null)

    val isDragging: Boolean get() = item != null

    /** Where the middle of [item]'s icon is on screen, on the page as it was last measured. */
    fun iconCentre(item: HomeItem): Offset? {
        val icon = geometry?.iconFrame ?: return null
        return gridOrigin + Offset(
            (item.col + item.dx) * cellWidth + (icon.left + icon.right) / 2f,
            (item.row + item.dy) * cellHeight + (icon.top + icon.bottom) / 2f,
        )
    }

    /**
     * Your finger is on the bin right now: across it, and above the bottom of both the bin and the
     * first row's icons. With nothing written above it the page starts just under the status bar,
     * so the bin's lower half lies over the first row's middle icons; carrying something to those
     * cells, or onto one of those icons to make a folder, must not arm it. The strip above the bin
     * counts, so it stays as easy to hit as it was.
     */
    val overRemove: Boolean
        get() = item != null && !removeZone.isEmpty &&
            pointer.x in removeZone.left..removeZone.right &&
            pointer.y < minOf(removeZone.bottom, gridOrigin.y + (geometry?.topInset ?: 0))

    /**
     * Only an armed bin deletes anything. The bin lives over the top row, where widgets are, so
     * passing through it while you carry an icon upwards must never throw the icon away: you have
     * to hold still on it, and it turns red first.
     */
    var removeArmed by mutableStateOf(false)

    fun begin(target: HomeItem, pointerRoot: Offset, itemRoot: Offset) {
        item = target
        pointer = pointerRoot
        grab = pointerRoot - itemRoot
    }

    /**
     * Icons gathered while one is carried: tapped with another finger, each flies into a stack
     * under the carried one, and they are put down round it together. Only plain app icons, and
     * only while a plain app icon is carried. Each comes with where it was gathered from, on screen.
     */
    val gathered = androidx.compose.runtime.mutableStateListOf<Pair<HomeItem, Offset>>()

    /** [other] tapped while carrying: into the stack, if it can be carried with what is carried. */
    fun gather(other: HomeItem, from: Offset): Boolean {
        val carrying = item as? AppCell ?: return false
        if (!carrying.isPlainIcon || other !is AppCell || !other.isPlainIcon || other.id == carrying.id) return false
        if (gathered.any { it.first.id == other.id } || gathered.size >= MOST_GATHERED) return false
        gathered += other to from
        return true
    }

    fun clear() {
        item = null
        gathered.clear()
        hoverItemId = null
        hoverCandidateId = null
        removeArmed = false
        preview = null
    }

    /** The grey copy's top left corner on the page's grid, in pixels. */
    val ghostOnGrid: Offset get() = pointer - grab - gridOrigin

    /**
     * Where the top left corner of the carried item is on the grid, in columns (x) and row units
     * (y), or null when it has been carried right off the grid.
     *
     * An item that only hangs over an edge — a wide widget let go near the side, an icon dragged
     * a little too low — still counts, and is pulled back onto the grid rather than refused.
     * Refusing it made the item jump back to where it started, which reads as the launcher
     * ignoring you.
     */
    fun exactTopLeft(columns: Int, unitRows: Int): Offset? {
        val current = item ?: return null
        if (cellWidth <= 0f || cellHeight <= 0f) return null
        val col = ghostOnGrid.x / cellWidth
        val row = ghostOnGrid.y / cellHeight
        // Only when the middle of what you are carrying is off the grid is it truly off it.
        val centreX = col + current.spanX / 2f
        val centreY = row + current.spanY / 2f
        if (centreX < -0.5f || centreX > columns + 0.5f) return null
        if (centreY < -ROW_UNITS / 2f || centreY > unitRows + ROW_UNITS / 2f) return null
        return Offset(col, row)
    }
}

/**
 * The parts of the home screen that are not on the grid — the line at the top, the dots, the
 * search bar, the dock — arriving with it: up or down from [from] and fading in, as late as
 * [distance] says (0 with the middle of the page, 1 with its corners). Coming home like liquid
 * ([wave]), they rise as the wave reaches their middle, as everything on the page does.
 */
@Composable
internal fun Modifier.arriving(
    clock: () -> Float,
    depth: () -> Float,
    distance: Float,
    from: Dp,
    style: String = "centre",
    wave: () -> LiquidWave? = { null },
): Modifier {
    // Where its middle is on the screen, kept from its layout, for the wave to find it by.
    val middle = remember { arrayOf(Offset.Unspecified) }
    val spot = remember { LiquidSpot() }
    return this
        .onGloballyPositioned { middle[0] = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) }
        .graphicsLayer {
            val at = clock()
            val liquid = wave()
            if (liquid != null) {
                if (at < liquid.totalMs) {
                    spot.meet(liquid) { middle[0] }
                    arriveOn(liquid, spot, spot.out(at) * depth())
                }
            } else if (at < FlyIn.TOTAL_MS) {
                val out = (1f - FlyIn.progress(at, FlyIn.delayMs(distance))) * depth()
                // From below everything rises, and in a cascade everything drops in; from the middle
                // each comes in from its own side.
                val reach = when (style) {
                    "below" -> abs(from.toPx())
                    "cascade" -> -abs(from.toPx())
                    else -> from.toPx()
                }
                translationY = reach * out
                alpha = (1f - out * out).coerceIn(0f, 1f)
            }
        }
}

/** Things stepping aside on [page] for the carried item, as [plan] has them. */
@Immutable
data class DropPreview(val page: Int, val plan: DropPlanner.Plan)

/** Item [id] was just let go with its grey copy's corner at [ghostOnGrid], in the page's pixels. */
@Immutable
data class Landing(val id: String, val ghostOnGrid: Offset)

/**
 * The grey copy of [item] as it was let go, its corner at [topLeft] on screen, when what it was let
 * go into was not a spot on the page. [into] is the point it goes into, on screen: the bin, or the
 * icon it makes a folder with. With none, it sinks away where it was let go. Held over the bin it
 * was already [faint], and goes from there.
 */
@Immutable
data class Sent(val item: HomeItem, val topLeft: Offset, val into: Offset?, val faint: Boolean = false)

/** How solid the grey copy under a finger is, and how solid while it is held over the bin. */
private const val COPY_ALPHA = 0.62f
private const val COPY_ALPHA_OVER_BIN = 0.32f

/** How much bigger than itself something is while it is carried: an icon a good deal, anything larger only a little. */
private fun carriedScale(item: HomeItem): Float =
    if (item.isWidgetLike || (item is AppCell && !item.isPlainIcon)) 1.02f else 1.14f

/** How far inside an item's corner its bead's lens looks. */
private val LENS_BIAS = 3.dp

/** How far into blowing back together something is formed, and its bead can well up. */
private const val BACK_FORMED = 0.7f

/** The middle of [frame], for a layer [size] big to grow and turn round. */
private fun originOf(frame: PxRect, size: Size): TransformOrigin =
    if (size.width <= 0f || size.height <= 0f) {
        TransformOrigin.Center
    } else {
        TransformOrigin((frame.left + frame.right) / 2f / size.width, (frame.top + frame.bottom) / 2f / size.height)
    }

/** Where what [item] shows stands in its cell: its icon, its super icon or its widget's pane. */
private fun frameOf(item: HomeItem, geometry: HomeGeometry): PxRect = when {
    item.isWidgetLike -> geometry.widgetFrame(item.spanX, item.spanY)
    item is AppCell && !item.isPlainIcon -> geometry.superIconFrame(item.spanX, (item.spanY / ROW_UNITS).coerceAtLeast(1))
    else -> geometry.iconFrame
}

/**
 * What has just left a page: thrown away, put in the dock, made into a folder, taken off from its
 * own menu. Each is kept just long enough to be seen going, where it stood. Without this an item
 * taken off the page is there in one frame and not in the next.
 */
@Stable
private class Departures(first: List<HomeItem>) {
    private var before = first
    private val going = ArrayList<HomeItem>()

    /** Goes up when one has finished going, so the page is composed again without it. */
    private var finished by mutableIntStateOf(0)

    /** Told what is on the page [now], says what is on its way off it. */
    fun after(now: List<HomeItem>): List<HomeItem> {
        finished
        if (now != before) {
            val here = now.mapTo(HashSet()) { it.id }
            for (old in before) if (old.id !in here && going.none { it.id == old.id }) going += old
            // Back before it had finished going: it is simply there again.
            going.removeAll { it.id in here }
            before = now
        }
        return if (going.isEmpty()) emptyList() else going.toList()
    }

    fun gone(item: HomeItem) {
        if (going.remove(item)) finished++
    }
}

/**
 * Apps just taken off the dock by their minus, each popping where it was last seen while the others
 * close up. Only one whose pop was asked for ([Bubbles]) and that was seen in its place pops; any
 * other app that leaves the dock simply goes, as it always has.
 */
@Stable
private class DockPops(first: List<String>) {
    /** An app popping: its key, where it was across the dock and how far off its line, and its spray. */
    class Pop(val key: String, val left: Float, val down: Float, val droplets: Int)

    private var before = first
    private val going = ArrayList<Pop>()

    /** Goes up when one has finished popping, so the dock is composed again without it. */
    private var finished by mutableIntStateOf(0)

    /** Told the dock's apps [now], and where each was last [seenAt], says which are popping. */
    fun after(now: List<String>, seenAt: Map<String, FloatArray>, bubbles: Bubbles?): List<Pop> {
        finished
        if (now != before) {
            for (key in before) {
                if (key in now || going.any { it.key == key }) continue
                val seen = seenAt[key] ?: continue
                val pop = bubbles?.takePop(dockBubble(key)) ?: continue
                going += Pop(key, seen[0], seen[1], pop.droplets)
            }
            // Put back before it had finished popping: it is simply there again.
            going.removeAll { it.key in now }
            before = now
        }
        return if (going.isEmpty()) emptyList() else going.toList()
    }

    fun gone(pop: Pop) {
        if (going.remove(pop)) finished++
    }
}

/** For a page whose things do not drift apart as it turns. */
internal val NO_PAGE_OFFSET: () -> Float = { 0f }

/**
 * Where something on a page is on the screen, worked out from its layout each time it is asked
 * for. Everything on a page moves on every frame of a swipe, of the drawer opening and of the home
 * screen sinking behind an app; written down as it went, that was a dozen writes a frame that
 * redrew every icon's layer for nothing. Asked for, it is only worked out by what needs it: a
 * gesture, an icon being pushed aside, a wave reaching it. Read with `by`.
 */
internal class Placed {
    var at: LayoutCoordinates? = null

    operator fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>): Offset =
        at?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero
}

@Composable
fun HomePage(
    page: Int,
    active: Boolean,
    items: List<HomeItem>,
    settings: ZenithSettings,
    appsByKey: Map<String, AppInfo>,
    drag: HomeDragState,
    resizingId: String?,
    /** Asks for a new size, in cells across and row units down; false when there is no room. */
    onResize: (HomeItem, Int, Int) -> Boolean,
    /** Tapping the item being resized puts it down, just like tapping anywhere else. */
    onResizeDone: () -> Unit = {},
    /** A pull on something's corner has begun (true) or ended (false): all of it is one change. */
    onResizePull: (HomeItem, Boolean) -> Unit = { _, _ -> },
    /** Another icon has just joined the one being carried. */
    onGathered: () -> Unit = {},
    onOpenApp: (String) -> Unit,
    /** A folder was tapped: which one, where its icon is on screen, for it to open out of, and where the finger was. */
    onOpenFolder: (FolderCell, Rect, Offset) -> Unit,
    /** A finger has rested on something long enough: its menu comes, and it may then be picked up. */
    hold: HoldCalls,
    /** The thing whose menu is open: it stands a little larger while it is. */
    heldId: String? = null,
    /** How the pour squashes the held thing as the drop lets go of it; read while drawing. */
    heldSquash: () -> Offset = { Offset(1f, 1f) },
    /** The home screen is being edited: everything wiggles and wears a minus, and a tap opens nothing but a folder. */
    editing: Boolean = false,
    /** The minus on something was tapped. */
    onBead: (HomeItem) -> Unit = {},
    /** The minuses show. Not while Customise is up: the home screen is being looked at, not arranged. */
    beads: Boolean = true,
    /** What has just been taken off pops like a bubble, and what Undo has just put back blows back together. */
    bubbles: Bubbles? = null,
    onSearch: () -> Unit,
    onNoteChange: (String) -> Unit,
    onAmbient: () -> Unit,
    onDrop: () -> Unit,
    /** Another app's widget that did not come through a restore, to be put back: the item, and what it is. */
    onRestoreWidget: (HomeItem, android.appwidget.AppWidgetProviderInfo) -> Unit = { _, _ -> },
    /**
     * Where the carried item would land if let go now, and what would step aside for it. Only
     * ever for the page in view; the hint and the drop both come from it, so they always agree.
     */
    dropPlan: DropPlanner.Plan? = null,
    /** Plus free placement is on: the drop hint follows the exact spot, not the cell. */
    freePlacement: Boolean = false,
    /** Right after setup the page flies in; any other time it is simply there. */
    animateEntrance: Boolean = false,
    /**
     * How far this page is from the middle of the screen while swiping, -1 to 1, for the things on
     * it to drift apart by. Read only while they are drawn, so a swipe composes nothing.
     */
    pageOffset: () -> Float = NO_PAGE_OFFSET,
    /** The arrival clock, in milliseconds; at the end of the arrival, or [FlyIn.AT_REST], everything is in its place. */
    arrivalClock: () -> Float = { FlyIn.AT_REST },
    /** How far out the arrival starts: [FlyIn.FULL] for the fly-in, [FlyIn.SETTLE] for coming back from an app. */
    arrivalDepth: () -> Float = { 0f },
    /** The wave the home screen is coming home on, like liquid; null for any other way of arriving. */
    arrivalWave: () -> LiquidWave? = { null },
    /** Seconds on the clock every item on the page jiggles to, while something is being carried. */
    jiggleClock: () -> Float = { 0f },
    /** How hard: 0 at rest, 1 while something is in the air. It eases in and out. */
    jiggleStrength: () -> Float = { 0f },
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val density = LocalDensity.current
    val reduced = LocalMotionLevel.current.reduced
    // Items already on the page when it first appears never animate in; ones added later do.
    val firstIds = remember { items.map { it.id }.toSet() }
    // And ones taken off it are seen to go.
    val departures = remember { Departures(items) }
    val haptics = LocalHapticFeedback.current
    // How far the tilt floats what is on the page (LocalParallax), read only in each item's layer
    // and by its glass while drawing.
    val parallax = LocalParallax.current
    val floating: () -> Unit = remember(parallax) { { parallax.value } }

    // Everything on the page stands on the wallpaper, so its names are white, in Light as in Dark.
    // It floats with the tilt, and every pane of glass on it follows its item as it goes.
    OnWallpaper {
    GlassMovedBy(floating) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val geometry = remember(constraints.maxWidth, constraints.maxHeight, settings.columns, settings.rows, density.density, settings.showLabels, settings.gridDensity) {
            HomeGeometry(
                constraints.maxWidth, constraints.maxHeight, settings.columns, settings.rows, density.density, settings.showLabels,
                rowRatio = HomeGeometry.rowRatioFor(settings.gridDensity, settings.columns),
            )
        }
        val cellWidthPx = geometry.cellWidth.toFloat()
        // One cell is a row unit tall; an icon spans ROW_UNITS of them.
        val cellHeightPx = geometry.unitHeight
        val iconSize = geometry.iconDp.dp
        if (active) {
            drag.gridPage = page
            drag.cellWidth = cellWidthPx
            drag.cellHeight = cellHeightPx
            drag.iconSize = iconSize
            drag.iconSizePx = geometry.icon.toFloat()
            drag.geometry = geometry
        }
        val cellWidthDp = with(density) { cellWidthPx.toDp() }
        val cellHeightDp = with(density) { cellHeightPx.toDp() }

        // The grid itself: every cell the same whole number of pixels, with any left over shared
        // between the two edges. Everything below is placed from this box's corner.
        Box(
            Modifier
                .padding(start = with(density) { geometry.originX.toDp() }, top = with(density) { geometry.originY.toDp() })
                .size(with(density) { geometry.gridWidth.toDp() }, with(density) { geometry.gridHeight.toDp() })
                // Only the page in view owns the geometry drops are resolved against: see gridPage.
                .onPlaced { coords -> drag.grids[page] = coords },
        ) {

        // Drop hint for the spot the dragged item would land in. When something is already there
        // the hint still shows the spot, because that is where the item goes: what is there steps
        // aside. Where nothing can make room there is no plan, and so no hint.
        val dragged = drag.item
        val plan = if (active) dropPlan else null
        if (dragged != null && plan != null) {
            val target = plan.target
            if (drag.hoverItemId == null) {
                // With free placement the item keeps the exact spot it is let go at, so the hint
                // shows that spot — worked out the same way the drop does — and glides after the
                // finger. It only jumps to a cell when the item lands beside where it is let go,
                // which is exactly when the drop would jump there too.
                val exact = freePlacement && plan.exact
                val hintTarget = if (exact) {
                    val topLeft = drag.ghostOnGrid
                    val offX = (topLeft.x / cellWidthPx - target.col).coerceIn(-0.49f, 0.49f)
                    val offY = (topLeft.y / cellHeightPx - target.row).coerceIn(-0.49f, 0.49f)
                    IntOffset(
                        ((target.col + offX) * cellWidthPx).roundToInt(),
                        ((target.row + offY) * cellHeightPx).roundToInt(),
                    )
                } else {
                    IntOffset(
                        (target.col * cellWidthPx).roundToInt(),
                        (target.row * cellHeightPx).roundToInt(),
                    )
                }
                val hintSpec: AnimationSpec<IntOffset> = if (freePlacement) {
                    spring(dampingRatio = 1f, stiffness = 420f)
                } else {
                    Motion.cell
                }
                val hintOffset by animateIntOffsetAsState(
                    targetValue = hintTarget,
                    animationSpec = hintSpec,
                    label = "dropHint",
                )

                Box(
                    Modifier
                        .offset { hintOffset }
                        .requiredSize(cellWidthDp * dragged.spanX, cellHeightDp * dragged.spanY),
                    contentAlignment = Alignment.Center,
                ) {
                    if (dragged is AppCell && !dragged.isPlainIcon) {
                        // A super icon's hint is the icon itself, not the cells around it.
                        val frame = geometry.superIconFrame(dragged.spanX, dragged.spanY / ROW_UNITS)
                        val round = with(density) { minOf(frame.width, frame.height).toDp() } * 0.26f
                        Box(
                            Modifier
                                .fillMaxSize()
                                .pixelFrame(frame)
                                .appearIn(fromScale = 0.8f, riseFrom = 0f)
                                .clip(RoundedCornerShape(round))
                                .background(palette.onGlass.copy(alpha = 0.12f))
                        )
                    } else if (dragged.isWidgetLike) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .pixelFrame(geometry.widgetFrame(dragged.spanX, dragged.spanY))
                                .appearIn(fromScale = 0.8f, riseFrom = 0f)
                                .clip(WidgetShape)
                                .background(palette.onGlass.copy(alpha = 0.12f))
                        )
                    } else {
                        // Round the icon itself, a little bigger, so the hint sits where the icon will.
                        val pad = with(density) { 7.dp.roundToPx() }
                        val icon = geometry.iconFrame
                        Box(
                            Modifier
                                .fillMaxSize()
                                .pixelFrame(PxRect(icon.left - pad, icon.top - pad, icon.right + pad, icon.bottom + pad))
                                .appearIn(fromScale = 0.8f, riseFrom = 0f)
                                .clip(ZenithShapes.tile)
                                .background(palette.onGlass.copy(alpha = 0.12f))
                        )
                    }
                }
            }
        }

        // Only the page in view shows things stepping aside, and only for the plan made for it.
        val stepping = drag.preview?.takeIf { active && it.page == page }?.plan
        // Something stepping into the spot the carried item came from: the item's own copy there
        // gets out of its way. It is in your hand anyway.
        val carriedCovered = dragged != null && stepping != null && dragged.page == page &&
            stepping.moves.any { (id, spot) -> items.firstOrNull { it.id == id }?.let { covers(it, spot, dragged) } == true }

        items.forEachIndexed { index, item ->
            key(item.id) {
            // Where its cell is on the screen, worked out when asked: see Placed.
            val cellPlace = remember { Placed() }
            val cellRoot by cellPlace
            // One hold on this thing: where the finger is, and whether it has been picked up yet.
            val holdRun = remember { HoldRun() }
            // Where its content is laid out, to turn a touch inside it into a place on the screen.
            // A held thing is drawn larger, and a move measured inside it comes out that much short.
            val contentAt = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
            // The gesture block below is keyed on the item's id and the cell geometry, none of
            // which change when a widget is resized — so without this it would keep dragging the
            // item at whatever span it had when the block was first launched.
            val liveItem by rememberUpdatedState(item)
            val liveItems by rememberUpdatedState(items)
            // A long press also ends in a pointer-up, which the tap detector would otherwise
            // report as a tap — opening an app or the clock behind the menu that just appeared.
            var longPressHandled by remember { mutableStateOf(false) }
            val hovered = drag.hoverItemId == item.id
            val resizing = item.id == resizingId
            val scale by animateFloatAsState(if (hovered) 1.18f else 1f, Motion.bouncy(), label = "hover")
            // Held, with its menu beside it, it grows a little and stays as sharp as it was.
            val held = item.id == heldId
            val heldLift by animateFloatAsState(
                targetValue = if (held) holdLift(item) else 1f,
                animationSpec = if (reduced) snap() else Motion.bouncy(),
                label = "held",
            )
            // The cell plus any free-placement offset, so a freely placed item sits exactly where
            // it was let go rather than on the grid line — or, while the carried item rests over
            // it, the spot it has stepped aside to.
            val aside = stepping?.moves?.get(item.id)
            val target = if (aside != null) {
                IntOffset((aside.col * cellWidthPx).roundToInt(), (aside.row * cellHeightPx).roundToInt())
            } else {
                IntOffset(
                    ((item.col + item.dx) * cellWidthPx).roundToInt(),
                    ((item.row + item.dy) * cellHeightPx).roundToInt(),
                )
            }
            // Just let go, it comes down from under your finger, the way a phone puts an icon
            // down, rather than travelling over from where it started.
            val landing = drag.landing?.takeIf { it.id == item.id }
            val arrivedByDrop = remember { landing != null }
            val cellOffset = remember { Animatable(landing?.ghostOnGrid?.round() ?: target, IntOffset.VectorConverter) }
            // Each landing plays once; anything that moves the item after that is a plain glide.
            val landed = remember { arrayOfNulls<Landing>(1) }
            var lastGeometry by remember { mutableStateOf(cellWidthPx to cellHeightPx) }
            // Glide when the item changes cell, but snap when the grid itself is re-measured.
            LaunchedEffect(target, cellWidthPx, cellHeightPx, landing) {
                val geometry = cellWidthPx to cellHeightPx
                val remeasured = geometry != lastGeometry
                lastGeometry = geometry
                when {
                    remeasured -> cellOffset.snapTo(target)
                    landing != null && landed[0] !== landing -> {
                        landed[0] = landing
                        cellOffset.snapTo(landing.ghostOnGrid.round())
                        cellOffset.animateTo(target, Motion.cell)
                    }
                    else -> cellOffset.animateTo(target, Motion.cell)
                }
            }
            // How far this item's middle is from the middle of the page: it decides both where the
            // item flies in from and when it sets off, the middle of the page first.
            val fromCentreX = (item.col + item.dx + item.spanX / 2f) * cellWidthPx - geometry.gridWidth / 2f
            val fromCentreY = (item.row + item.dy + item.spanY / 2f) * cellHeightPx - geometry.gridHeight / 2f
            val flyIn = FlyIn.start(settings.arrival, fromCentreX, fromCentreY, geometry.gridWidth.toFloat(), geometry.gridHeight.toFloat())
            // While something is carried everything else on the page rocks a little, each item out
            // of step with its neighbours and at its own pace. A wide widget rocks less: the same
            // angle would swing its corners much further than an icon's.
            val jigglePhase = remember(item.id) { (item.id.hashCode() and 0xFF) / 255f }
            val jiggleAngle = if (item.spanX > 1 || item.spanY > ROW_UNITS) WIGGLE_WIDE else WIGGLE_ICON
            val carried = item.id == dragged?.id
            val gatheredHere = drag.gathered.any { it.first.id == item.id }
            val gatheredAlpha by animateFloatAsState(if (gatheredHere) 0.3f else 1f, Motion.smooth(), label = "gathered")
            // Put down, it comes back to its own size from the size it was carried at, with one
            // small bounce: the copy under your finger and the thing itself are the same thing.
            val lifted = carriedScale(item)
            val settle = remember { Animatable(if (landing != null && !reduced) lifted else 1f) }
            LaunchedEffect(landing) {
                if (landing != null && !reduced) {
                    settle.snapTo(lifted)
                    settle.animateTo(1f, Motion.drop())
                }
            }
            // And it settles with a ring that spreads from it and fades: white, as it is drawn on
            // the wallpaper.
            val ring = remember { Animatable(1f) }
            LaunchedEffect(landing) {
                if (landing != null) {
                    ring.snapTo(0f)
                    ring.animateTo(1f, tween(460, easing = LinearOutSlowInEasing))
                } else {
                    // Another item landed before this ring had finished: it must not be left half drawn.
                    ring.snapTo(1f)
                }
            }
            val ringFrame = frameOf(item, geometry)
            val ringRound = item is FolderCell || item is ShortcutCell || (item is AppCell && item.isPlainIcon)
            // Brought back by Undo, it blows back together where it stood: its droplets fly in, and
            // it forms again with a wobble. Its bead wells up once it has.
            val returning = remember { !reduced && bubbles?.takeReturn(item.id) == true }
            val back = remember { Animatable(if (returning) 0f else 1f) }
            if (returning) {
                LaunchedEffect(Unit) { back.animateTo(1f, tween(BeadMotion.BACK_MS, easing = LinearEasing)) }
            }
            val formed by remember { derivedStateOf { back.value >= BACK_FORMED } }
            // Coming home like liquid: when the wave reaches it, and where from, kept while it runs.
            val liquid = remember { LiquidSpot() }
            // Woken by the wave of light as it reaches it, and settled by the calm one.
            val wake = rememberEditWake(editing) {
                Offset(cellRoot.x + (ringFrame.left + ringFrame.right) / 2f, cellRoot.y + (ringFrame.top + ringFrame.bottom) / 2f)
            }
            // The gestures below outlive recompositions: they ask for the frame as it is now.
            val liveFrame by rememberUpdatedState(ringFrame)
            val opens = item.launchKey
            val makingWay = carriedCovered && item.id == dragged?.id
            val wayAlpha by animateFloatAsState(if (makingWay) 0f else 1f, tween(140), label = "makingWay")
            // While its bead is out, what the item draws is kept in a layer too, for the bead to show
            // its corner magnified.
            val lens = rememberGraphicsLayer()
            val lensing = (editing || wake.awake) && beads && item !is FolderCell
            val cornered = wake.awake && beads && !carried && Reshape.hasCorner(item, chosen = resizing)
            var lingering by remember { mutableStateOf(false) }
            LaunchedEffect(cornered) { if (cornered) lingering = true }
            // Held still while its corner is pulled, so the corner stays under the finger.
            var pullingCorner by remember { mutableStateOf(false) }
            val still by animateFloatAsState(if (pullingCorner) 0f else 1f, tween(180), label = "still")

            Box(
                Modifier
                    // Something with its corner out draws, and takes touches, above its neighbours:
                    // the corner reaches past its own edges. Pulled, its outline and its size are
                    // drawn over everything else, the other widgets with their corners out too.
                    .zIndex(
                        when {
                            pullingCorner -> 2f
                            cornered || resizing || held -> 1f
                            else -> 0f
                        }
                    )
                    .offset { cellOffset.value }
                    .requiredSize(cellWidthDp * item.spanX, cellHeightDp * item.spanY)
                    .onPlaced { cellPlace.at = it }
                    .then(
                        // Over what is forming, and not grown or shrunk with it.
                        if (returning) {
                            Modifier.drawWithContent {
                                drawContent()
                                val float = TiltRest.parallaxShift(parallax.value, ITEM_FLOAT_DP, density.density)
                                translate(float.x, float.y) {
                                    drawBurst(
                                        burstCentre(ringFrame), burstSpan(ringFrame), back.value * BeadMotion.BACK_MS,
                                        BeadMotion.BACK_DROPLETS, inward = true,
                                    )
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        // One that arrives by being let go here already has its landing, and one
                        // Undo brings back its bubble.
                        if ((animateEntrance || item.id !in firstIds) && !arrivedByDrop && !returning) {
                            Modifier.appearIn(delayMillis = staggerDelay(index))
                        } else {
                            Modifier
                        }
                    )
                    .graphicsLayer {
                        // The real item stays put, in full colour, until you let go — it is the
                        // grey copy under your finger that moves. An app that has just been closed
                        // lands back into its place, super icons included.
                        val landing = if (opens != null) AppLanding.scaleFor(opens) else 1f
                        scaleX = scale * landing * settle.value * heldLift
                        scaleY = scale * landing * settle.value * heldLift
                        // As the drop of glass lets go of it, it gives once: a little wide, then a little tall.
                        if (held) {
                            val squash = heldSquash()
                            scaleX *= squash.x
                            scaleY *= squash.y
                        }
                        // An app's icon on its own waits out of sight for a closing card while its name stays
                        // (see AppTile); anything else waits whole.
                        alpha = wayAlpha * gatheredAlpha *
                            (if (opens != null) AppLanding.alphaFor(opens, iconOnly = item is AppCell && item.isPlainIcon) else 1f)
                        // Parallax: while pages slide, items drift apart from the middle of the page
                        // and settle back together as it lands, so the page has depth.
                        translationX = pageOffset() * cellWidthPx * PAGE_PARALLAX *
                            (item.col + item.spanX / 2f - settings.columns / 2f)
                        // Arriving. Read here, while drawing, so the clock ticking recomposes nothing.
                        val clock = arrivalClock()
                        val wave = arrivalWave()
                        if (wave != null) {
                            // Like liquid: as the wave reaches its middle it rises into its place,
                            // from a little small, faint and nearer where the wave started, and a
                            // hair past it; or as the way of coming home you made has it.
                            if (clock < wave.totalMs) {
                                liquid.meet(wave) {
                                    Offset(cellRoot.x + (ringFrame.left + ringFrame.right) / 2f, cellRoot.y + (ringFrame.top + ringFrame.bottom) / 2f)
                                }
                                arriveOn(wave, liquid, liquid.out(clock) * arrivalDepth())
                            }
                        } else if (clock < FlyIn.TOTAL_MS) {
                            // Out from the middle and a little small, then in to its place and a
                            // touch past it.
                            val out = (1f - FlyIn.progress(clock, flyIn.delayMs)) * arrivalDepth()
                            translationX += flyIn.x * out
                            translationY = flyIn.y * out
                            val shrink = 1f - 0.3f * out
                            scaleX *= shrink
                            scaleY *= shrink
                            alpha *= (1f - out * out).coerceIn(0f, 1f)
                        }
                        // Making way: pushed aside while an app opens beside it, knocked back as one
                        // lands, and home again. Worked out from where its middle is on the screen.
                        val aside = HomeRipple.offsetFor {
                            val at = cellRoot
                            Offset(at.x + cellWidthPx * item.spanX / 2f, at.y + cellHeightPx * item.spanY / 2f)
                        }
                        translationX += aside.x
                        translationY += aside.y
                        // Floating a hair above the wallpaper, against the way the phone leans
                        // from how it is held, so the wallpaper reads as deeper.
                        val float = TiltRest.parallaxShift(parallax.value, ITEM_FLOAT_DP, density.density)
                        translationX += float.x
                        translationY += float.y
                        val shake = jiggleStrength() * wake.level.value * still
                        if (shake > 0f && !carried) {
                            // About four swings a second, each thing a little off the pace of the
                            // ones beside it, with a hair of a bob on another beat.
                            val clock = jiggleClock()
                            rotationZ = jiggleAngle * shake *
                                sin((clock * (WIGGLE_HZ + WIGGLE_HZ_SPREAD * jigglePhase) + jigglePhase) * TWO_PI)
                            translationY += WIGGLE_BOB.toPx() * shake *
                                sin((clock * (BOB_HZ + WIGGLE_HZ_SPREAD * jigglePhase) + 2f * jigglePhase) * TWO_PI)
                        }
                        // Waking, a small rock with a soft squash; gentler for anything bigger than an icon.
                        val jolt = wake.jolt.value
                        if (jolt < 1f) {
                            val big = jiggleAngle == WIGGLE_WIDE
                            scaleX *= BeadMotion.joltX(jolt, big)
                            scaleY *= BeadMotion.joltY(jolt, big)
                        }
                        // Forming again, round the middle of what it shows rather than of its cell.
                        val forming = back.value
                        if (forming < 1f) {
                            val grown = BeadMotion.backScale(forming)
                            scaleX *= grown
                            scaleY *= grown
                            alpha *= BeadMotion.backAlpha(forming)
                            transformOrigin = originOf(ringFrame, size)
                        }
                    }
                    .drawBehind {
                        // Held over, a plate spreads out from under it: let go there, and that
                        // is the folder the two of them become.
                        val plate = ((scale - 1f) / 0.18f).coerceIn(0f, 1f)
                        if (plate > 0.01f) {
                            val icon = geometry.iconFrame
                            val out = 7.dp.toPx() * plate
                            val side = icon.width + 2f * out
                            drawRoundRect(
                                color = palette.onGlass,
                                topLeft = Offset(icon.left - out, icon.top - out),
                                size = Size(side, icon.height + 2f * out),
                                cornerRadius = CornerRadius(side * 0.3f, side * 0.3f),
                                alpha = 0.22f * plate,
                            )
                        }
                        val spread = ring.value
                        if (spread < 1f) {
                            val grow = 16.dp.toPx() * spread
                            val stroke = Stroke(3.dp.toPx() * (1f - spread) + 0.5.dp.toPx())
                            val fade = 0.6f * (1f - spread)
                            if (ringRound) {
                                drawCircle(
                                    color = Color.White,
                                    radius = ringFrame.width / 2f + grow,
                                    center = Offset((ringFrame.left + ringFrame.right) / 2f, (ringFrame.top + ringFrame.bottom) / 2f),
                                    alpha = fade,
                                    style = stroke,
                                )
                            } else {
                                val corner = 26.dp.toPx() + grow
                                drawRoundRect(
                                    color = Color.White,
                                    topLeft = Offset(ringFrame.left - grow, ringFrame.top - grow),
                                    size = Size(ringFrame.width + 2f * grow, ringFrame.height + 2f * grow),
                                    cornerRadius = CornerRadius(corner, corner),
                                    alpha = fade,
                                    style = stroke,
                                )
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (lensing) {
                                Modifier.drawWithContent {
                                    lens.record { this@drawWithContent.drawContent() }
                                    drawLayer(lens)
                                }
                            } else {
                                Modifier
                            }
                        )
                        .onPlaced { contentAt[0] = it }
                        .then(if (opens != null) Modifier.launchOrigin(opens) else Modifier)
                        .pointerInput(item.id, cellWidthPx, cellHeightPx, settings.columns, resizing, settings.lockLayout, editing) {
                            // While its size is being pulled, the item stays put: a finger resting
                            // on its corner must never turn into a long press that carries it off.
                            if (resizing) return@pointerInput
                            // A hold brings the thing's menu up beside it while the finger is still
                            // down. From there the finger either chooses from the menu, lifts and
                            // leaves it open, or wanders off with the thing: then this is a carry,
                            // exactly as it always was, and the menu hears no more of it. Whether it
                            // may be picked up at all (not with the layout locked) is the home
                            // screen's to say, in its answer to each move.
                            val onScreen: (Offset) -> Offset = { local ->
                                contentAt[0]?.takeIf { it.isAttached }?.localToRoot(local) ?: (cellRoot + local)
                            }
                            val began: (Offset) -> Unit = { local ->
                                longPressHandled = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                holdRun.at = onScreen(local)
                                holdRun.carrying = false
                                val frame = liveFrame
                                val big = liveItem.isWidgetLike || (liveItem as? AppCell)?.isPlainIcon == false
                                val at = Rect(
                                    cellRoot.x + frame.left, cellRoot.y + frame.top,
                                    cellRoot.x + frame.right, cellRoot.y + frame.bottom,
                                )
                                hold.start(
                                    HoldTarget.Item(liveItem.id),
                                    at,
                                    // Its name stands under it: the menu keeps clear of that too.
                                    if (settings.showLabels) at.copy(bottom = at.bottom + NAME_ROOM.toPx()) else at,
                                    holdLift(liveItem),
                                    if (big) 26.dp.toPx() else frame.width * 0.28f,
                                    holdRun.at,
                                )
                            }
                            val moved: (Offset) -> Unit = { local ->
                                val now = onScreen(local)
                                val delta = now - holdRun.at
                                holdRun.at = now
                                if (holdRun.carrying) {
                                    drag.pointer += delta
                                    drag.hoverCandidateId = hoverTarget(drag, liveItems, liveItem)
                                } else if (hold.move(holdRun.at)) {
                                    // Picked up from where the finger has got to: the copy under it
                                    // starts over the thing itself, and follows from there.
                                    holdRun.carrying = true
                                    drag.begin(liveItem, holdRun.at, cellRoot)
                                    drag.hoverCandidateId = hoverTarget(drag, liveItems, liveItem)
                                }
                            }
                            val ended: () -> Unit = { if (holdRun.carrying) onDrop() else hold.release() }
                            // A finger that never trembles ends its hold "cancelled": with no move
                            // for this detector to take, the tap detector below still takes the lift.
                            // With nothing picked up that is a lift like any other, and the menu stays.
                            val cancelled: () -> Unit = { if (holdRun.carrying) drag.clear() else hold.release() }
                            // Another app's widget and a stack keep their own taps and swipes; only
                            // a hold that stays still is taken.
                            if (liveItem.hasOwnTouches) {
                                holdToCarry(onStart = began, onDrag = moved, onEnd = { ended() }, onCancel = cancelled)
                                return@pointerInput
                            }
                            // Edited, it is picked up the moment the finger moves on it: there is
                            // no hold to wait for, and the page does not turn under it instead.
                            if (editing) {
                                dragAtOnce(
                                    holdMs = viewConfiguration.longPressTimeoutMillis,
                                    slop = EDIT_SLOP.toPx(),
                                    onPickUp = { local ->
                                        longPressHandled = true
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        holdRun.at = onScreen(local)
                                        holdRun.carrying = true
                                        drag.begin(liveItem, holdRun.at, cellRoot)
                                        drag.hoverCandidateId = hoverTarget(drag, liveItems, liveItem)
                                    },
                                    onHold = began,
                                    onMove = { local, _ -> moved(local) },
                                    onEnd = ended,
                                    onCancel = cancelled,
                                )
                                return@pointerInput
                            }
                            detectDragGesturesAfterLongPress(
                                onDragStart = began,
                                onDrag = { change, _ ->
                                    change.consume()
                                    moved(change.position)
                                },
                                onDragEnd = ended,
                                onDragCancel = cancelled,
                            )
                        }
                        .pointerInput(item.id, resizing, editing) {
                            // Its taps are its own: the widget inside answers them.
                            if (liveItem.hasOwnTouches) return@pointerInput
                            detectTapGestures(
                                onPress = {
                                    longPressHandled = false
                                    tryAwaitRelease()
                                },
                                onTap = { tapAt ->
                                    if (longPressHandled) {
                                        longPressHandled = false
                                        return@detectTapGestures
                                    }
                                    // Another icon tapped while one is carried joins it.
                                    if (drag.isDragging && drag.gather(item, cellRoot)) {
                                        onGathered()
                                        return@detectTapGestures
                                    }
                                    when {
                                        resizing -> onResizeDone()
                                        // Being edited, nothing opens but a folder, to arrange what is in it.
                                        editing && item !is FolderCell -> Unit
                                        opens != null -> onOpenApp(opens)
                                        item is FolderCell -> {
                                            val icon = geometry.iconFrame
                                            onOpenFolder(
                                                item,
                                                Rect(
                                                    cellRoot.x + icon.left, cellRoot.y + icon.top,
                                                    cellRoot.x + icon.right, cellRoot.y + icon.bottom,
                                                ),
                                                cellRoot + tapAt,
                                            )
                                        }
                                        // Tapping the clock opens the bedside screen; long press
                                        // still belongs to the drag and menu detector.
                                        item is WidgetCell && Widgets.baseType(item.type) == "clock" -> onAmbient()
                                        else -> Unit
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // The page's own icons, where a closing app can go back to (see IconPlaces).
                    CompositionLocalProvider(LocalHomePlaces provides true) {
                        HomeItemContent(
                            item = item,
                            settings = settings,
                            appsByKey = appsByKey,
                            geometry = geometry,
                            onSearch = onSearch,
                            onNoteChange = onNoteChange,
                            onAmbient = onAmbient,
                            onRestoreWidget = onRestoreWidget,
                        )
                    }
                }

                // The minus on its corner while the home screen is edited. A folder has none: it is
                // emptied, or removed from its menu. On top of the item, so a tap on it is its own.
                val name = when (item) {
                    is AppCell -> appsByKey[item.key]?.label ?: "app"
                    is ShortcutCell -> item.label
                    is WidgetCell -> Widgets.shortName(item.type, settings.madeWidgets)
                    else -> "widget"
                }
                if (item !is FolderCell) {
                    val reach = with(density) { (BEAD_TOUCH / 2).toPx() }
                    MinusBead(
                        shown = wake.awake && beads && !carried && !resizing && formed,
                        name = name,
                        onClick = { onBead(liveItem) },
                        lens = lens,
                        // A hair inside the very corner, which is rounded away to nothing: the bead
                        // shows the item's edge curving through it, a quarter bigger.
                        corner = Offset(ringFrame.left.toFloat(), ringFrame.top.toFloat()) + with(density) { Offset(LENS_BIAS.toPx(), LENS_BIAS.toPx()) },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset((ringFrame.left - reach).roundToInt(), (ringFrame.top - reach).roundToInt()) },
                    )
                }

                // The corner to pull: on every widget while the home screen is edited, and on an app
                // chosen to be resized, coming with its bead as the wave wakes it. As a sibling on
                // top, so a finger on the corner is never also a press on the thing. It stays a
                // moment after it is no longer wanted, to be seen drawing back into its corner.
                if (cornered || lingering) {
                    ResizeCorner(
                        item = item,
                        name = name,
                        cellWidthPx = cellWidthPx,
                        cellHeightPx = cellHeightPx,
                        geometry = geometry,
                        free = freePlacement,
                        columns = settings.columns,
                        unitRows = settings.rows * ROW_UNITS,
                        onResize = onResize,
                        onPull = { pulledItem, starting ->
                            pullingCorner = starting
                            onResizePull(pulledItem, starting)
                        },
                        onDone = if (resizing) onResizeDone else null,
                        leaving = !cornered,
                        onGone = { lingering = false },
                    )
                }
            }
            }
        }

        // What has just been taken off the page is seen to go where it stood: taken off by its minus
        // or its menu, it pops like a soap bubble; gone into the dock, a folder or another page, it
        // shrinks away.
        departures.after(items).forEach { item ->
            key("gone", item.id) {
                val pop = remember { if (reduced) null else bubbles?.takePop(item.id) }
                val out = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    out.animateTo(
                        1f,
                        when {
                            reduced -> tween(Motion.REDUCED_MS)
                            pop != null -> tween(BURST_MS, easing = LinearEasing)
                            else -> tween(220, easing = FastOutLinearInEasing)
                        },
                    )
                    departures.gone(item)
                }
                val frame = frameOf(item, geometry)
                Box(
                    Modifier
                        .offset {
                            IntOffset(
                                ((item.col + item.dx) * cellWidthPx).roundToInt(),
                                ((item.row + item.dy) * cellHeightPx).roundToInt(),
                            )
                        }
                        .requiredSize(cellWidthDp * item.spanX, cellHeightDp * item.spanY)
                        .then(
                            // The bubble's ring and droplets, over where it stood and not shrunk with it.
                            if (pop != null) {
                                Modifier.drawWithContent {
                                    drawContent()
                                    val float = TiltRest.parallaxShift(parallax.value, ITEM_FLOAT_DP, density.density)
                                    translate(float.x, float.y) {
                                        drawBurst(
                                            burstCentre(frame), burstSpan(frame), out.value * BURST_MS - BeadMotion.RING_DELAY_MS,
                                            pop.droplets, inward = false,
                                        )
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                        .graphicsLayer {
                            val gone = out.value
                            if (pop != null) {
                                // A quick swell round the middle of what it shows, and gone.
                                val t = gone * BURST_MS / BeadMotion.POP_MS
                                val swell = BeadMotion.popScale(t)
                                scaleX = swell
                                scaleY = swell
                                alpha = BeadMotion.popAlpha(t)
                                transformOrigin = originOf(frame, size)
                            } else {
                                alpha = 1f - gone
                                if (!reduced) {
                                    val shrunk = 1f - 0.35f * gone
                                    scaleX = shrunk
                                    scaleY = shrunk
                                }
                            }
                            // Floating still, as it was while it stood here.
                            val float = TiltRest.parallaxShift(parallax.value, ITEM_FLOAT_DP, density.density)
                            translationX = float.x
                            translationY = float.y
                        }
                        .then(
                            // Brighter as it swells, as a bubble catches the light just as it bursts.
                            if (pop != null) {
                                Modifier.brightened { BeadMotion.popGlow(out.value * BURST_MS / BeadMotion.POP_MS) }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeItemContent(
                        item = item,
                        settings = settings,
                        appsByKey = appsByKey,
                        geometry = geometry,
                        onSearch = {},
                        onNoteChange = {},
                        live = false,
                    )
                    // A picture of what was there, not the thing: nothing in it takes a touch.
                    Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
                }
            }
        }
        }
    }
    }
    }
}

/**
 * [content] written on the wallpaper itself, as everything on a home page is, and on the small home
 * screens that show one: whatever Light or Dark, its names are white with a soft shadow, as on an
 * iPhone, and its glass is the wallpaper's ([LocalOnWallpaper]), the same clear glass in both. The
 * drawer and the folder panel have surfaces of their own under their names, and keep the ink and the
 * glass of the mode.
 */
@Composable
internal fun OnWallpaper(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalLabelStyle provides LocalLabelStyle.current.copy(onWallpaper = true),
        LocalOnWallpaper provides true,
        content = content,
    )
}

/**
 * The icon or folder the carried icon would make a folder with: the one whose middle it is held
 * over, within about half an icon. Held anywhere else over an icon, it takes that icon's place and
 * the icon steps aside, as on a phone.
 */
private fun hoverTarget(drag: HomeDragState, items: List<HomeItem>, dragged: HomeItem): String? {
    if (dragged !is AppCell || !dragged.isPlainIcon) return null
    if (drag.cellWidth <= 0f || drag.cellHeight <= 0f) return null
    val centreX = drag.ghostOnGrid.x + dragged.spanX * drag.cellWidth / 2f
    val centreY = drag.ghostOnGrid.y + dragged.spanY * drag.cellHeight / 2f
    val reach = drag.iconSizePx * FOLDER_REACH
    return items.firstOrNull {
        it.id != dragged.id && ((it is AppCell && it.isPlainIcon) || it is FolderCell) &&
            abs((it.col + it.dx + it.spanX / 2f) * drag.cellWidth - centreX) < reach &&
            abs((it.row + it.dy + it.spanY / 2f) * drag.cellHeight - centreY) < reach
    }?.id
}

/** Whether [other], moved to [spot], would cover any of the cells [item] stands on. */
private fun covers(other: HomeItem, spot: DropPlanner.Spot, item: HomeItem): Boolean =
    spot.col < item.col + item.spanX && item.col < spot.col + other.spanX &&
        spot.row < item.row + item.spanY && item.row < spot.row + other.spanY

/** How near the middle of an icon, in icon widths, the carried icon has to be to make a folder. */
private const val FOLDER_REACH = 0.45f

/** Drawn in a widget's frame: one of Zenith's, another app's, or a stack of them. */
internal val HomeItem.isWidgetLike: Boolean
    get() = this is WidgetCell || this is HostedWidgetCell || this is StackCell

/**
 * Has touches of its own inside it, which must keep working: another app's widget, or a stack
 * that pages. Picked up with [holdToCarry], which watches without taking.
 */
private val HomeItem.hasOwnTouches: Boolean
    get() = this is HostedWidgetCell || this is StackCell

/** What tapping this item opens, by the key it opens through: an app or a shortcut. Null for the rest. */
private val HomeItem.launchKey: String?
    get() = when (this) {
        is AppCell -> key
        is ShortcutCell -> key
        else -> null
    }

@Composable
fun HomeItemContent(
    item: HomeItem,
    settings: ZenithSettings,
    appsByKey: Map<String, AppInfo>,
    /** The page it is on: icons, super icons and widgets are all cut to its lines. */
    geometry: HomeGeometry,
    onSearch: () -> Unit,
    onNoteChange: (String) -> Unit,
    onAmbient: () -> Unit = {},
    /**
     * False for a copy — the grey one under a finger, the small home screen in Settings — which
     * shows another app's widget by its picture: Android lets only one view draw a widget at once.
     */
    live: Boolean = true,
    onRestoreWidget: (HomeItem, android.appwidget.AppWidgetProviderInfo) -> Unit = { _, _ -> },
) {
    val iconSize = geometry.iconDp.dp
    when (item) {
        is HostedWidgetCell -> {
            HostedWidget(
                cell = item,
                live = live,
                onRestore = { onRestoreWidget(item, it) },
                modifier = Modifier
                    .fillMaxSize()
                    .pixelFrame(geometry.widgetFrame(item.spanX, item.spanY)),
            )
            // Another app's widget is named after the app it comes from.
            WidgetName(hostedName(item.provider, appsByKey), geometry.widgetNameStrip(item.spanX, item.spanY))
        }

        is StackCell -> {
            // A stack is named after whichever of its widgets is showing, as it settles on each.
            var showing by remember { mutableIntStateOf(0) }
            WidgetStack(
                stack = item,
                onShown = { showing = it },
                modifier = Modifier
                    .fillMaxSize()
                    .pixelFrame(geometry.widgetFrame(item.spanX, item.spanY)),
            ) { member ->
                if (member.hosted) {
                    HostedWidget(
                        cell = HostedWidgetCell(member.id, item.page, item.col, item.row, item.spanX, item.spanY, member.appWidgetId, member.provider),
                        live = live,
                        onRestore = { onRestoreWidget(item, it) },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    ZenithWidget(
                        type = member.type,
                        userName = settings.userName,
                        note = settings.note,
                        toggles = settings.toggles,
                        onNoteChange = onNoteChange,
                        onSearch = onSearch,
                        onAmbient = onAmbient,
                        modifier = Modifier.fillMaxSize().widgetGleam(member.type, settings.widgetLook),
                    )
                }
            }
            val member = item.members.getOrNull(showing) ?: item.members.firstOrNull()
            val name = when {
                member == null -> Widgets.UNNAMED
                member.hosted -> hostedName(member.provider, appsByKey)
                else -> Widgets.shortName(member.type, settings.madeWidgets)
            }
            WidgetName(name, geometry.widgetNameStrip(item.spanX, item.spanY))
        }

        is AppCell -> {
            val app = appsByKey[item.key]
            val label = app?.label ?: item.packageName.substringAfterLast('.')
            // An app whose name you hid shows none, whatever Labels says.
            val showLabel = settings.showLabels && settings.appEdits[item.key]?.hideLabel != true
            when {
                !item.isPlainIcon ->
                    SuperAppTile(
                        key = item.key,
                        label = label,
                        frame = geometry.superIconFrame(item.spanX, (item.spanY / ROW_UNITS).coerceAtLeast(1)),
                        showLabel = showLabel,
                    )
                else -> AppTile(
                    key = item.key,
                    label = label,
                    iconSize = iconSize,
                    showLabel = showLabel,
                    shape = ZenithShapes.forIconShape(settings.iconShape),
                    frame = geometry.iconFrame,
                    badge = true,
                )
            }
        }

        is ShortcutCell -> ShortcutTile(
            item = item,
            appsByKey = appsByKey,
            iconSize = iconSize,
            showLabel = settings.showLabels,
            shape = ZenithShapes.forIconShape(settings.iconShape),
            frame = geometry.iconFrame,
        )

        is FolderCell -> FolderTile(
            folder = item,
            appsByKey = appsByKey,
            iconSize = iconSize,
            showLabel = settings.showLabels,
            frame = geometry.iconFrame,
            style = settings.folderStyle,
            shape = folderTileShape(settings.iconShape),
        )

        is WidgetCell -> {
            InOwnColour(item.accent) {
                ZenithWidget(
                    type = item.type,
                    userName = settings.userName,
                    note = settings.note,
                    toggles = settings.toggles,
                    onNoteChange = onNoteChange,
                    onSearch = onSearch,
                    onAmbient = onAmbient,
                    modifier = Modifier
                        .fillMaxSize()
                        .pixelFrame(geometry.widgetFrame(item.spanX, item.spanY))
                        .widgetGleam(item.type, settings.widgetLook),
                )
            }
            WidgetName(Widgets.shortName(item.type, settings.madeWidgets), geometry.widgetNameStrip(item.spanX, item.spanY))
        }
    }
}

/**
 * A widget's name, written under it as an icon's is under the icon: in [strip], the strip the names
 * of the icons in its last row are in ([HomeGeometry.widgetNameStrip]), so they read as one line.
 * With labels off the strip is empty, and nothing is written.
 */
@Composable
private fun WidgetName(name: String, strip: PxRect) {
    if (strip.width <= 0 || strip.height <= 0) return
    Box(Modifier.fillMaxSize().pixelFrame(strip), contentAlignment = Alignment.BottomCenter) {
        IconLabel(name, textAlign = TextAlign.Center)
    }
}

/**
 * The name under another app's widget, [provider] being its flattened component name: the app it
 * comes from as the drawer has it, or as Android has it for an app the drawer does not have.
 *
 * Until the drawer's list has come in, which at every start is a moment after the home screen is
 * first drawn, the name is left empty rather than asked of Android: that would be a call to the
 * system for every such widget while the page is first composed, and would put Android's name up
 * where the drawer may have one of its own.
 */
@Composable
private fun hostedName(provider: String, appsByKey: Map<String, AppInfo>): String {
    val context = LocalContext.current
    return remember(provider, appsByKey) {
        Widgets.hostedName(provider, appsByKey.values)
            ?: if (appsByKey.isEmpty()) {
                ""
            } else {
                runCatching {
                    val packages = context.packageManager
                    packages.getApplicationLabel(packages.getApplicationInfo(provider.substringBefore('/'), 0)).toString()
                }.getOrNull() ?: Widgets.UNNAMED
            }
    }
}

/** What a folder shows of what is in it, in its [style]. */
@Composable
private fun FolderInside(folder: FolderCell, appsByKey: Map<String, AppInfo>, iconSize: androidx.compose.ui.unit.Dp, style: String) {
    when (style) {
        // The first three fanned like cards in a hand, the first in front.
        "stack" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val fan = listOf(Triple(-0.14f, -0.06f, -12f), Triple(0.14f, -0.04f, 11f), Triple(0f, 0.05f, 0f))
            val keys = folder.keys.take(3)
            keys.indices.reversed().forEach { from ->
                val (x, y, turn) = fan[2 - from]
                val key = keys[from]
                AppIcon(
                    key = key,
                    label = appsByKey[key]?.label ?: "",
                    size = iconSize * 0.46f,
                    onGlass = true,
                    modifier = Modifier.graphicsLayer {
                        translationX = x * iconSize.toPx()
                        translationY = y * iconSize.toPx()
                        rotationZ = turn
                    },
                )
            }
        }
        // The first app large, the next two small at its corner.
        "cover" -> Box(Modifier.fillMaxSize()) {
            folder.keys.firstOrNull()?.let { key ->
                AppIcon(key = key, label = appsByKey[key]?.label ?: "", size = iconSize * 0.54f, onGlass = true, modifier = Modifier.align(Alignment.TopStart))
            }
            Row(Modifier.align(Alignment.BottomEnd), horizontalArrangement = Arrangement.spacedBy(iconSize * 0.03f)) {
                folder.keys.drop(1).take(2).forEach { key ->
                    AppIcon(key = key, label = appsByKey[key]?.label ?: "", size = iconSize * 0.2f, onGlass = true)
                }
            }
        }
        // Nine tiny icons, three by three, as iOS's folders show them: the first page of the open
        // folder, in its places, so the pane opening out of the tile zooms them up into its apps.
        else -> Column(
            verticalArrangement = Arrangement.spacedBy(iconSize * MINI_GAP),
            modifier = Modifier.fillMaxSize(),
        ) {
            FolderGrid.onPage(folder.keys, 0).chunked(FolderGrid.COLUMNS).forEach { rowKeys ->
                Row(horizontalArrangement = Arrangement.spacedBy(iconSize * MINI_GAP)) {
                    rowKeys.forEach { key ->
                        AppIcon(
                            key = key,
                            label = appsByKey[key]?.label ?: "",
                            size = iconSize * MINI_ICON,
                            onGlass = true,
                        )
                    }
                }
            }
        }
    }
}

/**
 * [content] in a widget's own colour, [accent], or in the plain look when it is 0. A change of
 * colour is eased in, and back out to the plain look, rather than switched. Its decoration follows
 * through [com.gabriel.zenithui.ui.theme.ZenithPalette.decor]: in its own colour as far as that has
 * eased in, and in the words' ink with none. The colour, as far as it has come, is handed on as
 * well ([LocalOwnColour]): the colour look fills the widget's card with it and the glass look
 * tints its pane.
 */
@Composable
private fun InOwnColour(accent: Long, content: @Composable () -> Unit) {
    val palette = LocalPalette.current
    val ease = if (LocalMotionLevel.current.reduced) tween<Float>(Motion.REDUCED_MS) else tween(420)
    // The colour it last had of its own: going back to the plain look fades out of it, not out of nothing.
    val lastOwn = remember { arrayOf(palette.accent) }
    if (accent != 0L) lastOwn[0] = Color(accent.toInt())
    val own by androidx.compose.animation.animateColorAsState(
        lastOwn[0],
        if (LocalMotionLevel.current.reduced) tween(Motion.REDUCED_MS) else tween(420),
        label = "widgetAccent",
    )
    val mix by androidx.compose.animation.core.animateFloatAsState(if (accent != 0L) 1f else 0f, ease, label = "widgetOwn")
    val wearing = if (mix <= 0f) {
        palette
    } else {
        val its = palette.withAccent(own)
        palette.copy(
            accent = androidx.compose.ui.graphics.lerp(palette.accent, its.accent, mix),
            accentAlt = androidx.compose.ui.graphics.lerp(palette.accentAlt, its.accentAlt, mix),
            glassTint = androidx.compose.ui.graphics.lerp(palette.glassTint, its.glassTint, mix),
            ownColour = mix,
        )
    }
    CompositionLocalProvider(
        LocalPalette provides wearing,
        LocalOwnColour provides OwnColour(own, mix),
        content = content,
    )
}

/**
 * A super icon, as on HyperOS: the app's icon stretched over several columns and rows, its
 * background filling the whole shape and its logo in the middle, with the name underneath like any
 * other icon. [frame] is where the picture goes inside its cells (see [HomeGeometry.superIconFrame]),
 * which puts it on the same lines as every icon around it.
 */
@Composable
private fun SuperAppTile(key: String, label: String, frame: PxRect, showLabel: Boolean) {
    val palette = LocalPalette.current
    val density = LocalDensity.current
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(with(density) { frame.top.toDp() }))
        WideAppIcon(
            key = key,
            label = label,
            modifier = Modifier
                .padding(start = with(density) { frame.left.toDp() })
                .size(with(density) { frame.width.toDp() }, with(density) { frame.height.toDp() })
                .launchOrigin(key)
                .homePlace(key)
                // Jelly, as every icon on a page is, whatever Pressing says, and taking the app back
                // as it closes into it. Its picture is never glass, so a ring of light from the
                // wallpaper puts a gleam on it as it passes.
                .jellyIcon(SuperIconShape, landing = key)
                .ringGleam(SuperIconShape),
        )
        if (showLabel) {
            Box(Modifier.fillMaxWidth().height(LABEL_LINE_HEIGHT), contentAlignment = Alignment.BottomCenter) {
                IconLabel(label)
            }
        }
    }
}

/** The size icons are drawn at away from the grid: the drawer, folders, the dock's fallback. */
val STANDARD_ICON_SIZE = 60.dp

/**
 * A folder's tile, cut like the app icons beside it, with [iconShape] from Settings. The free-form
 * outlines (pebble, teardrop, hexagon, clover) keep the squircle: the lens draws every free-form
 * outline as a superellipse, so glass clipped to one of them would show a squircle's rim cut off by
 * the clip.
 */
internal fun folderTileShape(iconShape: String): androidx.compose.ui.graphics.Shape =
    ZenithShapes.forIconShape(iconShape).takeUnless { it is IconOutlineShape } ?: ZenithShapes.icon

/** A folder tile's nine tiny icons, where the open folder's apps fly out of and back into: [FolderPour]'s. */
private const val MINI_ICON = FolderPour.MINI_ICON
private const val MINI_GAP = FolderPour.MINI_GAP
private const val MINI_EDGE = FolderPour.MINI_EDGE

/**
 * Draws content at exactly [frame], in whole pixels, inside the space this is given. The space
 * itself is taken whole, so the parent and anything beside it see no difference.
 */
fun Modifier.pixelFrame(frame: PxRect): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints.fixed(frame.width.coerceAtLeast(0), frame.height.coerceAtLeast(0)))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.placeRelative(frame.left, frame.top) }
}

/** A super icon's outline: its picture is cut with corners a quarter of its short side, as IconLoader cuts it. */
private val SuperIconShape = RoundedCornerShape(percent = 26)

/**
 * The gleam a ring of light from the wallpaper puts on an icon in [shape] as it passes ([ringGleam]).
 * Under the Glass icon style icons are tiles of glass, which light up of themselves as the ring
 * passes, so they take none.
 */
@Composable
private fun Modifier.iconGleam(shape: androidx.compose.ui.graphics.Shape): Modifier =
    if (LocalIconStyle.current == IconStyles.GLASS) this else ringGleam(shape)

/**
 * The gleam a ring of light from the wallpaper puts on one of Zenith's widgets of [type] in the
 * colour look, a card and not glass ([ringGleam]), inside the corners every widget has
 * ([WidgetShape]). A glass widget lights up of itself as the ring passes, and an old "No glass" one
 * stands on the wallpaper with no card to catch it.
 */
@Composable
private fun Modifier.widgetGleam(type: String, look: String): Modifier =
    // One you made stands on what its design says, whatever the look of the rest.
    if (WidgetLooks.of(look) == WidgetLooks.COLOUR && !type.startsWith(Widgets.BARE_PREFIX) && !MadeWidgets.isMade(type)) ringGleam(WidgetShape) else this

@Composable
fun AppTile(
    key: String,
    label: String,
    iconSize: androidx.compose.ui.unit.Dp,
    showLabel: Boolean,
    shape: androidx.compose.ui.graphics.Shape = ZenithShapes.icon,
    modifier: Modifier = Modifier,
    /** On a home page: exactly where the icon goes inside its cell. Elsewhere it is centred. */
    frame: PxRect? = null,
    /** Shows the app's notification dot. */
    badge: Boolean = false,
    /** Over glass or the drawer already: see [AppIcon]. */
    onGlass: Boolean = false,
) {
    val density = LocalDensity.current
    Column(
        modifier = if (frame == null) modifier.padding(horizontal = 2.dp) else modifier.fillMaxSize(),
        horizontalAlignment = if (frame == null) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = if (frame == null) Arrangement.Center else Arrangement.Top,
    ) {
        if (frame != null) Spacer(Modifier.height(with(density) { frame.top.toDp() }))
        AppIcon(
            key = key,
            label = label,
            size = iconSize,
            shape = shape,
            badge = badge,
            onGlass = onGlass,
            modifier = Modifier
                .then(if (frame != null) Modifier.padding(start = with(density) { frame.left.toDp() }) else Modifier)
                .launchOrigin(key)
                .then(if (frame != null) Modifier.homePlace(key) else Modifier)
                // On a home page an icon is jelly, whatever Pressing says, takes the app back with it as
                // the app closes into it, and gleams as a ring of light from the wallpaper passes; in the
                // drawer and a folder's panel it keeps Pressing.
                .then(if (frame != null) Modifier.jellyIcon(shape, landing = key).iconGleam(shape) else Modifier.pressBounce())
                // On a home page, out of sight while a closing app's card is on its way to it; its name stays.
                .then(if (frame != null) Modifier.graphicsLayer { alpha = AppLanding.iconAlphaFor(key) } else Modifier),
        )
        if (showLabel) {
            // Always exactly LABEL_LINE_HEIGHT tall, so every icon's top edge sits on one line and
            // widgets beside it can be cut to the bottom of this strip.
            Box(
                (if (frame != null) Modifier.fillMaxWidth().padding(horizontal = 2.dp) else Modifier).height(LABEL_LINE_HEIGHT),
                contentAlignment = Alignment.BottomCenter,
            ) {
                IconLabel(label, textAlign = TextAlign.Center)
            }
        }
    }
}

/**
 * One of an app's shortcuts on the page: the shortcut's own picture with the app's icon small in
 * its corner, as Android's own launcher shows them, so it is plain whose shortcut it is.
 */
@Composable
fun ShortcutTile(
    item: ShortcutCell,
    appsByKey: Map<String, AppInfo>,
    iconSize: androidx.compose.ui.unit.Dp,
    showLabel: Boolean,
    shape: androidx.compose.ui.graphics.Shape = ZenithShapes.icon,
    modifier: Modifier = Modifier,
    frame: PxRect? = null,
) {
    val density = LocalDensity.current
    val owner = remember(appsByKey, item.packageName) { appsByKey.values.firstOrNull { it.packageName == item.packageName }?.key }
    Column(
        modifier = if (frame == null) modifier.padding(horizontal = 2.dp) else modifier.fillMaxSize(),
        horizontalAlignment = if (frame == null) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = if (frame == null) Arrangement.Center else Arrangement.Top,
    ) {
        if (frame != null) Spacer(Modifier.height(with(density) { frame.top.toDp() }))
        Box(
            Modifier
                .then(if (frame != null) Modifier.padding(start = with(density) { frame.left.toDp() }) else Modifier)
                .size(iconSize)
                .launchOrigin(item.key)
                .then(if (frame != null) Modifier.homePlace(item.key) else Modifier)
                // Jelly on a home page, as an app's icon is, taking the app back as it closes into it.
                .then(if (frame != null) Modifier.jellyIcon(shape, landing = item.key).iconGleam(shape) else Modifier.pressBounce()),
        ) {
            AppIcon(key = item.key, label = item.label, size = iconSize, shape = shape)
            if (owner != null) {
                AppIcon(
                    key = owner,
                    label = "",
                    size = iconSize * 0.42f,
                    shape = shape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = iconSize * 0.06f, y = iconSize * 0.06f),
                )
            }
        }
        if (showLabel) {
            Box(
                (if (frame != null) Modifier.fillMaxWidth().padding(horizontal = 2.dp) else Modifier).height(LABEL_LINE_HEIGHT),
                contentAlignment = Alignment.BottomCenter,
            ) {
                IconLabel(item.label, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun FolderTile(
    folder: FolderCell,
    appsByKey: Map<String, AppInfo>,
    iconSize: androidx.compose.ui.unit.Dp,
    showLabel: Boolean,
    modifier: Modifier = Modifier,
    /** On a home page: exactly where the folder goes inside its cell. Elsewhere it is centred. */
    frame: PxRect? = null,
    /** "grid": nine small, three by three; "stack": the first three fanned; "cover": the first large. */
    style: String = "grid",
    /** The outline of its glass and its colour, so that it is cut like the app icons beside it. */
    shape: androidx.compose.ui.graphics.Shape = ZenithShapes.icon,
) {
    val density = LocalDensity.current
    val own = if (folder.colour == 0L) null else Color(folder.colour.toInt())
    val shownColour by animateColorAsState(own ?: Color.Transparent, tween(420), label = "folderColour")
    // Away while it is open, its glass, tiny icons and badge at once, as the pane is the tile poured
    // out, and its name fading: back as the drop lands in it. Read while drawing.
    val away = LocalFolderAway.current
    Column(
        modifier = if (frame == null) modifier else modifier.fillMaxSize(),
        horizontalAlignment = if (frame == null) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = if (frame == null) Arrangement.Center else Arrangement.Top,
    ) {
        if (frame != null) Spacer(Modifier.height(with(density) { frame.top.toDp() }))
        Box(
            Modifier
                .then(if (frame != null) Modifier.padding(start = with(density) { frame.left.toDp() }) else Modifier)
                .size(iconSize)
                .graphicsLayer { alpha = away.tile(folder.id) }
                // An app opened from inside it goes back into it, if it has no icon of its own on show.
                .then(if (frame != null) Modifier.homePlace(folder.keys, folder = true) else Modifier)
                // The open folder drawn back into it is gulped down: a little wide and flat, a little
                // tall, still, about its foot (FolderGulp). Read while drawing.
                .then(
                    if (frame != null) {
                        Modifier.graphicsLayer {
                            FolderGulp.squash(folder.id)?.let { (across, down) ->
                                scaleX = across
                                scaleY = down
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                        }
                    } else {
                        Modifier
                    }
                )
                // Jelly on a home page, as an app's icon is. A folder is glass, which lights up of
                // itself as a ring of light from the wallpaper passes, so it takes no gleam.
                .then(if (frame != null) Modifier.jellyIcon(shape) else Modifier.pressBounce()),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .glass(shape, strength = 1.2f, material = GlassMaterial.Clear, interactive = true, tint = own ?: Color.Unspecified)
                    // A colour of its own, laid in the glass, easing in and out as it is chosen.
                    .background(shownColour.copy(alpha = shownColour.alpha * 0.3f), shape)
                    .padding(iconSize * MINI_EDGE),
                contentAlignment = Alignment.Center,
            ) {
                FolderInside(folder, appsByKey, iconSize, style)
            }
            // One dot for the whole folder: all of its apps' put together.
            IconBadge(count = LocalBadges.current.forKeys(folder.keys), iconSize = iconSize)
        }
        if (showLabel) {
            Box(
                (if (frame != null) Modifier.fillMaxWidth() else Modifier)
                    .height(LABEL_LINE_HEIGHT)
                    .graphicsLayer { alpha = away.name(folder.id) },
                contentAlignment = Alignment.BottomCenter,
            ) {
                IconLabel(folder.title)
            }
        }
    }
}

/**
 * The corner to pull, on a widget while the home screen is edited and on an app chosen to be
 * resized: a short arc of white hugging its bottom right corner, fading out towards its two ends.
 * Pull it and the corner follows your finger exactly, while the thing under it snaps to whole cells
 * as you pass them, with a light tick; a thin outline shows the size you are asking for, red where
 * there is no room rather than pushing anything out of the way, and the size is said in glass just
 * above your finger. Let go and the corner glides back onto the size the thing took. A whole pull
 * is one change for Undo ([onPull]), however many sizes it passed through on the way.
 *
 * Apps and widgets can both be pulled out to any size, up to the whole page; a widget only stops at
 * the smallest its design allows. Apps grow in whole rows.
 */
@Composable
private fun BoxScope.ResizeCorner(
    item: HomeItem,
    /** What it is called, for a screen reader to say whose corner this is. */
    name: String,
    cellWidthPx: Float,
    cellHeightPx: Float,
    geometry: HomeGeometry,
    /** Plus free placement: a widget may be any number of row units tall. */
    free: Boolean,
    columns: Int,
    unitRows: Int,
    onResize: (HomeItem, Int, Int) -> Boolean,
    /** A pull has begun (true) or ended (false): everything between is one change. */
    onPull: (HomeItem, Boolean) -> Unit,
    /**
     * For an app chosen to be resized: a tap on it finishes, as a tap anywhere else does. Null for
     * a widget in edit mode, which goes on being picked up and carried as anything else is.
     */
    onDone: (() -> Unit)?,
    /** It is no longer wanted: the corner draws back into the corner it is on, and then [onGone]. */
    leaving: Boolean = false,
    onGone: () -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    val palette = LocalPalette.current
    val scope = rememberCoroutineScope()
    val finish by rememberUpdatedState(onDone)
    val pulled by rememberUpdatedState(onPull)
    val gone by rememberUpdatedState(onGone)
    // The spans are read live: the gesture below outlives every size it passes through.
    val live by rememberUpdatedState(item)
    val isApp = item is AppCell
    // A widget on the iPhone grid stands a little wider than the icons above it
    // (HomeGeometry.widgetReach), and its corner and outline with it.
    val reach = if (isApp) 0f else geometry.widgetReach.toFloat()
    val side = geometry.sideInset.toFloat() - reach
    val sideEnd = geometry.sideInsetEnd.toFloat() - reach
    val topInset = geometry.topInset.toFloat()
    // A widget ends where its last row's icons end, with its name in the strip under it.
    val underWidget = geometry.underWidget.toFloat()
    val pageRows = unitRows / ROW_UNITS

    // Where an app's picture starts and ends for each number of rows it could span, from the same
    // frame the icon is drawn in (see HomeGeometry.superIconFrame); index 0 is unused.
    val appTop = FloatArray(pageRows + 1)
    val appBottom = FloatArray(pageRows + 1)
    for (rows in 1..pageRows) {
        val frame = geometry.superIconFrame(1, rows)
        appTop[rows] = frame.top.toFloat()
        appBottom[rows] = frame.bottom.toFloat()
    }
    fun rowsOf(spanY: Int) = (spanY / ROW_UNITS).coerceIn(1, pageRows.coerceAtLeast(1))

    // The thing's edges as it is drawn, in its own pixels. Its right and bottom ones are pulled.
    fun top(spanY: Int) = when {
        isApp -> appTop[rowsOf(spanY)]
        spanY >= ROW_UNITS -> topInset
        else -> 0f
    }
    fun restingRight(spanX: Int) = spanX * cellWidthPx - sideEnd
    fun restingBottom(spanY: Int) = when {
        isApp -> appBottom[rowsOf(spanY)]
        spanY >= ROW_UNITS -> spanY * cellHeightPx - underWidget
        else -> spanY * cellHeightPx
    }

    // Where the corner is: on the thing's corner at rest, under the finger while it pulls.
    val right = remember { Animatable(restingRight(item.spanX)) }
    val bottom = remember { Animatable(restingBottom(item.spanY)) }
    /** A finger is on the corner. */
    var held by remember { mutableStateOf(false) }
    /** ...and has moved far enough to be pulling it, not tapping it. */
    var pulling by remember { mutableStateOf(false) }
    var blocked by remember { mutableStateOf(false) }
    val settle = spring<Float>(dampingRatio = 0.72f, stiffness = 420f)
    // Whenever nobody is pulling — after you let go, or when the size changes some other way —
    // the corner glides onto the thing's.
    LaunchedEffect(item.spanX, item.spanY, pulling, cellWidthPx, cellHeightPx) {
        if (!pulling) {
            blocked = false
            launch { right.animateTo(restingRight(item.spanX), settle) }
            launch { bottom.animateTo(restingBottom(item.spanY), settle) }
        }
    }

    /** The size the corner is asking for, in cells across and row units down. */
    fun sizeFor(r: Float, b: Float): Pair<Int, Int> {
        val spanX = ((r + sideEnd) / cellWidthPx).roundToInt().coerceIn(1, columns - live.col)
        val room = ((unitRows - live.row) / ROW_UNITS).coerceIn(1, pageRows.coerceAtLeast(1))
        return when {
            // Whole rows: whichever height's picture ends nearest the finger.
            isApp -> spanX to (((1..room).minByOrNull { abs(appBottom[it] - b) } ?: 1) * ROW_UNITS)
            // Any number of row units: whichever height's outline ends nearest the finger, as for
            // whole rows. Adding the name's strip to the finger instead grew a widget shorter than
            // a row the moment it was pulled, since nothing is left under one of those for a name.
            free -> spanX to ((1..(unitRows - live.row)).minByOrNull { abs(restingBottom(it) - b) } ?: 1)
            else -> spanX to (((1..room).minByOrNull { abs(restingBottom(it * ROW_UNITS) - b) } ?: 1) * ROW_UNITS)
        }
    }

    // The top edge only moves when an app changes how many rows it spans; it glides there too.
    val frameTop by animateFloatAsState(top(item.spanY), settle, label = "frameTop")
    val appear = remember { Animatable(0f) }
    LaunchedEffect(leaving) {
        if (leaving) {
            // Back the way it came, quicker, and without the bounce it arrived with.
            appear.animateTo(0f, spring(dampingRatio = 1f, stiffness = 520f))
            gone()
        } else {
            appear.animateTo(1f, Motion.open())
        }
    }
    val lift by animateFloatAsState(if (held) 1.15f else 1f, Motion.press(), label = "cornerLift")
    // Pulled, the corner gives way to the outline, whose own corner is under the finger; let go, it
    // grows back where the finger left it and glides onto the thing's corner.
    val arc by animateFloatAsState(if (pulling) 0f else 1f, tween(if (pulling) 120 else 220), label = "cornerArc")
    // On the wallpaper, in the theme's ink for it; red where there is no room.
    val outline by animateColorAsState(if (blocked) Color(0xFFFF5A5F) else palette.wallInk, tween(160), label = "outline")
    val grow = 4.dp

    /**
     * Follows the thing's own rounding: a widget's card, or for an app a quarter of its short side,
     * as its stretched icon is drawn — so it rounds more the bigger the icon is pulled.
     */
    fun Density.radius(): Float =
        if (isApp) 0.26f * minOf(right.value - side, bottom.value - frameTop).coerceAtLeast(0f) else HomeGeometry.WIDGET_CORNER_DP.dp.toPx()

    Box(
        Modifier
            .matchParentSize()
            // An app being resized is not itself: a tap on it finishes, rather than opening it. On
            // its way out the corner is only a picture.
            .then(
                if (leaving || onDone == null) Modifier else Modifier.pointerInput(Unit) { detectTapGestures(onTap = { finish?.invoke() }) }
            ),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val fade = appear.value.coerceIn(0f, 1f)
            // While it is pulled, the size it asks for, with a soft white glow round it: it is drawn
            // on the wallpaper.
            if (pulling) {
                val out = grow.toPx()
                val frame = Rect(side - out, frameTop - out, right.value + out, bottom.value + out)
                val radius = CornerRadius(radius() + out)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f * fade),
                    topLeft = frame.topLeft, size = frame.size, cornerRadius = radius,
                    style = Stroke(width = 7.dp.toPx()),
                )
                drawRoundRect(
                    color = outline.copy(alpha = 0.95f * fade),
                    topLeft = frame.topLeft, size = frame.size, cornerRadius = radius,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            drawCorner(Offset(right.value, bottom.value), fade * arc, lift)
        }

        // What your finger takes hold of: a generous square over the corner.
        if (!leaving) Box(
            Modifier
                .offset {
                    val half = CORNER_TOUCH.toPx() / 2f
                    // Centred a hair inside the corner, over the arc.
                    val centre = Offset(right.value, bottom.value) - Offset(CORNER_GRIP.toPx(), CORNER_GRIP.toPx())
                    IntOffset((centre.x - half).roundToInt(), (centre.y - half).roundToInt())
                }
                .size(CORNER_TOUCH)
                // Said as what it is and the size it is now, and resizable a column or a row at a
                // time without pulling, for anyone who cannot pull it.
                .semantics {
                    contentDescription = "Resize $name"
                    stateDescription = sizeLabel(live)
                    customActions = Reshape.steps(live, columns, pageRows).map { step ->
                        CustomAccessibilityAction(step.name) { onResize(live, step.spanX, step.spanY) }
                    }
                }
                .pointerInput(item.id, cellWidthPx, cellHeightPx, columns, unitRows) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Taken from the start, so the press is neither a tap on the thing, nor the
                        // start of carrying it, nor a swipe of the whole page.
                        down.consume()
                        held = true
                        val startRight = right.value
                        val startBottom = bottom.value
                        var pull = Offset.Zero
                        var lifted = false
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    lifted = true
                                    break
                                }
                                pull += change.positionChange()
                                change.consume()
                                // A finger that has not really moved yet is still a tap.
                                if (!pulling) {
                                    if (pull.getDistance() < viewConfiguration.touchSlop) continue
                                    pulling = true
                                    pulled(live, true)
                                }
                                // No further than the page's own right and bottom edges.
                                val maxSpanX = (columns - live.col).coerceAtLeast(1)
                                val maxSpanY = (unitRows - live.row).coerceAtLeast(1)
                                val r = (startRight + pull.x).coerceIn(restingRight(1), restingRight(maxSpanX))
                                val lowest = restingBottom(if (isApp) ROW_UNITS else minOf(ROW_UNITS, live.spanY))
                                val b = (startBottom + pull.y).coerceIn(lowest, restingBottom(maxSpanY).coerceAtLeast(lowest))
                                scope.launch {
                                    right.snapTo(r)
                                    bottom.snapTo(b)
                                }
                                val (spanX, spanY) = sizeFor(r, b)
                                blocked = if (spanX == live.spanX && spanY == live.spanY) {
                                    false
                                } else if (onResize(live, spanX, spanY)) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    false
                                } else {
                                    true
                                }
                            }
                        } finally {
                            // However it ends, even taken away mid-pull, the pull is one finished change.
                            held = false
                            if (pulling) {
                                pulling = false
                                pulled(live, false)
                            } else if (lifted) {
                                finish?.invoke()
                            }
                        }
                    }
                },
        )

        // The size, in glass just above your finger while you pull.
        if (pulling) {
            Text(
                text = sizeLabel(live),
                color = palette.onGlass,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .offset {
                        // High enough to clear your fingertip and the top of an app icon.
                        IntOffset(
                            (right.value - 64.dp.toPx()).roundToInt(),
                            (bottom.value - 112.dp.toPx()).roundToInt(),
                        )
                    }
                    .appearIn(fromScale = 0.8f, riseFrom = 10f)
                    .glass(RoundedCornerShape(percent = 50), solid = 0.4f)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
            )
        }
    }
}

/** "3 × 1", "4 × 1½": columns by rows, quarter rows shown as fractions. */
private fun sizeLabel(item: HomeItem): String {
    val whole = item.spanY / ROW_UNITS
    val part = when (item.spanY % ROW_UNITS) {
        1 -> "¼"
        2 -> "½"
        3 -> "¾"
        else -> ""
    }
    val rows = if (whole == 0 && part.isNotEmpty()) part else "$whole$part"
    return "${item.spanX} × $rows"
}

/**
 * The corner to pull, round [tip], the bottom right corner of what it is on: a quarter of a circle
 * hugging that corner, solid round it and fading out towards its two ends, with a soft shadow under
 * it so it reads on any wallpaper. [shown] grows it out of the corner and back; [lift] is how much
 * bigger it stands while a finger is on it.
 */
private fun DrawScope.drawCorner(tip: Offset, shown: Float, lift: Float) {
    if (shown <= 0f) return
    val inset = CORNER_IN.toPx()
    val centre = tip - Offset(inset, inset)
    val outer = CORNER_RADIUS.toPx()
    val stroke = CORNER_STROKE.toPx()
    val r = outer - stroke / 2f
    // Fading in along the corner's diagonal, so only the part round the corner is solid.
    fun along(colour: Color) = Brush.linearGradient(
        0.38f to Color.Transparent,
        0.6f to colour,
        start = centre,
        end = centre + Offset(outer, outer),
    )
    val arcAt = centre - Offset(r, r)
    val arcSize = Size(2f * r, 2f * r)
    scale(shown * lift, pivot = tip) {
        drawArc(
            along(Color.Black.copy(alpha = 0.3f)), startAngle = 0f, sweepAngle = 90f, useCenter = false,
            topLeft = arcAt + Offset(0f, 1.dp.toPx()), size = arcSize, style = Stroke(stroke + 1.5.dp.toPx()),
        )
        drawArc(
            along(Color.White.copy(alpha = 0.94f)), startAngle = 0f, sweepAngle = 90f, useCenter = false,
            topLeft = arcAt, size = arcSize, style = Stroke(stroke),
        )
    }
}

/**
 * The corner: the middle of its circle is this far in from the corner it is on, both ways; it is
 * this big round, and this thick.
 */
private val CORNER_IN = 26.dp
private val CORNER_RADIUS = 32.dp
private val CORNER_STROKE = 5.5.dp

/** The square a finger takes hold of the corner by, and how far inside the corner its middle is. */
private val CORNER_TOUCH = 48.dp
private val CORNER_GRIP = 5.dp

/** The ghost that follows your finger while dragging. */
@Composable
fun DragGhost(
    drag: HomeDragState,
    settings: ZenithSettings,
    appsByKey: Map<String, AppInfo>,
) {
    val item = drag.item ?: return
    val geometry = drag.geometry ?: return
    val density = LocalDensity.current
    val width = with(density) { (drag.cellWidth * item.spanX).toDp() }
    val height = with(density) { (drag.cellHeight * item.spanY).toDp() }
    val topLeft = drag.pointer - drag.grab
    val lift = remember { Animatable(1f) }
    LaunchedEffect(item.id) { lift.animateTo(carriedScale(item), Motion.lift()) }
    val shadowFrame = when {
        item.isWidgetLike -> geometry.widgetFrame(item.spanX, item.spanY)
        item is AppCell && !item.isPlainIcon -> geometry.superIconFrame(item.spanX, (item.spanY / ROW_UNITS).coerceAtLeast(1))
        else -> geometry.iconFrame
    }
    val ghostAlpha by animateFloatAsState(if (drag.overRemove) COPY_ALPHA_OVER_BIN else COPY_ALPHA, Motion.smooth(), label = "ghost")
    val reduced = LocalMotionLevel.current.reduced

    // The gathered ones, behind it: each flies from its place into the stack, fanned a little.
    drag.gathered.forEachIndexed { index, (other, from) ->
        key(other.id) {
            val flight = remember { Animatable(if (reduced) 1f else 0f) }
            LaunchedEffect(Unit) { flight.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 300f)) }
            val depth = (drag.gathered.size - index).coerceAtMost(3)
            val step = with(density) { 5.dp.toPx() }
            GreyCopy(
                item = other,
                geometry = geometry,
                settings = settings,
                appsByKey = appsByKey,
                modifier = Modifier
                    .offset {
                        val stack = topLeft + Offset(step * depth, -step * depth)
                        val at = from + (stack - from) * flight.value
                        IntOffset(at.x.roundToInt(), at.y.roundToInt())
                    }
                    .requiredSize(with(density) { drag.cellWidth.toDp() }, with(density) { (drag.cellHeight * other.spanY).toDp() })
                    .graphicsLayer {
                        val size = 1f + (carriedScale(other) - 0.06f * depth - 1f) * flight.value
                        scaleX = size
                        scaleY = size
                        rotationZ = (if (index % 2 == 0) 5f else -5f) * depth * flight.value
                        alpha = COPY_ALPHA * (0.6f + 0.4f * flight.value)
                    },
            )
        }
    }

    GreyCopy(
        item = item,
        geometry = geometry,
        settings = settings,
        appsByKey = appsByKey,
        modifier = Modifier
            .offset { IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()) }
            .requiredSize(width, height)
            // Off the page, it casts a shadow: a soft pool under it, a little lower than it is.
            .drawWithCache {
                val centre = Offset(
                    (shadowFrame.left + shadowFrame.right) / 2f,
                    (shadowFrame.top + shadowFrame.bottom) / 2f + shadowFrame.height * 0.16f,
                )
                val reach = shadowFrame.width * 0.72f
                val squash = (shadowFrame.height * 0.72f / reach).coerceIn(0.3f, 1f)
                val pool = Brush.radialGradient(
                    listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent),
                    center = centre,
                    radius = reach,
                )
                onDrawBehind {
                    val up = ((lift.value - 1f) / 0.02f).coerceIn(0f, 1f)
                    if (up > 0f) {
                        scale(scaleX = 1f, scaleY = squash, pivot = centre) {
                            drawCircle(pool, radius = reach, center = centre, alpha = up)
                        }
                    }
                }
            }
            .graphicsLayer {
                scaleX = lift.value
                scaleY = lift.value
                alpha = ghostAlpha
            },
    )

    // How many are carried, once there is more than one, on the corner of the icon.
    val count = drag.gathered.size + 1
    androidx.compose.animation.AnimatedVisibility(
        visible = count > 1,
        enter = com.gabriel.zenithui.ui.common.popIn(reduced),
        exit = com.gabriel.zenithui.ui.common.popOut(reduced),
        modifier = Modifier.offset {
            val icon = geometry.iconFrame
            IntOffset((topLeft.x + icon.right - 10.dp.toPx()).roundToInt(), (topLeft.y + icon.top - 10.dp.toPx()).roundToInt())
        },
    ) {
        val palette = LocalPalette.current
        androidx.compose.animation.AnimatedContent(
            targetState = count,
            transitionSpec = { com.gabriel.zenithui.ui.common.rollOver(reduced) },
            label = "carriedCount",
        ) { shown ->
            Box(
                Modifier
                    .size(24.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    // A count on a corner is a badge, and badges are iOS's red with white in them.
                    .background(palette.destructive),
                contentAlignment = Alignment.Center,
            ) {
                Text("$shown", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** As many as can be gathered onto one carried icon. */
private const val MOST_GATHERED = 15

/**
 * The grey copy once it has been let go into the bin, the dock or a folder: it shrinks away into
 * where it went, quicker the nearer it gets, and is gone. With movement reduced it only fades.
 */
@Composable
fun SentGhost(
    sent: Sent,
    drag: HomeDragState,
    settings: ZenithSettings,
    appsByKey: Map<String, AppInfo>,
    onGone: () -> Unit,
) {
    val geometry = drag.geometry
    val reduced = LocalMotionLevel.current.reduced
    val gone by rememberUpdatedState(onGone)
    val away = remember(sent) { Animatable(0f) }
    LaunchedEffect(sent) {
        if (geometry != null) {
            away.animateTo(1f, if (reduced) tween(Motion.REDUCED_MS) else tween(240, easing = FastOutLinearInEasing))
        }
        gone()
    }
    if (geometry == null) return
    val item = sent.item
    val density = LocalDensity.current
    val solid = if (sent.faint) COPY_ALPHA_OVER_BIN else COPY_ALPHA

    GreyCopy(
        item = item,
        geometry = geometry,
        settings = settings,
        appsByKey = appsByKey,
        modifier = Modifier
            .offset { IntOffset(sent.topLeft.x.roundToInt(), sent.topLeft.y.roundToInt()) }
            .requiredSize(
                with(density) { (drag.cellWidth * item.spanX).toDp() },
                with(density) { (drag.cellHeight * item.spanY).toDp() },
            )
            .graphicsLayer {
                val out = away.value
                alpha = solid * (1f - out * out)
                if (!reduced) {
                    val small = carriedScale(item) * (1f - 0.8f * out)
                    scaleX = small
                    scaleY = small
                    val into = sent.into
                    if (into != null) {
                        translationX = (into.x - (sent.topLeft.x + size.width / 2f)) * out
                        translationY = (into.y - (sent.topLeft.y + size.height / 2f)) * out
                    }
                }
            },
    )
}

/**
 * [item] as it stands on the page with the colour drained out of it, so it reads as a stand-in for
 * the real one: what is under your finger while that waits where it was.
 */
@Composable
private fun GreyCopy(
    item: HomeItem,
    geometry: HomeGeometry,
    settings: ZenithSettings,
    appsByKey: Map<String, AppInfo>,
    modifier: Modifier,
) {
    val greyPaint = remember {
        Paint().apply {
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        }
    }
    Box(
        modifier.drawWithContent {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(Offset.Zero, size), greyPaint)
                drawContent()
                canvas.restore()
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        // Carried over the page, it is still on the wallpaper, and its name is written as on the page.
        OnWallpaper {
            HomeItemContent(
                item = item,
                settings = settings,
                appsByKey = appsByKey,
                geometry = geometry,
                onSearch = {},
                onNoteChange = {},
                live = false,
            )
        }
    }
}

/** Puts a row's children at fixed places from its left edge, mirrored when the layout is. */
internal class SlotArrangement(private val lefts: List<Int>) : Arrangement.Horizontal {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, layoutDirection: LayoutDirection, outPositions: IntArray) {
        for (i in sizes.indices) {
            val left = lefts.getOrElse(i) { 0 }
            outPositions[i] = if (layoutDirection == LayoutDirection.Ltr) left else totalSize - left - sizes[i]
        }
    }
}

/**
 * An empty dock's row: the words asking for an app in the middle of the slab, from its edge at
 * [slabLeft] up to the Search key, and the key at [keyLeft], both from the screen's left edge and
 * mirrored right to left as [SlotArrangement] is. [room] is how wide the words may be.
 */
internal class EmptyDockArrangement(private val slabLeft: Int, private val keyLeft: Int) : Arrangement.Horizontal {
    val room: Int get() = (keyLeft - slabLeft - 2 * WORDS_MARGIN_PX).coerceAtLeast(0)

    override fun Density.arrange(totalSize: Int, sizes: IntArray, layoutDirection: LayoutDirection, outPositions: IntArray) {
        val words = sizes.getOrElse(0) { 0 }
        val lefts = intArrayOf((slabLeft + (keyLeft - slabLeft - words) / 2).coerceAtLeast(slabLeft), keyLeft)
        for (i in sizes.indices) {
            val left = lefts.getOrElse(i) { keyLeft }
            outPositions[i] = if (layoutDirection == LayoutDirection.Ltr) left else totalSize - left - sizes[i]
        }
    }

    private companion object {
        /** Kept clear between the words and the slab's end, and the words and the key, in pixels. */
        const val WORDS_MARGIN_PX = 24
    }
}

/**
 * The dock: a slab of clear glass floating just in from the edges of the screen, its corners as
 * round as an iPhone's, with apps on it and no names under them. Apps arrive by being dragged onto
 * it from the home screen, and once there they are rearranged the same way: hold one, slide it
 * along and the others make room; lift it up off the dock and it goes back to the home screen.
 * Holding without moving still opens the app's menu. Something carried over it from the page makes
 * it swell a little, to say that letting go there puts it in.
 *
 * Search is the dock's last place: a round key of clear glass after its apps ([SearchKey]), a little
 * smaller than they are, which opens search. It is always there, with no apps in the dock too, and
 * it is never moved, picked up or taken off.
 *
 * Glass and Floating are both the slab. Across the screen, its apps and the key share out the
 * page's width, so with one for each column each stands under the icons above it; with an app for
 * each column and the key they close up along the slab, a little smaller ([HomeGeometry.dockPacks]).
 * Floating closes up round fewer than four. Icons only puts the apps and the key on the wallpaper
 * with no glass behind them. See [HomeGeometry.dockSlabWidth] and [HomeGeometry.dockIconX].
 */
@Composable
fun DockBar(
    keys: List<String>,
    appsByKey: Map<String, AppInfo>,
    settings: ZenithSettings,
    /** Something from the home screen is being carried over the dock right now. */
    highlight: Boolean,
    onOpen: (String) -> Unit,
    /** A finger has rested on an app long enough: its menu comes, and it may then be picked up. */
    hold: HoldCalls,
    onReorder: (from: Int, to: Int) -> Unit,
    /** An app was lifted off the dock and let go, the middle of its icon at this point on screen. */
    onDragOut: (key: String, iconCentre: Offset) -> Unit,
    /**
     * Where something carried from the page is let go into the dock, on screen: the slab across the
     * screen whatever the style, so a floating dock closed up round its apps takes a drop anywhere
     * along it, as it always has.
     */
    onBounds: (Rect) -> Unit,
    /**
     * Where the middle of each app in the dock stands across the screen, in order: something carried
     * from the page and let go on the dock takes its place among them by these, as an app moved
     * along the dock does.
     */
    onCentres: (List<Float>) -> Unit = {},
    animateEntrance: Boolean = false,
    /** The page's geometry: the dock stands on the same columns and its icons are the same size. */
    geometry: HomeGeometry? = null,
    /** The app whose menu is open: it stands a little larger while it is. */
    heldKey: String? = null,
    /** How the pour squashes the held app as the drop lets go of it; read while drawing. */
    heldSquash: () -> Offset = { Offset(1f, 1f) },
    /** The home screen is being edited: the apps in the dock wiggle and wear a minus too, and a tap opens nothing. */
    editing: Boolean = false,
    onBead: (String) -> Unit = {},
    beads: Boolean = true,
    /** An app taken off the dock pops like a bubble, and one Undo puts back blows back together. */
    bubbles: Bubbles? = null,
    jiggleClock: () -> Float = { 0f },
    jiggleStrength: () -> Float = { 0f },
    modifier: Modifier = Modifier,
    /**
     * Reads whatever moves the dock with a layer, such as its arrival, so the wallpaper in its glass
     * stays where it is on screen while the dock moves.
     */
    tracking: (() -> Unit)? = null,
    /** The Search key was tapped. */
    onSearch: () -> Unit = {},
    /** Where the Search key is laid out, for the search field to stretch out of and back into. */
    onSearchPlaced: (androidx.compose.ui.layout.LayoutCoordinates) -> Unit = {},
    /** Whether the Search key is not to be drawn now, its glass out in the search field: read while drawing. */
    searchHidden: () -> Boolean = { false },
) {
    val haptics = LocalHapticFeedback.current
    val reduced = LocalMotionLevel.current.reduced
    // The apps that have had their entrance. One put in the dock later rises into it once; one
    // that was taken out and comes back rises in again.
    val known = remember { if (animateEntrance) HashSet<String>() else keys.toHashSet() }
    known.retainAll(keys.toSet())
    // Where each app was last seen: how far along the dock, how far off its line, and how big.
    // An app whose place changes — the others closing up round a gap, one more coming in, the one
    // in your hand let go — starts from here and settles to where it now belongs, so nothing in
    // the dock is ever in one place and then in another.
    val seenAt = remember { HashMap<String, FloatArray>() }
    // An app taken off the dock by its minus pops like a bubble where it was last seen, while the
    // others close up round the gap; so where it was is asked before it is forgotten.
    val pops = remember { DockPops(keys) }
    val popping = pops.after(keys, seenAt, if (reduced) null else bubbles)
    seenAt.keys.retainAll(keys.toSet())
    /** How many times each app has been let go, so that being put down is always a fresh start. */
    val drops = remember { HashMap<String, Int>() }
    val density = LocalDensity.current
    val style = settings.dockStyle
    // Closed up round fewer than four, the apps stand somewhere other than across the screen, and
    // going from one to the other is a move like any other, seen from where they were.
    val hugs = HomeGeometry.dockHugs(style, keys.size)
    // Icons only has no glass.
    val paned = style != "none"

    // Where the dock's place is on screen, the whole width and as tall as the slab, and, for when
    // no page has been measured yet and there are no lines to go by, where each icon was found.
    var placeAt by remember { mutableStateOf(Rect.Zero) }
    val measured = remember { androidx.compose.runtime.mutableStateMapOf<Int, Rect>() }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var grabRoot by remember { mutableStateOf(Offset.Zero) }
    var suppressTap by remember { mutableStateOf(false) }

    // The gesture below is set up once and outlives recompositions, so everything it asks at the
    // moment of release is read from live state through these, never from values captured then.
    val currentKeys by rememberUpdatedState(keys)
    val currentOnReorder by rememberUpdatedState(onReorder)
    val currentOnDragOut by rememberUpdatedState(onDragOut)
    val currentHold by rememberUpdatedState(hold)
    val currentEditing by rememberUpdatedState(editing)
    // Each app's icon as it is laid out inside its own layer, for where a touch on it is on screen.
    val iconAt = remember { HashMap<String, androidx.compose.ui.layout.LayoutCoordinates>() }
    // One hold on one app: where the finger is, and whether the app has been picked up yet.
    val holdRun = remember { HoldRun() }

    // Something carried over it from the page: it swells a little, read only while drawing. It
    // used to wear an accent rim as well; the swell alone says it.
    val swell = animateFloatAsState(if (highlight) 1f else 0f, tween(220), label = "dockSwell")
    // The finger's light in the slab. The apps stand over the slab rather than in it, so one carried
    // up off the dock is not cut off at its edge; the light is driven from the whole dock instead of
    // by a touch of the slab's own, so it still comes up under an app as it is pressed.
    val lightScope = rememberCoroutineScope()
    val light = remember { PressLight(lightScope) }
    // How far the tilt floats the dock, read only in its layer (LocalParallax): less than the page's
    // icons, as it sits lower. Its glass follows it as it goes.
    val parallax = LocalParallax.current
    val floating: () -> Unit = remember(parallax) { { parallax.value } }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(HomeGeometry.DOCK_HEIGHT_DP.dp)
            // Found before the dock is given its layer, so that swelling for something carried over
            // it does not move its own lines, nor the place that takes a drop.
            .onGloballyPositioned { coords ->
                val at = coords.boundsInRoot()
                placeAt = at
                // The slab across the screen, its inset in from each side scaled as the home
                // screen is when it is found.
                val width = coords.size.width
                val slab = HomeGeometry.dockSlabWidth("glass", 0, width, 0, density.density)
                val inset = if (width > 0) (width - slab) / 2f * at.width / width else 0f
                onBounds(Rect(at.left + inset, at.top, at.right - inset, at.bottom))
            },
    ) {
        val wide = constraints.maxWidth
        val currentWide by rememberUpdatedState(wide)
        // The page's icon size, or a little smaller once the apps and the Search key are more than
        // the columns and close up along the slab.
        val iconPx = geometry?.dockIcon(keys.size, wide) ?: with(density) { STANDARD_ICON_SIZE.roundToPx() }
        val iconSize = with(density) { iconPx.toDp() }
        val iconSizePx = iconPx.toFloat()
        val currentIconPx by rememberUpdatedState(iconPx)
        // Where each app stands, from the screen's left edge, and after them the Search key's place.
        // Before a page has been measured there are no lines to go by, and they are simply spread out.
        val lefts = remember(geometry, style, keys.size, wide) {
            geometry?.let { g -> List(keys.size + 1) { g.dockIconX(style, it, keys.size, wide) } }
        }
        val currentLefts by rememberUpdatedState(lefts)
        val arrangement = remember(lefts) { lefts?.let { SlotArrangement(it) } }
        // The slab grows and shrinks round its apps as they come and go, or as its style changes.
        // Read while laying out, so that it lays the slab out again and recomposes nothing.
        val slab = animateIntAsState(
            targetValue = HomeGeometry.dockSlabWidth(style, keys.size, wide, iconPx, density.density),
            animationSpec = if (reduced) snap() else spring(dampingRatio = 0.8f, stiffness = 380f),
            label = "dockSlab",
        )

        /**
         * Where icon [index] belongs on screen. Worked out from the dock's place and the page's
         * lines, not measured from the icon: an icon is often somewhere else, on its way to its
         * place, and where it happens to be drawn must never feed back into where it belongs.
         */
        fun slotOf(index: Int): Rect? {
            val place = placeAt
            val left = currentLefts?.getOrNull(index)
            if (left == null || place.isEmpty) return measured[index]
            val side = currentIconPx.toFloat()
            val top = place.top + (place.height - side) / 2f
            return Rect(place.left + left, top, place.left + left + side, top + side)
        }

        // The apps' middles, told again whenever where they belong changes: the dock found, the page
        // measured, an app more or less, another style.
        val currentOnCentres by rememberUpdatedState(onCentres)
        LaunchedEffect(Unit) {
            androidx.compose.runtime.snapshotFlow { List(currentKeys.size) { slotOf(it)?.center?.x ?: 0f } }
                .collect { currentOnCentres(it) }
        }

        /** Carried far enough up to leave the dock. */
        fun liftedNow(): Boolean = draggingIndex != null && dragOffset.y < -iconSizePx * 1.2f

        /** The index the carried icon would take if let go now. */
        fun targetNow(): Int? {
            val carriedFrom = draggingIndex ?: return null
            if (liftedNow()) return carriedFrom
            val carried = (slotOf(carriedFrom)?.center?.x ?: 0f) + dragOffset.x
            return currentKeys.indices.count { it != carriedFrom && (slotOf(it)?.center?.x ?: 0f) < carried }
        }

        val from = draggingIndex
        val spacing = when {
            keys.size <= 1 -> iconSizePx
            // From the page's lines, which stay put as the dock moves. Worked out from where the
            // dock is on the screen, it composed the whole dock again on every frame of the drawer
            // opening, or of the home screen sinking behind an app.
            lefts != null && lefts.size > 1 -> (lefts[1] - lefts[0]).toFloat()
            else -> {
                val a = slotOf(0)
                val b = slotOf(1)
                if (a != null && b != null) b.center.x - a.center.x else iconSizePx
            }
        }
        val lifted = liftedNow()
        val target = targetNow()

        GlassMovedBy(floating) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val grow = 1f + 0.03f * swell.value
                    scaleX = grow
                    scaleY = grow
                    val float = TiltRest.parallaxShift(parallax.value, DOCK_FLOAT_DP, density.density)
                    translationX = float.x
                    translationY = float.y
                }
                .then(
                    if (paned) {
                        Modifier.lightsPane(light) { at ->
                            // From the dock's place onto the slab, which stands in the middle of it.
                            val width = slab.value
                            val x = at.x - (currentWide - width) / 2f
                            if (x in 0f..width.toFloat()) Offset(x, at.y) else null
                        }
                    } else {
                        Modifier
                    }
                ),
        ) {
            if (paned) DockSlab(width = { slab.value }, light = light, tracking = tracking)
            // Empty, the words asking for an app stand in the middle of the slab up to the key.
            val emptyArrangement = remember(lefts, wide) {
                lefts?.let { EmptyDockArrangement(slabLeft = (wide - HomeGeometry.dockSlabWidth("glass", 0, wide, 0, density.density)) / 2, keyLeft = it.last()) }
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = when {
                    keys.isEmpty() && emptyArrangement != null -> emptyArrangement
                    keys.isEmpty() -> Arrangement.SpaceEvenly
                    arrangement != null -> arrangement
                    else -> Arrangement.SpaceEvenly
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (keys.isEmpty()) {
                    // White, with the shadow the names on the wallpaper have, darker with Name shadow
                    // on, as Search's word is: it stands on clear glass that only mists the
                    // wallpaper, or on the wallpaper.
                    Text(
                        text = if (highlight) "Let go to add it" else "Drag an app here to add it to the dock",
                        // On a theme's solid dock, in its own ink instead.
                        color = (if (paned) wallPaneInk() else LocalPalette.current.wallInk).copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        style = LocalTextStyle.current.merge(
                            TextStyle(
                                shadow = if (paned && !LocalTheme.current.isGlass) null
                                else labelShadow(onWallpaper = true, legacyShadow = LocalLabelStyle.current.shadow, density = density.density),
                            )
                        ),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier
                            .padding(vertical = 10.dp)
                            .widthIn(max = with(density) { (emptyArrangement?.room ?: wide).toDp() }),
                    )
                }
                keys.forEachIndexed { index, key ->
                    // What it remembers belongs to this app, in this place, among this many, closed up
                    // or not, since it was last put down. When any of those changes it starts again
                    // from where it was last seen: see seenAt.
                    androidx.compose.runtime.key(key, index, keys.size, drops[key] ?: 0, hugs) {
                    val isCarried = index == from
                    // Neighbours step aside to show where the carried icon will land.
                    val shift = when {
                        from == null || target == null || isCarried -> 0f
                        from < target && index in (from + 1)..target -> -spacing
                        from > target && index in target until from -> spacing
                        else -> 0f
                    }
                    val shiftAnimated by animateFloatAsState(shift, spring(dampingRatio = 0.75f, stiffness = 400f), label = "dockShift")
                    // Picked up, it comes off the dock and rocks once, like anything else that is lifted.
                    val lift by animateFloatAsState(
                        // Held with its menu over it, it grows as an icon on the page does.
                        targetValue = if (isCarried) DOCK_LIFT else if (key == heldKey) HoldTuning.LIFT_ICON else 1f,
                        animationSpec = if (reduced) snap() else Motion.lift(),
                        label = "dockLift",
                    )
                    val fresh = remember { known.add(key) }
                    // Brought back by Undo, it blows back together in its place rather than rising in.
                    val returning = remember { !reduced && bubbles?.takeReturn(dockBubble(key)) == true }
                    val reform = remember { Animatable(if (returning) 0f else 1f) }
                    if (returning) {
                        LaunchedEffect(Unit) { reform.animateTo(1f, tween(BeadMotion.BACK_MS, easing = LinearEasing)) }
                    }
                    val formed by remember { derivedStateOf { reform.value >= BACK_FORMED } }
                    // Woken by the wave of light as it reaches it, and settled by the calm one.
                    val wake = rememberEditWake(editing) { slotOf(index)?.center }
                    // What the icon draws, for its bead to show its corner magnified.
                    val lens = rememberGraphicsLayer()
                    val left = lefts?.getOrNull(index)
                    // Out of its place by this much as it starts, and bigger by this much.
                    val astray = remember {
                        val was = seenAt[key]
                        if (was == null || left == null || reduced) floatArrayOf(0f, 0f, 1f) else floatArrayOf(was[0] - left, was[1], was[2])
                    }
                    val cameDown = astray[2] > 1.001f
                    val settle = remember { Animatable(if (astray[0] == 0f && astray[1] == 0f && !cameDown) 0f else 1f) }
                    LaunchedEffect(Unit) {
                        if (settle.value != 0f) settle.animateTo(0f, Motion.drop())
                    }

                    Box(
                        Modifier
                            .then(
                                if (fresh && !returning) {
                                    Modifier.appearIn(delayMillis = 90 + staggerDelay(index), riseFrom = 26f)
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                // Its droplets and ring, closing in on where it forms.
                                if (returning) {
                                    Modifier.drawWithContent {
                                        drawContent()
                                        drawBurst(
                                            Offset(size.width / 2f, size.height / 2f), size.width, reform.value * BeadMotion.BACK_MS,
                                            BeadMotion.BACK_DROPLETS, inward = true,
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            // The one just put down settles over its neighbours, not under them.
                            .zIndex(if (isCarried || cameDown || key == heldKey) 1f else 0f)
                            .onGloballyPositioned { coords ->
                                if (lefts == null && draggingIndex == null) measured[index] = coords.boundsInRoot()
                            }
                            .graphicsLayer {
                                val back = settle.value
                                val x = (if (isCarried) dragOffset.x else shiftAnimated) + astray[0] * back
                                val y = (if (isCarried) dragOffset.y else 0f) + astray[1] * back
                                val grown = lift * (1f + (astray[2] - 1f) * back)
                                translationX = x
                                translationY = y
                                scaleX = grown
                                scaleY = grown
                                if (key == heldKey) {
                                    val squash = heldSquash()
                                    scaleX *= squash.x
                                    scaleY *= squash.y
                                }
                                // Edited, it wiggles as the icons on the page do, and jolts as it wakes.
                                val shake = jiggleStrength() * wake.level.value
                                if (shake > 0f && !isCarried) {
                                    val phase = (key.hashCode() and 0xFF) / 255f
                                    rotationZ = WIGGLE_ICON * shake *
                                        sin((jiggleClock() * (WIGGLE_HZ + WIGGLE_HZ_SPREAD * phase) + phase) * TWO_PI)
                                }
                                val jolt = wake.jolt.value
                                if (jolt < 1f) {
                                    scaleX *= BeadMotion.joltX(jolt, widget = false)
                                    scaleY *= BeadMotion.joltY(jolt, widget = false)
                                }
                                val forming = reform.value
                                if (forming < 1f) {
                                    val again = BeadMotion.backScale(forming)
                                    scaleX *= again
                                    scaleY *= again
                                    alpha = BeadMotion.backAlpha(forming)
                                }
                                if (left != null) {
                                    val seen = seenAt.getOrPut(key) { FloatArray(3) }
                                    seen[0] = left + x
                                    seen[1] = y
                                    seen[2] = grown
                                }
                            }
                            .launchOrigin(key)
                            // Inside its own layer, which lifts it: where a touch on it is on screen.
                            .onGloballyPositioned { iconAt[key] = it }
                            .pointerInput(key) {
                                detectTapGestures(
                                    onPress = { suppressTap = false },
                                    onTap = { if (!suppressTap && !currentEditing) onOpen(key) },
                                )
                            }
                            .pointerInput(key, index, settings.lockLayout, editing) {
                                val onScreen: (Offset) -> Offset? = { local ->
                                    iconAt[key]?.takeIf { it.isAttached }?.localToRoot(local)
                                }
                                val grab: (Offset) -> Unit = { local ->
                                    suppressTap = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    grabRoot = (slotOf(index)?.topLeft ?: Offset.Zero) + local
                                    dragOffset = Offset.Zero
                                    holdRun.at = onScreen(local) ?: grabRoot
                                    holdRun.carrying = false
                                }
                                // A hold: the menu first, over the dock; the app is only picked up
                                // if the finger then wanders off with it.
                                val began: (Offset) -> Unit = { local ->
                                    grab(local)
                                    val side = currentIconPx.toFloat()
                                    val at = slotOf(index)
                                        ?: Rect(grabRoot.x - side / 2f, grabRoot.y - side / 2f, grabRoot.x + side / 2f, grabRoot.y + side / 2f)
                                    currentHold.start(HoldTarget.Dock(key), at, at, HoldTuning.LIFT_ICON, side * 0.28f, grabRoot)
                                }
                                // The icon follows the finger on a layer of its own, so how far
                                // the finger came is asked of each move, not worked out from where
                                // it is inside an icon that has moved with it.
                                val moved: (Offset, Offset) -> Unit = { local, came ->
                                    holdRun.at = onScreen(local) ?: (holdRun.at + came)
                                    if (holdRun.carrying) {
                                        dragOffset += came
                                    } else if (currentHold.move(holdRun.at)) {
                                        // Picked up: it comes to the finger from where it stood.
                                        holdRun.carrying = true
                                        dragOffset = holdRun.at - grabRoot
                                        draggingIndex = index
                                    }
                                }
                                val ended: () -> Unit = {
                                    if (!holdRun.carrying) {
                                        currentHold.release()
                                    } else {
                                        val start = draggingIndex
                                        val end = targetNow()
                                        when {
                                            liftedNow() -> currentOnDragOut(key, (slotOf(index)?.center ?: grabRoot) + dragOffset)
                                            start != null && end != null && end != start -> currentOnReorder(start, end)
                                        }
                                        // Put down: from where it was let go it settles into its place.
                                        // How far it was carried is left as it is until the next
                                        // pick-up clears it. Clearing it here would draw the icon back
                                        // in its old place for a moment, and that, not where it was
                                        // let go, is what it would then be seen to start from.
                                        drops[key] = (drops[key] ?: 0) + 1
                                        draggingIndex = null
                                    }
                                }
                                val cancelled: () -> Unit = {
                                    if (!holdRun.carrying) {
                                        currentHold.release()
                                    } else if (draggingIndex == index) {
                                        // Also what a gesture hears as its icon is taken out from
                                        // under it, long after it was put down: that is not a drop.
                                        drops[key] = (drops[key] ?: 0) + 1
                                        draggingIndex = null
                                    }
                                }
                                if (editing) {
                                    // Edited, it is picked up the moment the finger moves on it.
                                    dragAtOnce(
                                        holdMs = viewConfiguration.longPressTimeoutMillis,
                                        slop = EDIT_SLOP.toPx(),
                                        onPickUp = { local ->
                                            grab(local)
                                            holdRun.carrying = true
                                            draggingIndex = index
                                        },
                                        onHold = began,
                                        onMove = moved,
                                        onEnd = ended,
                                        onCancel = cancelled,
                                    )
                                } else {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = began,
                                        onDrag = { change, came ->
                                            change.consume()
                                            moved(change.position, came)
                                        },
                                        onDragEnd = ended,
                                        onDragCancel = cancelled,
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val iconShape = ZenithShapes.forIconShape(settings.iconShape)
                        AppIcon(
                            key = key,
                            label = appsByKey[key]?.label ?: "",
                            size = iconSize,
                            shape = iconShape,
                            badge = true,
                            modifier = Modifier
                                .then(
                                    if ((editing || wake.awake) && beads) {
                                        Modifier.drawWithContent {
                                            lens.record { this@drawWithContent.drawContent() }
                                            drawLayer(lens)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .launchOrigin(key)
                                .homePlace(key, dock = true)
                                // Jelly, as the icons on the page are, whatever Pressing says, and
                                // taking the app back as it closes into it.
                                .jellyIcon(iconShape, landing = key)
                                .iconGleam(iconShape)
                                .graphicsLayer {
                                    // A dock app that has just been closed lands back into its place.
                                    val landing = AppLanding.scaleFor(key)
                                    scaleX = landing
                                    scaleY = landing
                                    alpha = (if (isCarried && lifted) 0.75f else 1f) * AppLanding.alphaFor(key)
                                },
                        )
                        MinusBead(
                            shown = wake.awake && beads && !isCarried && formed,
                            name = appsByKey[key]?.label ?: "app",
                            onClick = { onBead(key) },
                            lens = lens,
                            corner = with(density) { Offset(LENS_BIAS.toPx(), LENS_BIAS.toPx()) },
                            modifier = Modifier.align(Alignment.TopStart).offset(x = -BEAD_TOUCH / 2, y = -BEAD_TOUCH / 2),
                        )
                    }
                    }
                }
                // Search, the round key in the dock's last place, after the apps. It moves to its new
                // place as the apps come and go, as they do, and stands still while they are edited.
                val keyLeft = lefts?.lastOrNull()
                val keyAt = remember { Animatable(keyLeft?.toFloat() ?: 0f) }
                LaunchedEffect(keyLeft) {
                    if (keyLeft == null) return@LaunchedEffect
                    if (reduced || keyAt.value == 0f) keyAt.snapTo(keyLeft.toFloat())
                    else keyAt.animateTo(keyLeft.toFloat(), spring(dampingRatio = 0.8f, stiffness = 380f))
                }
                val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                val keyFresh = remember { animateEntrance }
                Box(
                    Modifier
                        .size(iconSize)
                        .then(if (keyFresh) Modifier.appearIn(delayMillis = 90 + staggerDelay(keys.size), riseFrom = 26f) else Modifier)
                        .graphicsLayer {
                            val target = keyLeft ?: return@graphicsLayer
                            translationX = (keyAt.value - target) * (if (rtl) -1f else 1f)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    SearchKey(
                        size = with(density) { HomeGeometry.dockKey(iconPx).toDp() },
                        onOpen = onSearch,
                        enabled = !editing,
                        tracking = tracking,
                        modifier = Modifier
                            .onGloballyPositioned { onSearchPlaced(it) }
                            .drawWithContent { if (!searchHidden()) drawContent() },
                    )
                }
            }
            // Over the dock, where each popping app was last seen: a quick swell, and its bubble bursts.
            popping.forEach { pop ->
                androidx.compose.runtime.key("popping", pop.key) {
                    val out = remember { Animatable(0f) }
                    LaunchedEffect(Unit) {
                        out.animateTo(1f, tween(BURST_MS, easing = LinearEasing))
                        pops.gone(pop)
                    }
                    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .offset { IntOffset((if (rtl) wide - iconPx - pop.left else pop.left).roundToInt(), pop.down.roundToInt()) }
                            .size(iconSize)
                            .drawWithContent {
                                drawContent()
                                drawBurst(
                                    Offset(size.width / 2f, size.height / 2f), size.width, out.value * BURST_MS - BeadMotion.RING_DELAY_MS,
                                    pop.droplets, inward = false,
                                )
                            }
                            .graphicsLayer {
                                val t = out.value * BURST_MS / BeadMotion.POP_MS
                                val swell = BeadMotion.popScale(t)
                                scaleX = swell
                                scaleY = swell
                                alpha = BeadMotion.popAlpha(t)
                            }
                            .brightened { BeadMotion.popGlow(out.value * BURST_MS / BeadMotion.POP_MS) },
                    ) {
                        AppIcon(
                            key = pop.key,
                            label = appsByKey[pop.key]?.label ?: "",
                            size = iconSize,
                            shape = ZenithShapes.forIconShape(settings.iconShape),
                            badge = false,
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * The dock's slab of clear glass, [width] pixels wide and as tall as the box it stands in the middle
 * of: the real dock's, and the small home screens' in setup and Settings, so the two are one pane.
 * [width] is read while laying out, so a slab growing round its apps lays itself out again and
 * recomposes nothing. [light] is the finger's light in it, driven from outside, for a dock that can
 * be pressed; [tracking] reads whatever moves it with a layer.
 */
@Composable
internal fun BoxScope.DockSlab(width: () -> Int, light: PressLight? = null, tracking: (() -> Unit)? = null) {
    Box(
        Modifier
            .align(Alignment.Center)
            .layout { measurable, constraints ->
                val wide = width().coerceIn(0, constraints.maxWidth)
                val placeable = measurable.measure(Constraints.fixed(wide, constraints.maxHeight))
                layout(wide, constraints.maxHeight) { placeable.place(0, 0) }
            }
            .glass(
                RoundedCornerShape(HomeGeometry.DOCK_CORNER_DP.dp),
                strength = 1.15f,
                material = GlassMaterial.Clear,
                interactive = light != null,
                light = light,
                tracking = tracking,
                // Made from the wallpaper: a little of its colour where the dock sits, glowing under it.
                wallpaperTint = true,
            ),
    )
}

/**
 * Lights [light]'s pane under a finger anywhere in this, as an interactive pane lights itself, for
 * a pane with things standing over it that take the finger first: the dock's slab, under its apps.
 * [onPane] turns a point here into one on the pane, or null where the pane is not. It watches the
 * finger without taking it, so taps, holds and drags still belong to whatever is pressed.
 */
private fun Modifier.lightsPane(light: PressLight, onPane: (Offset) -> Offset?): Modifier = pointerInput(light) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val at = onPane(down.position) ?: return@awaitEachGesture
        light.press(at)
        try {
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                onPane(change.position)?.let { light.at = it }
            }
        } finally {
            light.release()
        }
    }
}

/** How much bigger than itself a dock icon is while it is in your hand. */
private const val DOCK_LIFT = 1.14f

/** How far items spread apart, in cells per cell from the middle, as a page slides fully away. */
private const val PAGE_PARALLAX = 0.35f

/**
 * How far the tilt floats things, in dp, when the phone leans all the way from how it is held (see
 * TiltRest.parallaxShift): the icons and widgets on a page, and the dock, which sits lower, half as far.
 */
private const val ITEM_FLOAT_DP = 4f
private const val DOCK_FLOAT_DP = 2f

private const val TWO_PI = 6.2831855f

/** Height of a single 11sp app label line, plus its spacer — the same strip [HomeGeometry] counts. */
private val LABEL_LINE_HEIGHT = HomeGeometry.LABEL_DP.dp

val TransparentColor: Color = Color.Transparent
