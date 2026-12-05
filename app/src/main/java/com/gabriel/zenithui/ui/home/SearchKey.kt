package com.gabriel.zenithui.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gabriel.zenithui.data.HomeGeometry
import com.gabriel.zenithui.ui.common.LocalLabelStyle
import com.gabriel.zenithui.ui.common.LocalMotionLevel
import com.gabriel.zenithui.ui.common.Motion
import com.gabriel.zenithui.ui.common.labelShadow
import com.gabriel.zenithui.ui.common.symbolShadowColour
import com.gabriel.zenithui.ui.theme.GlassMaterial
import com.gabriel.zenithui.ui.theme.GlassMotion
import com.gabriel.zenithui.ui.theme.LocalOnWallpaper
import com.gabriel.zenithui.ui.theme.LocalPalette
import com.gabriel.zenithui.ui.theme.LocalTheme
import com.gabriel.zenithui.ui.theme.ZenithShapes
import com.gabriel.zenithui.ui.theme.glass
import com.gabriel.zenithui.ui.theme.isGlass
import com.gabriel.zenithui.ui.theme.wallPaneInk
import kotlin.math.ceil

/**
 * Search on the home screen: a round key of clear glass at the end of the dock, after its apps,
 * with a magnifier on it in white. Tapping it opens search, its glass stretching into the search
 * field ([SearchField]). With no dock it stands in the band over where the dock would be, at the
 * end of the page's last column.
 *
 * It is [size] across, a little smaller than the dock's icons ([HomeGeometry.dockKey]),
 * so it reads as a key and not as one more app. [enabled] is off while the home screen is edited:
 * it stands still, as it is, and a tap on it opens nothing. [tracking] reads whatever moves it with
 * a layer, such as its arrival, so the wallpaper in its glass stays where it is on screen while it
 * moves.
 */
@Composable
fun SearchKey(
    size: Dp,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tracking: (() -> Unit)? = null,
) {
    val density = LocalDensity.current.density
    // The shadow the names on the wallpaper have, darker with Name shadow on, under the magnifier:
    // it is white on clear glass that only mists the wallpaper. On a theme's solid key, the theme's
    // ink, which needs no shadow to read.
    val glassy = LocalTheme.current.isGlass
    val shadow = if (glassy) labelShadow(onWallpaper = true, legacyShadow = LocalLabelStyle.current.shadow, density = density) else null
    val ink = wallPaneInk()
    val glyph = size * GLYPH_SHARE
    // The key stands on the wallpaper, or on the dock's slab: the same clear glass in Light and in Dark.
    CompositionLocalProvider(LocalOnWallpaper provides true) {
        Box(
            modifier
                .size(size)
                .glass(
                    ZenithShapes.pill,
                    material = GlassMaterial.Clear,
                    interactive = enabled,
                    // Clear glass over the wallpaper leans towards the finger, as Zenith's other clear
                    // glass does.
                    motion = GlassMotion.Lean,
                    pressEnabled = enabled,
                    tracking = tracking,
                    // Made from the wallpaper: a little of its colour where the key sits, glowing under it.
                    wallpaperTint = true,
                )
                .semantics { contentDescription = "Search" }
                .clickable(enabled = enabled, role = Role.Button, onClick = onOpen),
            contentAlignment = Alignment.Center,
        ) {
            // The names' shadow under the magnifier too: a copy of it in the shadow's colour, as far
            // down, so it reads wherever a name does.
            if (shadow != null) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = symbolShadowColour(shadow),
                    modifier = Modifier
                        .size(glyph)
                        .graphicsLayer {
                            translationX = shadow.offset.x
                            translationY = shadow.offset.y
                        },
                )
            }
            Icon(Icons.Rounded.Search, contentDescription = null, tint = ink, modifier = Modifier.size(glyph))
        }
    }
}

/** How big the magnifier is on the key, against the key. */
internal const val GLYPH_SHARE = 0.46f

/**
 * Lays the key out [size] across, as wide as the band it stands in, under the page's last column
 * as [geometry] has it ([HomeGeometry.bandKeyX]); before a page has been measured, a little in from
 * the end.
 */
internal fun Modifier.atBandEnd(geometry: HomeGeometry?, size: Dp): Modifier = layout { measurable, constraints ->
    val side = size.roundToPx()
    val placeable = measurable.measure(Constraints.fixed(side, side))
    val wide = constraints.maxWidth
    val x = geometry?.bandKeyX(wide, side) ?: (wide - side - BAND_END.roundToPx())
    layout(wide, side) { placeable.placeRelative(x.coerceIn(0, (wide - side).coerceAtLeast(0)), 0) }
}

/** How far in from the end of the band the key stands before the page has been measured. */
private val BAND_END = 24.dp

/**
 * The page dots, on their own in the band between the page and the dock: one for each of
 * [pageCount] pages, the dot of the page in view long, sharing its length with the next one's while
 * a page turns, and none at all for a single page ([PageEffects.dotsShown]). They stand on the
 * wallpaper as the names do, white with the names' shadow (a sharp copy of each, as far down), in
 * Light and in Dark. [position] is where the pager is, a page number with a fraction while a page
 * turns, read only while drawing, so a turning page redraws the dots and recomposes nothing.
 */
@Composable
fun PageDots(pageCount: Int, position: () -> Float, modifier: Modifier = Modifier) {
    val density = LocalDensity.current.density
    val shadow = labelShadow(onWallpaper = true, legacyShadow = LocalLabelStyle.current.shadow, density = density)
    val shade = shadow?.let { symbolShadowColour(it) } ?: Color.Transparent
    val drop = shadow?.offset ?: Offset.Zero
    val ink = LocalPalette.current.wallInk
    // How many dots there are, with a fraction while a page is being added or taken away, so its dot
    // grows out of the end of the row or is drawn back into it. Read only while drawing.
    val reduced = LocalMotionLevel.current.reduced
    val dotCount = animateFloatAsState(pageCount.toFloat(), if (reduced) snap() else Motion.page(), label = "pageDots")
    Box(
        modifier.drawBehind {
            val count = dotCount.value
            val at = position()
            // A single page has no dots; a second brings the row in with its dot.
            val shown = PageEffects.dotsShown(count)
            if (shown <= 0f) return@drawBehind
            if (shade.alpha > 0f) translate(drop.x, drop.y) { pageDots(count, at, shown, shade) }
            pageDots(count, at, shown, ink)
        },
    )
}

/**
 * The page dots, [shown] of the way in: one for each of [count] pages, the dot of the page at
 * [position] long, sharing its length with the next one's while a page turns. [count] has a
 * fraction while a page is being added or taken away, and that page's dot is as much there as the
 * fraction says ([PageEffects.dotPresence]), the row making room for it as it comes. They grow in
 * from half their size, and the row is made smaller rather than cut off where it is wider than the
 * room it has.
 */
internal fun DrawScope.pageDots(count: Float, position: Float, shown: Float, ink: Color) {
    val dots = ceil(count - 0.001f).toInt()
    if (dots < 1) return
    val dot = DOT.toPx()
    val gap = DOT_GAP.toPx()
    val stretch = DOT_STRETCH.toPx()
    val at = position.coerceIn(0f, (dots - 1).toFloat())
    // The long dot's length is shared out between two dots while a page turns, so the row's length
    // changes only as a dot comes or goes.
    var row = 0f
    for (index in 0 until dots) {
        val there = PageEffects.dotPresence(count, index)
        row += (dot + stretch * PageEffects.dotWidth(at, index)) * there + (if (index > 0) gap * there else 0f)
    }
    val room = size.width - 2 * DOT_INSET.toPx()
    val fit = if (row > room && room > 0f) room / row else 1f
    scale(fit * (0.5f + 0.5f * shown)) {
        var x = (size.width - row) / 2f
        for (index in 0 until dots) {
            val there = PageEffects.dotPresence(count, index)
            if (index > 0) x += gap * there
            val share = PageEffects.dotWidth(at, index)
            val width = (dot + stretch * share) * there
            val tall = dot * there
            drawRoundRect(
                color = ink,
                topLeft = Offset(x, (size.height - tall) / 2f),
                size = Size(width, tall),
                cornerRadius = CornerRadius(tall / 2f),
                alpha = shown * (0.45f + 0.55f * share) * there,
            )
            x += width
        }
    }
}

/** A page dot, the gap between two, and how much longer the page in view's dot is. */
private val DOT = 7.dp
private val DOT_GAP = 6.dp
private val DOT_STRETCH = 13.dp

/** The least room left between the row of dots and the ends of what it stands in. */
private val DOT_INSET = 12.dp
