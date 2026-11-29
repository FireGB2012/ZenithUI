package com.gabriel.zenithui.data

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class ZenithSettings(
    val onboarded: Boolean = false,
    val userName: String = "",
    /**
     * The colour theme Zenith was drawn in, before there was only one look. Nothing draws in it now;
     * it is kept so old settings, Looks and backups read, and it is the colour set a design that
     * followed the theme was pinned to (see [wallpaperPalette]).
     */
    val paletteId: String = "midnight",
    /** auto | light | dark */
    val appearance: String = "dark",
    /**
     * Your theme, by its id (see [Themes]): what Zenith is drawn in, and starts in. Another may be
     * tried for a while ([Themes.trying]); this is the one that comes back when Zenith starts.
     */
    val theme: String = Themes.DEFAULT,
    val glass: Float = 0.8f,
    /** How much body the glass panels have: clear | frosted | solid. See [GlassBody]. */
    val glassBody: String = "clear",
    /** compact | balanced | roomy — the cell size you asked for — or custom, for a grid of your own. */
    val gridDensity: String = "balanced",
    /** The grid picked by hand, used when [gridDensity] is custom. 0 means none has been picked. */
    val gridColumns: Int = 0,
    val gridRows: Int = 0,
    /** Derived from [gridDensity] and the screen; never edited directly. */
    val columns: Int = 4,
    val rows: Int = 5,
    val iconSize: Int = 56,
    val showLabels: Boolean = true,
    /** squircle | circle | rounded | square */
    val iconShape: String = "squircle",
    val iconPack: String = "",
    /** Names, icons and hidden names you have set for single apps, by app key. See [AppEdit]. */
    val appEdits: Map<String, AppEdit> = emptyMap(),
    /** How every app icon is drawn: original | tinted | glass. See [IconStyles]. */
    val iconStyle: String = IconStyles.ORIGINAL,
    /** Notification dots: off | dot | count. Seen only once Android lets Zenith see notifications. */
    val badges: String = Badges.DOT,
    /** small | medium | large: the names under the icons. See [LabelSizes]. */
    val labelSize: String = LabelSizes.MEDIUM,
    /** A soft shadow under those names, for a wallpaper they get lost on. */
    val labelShadow: Boolean = false,
    /** The specular highlight that follows how you are holding the phone. */
    val glassShine: Boolean = true,
    /** The typeface everything is set in: see `ZenithFonts`. */
    val font: String = "system",
    /** The typeface big numbers are set in: "same" as the rest, "thin", or one of the fonts. */
    val numberFont: String = "same",
    /** The Glass studio's changes to the glass (Plus): see [GlassTuning]. */
    val glassTuning: GlassTuning = GlassTuning(),
    /**
     * A palette for each part of the day, from the gone "By time of day" (Plus). Nothing reads it:
     * it is kept so old settings, Looks and backups read.
     */
    val dayPalettes: Map<String, String> = emptyMap(),
    /** Which part of the day last changed the palette, from "By time of day" too; nothing reads it. */
    val paletteOccasion: String = "",
    /** How an app grows out of its icon: colour (a card in the icon's colour) | glass (grey liquid glass). */
    val openAnimation: String = "colour",
    /**
     * How a closed app goes back: icon (into its icon, every way the phone allows: Android's
     * gesture handshake, or a picture of the app) | plain (only its icon landing). See [CloseRules].
     */
    val closeAnimation: String = CloseRules.INTO_ICON,
    /** What swiping up shows: drawer (every app, A to Z) | library (apps grouped by kind). */
    val appsView: String = "drawer",
    /** Apps you opened from Zenith, most recent first. Feeds Suggestions; never leaves the phone. */
    val recentLaunches: List<String> = emptyList(),
    /** How many times each app has been opened from Zenith, for the drawer's Most used. Never leaves the phone. */
    val launchCounts: Map<String, Int> = emptyMap(),
    /** The order the drawer lists apps in: see [DrawerSort]. */
    val drawerSort: String = DrawerSort.AZ,
    /** How many apps across the drawer has; 0 is as many as the home screen. */
    val drawerColumns: Int = 0,
    /** Tabs of the drawer you made yourself. */
    val drawerTabs: List<DrawerTab> = emptyList(),
    /**
     * Plus: put things anywhere. Icons on any quarter row rather than every half, and widgets at
     * any size the grid can hold instead of their designed range. Nothing may overlap either way.
     */
    val freeform: Boolean = false,
    /** No longer used: nothing tucks under a widget. Kept so that older backups still read. */
    val widgetTuck: Int = 0,
    val dock: List<String> = emptyList(),
    /** Whether the dock is shown. Its apps are kept either way, so turning it back on restores them. */
    val showDock: Boolean = true,
    /** A search bar above the dock, between the page dots and the dock. */
    val searchBar: Boolean = false,
    /** What is written at the top of the home screen: name | greeting | off. */
    val header: String = "name",
    /** The dock: "glass" (a bar), "floating" (a pill round its icons) or "none" (icons only). */
    val dockStyle: String = "glass",
    /** Which page is in view: "dots", "line", "numbers" or "none". */
    val indicator: String = "dots",
    /** How a folder shows what is in it: "grid", "stack" or "cover". */
    val folderStyle: String = "grid",
    /**
     * How Zenith's own widgets are drawn: colour | glass. See [WidgetLooks]. Settings saved before
     * there was a choice have none, and read as glass: the widgets those phones already had.
     */
    val widgetLook: String = WidgetLooks.GLASS,
    /** Nothing on the home screen can be moved, removed or resized while this is on. */
    val lockLayout: Boolean = false,
    /** The wallpaper is drawn a little darker on the home screen, so what stands on it reads more easily. */
    val dimWallpaper: Boolean = false,
    /** The status bar stays away on the home screen until swiped in from the top. */
    val hideStatusBar: Boolean = false,
    /** The island round the camera, over every app (Plus): see [IslandSettings]. */
    val island: IslandSettings = IslandSettings(),
    /** The Zenith design in use as the wallpaper, by its WallStyle name; empty for a photo or one set elsewhere. */
    val wallpaperStyle: String = "",
    /**
     * The colour set that design is painted in, by id (see `Palettes.setById`). Empty only in
     * settings from before the themes went, where it meant [paletteId]'s set; the first run after
     * them writes that set in.
     */
    val wallpaperPalette: String = "",
    /** Whether it is on the lock screen too. */
    val wallpaperLock: Boolean = false,
    /** Paint it again when light and dark changes. */
    val wallpaperFollow: Boolean = true,
    /** How much moves: full | reduced. The phone's own "Remove animations" reduces it too. */
    val motion: String = "full",
    /** The numbers apps open and close on: a preset, and whatever has been tuned by hand. */
    val animation: AnimationTuning = AnimationTuning(),
    /** How one page gives way to the next: depth | slide | cube | stack. */
    val pageEffect: String = "depth",
    /**
     * How the home screen arrives: "liquid", "centre" (from the middle), "below" or "cascade" (see
     * `FlyIn` and `LiquidArrival`), or "made:<id>" for one of [madeArrivals].
     */
    val arrival: String = "liquid",
    /** The ways of coming home you made in the maker, the newest first. See [MadeArrivals]. */
    val madeArrivals: List<MadeArrival> = emptyList(),
    /** How the drawer comes up: "rise", "grow" or "glass". */
    val drawerArrival: String = "rise",
    /** What a press does: "bounce", "squish" or "ripple". */
    val press: String = "bounce",
    /** The small ticks under your finger when you pick something up, switch something or drop it. */
    val haptics: Boolean = true,
    /** What you chose for each gesture on the home screen; one not here does its default. See [Gestures]. */
    val gestures: Map<String, String> = emptyMap(),
    /** The controls the Quick Toggles widget shows, in the order they appear. */
    val toggles: List<String> = listOf("torch", "wifi", "bluetooth", "focus"),
    /** How many home pages you have asked for. Empty trailing ones are forgotten again. */
    val pages: Int = 1,
    val note: String = "",
    /** The cities on the World clock, as time zones, in the order shown. */
    val worldClocks: List<String> = WorldClocks.DEFAULT,
    /** What the Countdown widget counts down to, and the day it is; empty and 0 until it is set. */
    val countdownTitle: String = "",
    val countdownDay: Long = 0L,
    /** The day the countdown was set, so its ring can show how much of the wait is behind you. */
    val countdownFrom: Long = 0L,
    /** The pictures in the Photo frame, kept in Zenith's files, by name. */
    val framePhotos: List<String> = emptyList(),
    /** The To-do widget's list. */
    val todos: List<TodoItem> = emptyList(),
    /** The widgets you made in the widget maker, the newest first. See [MadeWidgets]. */
    val madeWidgets: List<MadeWidget> = emptyList(),
    /** Where the Weather widget's forecast is for; empty until a place is chosen, and nothing is sent until then. */
    val weatherPlace: String = "",
    val weatherLat: Double = 0.0,
    val weatherLon: Double = 0.0,
    /** c | f */
    val weatherUnits: String = "c",
    /** When each saved Look comes on by itself. See [LookSchedule]. */
    val lookRules: List<LookRule> = emptyList(),
    /** Which slot of the schedule last switched the Look, so each switches once. */
    val lookOccasion: String = "",
    /** The Look last put on, by id; empty when none, or when the home screen has been changed since. */
    val activeLook: String = "",
    /** How many times we have shown the system "default home app" prompt. */
    val homePrompts: Int = 0,
    /** "Not now" to today's events on the bedside clock: it stops offering them until asked. */
    val calendarDeclined: Boolean = false,
    /**
     * Whether this phone has been asked about the new look, the iPhone home screen. The question
     * is put once; settings saved before it was put, an old backup among them, read as not asked.
     * Not kept in a Look: it is about this phone, not about how the home screen looks.
     */
    val newLookAsked: Boolean = false,
    /** 0 = rows only, 1 = rows divided into units, 2 = everything on whole rows. */
    val layoutVersion: Int = 0,
    /**
     * How much drawing is asked of the phone: auto | full | lite (see [Performance]). Not kept in a
     * Look: it is about this phone, not about how the home screen looks.
     */
    val performance: String = Performance.AUTO,

    // ------------------------------------------------------------------ Zenith Plus
    /** When the free trial began, in epoch millis. 0 means it has not started yet. */
    val plusTrialStart: Long = 0L,
    /** Play is the authority; this is the copy that keeps Plus working offline. */
    val plusPurchased: Boolean = false,
    /** Apps kept out of the drawer, as package/class keys. */
    val hiddenApps: List<String> = emptyList(),
    /** Digits asked for before the hidden list can be seen. Empty means no PIN. */
    val hiddenPin: String = "",
    /**
     * When the days of Plus bought with aura (or brought by a level) run out, in epoch millis; 0, or
     * a time gone by, for none. Like the trial, it is this phone's: never taken from a backup.
     */
    val plusPassUntil: Long = 0L,
    // ------------------------------------------------------------------ Aura
    /** Points in hand, to spend. */
    val aura: Int = 0,
    /**
     * Every point ever earned. Spending never touches it, and the level comes from it (see
     * [AuraLevels]); settings from before levels read it as [aura] plus what the old shop cost.
     */
    val auraEarned: Int = 0,
    /** The colour of the Aura widget's flame, by [AuraFlame] id; worn once its level is reached. */
    val auraFlame: String = "orange",
    /** The Plus wallpaper designs bought with aura, by [WallStyle] name: yours with or without Plus. */
    val auraDesigns: List<String> = emptyList(),
    /** Days in a row, counting today once it has been checked in. */
    val streak: Int = 0,
    /** The day the streak was last counted, as an epoch day. 0 means never. */
    val lastCheckIn: Long = 0L,
    /** The Aura sets bought with points before the themes went, offered now as wallpaper colours. */
    val unlockedThemes: List<String> = emptyList(),
    /** This install's own code, made once and kept. */
    val referralCode: String = "",
    /** Somebody else's code, once. */
    val referredBy: String = "",
    /**
     * For each Zenith account signed in to on this phone, by its code: how many of the friends
     * who used that code have been paid for here. It travels with [aura] in a backup, so that
     * restoring one neither pays a friend twice nor forgets one; and it is kept code by code, so
     * that signing in to one account and then another never pays either of them again.
     */
    val referralsPaid: Map<String, Int> = emptyMap(),

    /**
     * The colours you made in the theme maker, while there was one: the "custom" wallpaper colour
     * set, which a design can still be painted in. ARGB.
     */
    val customAccent: Long = 0xFF7C6CFF,
    val customAccentAlt: Long = 0xFF3ED2FF,
    val customBackdrop: Long = 0xFF0A0B18,
    val customDark: Boolean = true,
    /**
     * The "wallpaper" colour set: the colours taken from the wallpaper, as they were last worked
     * out (see [WallpaperPalette]).
     */
    val wallAccent: Long = 0xFF7C6CFF,
    val wallAccentAlt: Long = 0xFF3ED2FF,
    val wallBackdrop: Long = 0xFF0A0B18,
    val wallDark: Boolean = true,
) {
    /** Whether the launcher is dark right now: what was asked for, or with "auto" what the phone is. */
    fun isDark(systemDark: Boolean): Boolean = when (appearance) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("onboarded", onboarded)
        put("userName", userName)
        put("paletteId", paletteId)
        put("appearance", appearance)
        put("theme", theme)
        put("glass", glass.toDouble())
        // Saved as "glassPanels". For a day it was saved as "glassBody" with Frosted as what
        // everybody got; nobody chose that, so those copies are not read and the glass goes back
        // to Clear.
        put("glassPanels", glassBody)
        put("gridDensity", gridDensity)
        put("gridColumns", gridColumns)
        put("gridRows", gridRows)
        put("columns", columns)
        put("rows", rows)
        put("iconSize", iconSize)
        put("showLabels", showLabels)
        put("iconShape", iconShape)
        put("iconPack", iconPack)
        put("appEdits", AppEdits.toJson(appEdits))
        put("iconStyle", iconStyle)
        put("badges", badges)
        put("labelSize", labelSize)
        put("labelShadow", labelShadow)
        put("glassShine", glassShine)
        put("font", font)
        put("numberFont", numberFont)
        put("glassTuning", glassTuning.toJson())
        put("dayPalettes", DayParts.toJson(dayPalettes))
        put("paletteOccasion", paletteOccasion)
        put("openAnimation", openAnimation)
        put("closeAnimation", closeAnimation)
        put("appsView", appsView)
        put("recentLaunches", JSONArray(recentLaunches))
        put("launchCounts", JSONObject().apply { launchCounts.forEach { (key, count) -> put(key, count) } })
        put("drawerSort", drawerSort)
        put("drawerColumns", drawerColumns)
        put("drawerTabs", JSONArray().apply { drawerTabs.forEach { put(it.toJson()) } })
        put("freeform", freeform)
        put("widgetTuck", widgetTuck)
        put("dock", JSONArray(dock))
        put("showDock", showDock)
        put("searchBar", searchBar)
        put("header", header)
        put("dockStyle", dockStyle)
        put("indicator", indicator)
        put("folderStyle", folderStyle)
        put("widgetLook", widgetLook)
        put("lockLayout", lockLayout)
        put("dimWallpaper", dimWallpaper)
        put("hideStatusBar", hideStatusBar)
        put("island", island.toJson())
        put("wallpaperStyle", wallpaperStyle)
        put("wallpaperPalette", wallpaperPalette)
        put("wallpaperLock", wallpaperLock)
        put("wallpaperFollow", wallpaperFollow)
        put("motion", motion)
        put("animation", animation.toJson())
        put("pageEffect", pageEffect)
        put("arrival", arrival)
        put("madeArrivals", JSONArray().apply { madeArrivals.forEach { put(it.toJson()) } })
        put("drawerArrival", drawerArrival)
        put("press", press)
        put("haptics", haptics)
        put("gestures", JSONObject().apply { gestures.forEach { (gesture, action) -> put(gesture, action) } })
        put("toggles", JSONArray(toggles))
        put("plusTrialStart", plusTrialStart)
        put("plusPurchased", plusPurchased)
        put("hiddenApps", JSONArray(hiddenApps))
        put("hiddenPin", hiddenPin)
        put("plusPassUntil", plusPassUntil)
        put("customAccent", customAccent)
        put("customAccentAlt", customAccentAlt)
        put("customBackdrop", customBackdrop)
        put("customDark", customDark)
        put("wallAccent", wallAccent)
        put("wallAccentAlt", wallAccentAlt)
        put("wallBackdrop", wallBackdrop)
        put("wallDark", wallDark)
        put("aura", aura)
        put("auraEarned", auraEarned)
        put("auraFlame", auraFlame)
        put("auraDesigns", JSONArray(auraDesigns))
        put("streak", streak)
        put("lastCheckIn", lastCheckIn)
        put("unlockedThemes", JSONArray(unlockedThemes))
        put("referralCode", referralCode)
        put("referredBy", referredBy)
        put("referralsPaid", JSONObject().apply { referralsPaid.forEach { (code, paid) -> put(code, paid) } })
        put("pages", pages)
        put("note", note)
        put("worldClocks", JSONArray(worldClocks))
        put("countdownTitle", countdownTitle)
        put("countdownDay", countdownDay)
        put("countdownFrom", countdownFrom)
        put("framePhotos", JSONArray(framePhotos))
        put("todos", JSONArray().apply { todos.forEach { put(it.toJson()) } })
        put("madeWidgets", JSONArray().apply { madeWidgets.forEach { put(it.toJson()) } })
        put("weatherPlace", weatherPlace)
        put("weatherLat", weatherLat)
        put("weatherLon", weatherLon)
        put("weatherUnits", weatherUnits)
        put("lookRules", JSONArray().apply { lookRules.forEach { put(it.toJson()) } })
        put("lookOccasion", lookOccasion)
        put("activeLook", activeLook)
        put("homePrompts", homePrompts)
        put("calendarDeclined", calendarDeclined)
        put("newLookAsked", newLookAsked)
        put("layoutVersion", layoutVersion)
        put("performance", performance)
    }

    companion object {
        /** How weak and how strong the glass can be set (Settings, Appearance). */
        const val GLASS_LEAST = 0.2f
        const val GLASS_MOST = 1.2f

        fun fromJson(o: JSONObject): ZenithSettings {
            val d = ZenithSettings()
            // Numbers are read inside what Zenith can draw (see ItemBounds for the layout's): all
            // Zenith writes is inside, and what is not came from a damaged save or somebody else's
            // Look. A glass of fifty would ask for colours brighter than white; a million drawer
            // columns for a million cells in every row.
            val columns = o.optInt("columns", d.columns).coerceIn(GridDensity.MIN_COLUMNS, GridDensity.MAX_COLUMNS)
            val rows = o.optInt("rows", d.rows).coerceIn(GridDensity.MIN_ROWS, GridDensity.MAX_ROWS)
            val aura = o.optInt("aura", d.aura)
            val unlockedThemes = o.optJSONArray("unlockedThemes").toStringList()
            // Settings from before levels: everything earned was either still in hand or spent in
            // the old shop. (A level never counts less than what is in hand: see Aura.earned.)
            val auraEarned = if (o.has("auraEarned")) o.optInt("auraEarned", 0) else aura + AuraThemes.spentOn(unlockedThemes)
            return ZenithSettings(
                onboarded = o.optBoolean("onboarded", d.onboarded),
                userName = o.optString("userName", d.userName),
                paletteId = o.optString("paletteId", d.paletteId),
                appearance = o.optString("appearance", d.appearance),
                // A theme that went (Neon, Retro) is read as the one after it: see Themes.successor.
                theme = Themes.successor(o.optString("theme", d.theme).ifEmpty { d.theme }),
                glass = o.optDouble("glass", d.glass.toDouble()).takeIf { it.isFinite() }?.toFloat()?.coerceIn(GLASS_LEAST, GLASS_MOST) ?: d.glass,
                glassBody = o.optString("glassPanels", d.glassBody),
                // Layouts saved before densities existed are matched to the nearest preset.
                gridDensity = o.optString("gridDensity", GridDensity.fromGrid(columns, rows).id),
                // Zero, or less, is no grid of your own.
                gridColumns = o.optInt("gridColumns", d.gridColumns).let { if (it <= 0) 0 else it.coerceIn(GridDensity.MIN_COLUMNS, GridDensity.MAX_COLUMNS) },
                gridRows = o.optInt("gridRows", d.gridRows).let { if (it <= 0) 0 else it.coerceIn(GridDensity.MIN_ROWS, GridDensity.MAX_ROWS) },
                columns = columns,
                rows = rows,
                iconSize = o.optInt("iconSize", d.iconSize),
                showLabels = o.optBoolean("showLabels", d.showLabels),
                iconShape = o.optString("iconShape", d.iconShape),
                iconPack = o.optString("iconPack", d.iconPack),
                appEdits = AppEdits.fromJson(o.optJSONObject("appEdits")),
                iconStyle = o.optString("iconStyle", d.iconStyle),
                badges = o.optString("badges", d.badges),
                labelSize = o.optString("labelSize", d.labelSize),
                labelShadow = o.optBoolean("labelShadow", d.labelShadow),
                glassShine = o.optBoolean("glassShine", d.glassShine),
                font = o.optString("font", d.font),
                numberFont = o.optString("numberFont", d.numberFont),
                glassTuning = GlassTuning.fromJson(o.optJSONObject("glassTuning")),
                dayPalettes = DayParts.fromJson(o.optJSONObject("dayPalettes")),
                paletteOccasion = o.optString("paletteOccasion", d.paletteOccasion),
                openAnimation = o.optString("openAnimation", d.openAnimation),
                closeAnimation = o.optString("closeAnimation", d.closeAnimation),
                appsView = o.optString("appsView", d.appsView),
                recentLaunches = o.optJSONArray("recentLaunches").toStringList(),
                launchCounts = o.optJSONObject("launchCounts")?.let { counts ->
                    counts.keys().asSequence().mapNotNull { key -> (counts.opt(key) as? Int)?.takeIf { it > 0 }?.let { key to it } }.toMap()
                } ?: d.launchCounts,
                drawerSort = o.optString("drawerSort", d.drawerSort),
                drawerColumns = o.optInt("drawerColumns", d.drawerColumns).coerceIn(0, GridDensity.MAX_COLUMNS),
                drawerTabs = o.optJSONArray("drawerTabs")?.let { tabs ->
                    (0 until tabs.length()).mapNotNull { tabs.optJSONObject(it)?.let(DrawerTab::fromJson) }
                } ?: d.drawerTabs,
                freeform = o.optBoolean("freeform", d.freeform),
                widgetTuck = o.optInt("widgetTuck", d.widgetTuck),
                dock = o.optJSONArray("dock").toStringList(),
                showDock = o.optBoolean("showDock", d.showDock),
                searchBar = o.optBoolean("searchBar", d.searchBar),
                header = o.optString("header", d.header),
                dockStyle = o.optString("dockStyle", d.dockStyle),
                indicator = o.optString("indicator", d.indicator),
                folderStyle = o.optString("folderStyle", d.folderStyle),
                widgetLook = o.optString("widgetLook", d.widgetLook),
                lockLayout = o.optBoolean("lockLayout", d.lockLayout),
                dimWallpaper = o.optBoolean("dimWallpaper", d.dimWallpaper),
                hideStatusBar = o.optBoolean("hideStatusBar", d.hideStatusBar),
                island = IslandSettings.fromJson(o.optJSONObject("island")),
                wallpaperStyle = o.optString("wallpaperStyle", d.wallpaperStyle),
                wallpaperPalette = o.optString("wallpaperPalette", d.wallpaperPalette),
                wallpaperLock = o.optBoolean("wallpaperLock", d.wallpaperLock),
                wallpaperFollow = o.optBoolean("wallpaperFollow", d.wallpaperFollow),
                motion = o.optString("motion", d.motion),
                animation = AnimationTuning.fromJson(o.optJSONObject("animation")),
                pageEffect = o.optString("pageEffect", d.pageEffect),
                // "middle" is the arrival every phone had before it could be liquid, and liquid is
                // what they have now. From the middle, chosen since, is written "centre".
                arrival = o.optString("arrival", d.arrival).let { if (it == "middle") d.arrival else it },
                madeArrivals = o.optJSONArray("madeArrivals")?.let { list ->
                    (0 until list.length()).mapNotNull { list.optJSONObject(it)?.let(MadeArrival::fromJson) }
                        .distinctBy { it.id }
                        .take(MadeArrivals.MOST)
                } ?: d.madeArrivals,
                drawerArrival = o.optString("drawerArrival", d.drawerArrival),
                press = o.optString("press", d.press),
                haptics = o.optBoolean("haptics", d.haptics),
                gestures = o.optJSONObject("gestures")?.let { chosen ->
                    chosen.keys().asSequence().mapNotNull { gesture ->
                        chosen.optString(gesture).takeIf { it.isNotEmpty() }?.let { gesture to it }
                    }.toMap()
                } ?: d.gestures,
                toggles = o.optJSONArray("toggles").toStringList().ifEmpty { d.toggles },
                plusTrialStart = o.optLong("plusTrialStart", d.plusTrialStart),
                plusPurchased = o.optBoolean("plusPurchased", d.plusPurchased),
                hiddenApps = o.optJSONArray("hiddenApps").toStringList(),
                hiddenPin = o.optString("hiddenPin", d.hiddenPin),
                customAccent = o.optLong("customAccent", d.customAccent),
                customAccentAlt = o.optLong("customAccentAlt", d.customAccentAlt),
                customBackdrop = o.optLong("customBackdrop", d.customBackdrop),
                customDark = o.optBoolean("customDark", d.customDark),
                wallAccent = o.optLong("wallAccent", d.wallAccent),
                wallAccentAlt = o.optLong("wallAccentAlt", d.wallAccentAlt),
                wallBackdrop = o.optLong("wallBackdrop", d.wallBackdrop),
                wallDark = o.optBoolean("wallDark", d.wallDark),
                plusPassUntil = o.optLong("plusPassUntil", d.plusPassUntil),
                aura = aura,
                auraEarned = auraEarned,
                auraFlame = o.optString("auraFlame", d.auraFlame),
                auraDesigns = o.optJSONArray("auraDesigns").toStringList(),
                streak = o.optInt("streak", d.streak),
                lastCheckIn = o.optLong("lastCheckIn", d.lastCheckIn),
                unlockedThemes = unlockedThemes,
                referralCode = o.optString("referralCode", d.referralCode),
                referredBy = o.optString("referredBy", d.referredBy),
                referralsPaid = o.optJSONObject("referralsPaid")?.let { paid ->
                    paid.keys().asSequence()
                        .mapNotNull { code -> (paid.opt(code) as? Int)?.takeIf { it >= 0 }?.let { code to it } }
                        .toMap()
                } ?: d.referralsPaid,
                pages = o.optInt("pages", d.pages).coerceIn(1, LayoutBuilder.MAX_PAGES),
                note = o.optString("note", d.note),
                // A list that was there but emptied stays empty; one never written gets the three cities.
                worldClocks = if (o.has("worldClocks")) o.optJSONArray("worldClocks").toStringList() else d.worldClocks,
                countdownTitle = o.optString("countdownTitle", d.countdownTitle),
                countdownDay = o.optLong("countdownDay", d.countdownDay),
                countdownFrom = o.optLong("countdownFrom", d.countdownFrom),
                // Names in the frame's own folder: one that is a path could point anywhere in Zenith's files.
                framePhotos = o.optJSONArray("framePhotos").toStringList().filter(FramePhotos::isPlainName),
                todos = o.optJSONArray("todos")?.let { list ->
                    (0 until list.length()).mapNotNull { list.optJSONObject(it)?.let(TodoItem::fromJson) }
                } ?: d.todos,
                madeWidgets = o.optJSONArray("madeWidgets")?.let { list ->
                    (0 until list.length()).mapNotNull { list.optJSONObject(it)?.let(MadeWidget::fromJson) }
                        .distinctBy { it.id }
                        .take(MadeWidgets.MOST)
                } ?: d.madeWidgets,
                weatherPlace = o.optString("weatherPlace", d.weatherPlace),
                weatherLat = o.optDouble("weatherLat", d.weatherLat),
                weatherLon = o.optDouble("weatherLon", d.weatherLon),
                weatherUnits = o.optString("weatherUnits", d.weatherUnits),
                lookRules = o.optJSONArray("lookRules")?.let { rules ->
                    (0 until rules.length()).mapNotNull { rules.optJSONObject(it)?.let(LookRule::fromJson) }
                } ?: d.lookRules,
                lookOccasion = o.optString("lookOccasion", d.lookOccasion),
                activeLook = o.optString("activeLook", d.activeLook),
                homePrompts = o.optInt("homePrompts", d.homePrompts),
                calendarDeclined = o.optBoolean("calendarDeclined", d.calendarDeclined),
                newLookAsked = o.optBoolean("newLookAsked", d.newLookAsked),
                layoutVersion = o.optInt("layoutVersion", d.layoutVersion),
                performance = Performance.of(o.optString("performance", d.performance)),
            )
        }
    }
}
