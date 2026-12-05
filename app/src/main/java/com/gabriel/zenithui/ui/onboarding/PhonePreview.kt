package com.gabriel.zenithui.ui.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import com.gabriel.zenithui.data.AppCell
import com.gabriel.zenithui.data.AppInfo
import com.gabriel.zenithui.data.FolderCell
import com.gabriel.zenithui.data.HomeGeometry
import com.gabriel.zenithui.data.HomeItem
import com.gabriel.zenithui.data.ROW_UNITS
import com.gabriel.zenithui.data.HostedWidgetCell
import com.gabriel.zenithui.data.ShortcutCell
import com.gabriel.zenithui.data.StackCell
import com.gabriel.zenithui.data.WidgetCell
import com.gabriel.zenithui.data.ZenithSettings
import com.gabriel.zenithui.ui.common.AppIcon
import com.gabriel.zenithui.ui.home.DockSlab
import com.gabriel.zenithui.ui.home.HomeItemContent
import com.gabriel.zenithui.ui.home.LiquidSpot
import com.gabriel.zenithui.ui.home.LiquidWave
import com.gabriel.zenithui.ui.home.OnWallpaper
import com.gabriel.zenithui.ui.home.STANDARD_ICON_SIZE
import com.gabriel.zenithui.ui.home.PageDots
import com.gabriel.zenithui.ui.home.SearchKey
import com.gabriel.zenithui.ui.home.atBandEnd
import com.gabriel.zenithui.ui.home.SlotArrangement
import com.gabriel.zenithui.ui.home.arriveOn
import com.gabriel.zenithui.ui.theme.LocalPalette
import com.gabriel.zenithui.ui.theme.LocalParallax
import com.gabriel.zenithui.ui.theme.LocalTheme
import com.gabriel.zenithui.ui.theme.glassColours
import com.gabriel.zenithui.ui.theme.TiltRest
import com.gabriel.zenithui.ui.theme.LocalBackdrop
import com.gabriel.zenithui.ui.theme.LocalGlassLevels
import com.gabriel.zenithui.ui.theme.NeutralLook
import com.gabriel.zenithui.ui.theme.ZenithShapes
import kotlin.math.min

/** How far the preview floats against the phone's lean, in dp, at the most. */
private const val PHONE_FLOAT_DP = 5f

/** The phone's position on screen, kept outside state: the zoom reads it every frame and must not recompose. */
private class PhoneSpot {
    var coordinates: LayoutCoordinates? = null
}

/**
 * A way of coming home played on the mini phone, as the coming home maker plays it: the wave
 * everything on it rises on ([wave], in the full-size phone's pixels) and the clock it runs on, at
 * rest past the wave's end. Both are read while drawing only, so it playing composes nothing.
 */
class PreviewArrival(val wave: () -> LiquidWave?, val clock: () -> Float)

/** How wide the light of a wave is on the mini phone, in the real screen's dp, and how bright on it at the most. */
private const val ARRIVAL_BAND_DP = 34f
private const val ARRIVAL_LIGHT = 0.42f

/**
 * Your actual home screen, shrunk to fit: the same widgets, your own apps and icons, laid out by the
 * same code that will build the real thing. It is drawn at full phone size and scaled down, so what
 * you see here is exactly what you get, down to the curve of your phone's own screen corners.
 *
 * [shown] lets the page assemble itself: grid items first, then the dock, each counted in order.
 * [halo] is the strength of the soft white light behind it, [sweep] runs a band of light across it
 * once (0 to 1), and [zoom] grows it until it fills the whole screen (0 to 1), for the hand-off to
 * the real home screen. All three are read while drawing only.
 */
@Composable
fun PhonePreview(
    items: List<HomeItem>,
    dock: List<String>,
    appsByKey: Map<String, AppInfo>,
    settings: ZenithSettings,
    wallpaper: ImageBitmap?,
    screenWidth: Dp,
    screenHeight: Dp,
    shown: Int,
    modifier: Modifier = Modifier,
    deviceCorner: Dp = 46.dp,
    halo: () -> Float = { 0f },
    sweep: () -> Float = { 0f },
    zoom: () -> Float = { 0f },
    /** Whether it floats against the phone's lean: on setup's stage, not where it is a picture in a list. */
    floats: Boolean = false,
    /**
     * A wallpaper that moves, drawn into the whole screen in place of [wallpaper] once it is ready,
     * on every frame it asks for by reading state as it draws.
     */
    movingWallpaper: (DrawScope.() -> Unit)? = null,
    /** A way of coming home to play on it, its light running over it as a soft band. */
    arrival: PreviewArrival? = null,
    /** What a tap on it does, said as [tapLabel]; with none it takes no touch at all. */
    onTap: (() -> Unit)? = null,
    tapLabel: String? = null,
) {
    val palette = LocalPalette.current
    val edge = palette.onGlass.copy(alpha = 0.16f)
    // Soft light in the colour the theme's glass catches: white, with no colour in it, in Liquid
    // Glass and Clean, and the first of a glass theme's two colours of light, as its edges are.
    val theme = LocalTheme.current
    val glowColour = remember(theme) { theme.glassColours().rim }
    // Leaning the phone floats the preview a little against the lean, as the lights behind it go
    // with it: the phone is the nearest thing on screen. None of it is left by the time it fills it.
    val parallax = LocalParallax.current
    // A full black shadow under a pale phone reads as a smudge; a lighter one reads as depth.
    val shadow = if (palette.dark) Color.Black else Color.Black.copy(alpha = 0.22f)
    val sweepAlpha = if (palette.dark) 0.22f else 0.30f
    val spot = remember { PhoneSpot() }

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val scale = min(maxWidth / screenWidth, maxHeight / screenHeight).coerceAtLeast(0.05f)
        val phoneWidth = screenWidth * scale
        val phoneHeight = screenHeight * scale
        // Scaled with everything else, so when the phone grows to fill the screen the corner
        // lands exactly on the real screen's corner with no reshaping on the way.
        val corner = deviceCorner * scale
        val shape = RoundedCornerShape(corner)

        // The light behind the phone. Drawn past its own bounds on purpose, so it has no edge.
        Spacer(
            Modifier
                .matchParentSize()
                .drawWithCache {
                    val radius = phoneWidth.toPx() * 0.9f
                    val glow = Brush.radialGradient(
                        listOf(glowColour, glowColour.copy(alpha = 0f)),
                        center = size.center,
                        radius = radius,
                    )
                    onDrawBehind {
                        val strength = halo()
                        if (strength > 0.001f) {
                            drawCircle(glow, radius = radius, center = center, alpha = strength.coerceIn(0f, 1f))
                        }
                    }
                }
        )

        // Measured here, outside the layer that moves, so the zoom always knows where it started.
        Box(
            Modifier
                .size(phoneWidth, phoneHeight)
                .onPlaced { spot.coordinates = it },
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val p = zoom()
                        val coordinates = spot.coordinates
                        if (floats) {
                            val float = TiltRest.parallaxShift(parallax.value, PHONE_FLOAT_DP, density) * (1f - p)
                            translationX = float.x
                            translationY = float.y
                        }
                        if (p > 0f && coordinates != null && coordinates.isAttached) {
                            val grow = 1f + (1f / scale - 1f) * p
                            scaleX = grow
                            scaleY = grow
                            val root = coordinates.findRootCoordinates().size
                            val origin = coordinates.positionInRoot()
                            translationX += (root.width / 2f - (origin.x + size.width / 2f)) * p
                            translationY += (root.height / 2f - (origin.y + size.height / 2f)) * p
                        }
                        shadowElevation = 28.dp.toPx() * scale * (1f - p)
                        ambientShadowColor = shadow
                        spotShadowColor = shadow
                        this.shape = shape
                        clip = true
                    }
                    .drawWithCache {
                        val band = size.width * 0.35f
                        val bandBrush = Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = sweepAlpha), Color.Transparent),
                            startX = 0f,
                            endX = band,
                        )
                        val stroke = 1.dp.toPx()
                        val radius = (corner.toPx() - stroke / 2f).coerceAtLeast(0f)
                        onDrawWithContent {
                            drawContent()
                            if (arrival != null) drawArrivalLight(arrival, scale)
                            val s = sweep()
                            if (s > 0f && s < 1f) {
                                val left = (-0.5f + 2f * s) * size.width - band / 2f
                                translate(left = left) { drawRect(bandBrush, size = Size(band, size.height)) }
                            }
                            val rim = 1f - zoom()
                            if (rim > 0f) {
                                drawRoundRect(
                                    color = edge,
                                    topLeft = Offset(stroke / 2f, stroke / 2f),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    cornerRadius = CornerRadius(radius, radius),
                                    style = Stroke(stroke),
                                    alpha = rim,
                                )
                            }
                        }
                    },
            ) {
                Box(
                    Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .requiredSize(screenWidth, screenHeight)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        },
                ) {
                    MiniHome(
                        items = items,
                        dock = dock,
                        appsByKey = appsByKey,
                        settings = settings,
                        wallpaper = wallpaper,
                        movingWallpaper = movingWallpaper,
                        shown = shown,
                        // Over the last stretch of the zoom the preview's own background dissolves,
                        // so your real wallpaper is already there when the home screen takes over.
                        backgroundAlpha = { ((1f - zoom()) / 0.4f).coerceIn(0f, 1f) },
                        arrival = arrival,
                    )
                }
                // It is a picture of your phone, not a second phone: nothing inside takes a touch,
                // though the picture itself can.
                if (onTap != null) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClickLabel = tapLabel,
                                onClick = onTap,
                            )
                    )
                } else {
                    Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
                }
            }
        }
    }
}

@Composable
private fun MiniHome(
    items: List<HomeItem>,
    dock: List<String>,
    appsByKey: Map<String, AppInfo>,
    settings: ZenithSettings,
    wallpaper: ImageBitmap?,
    movingWallpaper: (DrawScope.() -> Unit)?,
    shown: Int,
    backgroundAlpha: () -> Float,
    arrival: PreviewArrival? = null,
) {
    // The whole phone, for each thing on it to find its middle on as the wave meets it.
    val phone = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Where there is no wallpaper picture, Dark's neutral page, in Light as in Dark: it stands in for
    // the wallpaper, which does not change with the mode, and what stands on it (the names, the
    // glass and the words on the glass) is white in both, so Light's pale page would lose them.
    val ground = NeutralLook.Dark.backdrop
    val backdrop = Brush.verticalGradient(
        listOf(ground.first(), ground.getOrElse(1) { ground.first() }, ground.last())
    )
    // The page settles where everything sits; the dock stands on the same lines.
    var page by remember { mutableStateOf<HomeGeometry?>(null) }
    val density = LocalDensity.current

    // A picture of the phone, drawn small. Neither the lens nor the frosted copy of the wallpaper
    // would line up with the wallpaper in the picture, so its glass is frosted, a body of its own,
    // as in the wallpaper sheet's previews.
    CompositionLocalProvider(LocalGlassLevels provides null, LocalBackdrop provides null) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (arrival != null) Modifier.onPlaced { phone[0] = it } else Modifier)
                .drawBehind { drawRect(backdrop, alpha = backgroundAlpha()) }
        ) {
            if (movingWallpaper != null) {
                Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = backgroundAlpha() }) { movingWallpaper() }
            } else if (wallpaper != null) {
                Image(
                    wallpaper,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = backgroundAlpha() },
                )
            }
            // Laid out exactly like the home screen it becomes: the page, Search in its band and the
            // dock, with nothing written above the page and no page dots.
            Column(Modifier.fillMaxSize().padding(top = statusTop)) {
                // The air under the status bar, as on the home screen.
                Spacer(Modifier.height(8.dp))

                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    val geometry = remember(constraints.maxWidth, constraints.maxHeight, settings.columns, settings.rows, density.density, settings.showLabels, settings.gridDensity) {
                        HomeGeometry(
                            constraints.maxWidth, constraints.maxHeight, settings.columns, settings.rows, density.density, settings.showLabels,
                            rowRatio = HomeGeometry.rowRatioFor(settings.gridDensity, settings.columns),
                        )
                    }
                    val cellWidth = with(density) { geometry.cellWidth.toDp() }
                    val cellHeight = with(density) { geometry.unitHeight.toDp() }
                    val originX = with(density) { geometry.originX.toDp() }
                    val originY = with(density) { geometry.originY.toDp() }
                    SideEffect { page = geometry }

                    // On the wallpaper, as a home page's are, so the names are white.
                    OnWallpaper {
                        items.forEachIndexed { index, item ->
                            key(stableKey(item)) {
                                val visible = index < shown
                                val appear by animateFloatAsState(
                                    targetValue = if (visible) 1f else 0f,
                                    animationSpec = if (visible) spring(dampingRatio = 0.62f, stiffness = 360f) else tween(160),
                                    label = "appear",
                                )
                                // Adding or removing a widget moves the others; they glide rather than jump.
                                val x by animateDpAsState(originX + cellWidth * item.col, spring(dampingRatio = 0.9f, stiffness = 320f), label = "x")
                                val y by animateDpAsState(originY + cellHeight * item.row, spring(dampingRatio = 0.9f, stiffness = 320f), label = "y")
                                val spot = remember { LiquidSpot() }
                                val middle = remember { arrayOf(Offset.Unspecified) }
                                Box(
                                    Modifier
                                        .offset(x, y)
                                        .size(cellWidth * item.spanX, cellHeight * item.spanY)
                                        .then(if (arrival != null) Modifier.onPlaced { middle[0] = middleOn(phone[0], it) } else Modifier)
                                        .graphicsLayer {
                                            alpha = appear.coerceIn(0f, 1f)
                                            val s = 0.82f + 0.18f * appear
                                            scaleX = s
                                            scaleY = s
                                            if (arrival != null) arriving(arrival, spot) { middle[0] }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    HomeItemContent(
                                        item = item,
                                        settings = settings,
                                        appsByKey = appsByKey,
                                        geometry = geometry,
                                        onSearch = {},
                                        onNoteChange = {},
                                        // The real one is on the home screen: a widget can only be drawn once.
                                        live = false,
                                    )
                                }
                            }
                        }
                    }
                }

                // The page dots in the middle of their band, as on the home screen, and with no dock
                // the Search key at its end. A picture only: the key's semantics are cleared at the
                // head of its chain, so TalkBack is not offered a button that does nothing.
                val docked = settings.showDock
                Box(
                    Modifier.fillMaxWidth().height(HomeGeometry.SEARCH_BAND_DP.dp).miniArriving(arrival, phone),
                    contentAlignment = Alignment.Center,
                ) {
                    PageDots(pageCount = 1, position = { 0f }, modifier = Modifier.fillMaxSize())
                    if (!docked) {
                        SearchKey(
                            size = HomeGeometry.SEARCH_BAND_KEY_DP.dp,
                            onOpen = {},
                            enabled = false,
                            modifier = Modifier.clearAndSetSemantics {}.atBandEnd(page, HomeGeometry.SEARCH_BAND_KEY_DP.dp),
                        )
                    }
                }

                if (docked) {
                    // On the wallpaper, as the real dock is, so its slab is the same glass.
                    OnWallpaper {
                        MiniDock(
                            dock = dock,
                            appsByKey = appsByKey,
                            settings = settings,
                            page = page,
                            // Its apps come after the page's while the home screen is put together.
                            shownFrom = items.size,
                            shown = shown,
                            modifier = Modifier.padding(bottom = navBottom + 10.dp).miniArriving(arrival, phone),
                        )
                    }
                } else {
                    Spacer(Modifier.padding(bottom = navBottom).height(10.dp))
                }
            }
        }
    }
}

/**
 * The dock as the home screen draws it: the same slab of glass, with its apps and the Search key
 * after them in the same places ([HomeGeometry.dockIconX]) and no names, standing still. Its apps
 * arrive in turn, after the page's [shownFrom] things, as [shown] counts up, and the key after them.
 */
@Composable
private fun MiniDock(
    dock: List<String>,
    appsByKey: Map<String, AppInfo>,
    settings: ZenithSettings,
    page: HomeGeometry?,
    shownFrom: Int,
    shown: Int,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val style = settings.dockStyle
    BoxWithConstraints(modifier.fillMaxWidth().height(HomeGeometry.DOCK_HEIGHT_DP.dp)) {
        val wide = constraints.maxWidth
        val iconPx = page?.dockIcon(dock.size, wide) ?: with(density) { STANDARD_ICON_SIZE.roundToPx() }
        // Icons only has no glass.
        if (style != "none") {
            val slab = HomeGeometry.dockSlabWidth(style, dock.size, wide, iconPx, density.density)
            DockSlab(width = { slab })
        }
        val arrangement = remember(page, style, dock.size, wide) {
            page?.let { g -> SlotArrangement(List(dock.size + 1) { g.dockIconX(style, it, dock.size, wide) }) }
        }
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = arrangement ?: Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            dock.forEachIndexed { index, appKey ->
                key(appKey) {
                    val visible = shownFrom + index < shown
                    val appear by animateFloatAsState(
                        targetValue = if (visible) 1f else 0f,
                        animationSpec = if (visible) spring(dampingRatio = 0.62f, stiffness = 360f) else tween(160),
                        label = "dockAppear",
                    )
                    Box(contentAlignment = Alignment.Center) {
                        AppIcon(
                            key = appKey,
                            label = appsByKey[appKey]?.label ?: "",
                            size = with(density) { iconPx.toDp() },
                            shape = ZenithShapes.forIconShape(settings.iconShape),
                            modifier = Modifier.graphicsLayer {
                                alpha = appear.coerceIn(0f, 1f)
                                val s = 0.7f + 0.3f * appear
                                scaleX = s
                                scaleY = s
                            },
                        )
                    }
                }
            }
            // Search, the round key after the apps, arriving after them.
            val keyVisible = shownFrom + dock.size < shown
            val keyAppear by animateFloatAsState(
                targetValue = if (keyVisible) 1f else 0f,
                animationSpec = if (keyVisible) spring(dampingRatio = 0.62f, stiffness = 360f) else tween(160),
                label = "dockKeyAppear",
            )
            Box(Modifier.size(with(density) { iconPx.toDp() }), contentAlignment = Alignment.Center) {
                SearchKey(
                    size = with(density) { HomeGeometry.dockKey(iconPx).toDp() },
                    onOpen = {},
                    enabled = false,
                    modifier = Modifier
                        .clearAndSetSemantics {}
                        .graphicsLayer {
                            alpha = keyAppear.coerceIn(0f, 1f)
                            val s = 0.7f + 0.3f * keyAppear
                            scaleX = s
                            scaleY = s
                        },
                )
            }
        }
    }
}

/** Where the middle of what [node] lays out is on the full-size [phone], in its pixels. */
private fun middleOn(phone: LayoutCoordinates?, node: LayoutCoordinates): Offset =
    if (phone == null || !phone.isAttached || !node.isAttached) Offset.Unspecified
    else phone.localPositionOf(node, Offset(node.size.width / 2f, node.size.height / 2f))

/** Something on the mini phone that met [arrival]'s wave as [spot], on its way to its place. */
private fun GraphicsLayerScope.arriving(arrival: PreviewArrival, spot: LiquidSpot, middle: () -> Offset) {
    val wave = arrival.wave() ?: return
    val clock = arrival.clock()
    if (clock >= wave.totalMs) return
    spot.meet(wave, middle)
    arriveOn(wave, spot, spot.out(clock))
}

/** Something on the mini phone that is not on its page, the dock and Search, arriving as one, as on the home screen. */
@Composable
private fun Modifier.miniArriving(arrival: PreviewArrival?, phone: Array<LayoutCoordinates?>): Modifier {
    if (arrival == null) return this
    val spot = remember { LiquidSpot() }
    val middle = remember { arrayOf(Offset.Unspecified) }
    return this
        .onPlaced { middle[0] = middleOn(phone[0], it) }
        .graphicsLayer { arriving(arrival, spot) { middle[0] } }
}

/**
 * The light of [arrival]'s wave on the mini phone drawn [scale] times its real size: the glass in a
 * picture this small is frosted and cannot catch the ring itself, so it runs over it all as a band.
 */
private fun DrawScope.drawArrivalLight(arrival: PreviewArrival, scale: Float) {
    val wave = arrival.wave() ?: return
    val light = wave.light
    val clock = arrival.clock()
    if (light.peak <= 0f || light.durationMs <= 0f || clock >= light.durationMs) return
    val strength = light.strengthAt(clock / light.durationMs) * ARRIVAL_LIGHT
    if (strength <= 0.005f) return
    val band = ARRIVAL_BAND_DP * density * scale
    val radius = wave.front(clock) * scale
    val outer = radius + band
    val centre = wave.centre * scale
    val inner = ((radius - band) / outer).coerceIn(0f, 1f)
    val middle = (radius / outer).coerceIn(inner, 1f)
    drawCircle(
        Brush.radialGradient(
            0f to Color.Transparent,
            inner to Color.Transparent,
            middle to Color.White.copy(alpha = strength.coerceIn(0f, 1f)),
            1f to Color.Transparent,
            center = centre,
            radius = outer,
        ),
        radius = outer,
        center = centre,
    )
}

/** Items are rebuilt with fresh ids whenever a choice changes; this is what they really are. */
private fun stableKey(item: HomeItem): String = when (item) {
    is WidgetCell -> "w:${item.type}"
    is AppCell -> "a:${item.packageName}/${item.className}"
    is FolderCell -> "f:${item.title}"
    is ShortcutCell -> "s:${item.key}"
    is HostedWidgetCell -> "h:${item.provider}"
    is StackCell -> "k:${item.members.joinToString(",") { it.type.ifEmpty { it.provider } }}"
}
