package com.gabriel.zenithui.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.gabriel.zenithui.data.ArrivalFlips
import com.gabriel.zenithui.data.ArrivalMoves
import com.gabriel.zenithui.data.ArrivalStarter
import com.gabriel.zenithui.data.ArrivalStarts
import com.gabriel.zenithui.data.MadeArrival
import com.gabriel.zenithui.data.MadeArrivals
import com.gabriel.zenithui.data.ZenithSettings
import com.gabriel.zenithui.ui.common.FullPage
import com.gabriel.zenithui.ui.common.GlassButton
import com.gabriel.zenithui.ui.common.LocalMotionLevel
import com.gabriel.zenithui.ui.common.pressBounce
import com.gabriel.zenithui.ui.common.rememberTick
import com.gabriel.zenithui.ui.home.FlyIn
import com.gabriel.zenithui.ui.home.LiquidArrival
import com.gabriel.zenithui.ui.home.LiquidWave
import com.gabriel.zenithui.ui.onboarding.PhonePreview
import com.gabriel.zenithui.ui.onboarding.PreviewArrival
import com.gabriel.zenithui.ui.onboarding.Segmented
import com.gabriel.zenithui.ui.theme.GlassRing
import com.gabriel.zenithui.ui.theme.LocalPalette
import com.gabriel.zenithui.ui.theme.LocalZenithFont
import com.gabriel.zenithui.ui.theme.corners
import com.gabriel.zenithui.ui.theme.inkOnTint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/*
 * Your own coming home: the maker for the way the home screen arrives after an unlock, and the
 * chips on Motion & feel that choose among Zenith's four and yours. The maker is a page of its own
 * over Settings, as the widget maker is over the gallery, in three parts: your home screen small at
 * the top, playing what you set; the panel; and Use it. See
 * specs/2026-11-29-make-your-own-coming-home-design.md.
 */

/** What the maker is opened on: one of yours, new or kept. */
@Immutable
data class ArrivalMakerOpen(
    val design: MadeArrival,
    /** Made just now: kept as the maker closes only if something about it was changed. */
    val isNew: Boolean,
    /** Tells one opening from the next, so each starts afresh. */
    val session: Long = System.nanoTime(),
) {
    companion object {
        /** A new one, called what [designs] leave free, made as Zenith's own Liquid comes. */
        fun fresh(designs: List<MadeArrival>): ArrivalMakerOpen =
            ArrivalMakerOpen(MadeArrival(id = MadeArrivals.newId(), name = MadeArrivals.nextName(designs)), isNew = true)
    }
}

/** How long after the page opens the first play starts: once it has come up. */
private const val OPEN_PLAY_MS = 520L

/** How long after a change it plays again: long enough that a slider being dragged is not played under the finger. */
private const val CHANGE_PLAY_MS = 420L

/**
 * The maker, open while [open] is not null. Closing it in any way keeps what was made under your
 * own ([onKeep]), unless it is new and nothing was changed. [onUse] keeps it and makes it what
 * Coming home is; [onDelete] deletes it. [onClose] hears it going, however it goes.
 */
@Composable
fun ArrivalMaker(
    open: ArrivalMakerOpen?,
    settings: ZenithSettings,
    preview: SettingsPreview,
    onKeep: (MadeArrival) -> Unit,
    onUse: (MadeArrival) -> Unit,
    onDelete: (MadeArrival) -> Unit,
    onClose: () -> Unit,
) {
    // The last one opened stays while the page goes away, so it leaves showing what it showed.
    val last = remember { arrayOfNulls<ArrivalMakerOpen>(1) }
    if (open != null) last[0] = open
    val opening = last[0] ?: return
    key(opening.session) {
        ArrivalMakerPage(
            opening = opening,
            visible = open != null,
            settings = settings,
            preview = preview,
            onKeep = onKeep,
            onUse = onUse,
            onDelete = onDelete,
            onClose = onClose,
        )
    }
}

@Composable
private fun ArrivalMakerPage(
    opening: ArrivalMakerOpen,
    visible: Boolean,
    settings: ZenithSettings,
    preview: SettingsPreview,
    onKeep: (MadeArrival) -> Unit,
    onUse: (MadeArrival) -> Unit,
    onDelete: (MadeArrival) -> Unit,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reduced = LocalMotionLevel.current.reduced
    var design by remember { mutableStateOf(opening.design) }
    /** As it was last kept under your own: null for a new one not kept yet. */
    var keptAs by remember { mutableStateOf(if (opening.isNew) null else opening.design) }
    var finished by remember { mutableStateOf(false) }
    var askingDelete by remember { mutableStateOf(false) }

    /** It as it is kept: its name in one line, and never no name at all. */
    fun named(): MadeArrival {
        val clean = MadeArrivals.cleanName(design.name)
        return design.copy(name = clean.ifEmpty { opening.design.name.ifBlank { MadeArrivals.FIRST_NAME } })
    }

    /** Keeps it as it is now, unless it is new and untouched, or kept already as it is. */
    fun keep() {
        val now = named()
        if (now == keptAs) return
        if (keptAs == null && design == opening.design) return
        onKeep(now)
        keptAs = now
    }

    fun finish() {
        if (finished) return
        finished = true
        keep()
        onClose()
    }

    fun use() {
        if (finished) return
        finished = true
        val now = named()
        keptAs = now
        onUse(now)
    }

    // The work is kept whenever Zenith goes out of sight, so nothing made is lost to a phone call,
    // and when the page is put away from outside it, by the home button, as if closed by hand.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { if (visible && !finished) keep() }
    LaunchedEffect(visible) { if (!visible && !finished) finish() }
    BackHandler(enabled = visible) {
        if (askingDelete) askingDelete = false else finish()
    }

    // ------------------------------------------------------------ playing it on the small home screen
    // One wave and one clock, as on the home screen itself, read by the small one while drawing only.
    val wave = remember { mutableStateOf<LiquidWave?>(null) }
    val clock = remember { Animatable(FlyIn.AT_REST) }
    val ring = remember { GlassRing() }
    val seed = remember { IntArray(1) }
    val played = remember { BooleanArray(1) }
    val now by rememberUpdatedState(design)
    val tuning by rememberUpdatedState(settings.animation)
    val screen = with(density) { Size(preview.screenWidth.toPx(), preview.screenHeight.toPx()) }
    val liveScreen by rememberUpdatedState(screen)
    val arrival = remember { PreviewArrival(wave = { wave.value }, clock = { clock.value }) }

    fun play() {
        val size = liveScreen
        if (size.width <= 0f || size.height <= 0f) return
        ring.screen = size
        ring.density = density.density
        // After an unlock, from the middle of the screen, as the home screen comes home.
        val made = LiquidArrival.wave(now, Offset(size.width / 2f, size.height / 2f), size, tuning, density.density, ++seed[0]) { at, light ->
            ring.reachFrom(at, light)
        }
        wave.value = made
        scope.launch {
            clock.snapTo(0f)
            clock.animateTo(made.totalMs, tween(made.totalMs.roundToInt().coerceAtLeast(1), easing = LinearEasing))
            clock.snapTo(FlyIn.AT_REST)
        }
    }

    // Once as the page opens, and again a moment after any change; with movement reduced, only when asked.
    LaunchedEffect(design.copy(name = ""), visible) {
        if (!visible || reduced) return@LaunchedEffect
        delay(if (played[0]) CHANGE_PLAY_MS else OPEN_PLAY_MS)
        played[0] = true
        play()
    }

    FullPage(
        visible = visible,
        covered = false,
        title = design.name.ifBlank { opening.design.name.ifBlank { MadeArrivals.FIRST_NAME } },
        canGoBack = false,
        titleShown = { 1f },
        onBack = {},
        onClose = ::finish,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val stageHeight = (maxHeight * 0.34f).coerceIn(190.dp, 300.dp)
            Column(Modifier.fillMaxSize()) {
                PhonePreview(
                    items = preview.items,
                    dock = settings.dock,
                    appsByKey = preview.appsByKey,
                    settings = settings,
                    wallpaper = preview.wallpaper,
                    screenWidth = preview.screenWidth,
                    screenHeight = preview.screenHeight,
                    shown = Int.MAX_VALUE,
                    arrival = arrival,
                    onTap = ::play,
                    tapLabel = "Play it again",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(stageHeight)
                        .padding(top = 4.dp, bottom = 2.dp),
                )
                Text(
                    if (reduced) {
                        "Movement is reduced, so the home screen comes home without any of it. Tap it to see this anyway."
                    } else {
                        "Tap your home screen to play it again."
                    },
                    color = LocalPalette.current.onGlassMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                )
                val scroll = rememberScrollState()
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scroll)
                        .padding(horizontal = 16.dp),
                ) {
                    ArrivalPanel(
                        design = design,
                        canDelete = keptAs != null,
                        askingDelete = askingDelete,
                        onChange = { design = it },
                        onAskDelete = { askingDelete = it },
                        onDelete = {
                            askingDelete = false
                            finished = true
                            keptAs?.let(onDelete)
                            onClose()
                        },
                    )
                    Spacer(Modifier.height(24.dp))
                }
                GlassButton(
                    text = "Use It",
                    filled = true,
                    onClick = ::use,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}

/** Everything that can be set, in the order the spec has it. */
@Composable
private fun ArrivalPanel(
    design: MadeArrival,
    canDelete: Boolean,
    askingDelete: Boolean,
    onChange: (MadeArrival) -> Unit,
    onAskDelete: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalPalette.current
    MakerHeading("Start from")
    ChoiceChips(
        options = ArrivalStarter.entries.map { it.name to it.label },
        selected = ArrivalStarter.of(design)?.name.orEmpty(),
        onSelect = { key ->
            val starter = ArrivalStarter.entries.firstOrNull { it.name == key } ?: return@ChoiceChips
            onChange(starter.madeAs(design.id, design.name))
        },
    )
    Spacer(Modifier.height(8.dp))
    Note("Each sets everything below at once. Liquid is Zenith's own, as it comes.")

    MakerHeading("Name")
    MakerField(
        value = design.name,
        placeholder = MadeArrivals.FIRST_NAME,
        onChange = { onChange(design.copy(name = it.replace("\n", " ").take(MadeArrivals.MOST_NAME))) },
    )

    MakerHeading("Order")
    Caption("Comes in first")
    Spacer(Modifier.height(10.dp))
    ChoiceChips(
        options = ArrivalStarts.all.map { it to ArrivalStarts.name(it) },
        selected = design.start,
        onSelect = { onChange(design.copy(start = it)) },
    )
    Spacer(Modifier.height(8.dp))
    Note(startNote(design.start))
    if (design.start != ArrivalStarts.TOGETHER) {
        Spacer(Modifier.height(12.dp))
        PillSlider(
            label = "Across the screen",
            value = design.spreadMs,
            range = 0f..MadeArrivals.MOST_SPREAD_MS,
            display = seconds(design.spreadMs),
        ) { onChange(design.copy(spreadMs = snapped(it, 10f, 0f, MadeArrivals.MOST_SPREAD_MS))) }
        Spacer(Modifier.height(6.dp))
        Note("From the first thing setting off to the last.")
    }

    MakerHeading("Each thing")
    Caption("Comes from")
    Spacer(Modifier.height(10.dp))
    ChoiceChips(
        options = ArrivalMoves.all.map { it to ArrivalMoves.name(it) },
        selected = design.move,
        onSelect = { onChange(design.copy(move = it)) },
    )
    Spacer(Modifier.height(8.dp))
    Note(moveNote(design.move))
    Spacer(Modifier.height(12.dp))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (design.move != ArrivalMoves.PLACE) {
            PillSlider(
                label = "How far",
                value = design.distance,
                range = 0f..MadeArrivals.MOST_DISTANCE,
                display = "${design.distance.roundToInt()} dp",
            ) { onChange(design.copy(distance = snapped(it, 1f, 0f, MadeArrivals.MOST_DISTANCE))) }
        }
        PillSlider(
            label = "Starts at",
            value = design.size,
            range = MadeArrivals.LEAST_SIZE..MadeArrivals.MOST_SIZE,
            display = if (design.size < 0.005f) "Nothing" else "${(design.size * 100f).roundToInt()}%",
        ) { onChange(design.copy(size = snapped(it, 0.05f, MadeArrivals.LEAST_SIZE, MadeArrivals.MOST_SIZE))) }
        PillSlider(
            label = "Spin",
            value = design.spin,
            range = -MadeArrivals.MOST_SPIN..MadeArrivals.MOST_SPIN,
            display = if (design.spin == 0f) "None" else "${design.spin.roundToInt()}°",
        ) { onChange(design.copy(spin = snapped(it, 5f, -MadeArrivals.MOST_SPIN, MadeArrivals.MOST_SPIN))) }
    }
    Spacer(Modifier.height(14.dp))
    Caption("Turns over")
    Spacer(Modifier.height(10.dp))
    Segmented(
        options = ArrivalFlips.all.map { it to ArrivalFlips.name(it) },
        selected = design.flip,
        onSelect = { onChange(design.copy(flip = it)) },
    )
    Spacer(Modifier.height(8.dp))
    Note(
        when (design.flip) {
            ArrivalFlips.SIDE -> "Each thing turns round to face you, like a door."
            ArrivalFlips.FORWARD -> "Each thing tips up to face you, like a card."
            else -> "Each thing faces you the whole way."
        }
    )
    Spacer(Modifier.height(6.dp))
    SwitchRow(
        title = "Fades in",
        says = if (design.fade) "Each thing comes in from clear." else "Each thing is there all along.",
        on = design.fade,
        onToggle = { onChange(design.copy(fade = it)) },
    )

    MakerHeading("Feel")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PillSlider(
            label = "Bounce",
            value = MadeArrivals.bounceOf(design.damping),
            range = 0f..1f,
            display = bounceText(design.damping),
        ) { onChange(design.copy(damping = MadeArrivals.dampingOf(snapped(it, 0.01f, 0f, 1f)))) }
        PillSlider(
            label = "Speed",
            value = MadeArrivals.speedOf(design.stiffness),
            range = MadeArrivals.LEAST_SPEED..MadeArrivals.MOST_SPEED,
            display = timesText(MadeArrivals.speedOf(design.stiffness)),
        ) {
            val speed = snapped(it, 0.05f, MadeArrivals.LEAST_SPEED, MadeArrivals.MOST_SPEED)
            onChange(design.copy(stiffness = MadeArrivals.stiffnessOf(speed).coerceIn(MadeArrivals.LEAST_STIFFNESS, MadeArrivals.MOST_STIFFNESS)))
        }
        PillSlider(
            label = "Light",
            value = design.light,
            range = 0f..1f,
            display = if (design.light < 0.005f) "None" else "${(design.light * 100f).roundToInt()}%",
        ) { onChange(design.copy(light = snapped(it, 0.05f, 0f, 1f))) }
    }
    Spacer(Modifier.height(8.dp))
    Note("Bounce is how far past its place each thing goes before it settles. Light is the wave the glass catches as it comes home, as Liquid's does.")

    if (canDelete) {
        Spacer(Modifier.height(24.dp))
        if (askingDelete) {
            Text(
                "Delete ${design.name.ifBlank { "this animation" }}? If it is the one in use, Zenith comes home on Liquid again.",
                color = palette.onGlass,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(text = "Keep It", onClick = { onAskDelete(false) }, modifier = Modifier.weight(1f))
                DangerButton("Delete", onClick = onDelete, modifier = Modifier.weight(1f))
            }
        } else {
            DangerButton("Delete Animation", onClick = { onAskDelete(true) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun startNote(start: String): String = when (start) {
    ArrivalStarts.EDGES -> "The things farthest out first, in to the middle."
    ArrivalStarts.TOP -> "The top row first, across the screen to the bottom."
    ArrivalStarts.BOTTOM -> "The bottom row first, across the screen to the top."
    ArrivalStarts.LEFT -> "The left first, across the screen to the right."
    ArrivalStarts.RIGHT -> "The right first, across the screen to the left."
    ArrivalStarts.SHUFFLE -> "Each thing in a time of its own, and another order every time."
    ArrivalStarts.TOGETHER -> "Everything at once."
    else -> "The middle first, or the app you closed, and out across the screen with the light, as Liquid does."
}

private fun moveNote(move: String): String = when (move) {
    ArrivalMoves.MIDDLE -> "From nearer the middle, the more so the farther out it is, as Liquid does."
    ArrivalMoves.OUTSIDE -> "From farther out, the more so the farther out it is."
    ArrivalMoves.BELOW -> "From below its place."
    ArrivalMoves.ABOVE -> "From above its place."
    ArrivalMoves.LEFT -> "From the left of its place."
    ArrivalMoves.RIGHT -> "From the right of its place."
    else -> "Where it is: it only grows, turns or clears there."
}

/** [value] to the nearest [step], inside [low] to [high]. */
private fun snapped(value: Float, step: Float, low: Float, high: Float): Float =
    ((value / step).roundToInt() * step).coerceIn(low, high)

/** "0.52 s". */
private fun seconds(ms: Float): String {
    val hundredths = (ms / 10f).roundToInt()
    return "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')} s"
}

/** "1.5×". */
private fun timesText(value: Float): String {
    val tenths = (value * 10f).roundToInt()
    return "${tenths / 10}.${tenths % 10}×"
}

/** How far past its place a spring that damped goes, said as just that: "16% past", or "None". */
private fun bounceText(damping: Float): String {
    val past = (MadeArrivals.overshoot(damping) * 100f).roundToInt()
    return if (past <= 0) "None" else "$past% past"
}

@Composable
private fun MakerHeading(text: String) {
    Text(
        text,
        color = LocalPalette.current.onGlass,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 10.dp),
    )
}

/** A box to type the name in, ringed in the accent while it has the keyboard. */
@Composable
private fun MakerField(value: String, placeholder: String, onChange: (String) -> Unit) {
    val palette = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(corners(14.dp))
            .background(palette.onGlass.copy(alpha = 0.08f))
            .border(1.5.dp, if (focused) palette.accent.copy(alpha = 0.75f) else Color.Transparent, corners(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) Text(placeholder, color = palette.onGlassMuted, fontSize = 15.sp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(fontFamily = LocalZenithFont.current, color = palette.onGlass, fontSize = 15.sp),
            cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused },
        )
    }
}

/** A setting that is on or off, the whole row the switch. */
@Composable
private fun SwitchRow(title: String, says: String, on: Boolean, onToggle: (Boolean) -> Unit) {
    val palette = LocalPalette.current
    val tick = rememberTick()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(corners(16.dp))
            .clickable(role = Role.Switch) {
                tick()
                onToggle(!on)
            }
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.onGlass, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(says, color = palette.onGlassMuted, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        Toggle(checked = on)
    }
}

/** A button that takes something away, in red. */
@Composable
private fun DangerButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text,
        color = Color(0xFFFF453A),
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = modifier
            .pressBounce(0.96f)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFFF453A).copy(alpha = 0.14f))
            .clickable(role = Role.Button) { onClick() }
            .padding(vertical = 14.dp),
    )
}

// ------------------------------------------------------------------ the choice on Motion & feel

/**
 * Coming home's choice: Zenith's own four, then yours by name, then Make your own, as pills that
 * wrap; and with one of yours in use, a way to edit it. [onMake] opens the maker on one of yours,
 * or on a new one for null.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ComingHomeChoice(settings: ZenithSettings, onChoose: (String) -> Unit, onMake: (MadeArrival?) -> Unit) {
    val inUse = MadeArrivals.inUse(settings)
    // One that is gone, or anything this Zenith does not know, comes home on Liquid, and says so.
    val selected = inUse?.style ?: MadeArrivals.builtIn(settings.arrival)
    val own = listOf("liquid" to "Liquid", "centre" to "Middle", "below" to "Below", "cascade" to "Cascade")
    val yours = settings.madeArrivals.map { it.style to it.name.ifBlank { MadeArrivals.FIRST_NAME } }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (own + yours).forEach { (style, label) ->
            ArrivalChip(label = label, on = style == selected, onClick = { onChoose(style) })
        }
        if (MadeArrivals.canMakeMore(settings.madeArrivals)) {
            ArrivalChip(label = "Make your own", on = false, icon = Icons.Rounded.Add, outlined = true, onClick = { onMake(null) })
        }
    }
    if (inUse != null) {
        Spacer(Modifier.height(10.dp))
        ArrivalChip(
            label = "Edit “${inUse.name.ifBlank { MadeArrivals.FIRST_NAME }}”",
            on = false,
            icon = Icons.Rounded.Edit,
            outlined = true,
            onClick = { onMake(inUse) },
        )
    }
}

/** One pill of [ComingHomeChoice]: filled with the accent when it is the one in use; outlined for something that opens the maker. */
@Composable
private fun ArrivalChip(label: String, on: Boolean, onClick: () -> Unit, icon: ImageVector? = null, outlined: Boolean = false) {
    val palette = LocalPalette.current
    val tick = rememberTick()
    val fill by animateColorAsState(
        when {
            on -> palette.accent
            outlined -> Color.Transparent
            else -> palette.onGlass.copy(alpha = 0.08f)
        },
        tween(220),
        label = "arrivalChipFill",
    )
    val ink = if (on) inkOnTint(palette.accent) else palette.onGlass
    Row(
        Modifier
            .pressBounce(0.94f)
            .clip(RoundedCornerShape(50))
            .background(fill)
            .then(if (outlined) Modifier.border(1.dp, palette.onGlass.copy(alpha = 0.22f), RoundedCornerShape(50)) else Modifier)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                if (!on) tick()
                onClick()
            }
            .padding(start = if (icon != null) 11.dp else 14.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
