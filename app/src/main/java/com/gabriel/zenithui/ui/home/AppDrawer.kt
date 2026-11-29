package com.gabriel.zenithui.ui.home

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gabriel.zenithui.data.AppInfo
import com.gabriel.zenithui.data.HomeGeometry
import com.gabriel.zenithui.data.AppSearch
import com.gabriel.zenithui.data.ZenithSettings
import com.gabriel.zenithui.ui.common.AppIcon
import com.gabriel.zenithui.ui.common.LocalIconFromMemory
import com.gabriel.zenithui.ui.common.LocalMotionLevel
import com.gabriel.zenithui.ui.common.appearIn
import com.gabriel.zenithui.ui.common.launchOrigin
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.runtime.rememberCoroutineScope
import com.gabriel.zenithui.data.AppShortcut
import com.gabriel.zenithui.data.DrawerTab
import com.gabriel.zenithui.data.SettingsLinks
import com.gabriel.zenithui.ui.theme.LocalZenithFont
import com.gabriel.zenithui.ui.theme.corners
import kotlinx.coroutines.launch
import com.gabriel.zenithui.ui.common.popIn
import com.gabriel.zenithui.ui.common.popOut
import com.gabriel.zenithui.ui.common.pressBounce
import com.gabriel.zenithui.ui.common.rollOver
import com.gabriel.zenithui.ui.common.staggerDelay
import com.gabriel.zenithui.ui.theme.GlassAtRest
import com.gabriel.zenithui.ui.theme.GlassMaterial
import com.gabriel.zenithui.ui.theme.LocalGlassPlace
import com.gabriel.zenithui.ui.theme.LocalLite
import com.gabriel.zenithui.ui.theme.LocalPalette
import com.gabriel.zenithui.ui.theme.ZenithShapes
import com.gabriel.zenithui.ui.theme.glass
import com.gabriel.zenithui.ui.theme.inkOnTint
import kotlin.math.roundToInt

/**
 * The app drawer. The list scrolls at the top, the single-line search bar sits at the bottom
 * where your thumb already is, and anything the apps do not answer goes to Google.
 */
@Composable
fun AppDrawer(
    apps: List<AppInfo>,
    /** Set when swiping up should show the App Library instead of one long list. */
    groups: List<LibraryGroup>?,
    /** Slides in from the side, the way the iOS App Library does, instead of from below. */
    horizontal: Boolean = false,
    settings: ZenithSettings,
    focusSearch: Boolean,
    /**
     * 0 = fully closed, 1 = fully open. The drawer follows this while you drag. Read only where it
     * is placed and drawn, never while it is composed, so a frame of the swipe composes nothing.
     */
    progress: () -> Float,
    /**
     * Whether it is moving now, under a finger or on its spring, read only while it is placed and
     * drawn: in Lite it is drawn once as it sets off and moved as that picture until it is still
     * ([DrawerSlide]).
     */
    moving: () -> Boolean = { false },
    onDrag: (Float) -> Unit,
    onDragStopped: (Float) -> Unit,
    onOpen: (String) -> Unit,
    onLongPress: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
    /** How many apps across. */
    columns: Int = settings.columns,
    /** Listed A to Z, so the index down the side means something. */
    alphabetical: Boolean = true,
    tabs: List<DrawerTab> = emptyList(),
    workApps: List<AppInfo> = emptyList(),
    onNewTab: () -> Unit = {},
    onEditTab: (Int) -> Unit = {},
    /** Every app's shortcuts, for the search to find among. */
    shortcuts: List<AppShortcut> = emptyList(),
    onShortcut: (AppShortcut) -> Unit = {},
    onSetting: (SettingsLinks.Link) -> Unit = {},
    onCopy: (String) -> Unit = {},
    /** How big, in pixels, the drawer draws its apps' icons, so they can be drawn ahead at that size. */
    onIconSize: (Int) -> Unit = {},
) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    val reduced = LocalMotionLevel.current.reduced
    // In Lite the apps come in with the drawer, already in their places, and it moves as one piece.
    val lite = LocalLite.current
    val oneByOne = DrawerRise.oneByOne(lite)
    // Where the drawer will rest, for its glass to show the wallpaper there while it moves, in Lite.
    val outerPlace = LocalGlassPlace.current
    val movingNow by rememberUpdatedState(moving)
    val where = remember(outerPlace) { GlassAtRest({ movingNow() }, outerPlace) }
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    /** The search bar has the keyboard: its lens lights up while it does. */
    var searching by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    // In the library, the group whose small stack you tapped. Searching always spans every app.
    var openGroup by remember { mutableStateOf<String?>(null) }
    val shownGroup = if (query.isBlank()) groups?.firstOrNull { it.name == openGroup } else null
    val shelves = groups != null && query.isBlank() && shownGroup == null
    // The tab chosen along the top; a tab that has gone is All again.
    var tab by remember { mutableStateOf<TabChoice>(TabChoice.All) }
    if (tab is TabChoice.Made && (tab as TabChoice.Made).index !in tabs.indices) tab = TabChoice.All
    if (tab == TabChoice.Work && workApps.isEmpty()) tab = TabChoice.All

    val filtered = remember(query, apps, shownGroup, tab, tabs, workApps) {
        when {
            shownGroup != null -> shownGroup.apps
            // A search looks everywhere, work apps too, the names that start with what was typed
            // first. The drawer lists every app it finds, not only a first few.
            query.isNotBlank() -> AppSearch.match(query, apps + workApps, limit = Int.MAX_VALUE)
            tab == TabChoice.Work -> workApps
            tab is TabChoice.Made -> tabs[(tab as TabChoice.Made).index].keys.toSet().let { keys -> apps.filter { it.key in keys } }
            else -> apps
        }
    }
    // The index down the side: each letter and where its first app is.
    val sections = remember(filtered, alphabetical, query, shelves) {
        if (!alphabetical || query.isNotBlank() || shelves || filtered.size < 24) emptyList()
        else filtered.withIndex().distinctBy { indexLetter(it.value.label) }.map { indexLetter(it.value.label) to it.index }
    }

    // Composed after the launcher's own handler, so back steps out of a group before closing.
    BackHandler(enabled = shownGroup != null) { openGroup = null }
    LaunchedEffect(openGroup) { gridState.scrollToItem(0) }

    fun searchWeb() {
        if (query.isBlank()) return
        webSearch(context, query.trim())
        onDismiss()
    }

    LaunchedEffect(focusSearch) {
        if (focusSearch) runCatching { focusRequester.requestFocus() }
    }

    // The drawer stays composed between openings, so tidy it up once it is fully closed. Derived,
    // so only crossing the line composes anything, not every frame of the swipe.
    val currentProgress by androidx.compose.runtime.rememberUpdatedState(progress)
    val closed by remember { derivedStateOf { currentProgress() < 0.01f } }
    // Rise slides it up from the foot; Grow and Glass bring it in where it is, as it opens.
    val inPlace = !horizontal && settings.drawerArrival != "rise" && !LocalMotionLevel.current.reduced
    // One clock for every app rising into its place, from the moment the drawer begins to open:
    // see DrawerRise. Each app reads it while it is drawn, so the whole first screenful rises in
    // each time it opens, and nothing is composed for it.
    val riseClock = remember { mutableFloatStateOf(0f) }
    val screenRows = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp / DRAWER_ROW.value).toInt() + 2
    val riseTotal = maxOf(DrawerRise.totalMs(columns * screenRows, columns), staggerDelay(Int.MAX_VALUE) + DrawerRise.SETTLE_MS)
    var everOpen by remember { mutableStateOf(false) }
    LaunchedEffect(closed, oneByOne) {
        if (closed) {
            // Back at the start, ready for the next opening, while nobody can see it.
            riseClock.floatValue = 0f
            // Not before it has ever been open: it is put together ahead of the first swipe, and
            // has nothing to tidy then, nor any business taking the keyboard from a note being typed.
            if (everOpen) {
                query = ""
                openGroup = null
                runCatching { focusManager.clearFocus(force = true) }
                gridState.scrollToItem(0)
            }
            return@LaunchedEffect
        }
        everOpen = true
        // Nothing rises on its own: every app is in its place as the drawer comes in.
        if (!oneByOne) {
            riseClock.floatValue = RISEN
            return@LaunchedEffect
        }
        val start = withFrameMillis { it }
        while (true) {
            val elapsed = (withFrameMillis { it } - start).toFloat()
            riseClock.floatValue = elapsed
            if (elapsed >= riseTotal) break
        }
        riseClock.floatValue = RISEN
    }
    LaunchedEffect(query) { if (query.isNotEmpty()) gridState.scrollToItem(0) }
    // Scrolling the results means you are looking, not typing: give the screen back.
    LaunchedEffect(gridState.isScrollInProgress) {
        if (gridState.isScrollInProgress) runCatching { focusManager.clearFocus() }
    }

    val nestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Already part way closed: keep following the finger rather than scrolling.
                if (available.y > 0f && currentProgress() < 1f) {
                    onDrag(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // The list is at the top and you are still pulling down: start closing.
                if (available.y > 0f) {
                    onDrag(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (currentProgress() < 1f) {
                    onDragStopped(-available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            // Where it stands when still, for its glass to find where it will rest (GlassAtRest).
            .onPlaced { where.rests = it }
            // Moved while placing rather than on a graphics layer: glass inside the drawer lines
            // its wallpaper up with where it really is, and a layer move would not tell it.
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    val hidden = 1f - progress().coerceIn(0f, 1f)
                    when {
                        horizontal -> placeable.place((hidden * placeable.width).roundToInt(), 0)
                        // Growing or clearing where it is; once shut it goes out of the way of fingers.
                        inPlace -> placeable.place(0, if (closed) placeable.height else 0)
                        else -> placeable.place(0, (hidden * placeable.height).roundToInt())
                    }
                }
            }
            // Its own layer: in Lite, while it moves, drawn once and moved as that picture
            // (DrawerSlide), and coming in where it is, grown or lifted as it clears.
            .graphicsLayer {
                compositingStrategy = HeldPicture.strategy(DrawerSlide.held(lite, moving()), CompositingStrategy.Auto)
                if (inPlace) {
                    val shown = progress().coerceIn(0f, 1f)
                    alpha = shown
                    if (settings.drawerArrival == "grow") {
                        // Up out of the foot of the screen, where the swipe begins.
                        val grown = 0.86f + 0.14f * shown
                        scaleX = grown
                        scaleY = grown
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    } else {
                        // A pane clearing where it is, lifting a little as it does.
                        translationY = 24.dp.toPx() * (1f - shown)
                    }
                }
            }
            // Where it is now, however it has been moved, for the same.
            .onPlaced { where.moves = it }
            .draggable(
                orientation = if (horizontal) Orientation.Horizontal else Orientation.Vertical,
                state = rememberDraggableState { delta -> onDrag(delta) },
                onDragStopped = { velocity -> onDragStopped(-velocity) },
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.backdrop.first().copy(alpha = 0.30f),
                        palette.backdrop.last().copy(alpha = 0.80f),
                    )
                )
            )
            // A tap anywhere that is not an app puts the keyboard away, as it does on iOS.
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
    ) {
        // In Lite its glass shows the wallpaper of where it will rest, so it is one picture all the way in.
        CompositionLocalProvider(LocalGlassPlace provides if (lite) where else outerPlace) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // The grab handle only makes sense for a sheet that is pulled down to close.
            if (horizontal) Spacer(Modifier.height(13.dp)) else Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.onGlass.copy(alpha = 0.30f))
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .draggable(
                        orientation = if (horizontal) Orientation.Horizontal else Orientation.Vertical,
                        state = rememberDraggableState { delta -> onDrag(delta) },
                        onDragStopped = { velocity -> onDragStopped(-velocity) },
                    )
                    .padding(horizontal = 26.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    // The name of where you are turns over as that changes: into a group, back
                    // out of it, into what a search found.
                    AnimatedContent(
                        targetState = when {
                            query.isNotBlank() -> "Results"
                            shownGroup != null -> shownGroup.name
                            groups != null -> "App Library"
                            else -> "All apps"
                        },
                        transitionSpec = { rollOver(reduced) },
                        label = "drawerTitle",
                    ) { name ->
                        Text(
                            text = name,
                            color = palette.onGlass,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    // Fewer apps than there were, and the count rolls down; more, and it rolls up.
                    AnimatedContent(
                        targetState = filtered.size,
                        transitionSpec = { rollOver(reduced, down = targetState < initialState) },
                        label = "count",
                    ) { count ->
                        Text(
                            text = "$count apps",
                            color = palette.onGlassMuted,
                            fontSize = 12.sp,
                        )
                    }
                }
                Box(
                    Modifier
                        .size(38.dp)
                        .pressBounce(0.88f)
                        .glass(RoundedCornerShape(percent = 50), strength = 0.9f, material = GlassMaterial.Clear)
                        .clickable { if (shownGroup != null) openGroup = null else onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    // A cross to close, an arrow to go back: one turns into the other where it stands.
                    AnimatedContent(
                        targetState = shownGroup != null,
                        transitionSpec = { popIn(reduced, from = 0.4f, millis = 180).togetherWith(popOut(reduced, to = 0.4f)) },
                        label = "drawerWayOut",
                    ) { back ->
                        Icon(
                            imageVector = if (back) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                            contentDescription = if (back) "Back to App Library" else "Close",
                            tint = palette.onGlass,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // The tabs, in the drawer rather than the library, and put away while searching.
            AnimatedVisibility(
                visible = groups == null && query.isBlank(),
                enter = com.gabriel.zenithui.ui.common.unfoldIn(reduced),
                exit = com.gabriel.zenithui.ui.common.unfoldOut(reduced),
            ) {
                DrawerTabs(
                    tabs = tabs,
                    hasWork = workApps.isNotEmpty(),
                    chosen = tab,
                    onChoose = {
                        tab = it
                        scope.launch { gridState.scrollToItem(0) }
                    },
                    onNew = onNewTab,
                    onEdit = onEditTab,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            BoxWithConstraints(Modifier.weight(1f)) {
                val viewportPx = constraints.maxHeight.toFloat()
                // How many rows of apps the drawer shows at once, and one over: every one of them
                // rises in as it opens, not only the top few.
                val rowsOnShow = (maxHeight / DRAWER_ROW).toInt() + 2
                // As big as its columns have room for, less the grid's margins each side: the size
                // every app's icon is drawn at ahead of time, so it is told where that is decided.
                val iconSize = HomeGeometry.drawerIconDpIn(maxWidth.value, columns).dp
                val iconPx = HomeGeometry.iconPx(iconSize.value, androidx.compose.ui.platform.LocalDensity.current.density)
                LaunchedEffect(iconPx) { onIconSize(iconPx) }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (shelves) 2 else columns),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxSize()
                        // Pulling the list past its top closes a sheet from below; one from the
                        // side closes with a sideways swipe instead.
                        .then(if (horizontal) Modifier else Modifier.nestedScroll(nestedScroll)),
                    contentPadding = PaddingValues(horizontal = if (shelves) 22.dp else 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (shelves) 18.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    if (shelves && groups != null) {
                        itemsIndexed(groups, key = { _, group -> "group:${group.name}" }) { index, group ->
                            LibraryCard(
                                group = group,
                                settings = settings,
                                onOpen = onOpen,
                                onLongPress = {
                                    focusManager.clearFocus()
                                    onLongPress(it)
                                },
                                onExpand = { openGroup = group.name },
                                modifier = Modifier
                                    .animateItem()
                                    .then(
                                        if (index < rowsOnShow * 2 && oneByOne) {
                                            Modifier.riseIn(riseClock, staggerDelay(index), reduced)
                                        } else {
                                            Modifier
                                        }
                                    ),
                            )
                        }
                    } else {
                    // What a search finds that is not an app, above the apps it finds.
                    if (query.isNotBlank()) {
                        item(key = "answers", span = { GridItemSpan(maxLineSpan) }, contentType = "answers") {
                            SearchAnswers(query = query, shortcuts = shortcuts, onCopy = onCopy, onSetting = onSetting, onShortcut = onShortcut)
                        }
                    }
                    itemsIndexed(filtered, key = { _, app -> app.key }, contentType = { _, _ -> "app" }) { index, app ->
                        // The whole first screenful is staggered in, a row at a time from the top
                        // and from left to right along each. Anything further down is composed only
                        // as you scroll to it, by when the clock has run out: it lands at once.
                        val stagger = index < columns * rowsOnShow
                        // Scroll-linked motion: an icon dissolves and shrinks as it slides past
                        // the top or bottom edge, and is left alone once it is fully in view.
                        var itemTop by remember { mutableFloatStateOf(0f) }
                        var itemHeight by remember { mutableFloatStateOf(1f) }
                        Box(
                            Modifier
                                .animateItem()
                                .then(if (stagger && oneByOne) Modifier.riseIn(riseClock, DrawerRise.turn(index, columns), reduced) else Modifier)
                                .onPlaced { coords ->
                                    itemTop = coords.positionInParent().y
                                    itemHeight = coords.size.height.toFloat().coerceAtLeast(1f)
                                }
                                .graphicsLayer {
                                    val clippedTop = (-itemTop).coerceAtLeast(0f)
                                    val clippedBottom =
                                        (itemTop + itemHeight - viewportPx).coerceAtLeast(0f)
                                    val hidden = (maxOf(clippedTop, clippedBottom) / itemHeight)
                                        .coerceIn(0f, 1f)
                                    val visible = 1f - hidden
                                    alpha = visible
                                    val edgeScale = 0.78f + 0.22f * visible
                                    scaleX = edgeScale
                                    scaleY = edgeScale
                                    transformOrigin = TransformOrigin(0.5f, if (itemTop < 0f) 1f else 0f)
                                }
                                .launchOrigin(app.key)
                                .pointerInput(app.key) {
                                    detectTapGestures(
                                        onTap = { onOpen(app.key) },
                                        onLongPress = {
                                            focusManager.clearFocus()
                                            onLongPress(app)
                                        },
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            // Every one is in memory already (see IconLoader.warm): none is read from
                            // a file while the list moves.
                            androidx.compose.runtime.CompositionLocalProvider(LocalIconFromMemory provides true) {
                                AppTile(
                                    key = app.key,
                                    label = app.label,
                                    iconSize = iconSize,
                                    showLabel = true,
                                    shape = ZenithShapes.forIconShape(settings.iconShape),
                                    badge = true,
                                    onGlass = true,
                                )
                            }
                        }
                    }
                    }
                }

                FastScroller(
                    sections = sections,
                    onJump = { index -> scope.launch { gridState.scrollToItem(index) } },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(vertical = 12.dp),
                )

                if (filtered.isEmpty() && query.isNotBlank()) {
                    Column(
                        Modifier
                            .align(Alignment.TopCenter)
                            .appearIn(fromScale = 0.97f, riseFrom = 22f, gentle = true)
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "No apps match “${query.trim()}”",
                            color = palette.onGlassMuted,
                            fontSize = 14.sp,
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            Modifier
                                .appearIn(fromScale = 0.9f)
                                .pressBounce(0.95f)
                                .glass(ZenithShapes.pill, strength = 1f, material = GlassMaterial.Clear)
                                .clickable { searchWeb() }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.TravelExplore,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Search Google for “${query.trim()}”",
                                color = palette.onGlass,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .height(46.dp)
                    .glass(ZenithShapes.pill, strength = 1.1f)
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val lens by animateColorAsState(if (searching) palette.accent else palette.onGlassMuted, tween(220), label = "drawerLens")
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = lens,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it.replace("\n", "") },
                    singleLine = true,
                    maxLines = 1,
                    textStyle = TextStyle(fontFamily = LocalZenithFont.current, color = palette.onGlass, fontSize = 15.sp),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            // The app the search found first; an empty box opens nothing, rather
                            // than whichever app happens to head the list.
                            val first = AppSearch.go(query, apps + workApps)
                            if (first != null) onOpen(first.key) else searchWeb()
                        },
                    ),
                    interactionSource = remember { MutableInteractionSource() },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onFocusChanged { searching = it.isFocused },
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    "Search apps or the web",
                                    color = palette.onGlass.copy(alpha = 0.35f),
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                )
                            }
                            inner()
                        }
                    },
                )
                // Something typed: a way to clear it and a way to take it to the web open out
                // beside it, and close up again when the box is empty.
                AnimatedVisibility(
                    visible = query.isNotEmpty(),
                    enter = popIn(reduced) + expandHorizontally(),
                    exit = popOut(reduced) + shrinkHorizontally(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(26.dp)
                                .pressBounce(0.85f)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(palette.onGlass.copy(alpha = 0.12f))
                                .clickable { query = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = palette.onGlass, modifier = Modifier.size(13.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .size(38.dp)
                                .pressBounce(0.88f)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(palette.accent)
                                .clickable { searchWeb() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.TravelExplore,
                                contentDescription = "Search the web",
                                tint = inkOnTint(palette.accent),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/** The least room a row of apps takes in the drawer: an icon, its name and the gap under it. */
private val DRAWER_ROW = 96.dp

/** The rise clock once every app has risen: past any app's turn, so each is drawn in its place. */
private const val RISEN = Float.MAX_VALUE

/**
 * Rises into its place on the drawer's one [clock] (see [DrawerRise]), its turn coming [turnMs]
 * after the drawer began to open: from a little smaller and lower, fading in. With movement
 * reduced, everything only fades in, together. Read while drawing, so the rise composes nothing.
 */
private fun Modifier.riseIn(clock: androidx.compose.runtime.FloatState, turnMs: Int, reduced: Boolean): Modifier =
    graphicsLayer {
        val elapsed = clock.floatValue
        if (reduced) {
            alpha = (elapsed / com.gabriel.zenithui.ui.common.Motion.REDUCED_MS).coerceIn(0f, 1f)
        } else {
            val risen = DrawerRise.progress(elapsed, turnMs)
            alpha = risen.coerceIn(0f, 1f)
            val scale = RISE_FROM_SCALE + (1f - RISE_FROM_SCALE) * risen
            scaleX = scale
            scaleY = scale
            translationY = (1f - risen) * RISE_FROM_PX
        }
    }

/** How much smaller, and how many pixels lower, an app starts its rise: as appearIn's were. */
private const val RISE_FROM_SCALE = 0.84f
private const val RISE_FROM_PX = 26f

/** One folder in the App Library: a kind of app, and every app of that kind. */
@Immutable
data class LibraryGroup(val name: String, val apps: List<AppInfo>)

/**
 * A library folder, drawn the iOS way: the first three apps at full size so they open in one tap,
 * and the rest as a small stack in the fourth corner that opens the whole group.
 */
@Composable
private fun LibraryCard(
    group: LibraryGroup,
    settings: ZenithSettings,
    onOpen: (String) -> Unit,
    onLongPress: (AppInfo) -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val shape = ZenithShapes.forIconShape(settings.iconShape)
    // Exactly four fit without a stack; any more and the fourth corner becomes the way in.
    val lead = if (group.apps.size <= 4) group.apps else group.apps.take(3)
    val rest = if (group.apps.size <= 4) emptyList() else group.apps.drop(3)

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .glass(corners(26.dp), strength = 0.9f, material = GlassMaterial.Clear)
                .padding(12.dp),
        ) {
            val gap = 10.dp
            val cell = (maxWidth - gap) / 2
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                for (r in 0 until 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (c in 0 until 2) {
                            val i = r * 2 + c
                            Box(Modifier.size(cell), contentAlignment = Alignment.Center) {
                                if (i < lead.size) {
                                    val app = lead[i]
                                    AppIcon(
                                        key = app.key,
                                        label = app.label,
                                        size = cell * 0.9f,
                                        shape = shape,
                                        badge = true,
                                        onGlass = true,
                                        modifier = Modifier
                                            .pressBounce()
                                            .launchOrigin(app.key)
                                            .pointerInput(app.key) {
                                                detectTapGestures(
                                                    onTap = { onOpen(app.key) },
                                                    onLongPress = { onLongPress(app) },
                                                )
                                            },
                                    )
                                } else if (i == 3 && rest.isNotEmpty()) {
                                    MiniStack(apps = rest, size = cell, shape = shape, onClick = onExpand)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = group.name,
            color = palette.onGlass,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** Four tiny icons standing in for the rest of a group. Tapping it opens the group. */
@Composable
private fun MiniStack(
    apps: List<AppInfo>,
    size: androidx.compose.ui.unit.Dp,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val gap = 4.dp
    val inset = 5.dp
    val small = (size - inset * 2 - gap) / 2
    Box(
        Modifier
            .size(size)
            .pressBounce(0.92f)
            .clip(corners(16.dp))
            .background(palette.onGlass.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(inset),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (r in 0 until 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (c in 0 until 2) {
                        val app = apps.getOrNull(r * 2 + c)
                        if (app != null) {
                            AppIcon(key = app.key, label = app.label, size = small, shape = shape, onGlass = true)
                        } else {
                            Spacer(Modifier.size(small))
                        }
                    }
                }
            }
        }
    }
}

/** Hands the query to the device's search app, falling back to Google in a browser. */
fun webSearch(context: Context, query: String) {
    val web = Intent(Intent.ACTION_WEB_SEARCH)
        .putExtra(SearchManager.QUERY, query)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val browser = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    runCatching { context.startActivity(web) }
        .onFailure { runCatching { context.startActivity(browser) } }
}
