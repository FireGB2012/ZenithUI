package com.gabriel.zenithui.island

import android.app.ActivityOptions
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.gabriel.zenithui.data.ConfigRepository
import com.gabriel.zenithui.data.Torch
import com.gabriel.zenithui.data.IslandKind
import com.gabriel.zenithui.data.IslandMoment
import com.gabriel.zenithui.data.IslandRules
import com.gabriel.zenithui.data.NotificationDots
import com.gabriel.zenithui.data.NowPlaying
import com.gabriel.zenithui.data.Playing
import com.gabriel.zenithui.data.WallpaperPalette
import com.gabriel.zenithui.data.ZenithSettings
import com.gabriel.zenithui.ui.common.LocalMotionLevel
import com.gabriel.zenithui.ui.common.MotionLevel
import com.gabriel.zenithui.ui.theme.ZenithTheme
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The island over other apps (Zenith Plus): a small window round the camera, drawn over whatever
 * app is open, and a second one for a card while one is open. Zenith starts it while the island is
 * on, Plus is active and Android lets Zenith show over other apps ([sync]), and stops it otherwise.
 *
 * It stays in sight as long as it runs — at rest as a black disc the size of the camera, on the
 * camera, so not to be seen — because Android keeps an app with a window over others running, and
 * would otherwise stop this a minute after Zenith left the screen.
 */
class IslandService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    private val scope = MainScope()
    private var window: WindowManager? = null
    private var pill: ComposeView? = null
    private var card: ComposeView? = null
    /** The drop's own window, under the status bar, on a phone whose status bar keeps the Notch's taps. */
    private var drop: ComposeView? = null

    /** How the Notch moves, shared by its windows, so what is drawn half in one and half in another is one shape. */
    private val motion = NotchMotion()

    private val moments = MutableStateFlow<List<IslandMoment>>(emptyList())
    private val level = MutableStateFlow(0)
    /** What the pill at rest shows beside the battery: charging, the ringer, Do Not Disturb. */
    private val charging = MutableStateFlow(false)
    private val ringerMode = MutableStateFlow("ring")
    private val quiet = MutableStateFlow(false)
    private val fullScreen = MutableStateFlow(false)
    private val sideways = MutableStateFlow(false)
    private val geometry = MutableStateFlow(IslandGeometry.typical())
    private val expanded = MutableStateFlow(false)
    /** For the status card: how long to full on the charger (-1: not known), and battery saver. */
    private val fullIn = MutableStateFlow(-1L)
    private val saver = MutableStateFlow(false)
    /** Whether the drop hangs from the Notch now, for a finger to open it. */
    private val hangs = MutableStateFlow(false)

    /** What both windows draw. */
    private val shown = MutableStateFlow(IslandState(null))
    private val visible = MutableStateFlow(true)

    /** What was showing when the card opened: a message being read stays, whatever comes after it. */
    private var held: Pair<IslandKind, IslandMoment?>? = null

    /** What tapping each notification still showing opens, by when it came in. */
    private val opens = HashMap<Long, PendingIntent?>()
    private var plugged = false

    private val pillParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        title = "Zenith island"
        layoutInDisplayCutoutMode = cutoutMode()
    }

    /** The drop's window: just under the status bar, as small as the drop and a little round it. */
    private val dropParams = WindowManager.LayoutParams(
        1,
        1,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        title = "Zenith island drop"
        layoutInDisplayCutoutMode = cutoutMode()
    }

    private val battery = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val percent = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / scale
            val now = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
            level.value = percent
            charging.value = now
            fullIn.value = if (now && Build.VERSION.SDK_INT >= 28) {
                runCatching { getSystemService(BatteryManager::class.java)?.computeChargeTimeRemaining() }.getOrNull() ?: -1L
            } else {
                -1L
            }
            // The charger going in is a moment; finding it already in, as this starts, is not.
            if (now && !plugged && !isInitialStickyBroadcast) add(IslandMoment(IslandKind.PLUGGED, System.currentTimeMillis(), level = percent))
            plugged = now
        }
    }

    private val ringer = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val mode = ringerWord(intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL))
            ringerMode.value = mode
            if (isInitialStickyBroadcast) return
            add(IslandMoment(IslandKind.RINGER, System.currentTimeMillis(), text = mode))
        }
    }

    /** Do Not Disturb going on or off: a moon on the pill at rest while it is on. */
    private val interruptions = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            quiet.value = quietNow()
        }
    }

    /** Battery saver going on or off, for the status card. */
    private val saving = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            saver.value = getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        }
    }

    private fun ringerWord(mode: Int): String = when (mode) {
        AudioManager.RINGER_MODE_VIBRATE -> "vibrate"
        AudioManager.RINGER_MODE_SILENT -> "silent"
        else -> "ring"
    }

    private fun quietNow(): Boolean {
        val notifications = getSystemService(android.app.NotificationManager::class.java) ?: return false
        return notifications.currentInterruptionFilter.let {
            it != android.app.NotificationManager.INTERRUPTION_FILTER_ALL && it != android.app.NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        }
    }

    private fun add(moment: IslandMoment) = moments.update { IslandRules.prune(it + moment, moment.at) }

    override fun onCreate() {
        super.onCreate()
        savedState.performAttach()
        savedState.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        val manager = getSystemService(WindowManager::class.java)
        if (!Settings.canDrawOverlays(this) || manager == null) {
            stopSelf()
            return
        }
        window = manager
        sideways.value = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        measure()
        val view = compose { Compact() }
        // An app gone full screen hides the status bar for every window: so the island can tell.
        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            fullScreen.value = !insets.isVisible(WindowInsetsCompat.Type.statusBars())
            insets
        }
        if (runCatching { manager.addView(view, pillParams) }.isFailure) {
            stopSelf()
            return
        }
        pill = view
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        place(geometry.value)

        getSystemService(AudioManager::class.java)?.let { ringerMode.value = ringerWord(it.ringerMode) }
        quiet.value = quietNow()
        saver.value = getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        Torch.watch(this)
        registerReceiver(saving, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        registerReceiver(battery, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        registerReceiver(ringer, IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION))
        registerReceiver(interruptions, IntentFilter(android.app.NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED))
        NowPlaying.watch(this)
        NotificationDots.reconnect(this)
        scope.launch {
            NotificationDots.posted.collect { posted ->
                // What the music app says about its own song is the music, not news.
                if (posted.packageName == NowPlaying.now.value?.packageName) return@collect
                val at = System.currentTimeMillis()
                opens[at] = posted.open
                add(IslandMoment(IslandKind.NOTIFICATION, at, posted.packageName, posted.title.ifBlank { posted.text }, if (posted.title.isBlank()) "" else posted.text))
            }
        }
        scope.launch { expanded.collect { open -> if (open) openCard() } }
        // The drop takes taps while it hangs, and while it is still drawn, going: a window over other
        // apps that takes none Android shows only 80% solid.
        scope.launch {
            combine(hangs, snapshotFlow { motion.drip > 0.001f }) { on, seen -> on || seen }.distinctUntilChanged().collect { on -> setDropTouchable(on) }
        }
        scope.launch { follow() }
        // Made a little wider or nudged in Settings: it moves as the slider does, over every app.
        scope.launch {
            ConfigRepository.get(this@IslandService).settings.map { it.island.fit }.distinctUntilChanged().drop(1).collect { measure() }
        }
    }

    private fun compose(content: @Composable () -> Unit) = ComposeView(this).apply {
        setViewTreeLifecycleOwner(this@IslandService)
        setViewTreeSavedStateRegistryOwner(this@IslandService)
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent {
            val store = remember { ConfigRepository.get(this@IslandService) }
            val settings by store.settings.collectAsState()
            // Theirs, but no tilt sensor: the island has no glass to light.
            ZenithTheme(settings.copy(glassShine = false), crossfade = false) {
                CompositionLocalProvider(LocalMotionLevel provides MotionLevel.of(settings.motion, systemAnimations())) {
                    content()
                }
            }
        }
    }

    /** Works out what the island shows, again whenever anything it shows changes, and as clocks tick. */
    private suspend fun follow() {
        val battery = combine(fullIn, saver) { full, saving -> full to saving }
        val resting = combine(charging, ringerMode, quiet, Torch.on, battery) { plugged, mode, dnd, torch, (full, saving) ->
            Resting(plugged, IslandRules.status(mode, dnd), torch, mode, full, saving)
        }
        val flags = combine(fullScreen, sideways, expanded, level, resting) { full, turned, open, percent, rest -> Flags(full, turned, open, percent, rest) }
        combine(ConfigRepository.get(this).settings, NowPlaying.now, moments, NotificationDots.live, flags) { settings, music, list, live, f ->
            Inputs(settings, music, list, live, f)
        }.collectLatest { inputs ->
            while (true) {
                val now = System.currentTimeMillis()
                val next = render(inputs, now) ?: break
                delay((next - now).coerceAtLeast(16L))
            }
        }
    }

    private class Resting(
        val charging: Boolean,
        val status: List<com.gabriel.zenithui.data.NotchStatus>,
        val torch: Boolean,
        val ringer: String,
        val fullIn: Long,
        val saver: Boolean,
    )
    private class Flags(val full: Boolean, val turned: Boolean, val open: Boolean, val level: Int, val resting: Resting)
    private class Inputs(val settings: ZenithSettings, val music: Playing?, val moments: List<IslandMoment>, val live: Map<String, NotificationDots.Live>, val flags: Flags)

    /** Shows what is going on at [now]; answers with when it next needs to look again, or null. */
    private fun render(inputs: Inputs, now: Long): Long? {
        val island = inputs.settings.island
        val hidden = (inputs.flags.full && island.hideFullScreen) || (inputs.flags.turned && island.hideSideways)
        // A call before a timer; of two timers, the newer.
        val clock = inputs.live.values.sortedWith(compareByDescending<NotificationDots.Live> { it.call }.thenByDescending { it.postedAt }).firstOrNull()
        val playing = inputs.music?.playing == true
        val picked = if (hidden) null else IslandRules.pick(island, playing, clock != null, inputs.moments, now)
        val open = inputs.flags.open && !hidden
        val showing = if (open) held ?: picked else picked
        if (inputs.flags.open && (hidden || showing == null)) expanded.value = false
        val kind = showing?.first
        val moment = showing?.second
        val secondary = IslandRules.secondary(island, playing, clock != null, kind)
        val from = when (kind) {
            IslandKind.NOTIFICATION -> moment?.packageName
            IslandKind.LIVE -> clock?.packageName
            else -> null
        }
        shown.value = IslandState(
            kind = kind,
            moment = moment,
            music = inputs.music,
            musicColour = colourOf(inputs.music?.art),
            live = clock,
            liveText = clock?.let { it.shown ?: IslandRules.clock(it.base, it.countDown, now) }.orEmpty(),
            level = inputs.flags.level,
            charging = inputs.flags.resting.charging,
            status = inputs.flags.resting.status,
            appIcon = iconOf(from),
            appName = nameOf(from),
            secondary = secondary,
            secondaryIcon = if (secondary == IslandKind.LIVE) iconOf(clock?.packageName) else null,
            torch = inputs.flags.resting.torch,
            ringer = inputs.flags.resting.ringer,
            fullIn = inputs.flags.resting.fullIn,
            saver = inputs.flags.resting.saver,
        )
        visible.value = !hidden
        // Where the status bar keeps the Notch's taps, a drop hangs from it while it has anything to
        // open; not in full screen, where there is no status bar over it. It stays while a card is
        // open, which grows out of it and folds back into it.
        hangs.value = island.drop && geometry.value.drop != null && kind != null && !hidden && !inputs.flags.full
        // Touchable whenever it is in sight: Android lets a window over other apps that takes no
        // touches be only 80% solid, which shows the app through the black. It sits in the status
        // bar, which keeps the touches there, so this takes none from the app under it but a hair.
        setTouchable(!hidden)
        opens.keys.retainAll(inputs.moments.map { it.at }.toSet())
        // The next moment to end, and the next second of a running clock that is on show.
        val ending = IslandRules.nextChange(inputs.moments, now)
        val ticking = if (clock != null && clock.shown == null && (kind == IslandKind.LIVE || secondary == IslandKind.LIVE)) {
            now + 1000L - Math.floorMod(now - clock.base, 1000L)
        } else {
            null
        }
        return listOfNotNull(ending, ticking).minOrNull()
    }

    // ------------------------------------------------------------------ the windows

    @Composable
    private fun Compact() {
        val state by shown.collectAsState()
        val shape by geometry.collectAsState()
        val seen by visible.collectAsState()
        val hanging by hangs.collectAsState()
        val settings by ConfigRepository.get(this).settings.collectAsState()
        IslandCompact(
            state = state,
            geometry = shape,
            motion = motion,
            onTap = { expand() },
            onHold = { openWhatIsShown(state) },
            onBubble = { expand(secondary = true) },
            style = settings.island.style,
            drop = hanging,
            visible = seen,
        )
    }

    @Composable
    private fun Drop() {
        val shape by geometry.collectAsState()
        val seen by visible.collectAsState()
        val settings by ConfigRepository.get(this).settings.collectAsState()
        IslandDrop(
            geometry = shape,
            motion = motion,
            onTap = { expand() },
            onHold = { openWhatIsShown(shown.value) },
            style = settings.island.style,
            visible = seen,
        )
    }

    @Composable
    private fun Card() {
        val state by shown.collectAsState()
        val shape by geometry.collectAsState()
        val open by expanded.collectAsState()
        val settings by ConfigRepository.get(this).settings.collectAsState()
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
            IslandCard(
                state = state,
                geometry = shape,
                motion = motion,
                open = open,
                actions = IslandActions(
                    close = { expanded.value = false },
                    openNotification = { openWhatIsShown(state) },
                    openLive = { openWhatIsShown(state) },
                    openMusic = { openWhatIsShown(state) },
                    playPause = { NowPlaying.playPause() },
                    next = { NowPlaying.next() },
                    previous = { NowPlaying.previous() },
                    torch = { Torch.toggle(this@IslandService) },
                    sound = ::nextSound,
                    battery = ::batteryPage,
                ),
                onClosed = ::closeCard,
                style = settings.island.style,
                // On screen: the card takes the Notch over from its own windows, in one frame.
                onReady = { if (expanded.value) motion.covered = true },
            )
        }
    }

    /**
     * Opens the island into a card for what it is showing, or, [secondary], for what is in the bubble
     * beside it. Everything it shows opens: at rest, the charger and the ringer, the status card.
     */
    private fun expand(secondary: Boolean = false) {
        val state = shown.value
        val kind = (if (secondary) state.secondary else state.kind) ?: return
        held = kind to if (secondary) null else state.moment
        (drop?.takeIf { hangs.value } ?: pill)?.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        expanded.value = true
    }

    private fun openCard() {
        if (card != null) return
        val manager = window ?: return
        val density = resources.displayMetrics.density
        val shape = geometry.value
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            ((shape.cardTop.value + CARD_ROOM) * density).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            title = "Zenith island card"
            layoutInDisplayCutoutMode = cutoutMode()
        }
        val view = compose { Card() }
        view.setOnTouchListener { _, event ->
            // A touch anywhere outside the card's window closes it, and goes on to what is under it.
            if (event.action == MotionEvent.ACTION_OUTSIDE) expanded.value = false
            false
        }
        if (runCatching { manager.addView(view, params) }.isSuccess) card = view
    }

    private fun closeCard() {
        if (expanded.value) return
        held = null
        // The Notch's own windows draw it again, in the frame the card stops drawing it.
        motion.covered = false
        val view = card ?: return
        card = null
        leaving = view
        // Gone once they have drawn, so there is no frame with neither.
        scope.launch {
            delay(CARD_GONE_MS)
            if (leaving === view) leaving = null
            runCatching { window?.removeViewImmediate(view) }
        }
    }

    /** The card's window on its way out: see [closeCard]. */
    private var leaving: ComposeView? = null

    /**
     * The ringer on to the next, from the status card: ring to vibrate and back. Into or out of silent
     * Android allows only with Do Not Disturb access, which Zenith does not ask for, so from silent,
     * or to it, Android's own volume panel opens instead.
     */
    private fun nextSound() {
        val audio = getSystemService(AudioManager::class.java) ?: return
        val canSilence = getSystemService(android.app.NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true
        when (IslandRules.nextRinger(ringerMode.value, canSilence)) {
            "silent" -> runCatching { audio.ringerMode = AudioManager.RINGER_MODE_SILENT }
            "vibrate" -> runCatching { audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE }
            "ring" -> runCatching { audio.ringerMode = AudioManager.RINGER_MODE_NORMAL }
            else -> {
                expanded.value = false
                val panel = if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_VOLUME) else Intent(Settings.ACTION_SOUND_SETTINGS)
                runCatching { startActivity(panel.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }
    }

    /** Android's own battery page, from the status card. */
    private fun batteryPage() {
        expanded.value = false
        runCatching { startActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Opens the app behind what is shown: the notification's own place, the call, the music app. */
    private fun openWhatIsShown(state: IslandState) {
        when (state.kind) {
            IslandKind.NOTIFICATION -> {
                val intent = state.moment?.at?.let(opens::get)
                if (intent != null) send(intent) else state.moment?.packageName?.let(::launch)
                moments.value = emptyList()
            }
            IslandKind.LIVE -> state.live?.let { live -> live.open?.let(::send) ?: launch(live.packageName) }
            IslandKind.MUSIC -> state.music?.packageName?.takeIf { it.isNotEmpty() }?.let(::launch)
            else -> Unit
        }
        expanded.value = false
    }

    // ------------------------------------------------------------------ where the camera is

    /** This phone's camera and status bar: the island goes round the one, under the other's icons. */
    private fun measure() {
        val manager = window ?: return
        val density = resources.displayMetrics.density
        val metrics = if (Build.VERSION.SDK_INT >= 30) manager.currentWindowMetrics else null
        val cutout = if (metrics != null) {
            metrics.windowInsets.displayCutout
        } else {
            @Suppress("DEPRECATION")
            manager.defaultDisplay.cutout
        }
        val width = metrics?.bounds?.width() ?: resources.displayMetrics.widthPixels
        val bar = if (metrics != null) {
            metrics.windowInsets.getInsets(android.view.WindowInsets.Type.statusBars()).top
        } else {
            @Suppress("DiscouragedApi", "InternalInsetsDefinition")
            resources.getIdentifier("status_bar_height", "dimen", "android").takeIf { it != 0 }?.let(resources::getDimensionPixelSize) ?: 0
        }
        // The hole's own outline where Android gives one: the box round it can be looser than it.
        val hole = cameraHole(cutout)
        val shape = IslandGeometry(
            hole = ((hole?.size ?: 0f) / density).dp,
            holeX = ((hole?.x ?: (width / 2f)) / density).dp,
            holeY = ((hole?.y ?: 0f) / density).dp,
            statusBar = (bar / density).dp,
            width = (width / density).dp,
            fit = ConfigRepository.get(this).settings.value.island.fit,
        )
        geometry.value = shape
        place(shape)
    }

    /** Puts the Notch's windows where [shape] says: its own round the camera, and the drop's under the status bar, if it has one. */
    private fun place(shape: IslandGeometry) {
        val manager = window ?: return
        val density = resources.displayMetrics.density
        val shift = ((shape.centreX.value - shape.width.value / 2f) * density).roundToInt()
        pillParams.x = shift
        pillParams.y = shape.topPx(density).coerceAtLeast(0)
        pill?.let { runCatching { manager.updateViewLayout(it, pillParams) } }
        val hanging = shape.drop
        if (hanging == null || pill == null) {
            drop?.let { runCatching { manager.removeViewImmediate(it) } }
            drop = null
            return
        }
        dropParams.x = shift
        dropParams.y = shape.splitPx(density)
        dropParams.width = hanging.windowWidthPx(density)
        dropParams.height = hanging.windowHeightPx(shape, density)
        val view = drop
        if (view != null) {
            runCatching { manager.updateViewLayout(view, dropParams) }
        } else {
            val made = compose { Drop() }
            if (runCatching { manager.addView(made, dropParams) }.isSuccess) drop = made
        }
    }

    private fun setDropTouchable(on: Boolean) {
        val touchable = dropParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE == 0
        if (on == touchable) return
        dropParams.flags = if (on) {
            dropParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        } else {
            dropParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        drop?.let { v -> runCatching { window?.updateViewLayout(v, dropParams) } }
    }

    private fun setTouchable(on: Boolean) {
        val touchable = pillParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE == 0
        if (on == touchable) return
        pillParams.flags = if (on) {
            pillParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        } else {
            pillParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        val manager = window ?: return
        pill?.let { runCatching { manager.updateViewLayout(it, pillParams) } }
    }

    // ------------------------------------------------------------------ what it shows

    private val icons = LinkedHashMap<String, ImageBitmap?>()
    private val names = LinkedHashMap<String, String>()

    private fun iconOf(packageName: String?): ImageBitmap? {
        if (packageName.isNullOrEmpty()) return null
        return icons.getOrPut(packageName) {
            if (icons.size > 24) icons.remove(icons.keys.first())
            runCatching { packageManager.getApplicationIcon(packageName).toBitmap(120, 120).asImageBitmap() }.getOrNull()
        }
    }

    private fun nameOf(packageName: String?): String {
        if (packageName.isNullOrEmpty()) return ""
        return names.getOrPut(packageName) {
            runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString() }.getOrDefault("")
        }
    }

    private var lastArt: ImageBitmap? = null
    private var lastColour: Color? = null

    /** The cover's liveliest colour, for the bars and the progress line: the music's own. */
    private fun colourOf(art: ImageBitmap?): Color? {
        if (art == null) return null
        if (art === lastArt) return lastColour
        lastArt = art
        lastColour = runCatching {
            val pixels = IntArray(art.width * art.height)
            art.readPixels(pixels)
            WallpaperPalette.fromPixels(pixels)?.let { Color(it.accent) }
        }.getOrNull()
        return lastColour
    }

    private fun send(intent: PendingIntent) {
        // Started from over another app, with Zenith's own leave to do so.
        val options = if (Build.VERSION.SDK_INT >= 34) {
            val mode = if (Build.VERSION.SDK_INT >= 36) {
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
            } else {
                @Suppress("DEPRECATION")
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            }
            ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(mode).toBundle()
        } else {
            null
        }
        runCatching { intent.send(this, 0, null, null, null, null, options) }
    }

    private fun launch(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ?: return
        runCatching { startActivity(intent) }
    }

    private fun systemAnimations(): Boolean =
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        sideways.value = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        expanded.value = false
        // Turned, the camera is somewhere else.
        measure()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?) = null

    override fun onDestroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        runCatching { unregisterReceiver(battery) }
        runCatching { unregisterReceiver(ringer) }
        runCatching { unregisterReceiver(interruptions) }
        runCatching { unregisterReceiver(saving) }
        listOfNotNull(pill, card, drop, leaving).forEach { v -> runCatching { window?.removeViewImmediate(v) } }
        pill = null
        card = null
        drop = null
        leaving = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        /** How long the card's window stays, drawing nothing, after the Notch's own windows draw it again. */
        private const val CARD_GONE_MS = 120L

        /** How much room the card's window has under the card's top. */
        private const val CARD_ROOM = 190f

        private fun cutoutMode() = if (Build.VERSION.SDK_INT >= 30) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        /** Starts the island when [wanted] and Android allows it over other apps, and stops it otherwise. */
        fun sync(context: Context, wanted: Boolean) {
            val intent = Intent(context, IslandService::class.java)
            if (wanted && Settings.canDrawOverlays(context)) {
                runCatching { context.startService(intent) }
            } else {
                runCatching { context.stopService(intent) }
            }
        }

        /** Whether Android lets Zenith show over other apps. */
        fun allowed(context: Context): Boolean = Settings.canDrawOverlays(context)

        /** Opens Android's page for letting Zenith show over other apps. */
        fun ask(context: Context) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isFailure) {
                runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }
    }
}
