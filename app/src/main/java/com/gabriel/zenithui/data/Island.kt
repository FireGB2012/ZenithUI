package com.gabriel.zenithui.data

import androidx.compose.runtime.Immutable
import org.json.JSONObject

/**
 * The Zenith Notch (Zenith Plus, Settings → Zenith Notch; "the island" in the code, which is what it
 * was called first): the camera, stretched. At rest it is a small pill round the camera with the
 * battery and a status icon or two, or, if you would rather, the camera and nothing else; it grows
 * out of it for what is going on — music, a call, a timer — and for a moment when something happens:
 * a notification, the ringer changed, the charger plugged in. Only what is changed is saved.
 */
@Immutable
data class IslandSettings(
    val on: Boolean = false,
    val music: Boolean = true,
    /** Calls, timers, stopwatches, recordings: anything an app keeps a running clock for. */
    val live: Boolean = true,
    val notifications: Boolean = true,
    /** The charger going in, for a moment. */
    val charging: Boolean = true,
    /** Ring, vibrate or silent, for a moment as it changes. */
    val ringer: Boolean = true,
    /**
     * At rest, a small pill round the camera with the battery and a status icon or two; off, at rest
     * it is the camera and nothing more.
     */
    val always: Boolean = true,
    /** Out of the way while an app is full screen: a video, a game. */
    val hideFullScreen: Boolean = true,
    /** Out of the way while the phone is on its side. */
    val hideSideways: Boolean = true,
    /** A little wider or taller, or nudged from the camera: see [NotchFit]. */
    val fit: NotchFit = NotchFit(),
    /** The camera's own black, or dark glass lit at its edge: see [NotchStyle]. */
    val style: NotchStyle = NotchStyle.BLACK,
    /**
     * On a phone whose status bar keeps the taps on the Notch for itself, a small drop hanging from
     * it, below the status bar, to tap instead (see IslandGeometry.drop); off, there is none.
     */
    val drop: Boolean = true,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        val d = IslandSettings()
        if (on != d.on) put("on", on)
        if (music != d.music) put("music", music)
        if (live != d.live) put("live", live)
        if (notifications != d.notifications) put("notifications", notifications)
        if (charging != d.charging) put("charging", charging)
        if (ringer != d.ringer) put("ringer", ringer)
        if (always != d.always) put("always", always)
        if (hideFullScreen != d.hideFullScreen) put("fullScreen", hideFullScreen)
        if (hideSideways != d.hideSideways) put("sideways", hideSideways)
        // New keys of their own: an early island's "width" meant something else, and is never read.
        if (fit.width != d.fit.width) put("fitWidth", fit.width.toDouble())
        if (fit.height != d.fit.height) put("fitHeight", fit.height.toDouble())
        if (fit.x != d.fit.x) put("fitX", fit.x.toDouble())
        if (fit.y != d.fit.y) put("fitY", fit.y.toDouble())
        // A key of its own: an early island had a "style" ("glow") that meant something else.
        if (style != d.style) put("look", style.id)
        if (drop != d.drop) put("drop", drop)
    }

    companion object {
        fun fromJson(o: JSONObject?): IslandSettings {
            if (o == null) return IslandSettings()
            val d = IslandSettings()
            return IslandSettings(
                on = o.optBoolean("on", d.on),
                music = o.optBoolean("music", d.music),
                live = o.optBoolean("live", d.live),
                notifications = o.optBoolean("notifications", d.notifications),
                charging = o.optBoolean("charging", d.charging),
                ringer = o.optBoolean("ringer", d.ringer),
                // An island set to a small pill, or to the camera alone, before this was a switch
                // keeps what it was set to; otherwise the pill is the notch at rest.
                always = o.optBoolean("always", if (o.has("idle")) o.optString("idle") == "pill" else d.always),
                hideFullScreen = o.optBoolean("fullScreen", d.hideFullScreen),
                hideSideways = o.optBoolean("sideways", d.hideSideways),
                fit = NotchFit.of(
                    width = o.optDouble("fitWidth", 1.0).toFloat(),
                    height = o.optDouble("fitHeight", 1.0).toFloat(),
                    x = o.optDouble("fitX", 0.0).toFloat(),
                    y = o.optDouble("fitY", 0.0).toFloat(),
                ),
                style = NotchStyle.of(o.opt("look") as? String),
                drop = o.optBoolean("drop", d.drop),
            )
        }
    }
}

/** What the island can be showing. */
enum class IslandKind {
    /** Music playing: the cover, and bars in its colour. */
    MUSIC,

    /** A call, a timer, a stopwatch: the app, and its running clock. */
    LIVE,

    /** A notification, for a moment: the app's icon and who it is from. */
    NOTIFICATION,

    /** The ringer changed, for a moment: ring, vibrate or silent. */
    RINGER,

    /** The charger plugged in, for a moment: how full. */
    PLUGGED,

    /** Nothing going on: the small pill at rest, with the battery and the status icons. */
    IDLE;

    /**
     * The card a tap opens it into. Every Notch opens, so a tap always does something: music, a
     * running clock and a notification into their own; the pill at rest, the charger and the ringer
     * into the status card, with the battery, the flashlight and the ringer.
     */
    val card: NotchCard get() = when (this) {
        MUSIC -> NotchCard.MUSIC
        LIVE -> NotchCard.LIVE
        NOTIFICATION -> NotchCard.READ
        RINGER, PLUGGED, IDLE -> NotchCard.STATUS
    }
}

/** The cards the Notch opens into. */
enum class NotchCard {
    /** The song, how far through it is, and back, play and next. */
    MUSIC,

    /** Whose running clock it is, and the time, large. */
    LIVE,

    /** A notification, to read. */
    READ,

    /** The battery, the flashlight and the ringer. */
    STATUS,
}

/**
 * How the Notch is drawn. [BLACK] is the camera's own black, which the camera disappears into, as
 * an iPhone's island is; [GLASS] is dark glass, as Zenith's panes are made: a flat face the app
 * shows faintly through, the theme's light on its edge, and a dark well round the lens.
 */
enum class NotchStyle(val id: String) {
    BLACK("black"),
    GLASS("glass");

    companion object {
        /** The style saved as [id]; black for none, or one this Zenith does not know. */
        fun of(id: String?): NotchStyle = entries.firstOrNull { it.id == id } ?: BLACK
    }
}

/**
 * Something that happened, shown for a moment: a notification ([packageName], [title] and
 * [text]), the ringer ([text] is "ring", "vibrate" or "silent"), the charger plugged in ([level]
 * in percent).
 */
@Immutable
data class IslandMoment(
    val kind: IslandKind,
    val at: Long,
    val packageName: String = "",
    val title: String = "",
    val text: String = "",
    val level: Int = 0,
)

/**
 * The Notch made to fit (Settings → Zenith Notch → Size and position): a little wider or narrower,
 * taller or shorter than it is made for this phone's camera, and nudged a few dp from where the
 * camera is. Never more than that: it stays at the top, round the camera, and is never dragged about.
 * [width] and [height] are shares of its own size; [x] (right is more) and [y] (down is more) are dp.
 */
@Immutable
data class NotchFit(
    val width: Float = 1f,
    val height: Float = 1f,
    val x: Float = 0f,
    val y: Float = 0f,
) {
    /** Exactly as it is made for the camera: what Reset puts it back to. */
    val isDefault: Boolean get() = this == NotchFit()

    companion object {
        val WIDTH = 0.8f..1.4f
        val HEIGHT = 0.85f..1.35f

        /** A few dozen pixels either way, and no more: about 30 on most phones. */
        val X = -12f..12f
        val Y = -6f..8f

        /**
         * A fit kept within its limits, in whole percent and whole dp, whatever it was asked for: a
         * slider's every position, or a number from a backup or a phone that allowed more.
         */
        fun of(width: Float, height: Float, x: Float, y: Float): NotchFit = NotchFit(
            width = whole(width, 100f, 1f).coerceIn(WIDTH),
            height = whole(height, 100f, 1f).coerceIn(HEIGHT),
            x = whole(x, 1f, 0f).coerceIn(X),
            y = whole(y, 1f, 0f).coerceIn(Y),
        )

        /** [value] to the nearest 1/[steps]; [otherwise] for something that is not a number. */
        private fun whole(value: Float, steps: Float, otherwise: Float): Float =
            if (value.isNaN()) otherwise else kotlin.math.round(value * steps) / steps
    }
}

/** One of the two permissions the Notch needs from Android, each explained before Android's page opens. */
enum class NotchAccess {
    /** "Display over other apps": for the Notch to be drawn round the camera over every app. */
    OVER_APPS,

    /** Notification access: for music, calls, timers and messages. */
    NOTIFICATIONS,
}

/** A status icon the notch shows at rest, beside the camera. */
enum class NotchStatus {
    /** Do Not Disturb is on: a moon. */
    QUIET,

    /** The ringer is off: a bell, struck through, in red. */
    SILENT,

    /** The ringer only vibrates. */
    VIBRATE,
}

/** How the battery at rest is drawn: green while it charges, red when it runs low, else in the ink. */
enum class BatteryLook { CHARGING, LOW, NORMAL }

/** What the island shows, and why: as plain functions of what is going on, so they are tested. */
object IslandRules {
    const val NOTIFICATION_MS = 5_000L
    const val RINGER_MS = 2_500L
    const val PLUGGED_MS = 3_000L

    /** How long a moment of [kind] is shown. Music and live clocks go on for as long as they do. */
    fun lasts(kind: IslandKind): Long = when (kind) {
        IslandKind.NOTIFICATION -> NOTIFICATION_MS
        IslandKind.RINGER -> RINGER_MS
        IslandKind.PLUGGED -> PLUGGED_MS
        else -> 0L
    }

    /** Whether [kind] is one the island has been asked to show. */
    fun wanted(kind: IslandKind, settings: IslandSettings): Boolean = when (kind) {
        IslandKind.MUSIC -> settings.music
        IslandKind.LIVE -> settings.live
        IslandKind.NOTIFICATION -> settings.notifications
        IslandKind.RINGER -> settings.ringer
        IslandKind.PLUGGED -> settings.charging
        IslandKind.IDLE -> settings.always
    }

    /** [moments] still being shown at [now], the newest first. */
    fun live(moments: List<IslandMoment>, now: Long): List<IslandMoment> =
        moments.filter { now - it.at in 0 until lasts(it.kind) }.sortedByDescending { it.at }

    /**
     * What the island shows at [now]: the newest moment still showing, if one is wanted; else a
     * running clock ([live]: a call, a timer); else the music, while it plays; else, if asked for,
     * the small pill. Null when it shows nothing, and is only the camera.
     */
    fun pick(settings: IslandSettings, musicPlaying: Boolean, live: Boolean, moments: List<IslandMoment>, now: Long): Pair<IslandKind, IslandMoment?>? {
        live(moments, now).firstOrNull { wanted(it.kind, settings) }?.let { return it.kind to it }
        if (live && settings.live) return IslandKind.LIVE to null
        if (musicPlaying && settings.music) return IslandKind.MUSIC to null
        if (settings.always) return IslandKind.IDLE to null
        return null
    }

    /**
     * What goes on beside what is shown, in a bubble of its own split off from the island, as two
     * things at once do on an iPhone: under a moment, the running clock or else the music; under a
     * running clock, the music. Null when nothing else is going on.
     */
    fun secondary(settings: IslandSettings, musicPlaying: Boolean, live: Boolean, shown: IslandKind?): IslandKind? = when (shown) {
        null, IslandKind.IDLE, IslandKind.MUSIC -> null
        IslandKind.LIVE -> IslandKind.MUSIC.takeIf { musicPlaying && settings.music }
        else -> when {
            live && settings.live -> IslandKind.LIVE
            musicPlaying && settings.music -> IslandKind.MUSIC
            else -> null
        }
    }

    /** When the island next needs to look again, for a moment ending; null with none to end. */
    fun nextChange(moments: List<IslandMoment>, now: Long): Long? =
        live(moments, now).minOfOrNull { it.at + lasts(it.kind) }

    /**
     * The status icons beside the camera at rest, two at most: Do Not Disturb first, then the ringer
     * when it is not ringing. [ringer] is "ring", "vibrate" or "silent". Nothing when all is as usual.
     */
    fun status(ringer: String, quiet: Boolean): List<NotchStatus> = buildList {
        if (quiet) add(NotchStatus.QUIET)
        when (ringer) {
            "silent" -> add(NotchStatus.SILENT)
            "vibrate" -> add(NotchStatus.VIBRATE)
        }
    }.take(2)

    /** At or under this much, the battery at rest turns red, as a phone's does. */
    const val LOW_BATTERY = 20

    /** How the battery at rest is drawn, at [level] percent. */
    fun battery(level: Int, charging: Boolean): BatteryLook = when {
        charging -> BatteryLook.CHARGING
        level <= LOW_BATTERY -> BatteryLook.LOW
        else -> BatteryLook.NORMAL
    }

    /**
     * The ringer after [mode] ("ring", "vibrate" or "silent"), for the status card's button: ring to
     * vibrate and back. Android lets an app into or out of silent only with Do Not Disturb access
     * ([canSilence]); without it, from silent there is no next (Android's volume panel opens instead).
     */
    fun nextRinger(mode: String, canSilence: Boolean): String? = when (mode) {
        "vibrate" -> if (canSilence) "silent" else "ring"
        "silent" -> if (canSilence) "ring" else null
        else -> "vibrate"
    }

    /**
     * What the battery is doing, in a few words under its level on the status card: charging and how
     * long it has to go when Android knows ([fullIn], in ms, below 0 when it does not), charged,
     * battery saver, low, or simply on battery. [charging] is the charger being in.
     */
    fun batteryWords(level: Int, charging: Boolean, fullIn: Long, saver: Boolean): String = when {
        charging && level >= 100 -> "Charged"
        charging && fullIn > 0L -> "Charging · full in ${duration(fullIn)}"
        charging -> "Charging"
        saver -> "Battery saver on"
        level <= LOW_BATTERY -> "Low battery"
        else -> "On battery"
    }

    /** "1 h 5 min", "2 h" or "26 min": never sooner than it will be, so a part minute counts as one. */
    private fun duration(ms: Long): String {
        val minutes = ((ms + 59_999L) / 60_000L).coerceAtLeast(1L)
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0L -> "$m min"
            m == 0L -> "$h h"
            else -> "$h h $m min"
        }
    }

    /** Moments kept: the ones still showing, and no more than a handful. */
    fun prune(moments: List<IslandMoment>, now: Long): List<IslandMoment> = live(moments, now).take(MOST)

    private const val MOST = 8

    /**
     * A running clock as a clock says it: 0:07, 4:32, 1:02:09. [base] is when it started, for one
     * counting up, or when it ends, for one counting [down]; never below nothing.
     */
    fun clock(base: Long, down: Boolean, now: Long): String {
        val seconds = ((if (down) base - now else now - base).coerceAtLeast(0L) + if (down) 999L else 0L) / 1000L
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
}
