package com.gabriel.zenithui.ui.home

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import com.gabriel.zenithui.data.HostedSizes
import com.gabriel.zenithui.data.HostedWidgetCell
import com.gabriel.zenithui.data.StackCell
import com.gabriel.zenithui.data.StackMember
import com.gabriel.zenithui.data.WidgetApps
import com.gabriel.zenithui.ui.common.LocalMotionLevel
import com.gabriel.zenithui.ui.common.Motion
import com.gabriel.zenithui.ui.common.SectionLabel
import com.gabriel.zenithui.ui.common.appearIn
import com.gabriel.zenithui.ui.common.pressBounce
import com.gabriel.zenithui.ui.common.staggerDelay
import com.gabriel.zenithui.ui.common.unfoldIn
import com.gabriel.zenithui.ui.common.unfoldOut
import com.gabriel.zenithui.ui.theme.LocalOnWallpaper
import com.gabriel.zenithui.ui.theme.LocalPalette
import com.gabriel.zenithui.ui.theme.corners
import com.gabriel.zenithui.ui.theme.glass
import com.gabriel.zenithui.ui.theme.inDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The host other apps' widgets are drawn through, for whatever on the home screen draws one. */
val LocalWidgetHost = staticCompositionLocalOf<AppWidgetHost?> { null }

/**
 * Another app's widget, in its frame on the page: drawn by that app, through Android's widget
 * host, at exactly the size of its cells, with a pane of glass behind it if asked for. It draws
 * itself in either widget look, cut to the corners every widget has ([WidgetShape]).
 *
 * Only one view may draw a given widget at a time, so a copy of it — the grey one under a finger,
 * the small home screen in Settings — is [live] false and shows the widget's own preview picture
 * instead. One that did not come through a restore onto this phone offers to put itself back.
 */
@Composable
fun HostedWidget(
    cell: HostedWidgetCell,
    live: Boolean,
    onRestore: (AppWidgetProviderInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val manager = remember(context) { AppWidgetManager.getInstance(context) }
    // Asked again whenever the widget's number changes: a restored one gets a new number once it is put back.
    val info = remember(cell.appWidgetId, cell.provider) {
        manager.getAppWidgetInfo(cell.appWidgetId)?.takeIf { it.provider.flattenToString() == cell.provider }
    }
    Box(
        modifier
            .then(if (cell.glass) Modifier.glass(WidgetShape, strength = 1.1f, interactive = true) else Modifier)
            .clip(WidgetShape),
    ) {
        when {
            // On its pane of glass on the wallpaper, the same glass in Light and in Dark, Zenith's
            // words are white, as on its own widgets there.
            info == null -> MissingWidget(provider = cell.provider, onRestore = onRestore, white = cell.glass && LocalOnWallpaper.current)
            !live -> WidgetPicture(info)
            else -> LiveHostedView(cell.appWidgetId, info)
        }
    }
}

/** The widget itself, as its app draws it, told its size in dp whenever that changes. */
@Composable
private fun LiveHostedView(appWidgetId: Int, info: AppWidgetProviderInfo) {
    val host = LocalWidgetHost.current
    if (host == null) {
        WidgetPicture(info)
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth.value
        val height = maxHeight.value
        // A new view for a new number: the host keeps one view for each widget it draws.
        key(appWidgetId) {
            AndroidView(
                factory = { ctx -> host.createView(ctx, appWidgetId, info) },
                update = { view -> view.tellSize(width, height) },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Tells the widget the room it has, so it can lay itself out for it, and only when that changes. */
private fun AppWidgetHostView.tellSize(widthDp: Float, heightDp: Float) {
    val size = widthDp to heightDp
    if (tag == size || widthDp <= 0f || heightDp <= 0f) return
    tag = size
    runCatching {
        if (Build.VERSION.SDK_INT >= 31) {
            updateAppWidgetSize(Bundle(), listOf(SizeF(widthDp, heightDp)))
        } else {
            @Suppress("DEPRECATION")
            updateAppWidgetSize(null, widthDp.toInt(), heightDp.toInt(), widthDp.toInt(), heightDp.toInt())
        }
    }
}

/** What a widget looks like, from the picture its app gives of it, or its icon when there is none. */
@Composable
private fun WidgetPicture(info: AppWidgetProviderInfo) {
    val context = LocalContext.current
    val picture by produceState<ImageBitmap?>(initialValue = null, info.provider) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val density = context.resources.displayMetrics.densityDpi
                (info.loadPreviewImage(context, density) ?: info.loadIcon(context, density))
                    ?.let { drawable ->
                        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 256
                        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 256
                        val scale = minOf(1f, 640f / maxOf(w, h))
                        drawable.toBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1)).asImageBitmap()
                    }
            }.getOrNull()
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        picture?.let { Image(it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp)) }
    }
}

/**
 * A widget that is not on this phone in the way it was: brought by a backup from another, or one
 * whose app has gone. If its app is here it can be put back with a tap, in the same place. Its
 * words are [white] on glass that stands on the wallpaper, and in the mode's ink anywhere else.
 */
@Composable
private fun MissingWidget(provider: String, onRestore: (AppWidgetProviderInfo) -> Unit, white: Boolean = false) {
    val palette = LocalPalette.current.let { if (white) it.inDark() else it }
    val context = LocalContext.current
    val found = remember(provider) {
        runCatching {
            AppWidgetManager.getInstance(context).installedProviders.firstOrNull { it.provider.flattenToString() == provider }
        }.getOrNull()
    }
    val app = remember(found) {
        found?.let { runCatching { it.loadLabel(context.packageManager) }.getOrNull() }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.onGlass.copy(alpha = 0.08f))
            .then(if (found != null) Modifier.clickable { onRestore(found) } else Modifier)
            .padding(12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = palette.onGlassMuted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            if (found != null) "Tap to put ${app ?: "this widget"} back" else "This widget's app is not on this phone",
            color = palette.onGlassMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 3,
        )
    }
}

/**
 * A stack of widgets: one at a time, a swipe up or down for the next, the way the Smart Stacks on
 * an iPhone go. Small dots at its edge say how many there are and which is showing; they come up
 * while it is being swiped and fade a moment after it settles. [content] draws each member.
 */
@Composable
fun WidgetStack(
    stack: StackCell,
    onShown: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable (StackMember) -> Unit,
) {
    val palette = LocalPalette.current
    val reduced = LocalMotionLevel.current.reduced
    val pager = rememberPagerState(pageCount = { stack.members.size })
    var dotsUp by remember { mutableStateOf(false) }
    val shown by rememberUpdatedState(onShown)
    // Told the member that has settled, and told again when the members change under it: the pager
    // keeps showing the same widget by its key and moves it to its new place without scrolling, so
    // only the settled page, which follows that move, says where it is now.
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { shown(it) }
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.isScrollInProgress }.collect { moving ->
            if (moving) dotsUp = true else {
                delay(1200)
                dotsUp = false
            }
        }
    }
    val dots by animateFloatAsState(if (dotsUp) 1f else 0f, if (reduced) tween(Motion.REDUCED_MS) else tween(260), label = "stackDots")
    Box(modifier) {
        VerticalPager(state = pager, modifier = Modifier.fillMaxSize(), key = { stack.members[it].id }) { page ->
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // The one leaving shrinks back a little and dims, so the next reads as coming over it.
                        if (!reduced) {
                            val off = (pager.currentPage - page + pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
                            val back = kotlin.math.abs(off)
                            val s = 1f - 0.06f * back
                            scaleX = s
                            scaleY = s
                            alpha = 1f - 0.35f * back
                        }
                    },
            ) {
                content(stack.members[page])
            }
        }
        if (stack.members.size > 1) {
            Column(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
                    .graphicsLayer { alpha = 0.3f + 0.7f * dots },
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(stack.members.size) { index ->
                    val near = 1f - kotlin.math.abs(pager.currentPage + pager.currentPageOffsetFraction - index).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .width(4.dp)
                            .height(4.dp + 6.dp * near)
                            .clip(RoundedCornerShape(50))
                            .background(palette.onGlass.copy(alpha = 0.35f + 0.55f * near)),
                    )
                }
            }
        }
    }
}

/**
 * Picking up something that has touches of its own inside it — another app's widget, a stack
 * that pages. It is watched from above without taking anything, so the widget inside still gets
 * its taps and scrolls; a finger that stays still long enough is a pick-up, and from then on the
 * touch is the carry's and what is inside is told it was cancelled.
 */
internal suspend fun PointerInputScope.holdToCarry(
    onStart: (Offset) -> Unit,
    /** The finger has moved: where it is now, inside this thing. */
    onDrag: (Offset) -> Unit,
    /** Let go, with how far it was carried in all. */
    onEnd: (Float) -> Unit,
    onCancel: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val slop = viewConfiguration.touchSlop
        var at = down.position
        // Still held when the time runs out: a lift, or a move past the slop, before then is not.
        var held = true
        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed || (change.position - down.position).getDistance() > slop) break
                at = change.position
            }
            held = false
        }
        if (!held) return@awaitEachGesture
        onStart(at)
        var travelled = 0f
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
            if (change == null) {
                onCancel()
                return@awaitEachGesture
            }
            change.consume()
            if (!change.pressed) {
                onEnd(travelled)
                return@awaitEachGesture
            }
            travelled += (change.position - change.previousPosition).getDistance()
            onDrag(change.position)
        }
    }
}

// ------------------------------------------------------------------------------- the gallery

/** One app's widgets, for the gallery, with [key] the app's own icon in the drawer when it has one. */
internal data class ProviderGroup(
    val packageName: String,
    val app: String,
    val providers: List<AppWidgetProviderInfo>,
    val key: String?,
)

/**
 * Every app on the phone that has widgets, A to Z, looked for again each time the gallery opens
 * ([visible]): null until the first look is done. What was found the time before is kept while it
 * looks again, so nothing on the page changes under you as it does.
 */
@Composable
internal fun rememberWidgetApps(visible: Boolean): List<ProviderGroup>? {
    val context = LocalContext.current
    val groups by produceState<List<ProviderGroup>?>(initialValue = null, visible) {
        if (!visible) return@produceState
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            runCatching { AppWidgetManager.getInstance(context).installedProviders }.getOrNull().orEmpty()
                .filter { it.provider.packageName != context.packageName }
                .groupBy { it.provider.packageName }
                .map { (pkg, providers) ->
                    val app = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
                    val key = runCatching { pm.getLaunchIntentForPackage(pkg)?.component }.getOrNull()
                        ?.let { "${it.packageName}/${it.className}" }
                    ProviderGroup(pkg, app, providers.sortedBy { runCatching { it.loadLabel(pm) }.getOrDefault("") }, key)
                }
                .sortedBy { it.app.lowercase() }
        }
    }
    return groups
}

/**
 * The gallery's "From your apps": every app on the phone that has widgets ([groups], null while
 * they are being looked for), A to Z, each opening out to its widgets in a row — each one's
 * picture, its name and the room it takes on this grid. A tap on one puts it on the home screen.
 */
@Composable
internal fun HostedWidgetPicker(
    groups: List<ProviderGroup>?,
    cellDp: Float,
    rowDp: Float,
    /** The page's icons, in dp: a widget is drawn from the icons in its first cell to those in its last. */
    iconDp: Float,
    columns: Int,
    rows: Int,
    modifier: Modifier = Modifier,
    onPick: (AppWidgetProviderInfo) -> Unit,
) {
    val palette = LocalPalette.current
    val reduced = LocalMotionLevel.current.reduced
    var open by remember { mutableStateOf<String?>(null) }

    Column(modifier) {
        SectionLabel("From your apps", Modifier.padding(start = 4.dp, bottom = 6.dp))
        Text(
            "Widgets from the apps on your phone, drawn by those apps, on Zenith's grid.",
            color = palette.onGlassMuted,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 10.dp),
        )
        // Said only once the phone has been looked through, never while it still is.
        if (groups != null && groups.isEmpty()) {
            Text("No app on this phone offers a widget.", color = palette.onGlassMuted, fontSize = 13.sp, modifier = Modifier.padding(4.dp))
        }
        Column(
            Modifier
                .clip(corners(24.dp))
                .background(palette.onGlass.copy(alpha = 0.06f)),
        ) {
            groups.orEmpty().forEachIndexed { index, group ->
                val expanded = open == group.packageName
                val turn by animateFloatAsState(if (expanded) 180f else 0f, if (reduced) tween(Motion.REDUCED_MS) else Motion.snappy(), label = "providerTurn")
                Row(
                    Modifier
                        .fillMaxWidth()
                        .appearIn(delayMillis = staggerDelay(index), riseFrom = 16f, gentle = true)
                        .clickable { open = if (expanded) null else group.packageName }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val key = group.key
                    if (key != null) com.gabriel.zenithui.ui.common.AppIcon(key = key, label = group.app, size = 34.dp)
                    else Spacer(Modifier.size(34.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(group.app, color = palette.onGlass, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (group.providers.size == 1) "1 widget" else "${group.providers.size} widgets",
                            color = palette.onGlassMuted,
                            fontSize = 12.sp,
                        )
                    }
                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = palette.onGlassMuted, modifier = Modifier.graphicsLayer { rotationZ = turn })
                }
                androidx.compose.animation.AnimatedVisibility(visible = expanded, enter = unfoldIn(reduced), exit = unfoldOut(reduced)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    ) {
                        items(group.providers, key = { it.provider.flattenToString() }) { info ->
                            ProviderCard(info, cellDp, rowDp, iconDp, columns, rows) { onPick(info) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The card near the top of the gallery that says other apps' widgets are here too, and takes you
 * down to them ([onOpen]): a few of those apps' icons on a well, and how many widgets there are
 * ([WidgetApps]). [groups] is null while the phone is still being looked through.
 */
@Composable
internal fun WidgetAppsDoor(groups: List<ProviderGroup>?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    // Only an app with an icon of its own in the drawer can show one.
    val faces = remember(groups) {
        WidgetApps.faces(groups.orEmpty().filter { it.key != null }, { it.providers.size }).map { it.app to it.key.orEmpty() }
    }
    val line = WidgetApps.line(groups?.size, groups?.sumOf { it.providers.size } ?: 0)
    Row(
        modifier
            .fillMaxWidth()
            .pressBounce(0.97f)
            .clip(corners(26.dp))
            .background(palette.onGlass.copy(alpha = 0.06f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onOpen,
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(84.dp)
                .wallpaperWell(corners(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (faces.isEmpty()) {
                // Before the apps are found: a widget's pane, as the card for making one has.
                Box(
                    Modifier
                        .size(56.dp)
                        .glass(corners(17.dp), interactive = false),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            } else {
                // A few of them two by two, as a folder shows what is in it.
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.appearIn(fromScale = 0.9f, gentle = true)) {
                    faces.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { (app, key) ->
                                com.gabriel.zenithui.ui.common.AppIcon(key = key, label = app, size = 28.dp)
                            }
                            if (pair.size == 1) Spacer(Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("App widgets", color = palette.onGlass, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(
                line,
                color = palette.onGlassMuted,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                modifier = Modifier.padding(top = 2.dp, end = 4.dp),
            )
        }
        // Down to them, further down this page.
        Icon(
            Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = palette.onGlassMuted,
            modifier = Modifier.padding(start = 4.dp, end = 6.dp),
        )
    }
}

/** One widget to choose: its picture on a little well, its name, and how many cells it takes here. */
@Composable
private fun ProviderCard(info: AppWidgetProviderInfo, cellDp: Float, rowDp: Float, iconDp: Float, columns: Int, rows: Int, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    val name = remember(info) { runCatching { info.loadLabel(context.packageManager) }.getOrDefault("Widget") }
    val (spanX, spanY) = remember(info, cellDp, rowDp, iconDp, columns, rows) {
        val targetX = if (Build.VERSION.SDK_INT >= 31) info.targetCellWidth else 0
        val targetY = if (Build.VERSION.SDK_INT >= 31) info.targetCellHeight else 0
        HostedSizes.spanFor(info.minWidth, info.minHeight, targetX, targetY, cellDp, rowDp, iconDp, columns, rows)
    }
    Column(
        Modifier
            .width(150.dp)
            .appearIn(fromScale = 0.9f, riseFrom = 14f, gentle = true)
            .pressBounce(0.96f)
            .clip(corners(20.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(corners(16.dp))
                .background(palette.onGlass.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            WidgetPicture(info)
        }
        Spacer(Modifier.height(6.dp))
        Text(name, color = palette.onGlass, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("$spanX × ${spanY / com.gabriel.zenithui.data.ROW_UNITS}", color = palette.onGlassMuted, fontSize = 12.sp)
    }
}
