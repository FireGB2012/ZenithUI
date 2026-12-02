package com.gabriel.zenithui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gabriel.zenithui.data.AppCell
import com.gabriel.zenithui.data.AppEdit
import com.gabriel.zenithui.data.AppEdits
import com.gabriel.zenithui.data.AppInfo
import com.gabriel.zenithui.data.AppRepository
import com.gabriel.zenithui.data.AppShortcut
import com.gabriel.zenithui.data.ConfigRepository
import com.gabriel.zenithui.data.IconSource
import com.gabriel.zenithui.data.HostedWidgetCell
import com.gabriel.zenithui.data.StackCell
import com.gabriel.zenithui.data.StackMember
import com.gabriel.zenithui.data.StackRules
import com.gabriel.zenithui.data.ShortcutCell
import kotlinx.coroutines.flow.receiveAsFlow
import com.gabriel.zenithui.data.ShortcutKeys
import com.gabriel.zenithui.data.Aura
import com.gabriel.zenithui.data.AuraShop
import com.gabriel.zenithui.data.AuraSpend
import com.gabriel.zenithui.data.CheckIn
import com.gabriel.zenithui.data.Backup
import com.gabriel.zenithui.data.BillingRepository
import com.gabriel.zenithui.data.DropPlanner
import com.gabriel.zenithui.data.Arrangement
import com.gabriel.zenithui.data.EditHistory
import com.gabriel.zenithui.data.EditStep
import com.gabriel.zenithui.data.EditSteps
import com.gabriel.zenithui.data.UNDO_MS
import com.gabriel.zenithui.data.Undoable
import com.gabriel.zenithui.data.FolderCell
import com.gabriel.zenithui.data.GridDensity
import com.gabriel.zenithui.data.GridTurns
import com.gabriel.zenithui.data.HomeItem
import com.gabriel.zenithui.data.withId
import com.gabriel.zenithui.data.IconLoader
import com.gabriel.zenithui.data.LayoutBuilder
import com.gabriel.zenithui.data.LayoutTidy
import com.gabriel.zenithui.data.MadeWidget
import com.gabriel.zenithui.data.MadeWidgets
import com.gabriel.zenithui.data.NewLook
import com.gabriel.zenithui.data.OptimizeJob
import com.gabriel.zenithui.data.Optimizing
import com.gabriel.zenithui.data.PageGrid
import com.gabriel.zenithui.data.occupyItem
import com.gabriel.zenithui.data.Plus
import com.gabriel.zenithui.data.PlusStatus
import com.gabriel.zenithui.data.PriceAmounts
import com.gabriel.zenithui.data.SubscriptionPlan
import com.gabriel.zenithui.data.ROW_UNITS
import com.gabriel.zenithui.data.Reshape
import com.gabriel.zenithui.data.WidgetCell
import com.gabriel.zenithui.data.Widgets
import com.gabriel.zenithui.data.WallStyle
import com.gabriel.zenithui.data.WallpaperSource
import com.gabriel.zenithui.data.ZenithSettings
import com.gabriel.zenithui.data.trialDaysLeft
import com.gabriel.zenithui.data.server.Account
import com.gabriel.zenithui.data.server.AccountRules
import com.gabriel.zenithui.data.server.AccountStore
import com.gabriel.zenithui.data.server.Reply
import com.gabriel.zenithui.data.server.ServerConfig
import com.gabriel.zenithui.data.server.Signed
import com.gabriel.zenithui.data.server.SignedIn
import com.gabriel.zenithui.data.server.ZenithServer
import com.gabriel.zenithui.data.server.problem
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ZenithViewModel(application: Application) : AndroidViewModel(application) {

    /** Where everything Zenith remembers is kept: on this phone, for now. See [ConfigRepository]. */
    val store: ConfigRepository = ConfigRepository.get(application)
    val repository = AppRepository(application)
    val icons = IconLoader(application, repository)
    private val wallpaperSource = WallpaperSource(application)
    val billing = BillingRepository(application)

    /** Where other apps' widgets are drawn from. Here, before init, which tidies it. */
    val widgetHost = com.gabriel.zenithui.data.ZenithWidgetHost.get(application)

    // Declared before init, which tidies widget numbers and must know what Undo still holds.

    /** Whether the home screen is being edited: every change made then can be taken back in turn. */
    private var editing = false

    /** The changes made since edit mode began, newest last: see [undo]. */
    private var history = EditHistory()

    /**
     * The one change Undo can take back outside edit mode, for [UNDO_MS]: something taken off the
     * home screen, or the last change edit mode made.
     */
    private var lingering: EditStep? = null

    /** Lets go, once Undo's time is up, of what [lingering] held. */
    private var letGo: kotlinx.coroutines.Job? = null

    /** How many [change]s deep this is: a change made inside another is part of that one. */
    private var changing = 0

    /** How the home screen was arranged when the outermost [change] began. */
    private var changeBefore: Arrangement? = null

    private val _undoable = MutableStateFlow<Undoable?>(null)

    /** What Undo would take back now, if anything: for its capsule in edit mode, its pill outside it. */
    val undoable: StateFlow<Undoable?> = _undoable.asStateFlow()
    private val widgetManager = android.appwidget.AppWidgetManager.getInstance(application)

    /** Zenith's server, if this build has one; a test build may reach one on the test PC. */
    private val server = ZenithServer(ServerConfig.url, allowPlainHttp = BuildConfig.DEBUG)

    /** Zenith Connect's Featured shelf, kept in the cache folder so asking again costs next to nothing. */
    private val featured = com.gabriel.zenithui.data.server.FeaturedShelf(server, java.io.File(application.cacheDir, "connect-featured.json"))
    private val accounts = AccountStore(application)

    /** This phone's sign-in to a Zenith account, or null. Always null in a build with no server. */
    val account: StateFlow<Signed?> = accounts.signed

    val settings: StateFlow<ZenithSettings> = store.settings
    val layout: StateFlow<List<HomeItem>> = store.layout

    /** Every app, with the names you gave any of them, in order by those names. */
    val apps: StateFlow<List<AppInfo>> = combine(
        repository.apps,
        store.settings.map { it.appEdits }.distinctUntilChanged(),
    ) { list, edits -> AppEdits.relabel(list, edits) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppEdits.relabel(repository.apps.value, store.settings.value.appEdits))
    /** The wallpaper as the glass shows it, or null when Zenith has no copy of it. */
    val glassLevels = wallpaperSource.levels

    private val _liveAsks = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)

    /** A design that moves was set, and Android's screen for putting the live wallpaper up is to be opened. */
    val liveAsks = _liveAsks.receiveAsFlow()

    private val director = WallpaperDirector(
        application, viewModelScope, store.settings, wallpaperSource,
        forget = { store.update { it.copy(wallpaperStyle = "") } },
        adopt = { name -> store.update { if (it.wallpaperStyle.isEmpty()) it.copy(wallpaperStyle = name) else it } },
        askLive = { _liveAsks.trySend(Unit) },
    )

    /**
     * The wallpaper as it was before a design that moves was set, while Android asks whether to put
     * the live wallpaper up: what goes back if the answer is no.
     */
    private data class BeforeLive(val style: String, val palette: String, val lock: Boolean)

    private var beforeLive: BeforeLive? = null

    /** Notes what to go back to if [design] needs Android's say-so first and does not get it. */
    private fun noteBeforeLive(design: WallStyle?, current: ZenithSettings) {
        if (design?.live == null || com.gabriel.zenithui.live.LiveWallpapers.isOurs(getApplication())) return
        // Asked again before answering: what goes back is still what was there first.
        if (beforeLive == null) beforeLive = BeforeLive(current.wallpaperStyle, current.wallpaperPalette, current.wallpaperLock)
    }

    /**
     * Back from Android's live wallpaper screen. Put up, the design is followed from now on (the
     * lock screen's still, the glass); not, the wallpaper there was before stays, and so does the
     * design the settings had for it.
     */
    fun liveAnswered() {
        val before = beforeLive ?: return
        beforeLive = null
        if (com.gabriel.zenithui.live.LiveWallpapers.isOurs(getApplication())) {
            director.request()
        } else {
            store.update { it.copy(wallpaperStyle = before.style, wallpaperPalette = before.palette, wallpaperLock = before.lock) }
        }
    }

    /** A wallpaper fading in over the old one, for the home screen to draw; null when there is none. */
    val wallpaperIncoming: StateFlow<Incoming?> = director.incoming

    /** Android would not take a wallpaper. */
    val wallpaperRefused = director.refused

    /**
     * Goes up when a day of Plus bought with aura may have run out, so [plus] is worked out again:
     * at the moment it ends, and each time the home screen comes back, since a phone asleep keeps
     * no time for a wait.
     */
    private val passClock = MutableStateFlow(0L)

    /**
     * What Zenith Plus is worth to this user right now. Play is the authority on the purchase,
     * but the saved copy is what keeps Plus working on a plane or a dead network.
     */
    val plus: StateFlow<PlusStatus> = combine(
        store.settings,
        billing.purchased,
        billing.subscribed,
        billing.available,
        billing.trialOffer,
        billing.monthlyPrice,
        billing.lifetimePrice,
        billing.quarterlyPrice,
        billing.monthlyOffered,
        billing.quarterlyOffered,
        billing.amounts,
        passClock,
    ) { values ->
        val settings = values[0] as ZenithSettings
        val purchased = values[1] as Boolean
        val subscribed = values[2] as Boolean
        val available = values[3] as Boolean
        val trialOffer = values[4] as Boolean
        val monthly = values[5] as String
        val lifetimeCost = values[6] as String
        val quarterly = values[7] as String
        val monthlyOffered = values[8] as Boolean
        val quarterlyOffered = values[9] as Boolean
        val amounts = values[10] as PriceAmounts
        PlusStatus(
            purchased = purchased || settings.plusPurchased,
            lifetime = settings.plusPurchased,
            subscribed = subscribed,
            trialDaysLeft = trialDaysLeft(settings.plusTrialStart),
            trialAvailable = settings.plusTrialStart == 0L,
            monthlyPrice = monthly,
            quarterlyPrice = quarterly,
            lifetimePrice = lifetimeCost,
            monthlyOffered = monthlyOffered,
            quarterlyOffered = quarterlyOffered,
            amounts = amounts,
            purchasable = available,
            playTrialOffer = trialOffer,
            passUntil = AuraShop.passUntil(settings.plusPassUntil, System.currentTimeMillis()),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PlusStatus())

    private val _homePressed = MutableStateFlow(0)

    /** Incremented every time the home button is pressed, from an app or from Zenith itself. */
    val homePressed: StateFlow<Int> = _homePressed.asStateFlow()

    private val _homeAgain = MutableStateFlow(0)

    /** Incremented, with [homePressed], only when home is pressed while Zenith was already in front. */
    val homeAgain: StateFlow<Int> = _homeAgain.asStateFlow()

    fun onHomePressed(alreadyHome: Boolean) {
        if (alreadyHome) _homeAgain.value += 1
        _homePressed.value += 1
    }

    private val _environmentTick = MutableStateFlow(0)

    /** Bumped when something outside the app changed, such as which launcher is the default. */
    val environmentTick: StateFlow<Int> = _environmentTick.asStateFlow()

    fun onEnvironmentChanged() {
        _environmentTick.value += 1
        refreshWallpaper()
    }

    fun noteHomePrompt() = store.update { it.copy(homePrompts = it.homePrompts + 1) }

    // ---------------------------------------------------------------- drawer icons

    /**
     * How big, in pixels, the drawer draws its icons: worked out from the screen until the drawer
     * has been laid out once, and from then on as the drawer itself says ([drawerIconsAre]).
     */
    private val drawerIconPx = MutableStateFlow(guessDrawerIconPx())

    private fun guessDrawerIconPx(): Int {
        val metrics = getApplication<Application>().resources.displayMetrics
        val current = settings.value
        val columns = current.drawerColumns.takeIf { it > 0 } ?: current.columns
        return com.gabriel.zenithui.data.HomeGeometry.drawerIconPx(metrics.widthPixels / metrics.density, columns, metrics.density)
    }

    /** Whether the drawer has said how big it draws its icons, so [drawerIconPx] is no longer a guess. */
    private var drawerMeasured = false

    /** The drawer, as it is laid out, says how big it draws its icons: they are drawn ahead at that size. */
    fun drawerIconsAre(px: Int) {
        if (px > 0) {
            drawerMeasured = true
            drawerIconPx.value = px
        }
    }

    /**
     * Whether the drawer's icons may be drawn ahead. While setup is on screen they wait for its
     * "Optimizing Zenith" step, which draws them while saying how far it has got, so they are not
     * drawn behind setup's own movement; once Zenith is set up they are drawn at once.
     */
    private val drawerIconsWanted = MutableStateFlow(store.settings.value.onboarded)

    /**
     * Every app the drawer can show, drawn once at the drawer's size off the main thread as soon as
     * the app list is known, and kept in memory: the drawer never draws or reads an icon while it
     * moves. Asked again whenever an app is installed, updated or removed, or the icons change look,
     * which draws only what is new; what was kept for apps that have gone is let go.
     */
    private fun keepDrawerIconsReady() {
        viewModelScope.launch {
            combine(drawerIconsWanted, settings.map { it.onboarded }) { wanted, onboarded -> wanted || onboarded }.first { it }
            combine(
                apps,
                repository.workApps,
                drawerIconPx,
                settings.map { it.iconStyle }.distinctUntilChanged(),
                icons.version,
            ) { list, work, px, style, _ -> Triple(list + work, px, style) }
                .collectLatest { (list, px, style) ->
                    icons.warm(
                        purpose = "drawer",
                        keys = list.map { it.key },
                        sizePx = px,
                        glyphs = com.gabriel.zenithui.data.IconStyles.of(style) != com.gabriel.zenithui.data.IconStyles.ORIGINAL,
                    )
                }
        }
    }

    init {
        upgradeLayout()
        icons.prime(settings.value.iconPack, settings.value.iconShape)
        icons.setChosen(AppEdits.icons(settings.value.appEdits))
        viewModelScope.launch {
            settings.map { AppEdits.icons(it.appEdits) }.distinctUntilChanged().collect { icons.setChosen(it) }
        }
        viewModelScope.launch { repository.refresh() }
        viewModelScope.launch { repository.refreshWork() }
        viewModelScope.launch { wallpaperSource.refresh() }
        wallpaperSource.watch {
            viewModelScope.launch { wallpaperSource.refresh() }
            director.wallpaperChanged()
            // With no copy of it to read, Android's reading of the new wallpaper's colours.
            if (wallpaperSource.levels.value == null) readWallpaperPalette(null)
        }
        viewModelScope.launch { wallpaperSource.levels.collect { readWallpaperPalette(it) } }
        // A design that followed the theme keeps the colours it was painted in: settings from
        // before the themes went have no colour set for it, so it is given paletteId's, once and
        // before anything is painted. Those are the colours it already has, so nothing repaints.
        if (settings.value.wallpaperPalette.isEmpty()) store.update { it.copy(wallpaperPalette = it.paletteId) }
        sealHiddenPin()
        director.start()
        viewModelScope.launch {
            val current = settings.value
            icons.configure(current.iconPack, current.iconShape)
        }
        // The app list arrives asynchronously; once it does, every icon asks again.
        viewModelScope.launch {
            repository.apps.collect { icons.invalidate() }
        }
        repository.observePackages { changed ->
            // An app updated may have a new icon: it is drawn again, not shown from before.
            icons.forget(changed)
            viewModelScope.launch { repository.refresh() }
            viewModelScope.launch { repository.refreshWork() }
        }
        keepDrawerIconsReady()
        tidyWidgetIds()
        // Photos left over from a home screen another Look was put on over, kept by nothing now.
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { icons.tidyPhotos(photosInUse()) }
        // A purchase is written down the first time Play mentions it, and never unwritten.
        viewModelScope.launch {
            billing.permanent.collect { bought ->
                if (bought && !settings.value.plusPurchased) store.update { it.copy(plusPurchased = true) }
            }
        }
        viewModelScope.launch {
            billing.answered.collect { answered ->
                if (answered) tidyIfPlusEnded()
            }
        }
        // A day of Plus bought with aura ends at a time of its own: Plus is worked out again then,
        // and the layout put back on whole rows if free placement was only on through it.
        viewModelScope.launch {
            settings.map { it.plusPassUntil }.distinctUntilChanged().collectLatest { until ->
                val wait = until - System.currentTimeMillis()
                if (wait <= 0L) return@collectLatest
                delay(wait + 250L)
                passClock.value = System.currentTimeMillis()
                if (billing.answered.value) tidyIfPlusEnded()
            }
        }
        viewModelScope.launch {
            homePressed.collect {
                passClock.value = System.currentTimeMillis()
                if (billing.answered.value && settings.value.plusPassUntil > 0L) tidyIfPlusEnded()
            }
        }
        billing.refresh()
        placeBuiltIns()
    }

    /**
     * Free placement left switched on by someone whose Plus has since ended is not in effect, so
     * their layout goes back onto whole rows. Only once Play itself has said nothing is bought: a
     * subscriber who is merely offline must never have an arrangement undone.
     */
    private fun tidyIfPlusEnded() {
        val current = settings.value
        val active = billing.purchased.value || current.plusPurchased || trialDaysLeft(current.plusTrialStart) > 0 ||
            AuraShop.passUntil(current.plusPassUntil, System.currentTimeMillis()) > 0L
        if (active) return
        val tidied = LayoutTidy.afterPlusEnded(current, layout.value)
        if (tidied != layout.value) store.setLayout(tidied)
    }

    /**
     * Brings whatever layout is stored up to today's rules (see [LayoutTidy.bringUpToDate]) and
     * settles it so nothing overlaps. Safe to run on a layout that already follows them, which is
     * why a restored backup goes through it too.
     */
    private fun upgradeLayout() {
        // Rescaled into row units, onto whole rows, the search bar a setting rather than a widget:
        // all of it happens once, and a layout that is already up to date is not touched.
        if (settings.value.layoutVersion < LayoutTidy.VERSION) {
            val (next, items) = LayoutTidy.bringUpToDate(settings.value, layout.value)
            store.restore(next, items)
        }
        // A layout left in a state normal placement does not allow — offsets from free placement,
        // widgets grown over their neighbours — is put right once, as soon as it is loaded.
        if (!settings.value.freeform) {
            val current = settings.value
            val settled = LayoutBuilder.settle(layout.value, current.columns, current.rows, free = false)
            if (settled != layout.value) store.setLayout(settled)
        }
    }

    // ---------------------------------------------------------------- Aura

    private val _checkIn = MutableStateFlow<CheckIn?>(null)

    /** The last thing the daily check-in had to say, for the slide-down to show. */
    val checkIn: StateFlow<CheckIn?> = _checkIn.asStateFlow()

    /**
     * Counts today, once.
     *
     * Called every time the launcher comes back to the foreground, which is many times a day, so
     * everything past the first call is a no-op. A missed day resets the streak and pays nothing:
     * today is spent, and tomorrow starts again at day one.
     */
    fun checkInForToday() {
        val current = settings.value
        if (!current.onboarded) return
        val today = Aura.today()
        val last = current.lastCheckIn

        if (last == today) return

        if (last == today - 1 || last == 0L) {
            val streak = current.streak + 1
            val award = Aura.dailyReward(streak)
            var reached: Int? = null
            store.update {
                val earned = AuraShop.earn(it, award, System.currentTimeMillis())
                reached = earned.reached.lastOrNull()
                earned.settings.copy(
                    streak = streak,
                    lastCheckIn = today,
                    referralCode = it.referralCode.ifEmpty { Aura.newReferralCode() },
                )
            }
            _checkIn.value = CheckIn.Continued(streak = streak, awarded = award, level = reached)
        } else {
            val lost = current.streak
            store.update {
                it.copy(
                    streak = 0,
                    lastCheckIn = today,
                    referralCode = it.referralCode.ifEmpty { Aura.newReferralCode() },
                )
            }
            _checkIn.value = CheckIn.Broken(previousStreak = lost)
        }
    }

    /** The slide-down has been seen; do not show it again this session. */
    fun clearCheckIn() {
        _checkIn.value = null
    }

    /** Makes sure this install has a code to share, without waiting for a check-in. */
    fun ensureReferralCode() {
        if (settings.value.referralCode.isEmpty()) {
            store.update { it.copy(referralCode = Aura.newReferralCode()) }
        }
    }

    /**
     * Takes someone else's referral code, once ever.
     *
     * Only the person typing it can be paid: with no server there is nobody to tell that a code
     * was used, so the friend who handed it out gets nothing. The wording in the app says so.
     */
    fun redeemReferral(code: String): String? {
        val cleaned = Aura.cleanCode(code)
        val current = settings.value
        return when {
            current.referredBy.isNotEmpty() -> "You have already used a code."
            !Aura.isWellFormedCode(cleaned) -> "That is not a Zenith code."
            cleaned == current.referralCode -> "That is your own code."
            else -> {
                store.update {
                    AuraShop.earn(it, Aura.REFERRAL_REWARD, System.currentTimeMillis()).settings.copy(referredBy = cleaned)
                }
                null
            }
        }
    }

    // ---------------------------------------------------------------- what aura buys

    /** A day of Plus, for aura: why not, in words, or null once it is bought. */
    fun buyPlusDay(): String? = spend { AuraShop.buyPlusDay(it, plus.value, System.currentTimeMillis()) }

    /** One of Plus's wallpapers, for aura and for good: why not, in words, or null once it is bought. */
    fun buyDesign(style: WallStyle): String? = spend { AuraShop.buyDesign(it, style, plus.value) }

    /** Puts [flame] on the Aura widget; one whose level is not reached yet is not put on. */
    fun wearFlame(flame: com.gabriel.zenithui.data.AuraFlame) {
        if (com.gabriel.zenithui.data.AuraLevels.of(settings.value) >= flame.level) store.update { it.copy(auraFlame = flame.id) }
    }

    /** Spends by [rule], asked of the settings as they stand at the moment they change. */
    private fun spend(rule: (ZenithSettings) -> AuraSpend): String? {
        when (val first = rule(settings.value)) {
            is AuraSpend.Refused -> return first.why
            is AuraSpend.Done -> Unit
        }
        store.update { current -> (rule(current) as? AuraSpend.Done)?.settings ?: current }
        return null
    }

    // ---------------------------------------------------------------- Zenith Plus

    /**
     * Takes the free week. Offered at the end of setup and from the Plus sheet, never taken on
     * someone's behalf: a trial that starts by itself is one you never knew you had.
     */
    fun startTrial() {
        if (settings.value.plusTrialStart == 0L) {
            store.update { it.copy(plusTrialStart = System.currentTimeMillis()) }
        }
    }

    /**
     * Unlocks Plus with a code. It writes the same flag a purchase does, so a redeemed unlock and
     * a bought one behave identically for ever after — including offline and after a restore.
     */
    fun redeemCode(code: String): Boolean {
        if (!Plus.isValidCode(code)) return false
        store.update { it.copy(plusPurchased = true) }
        return true
    }

    fun refreshPurchases() = billing.refresh()

    /** The pass: one payment, kept for ever. */
    fun buyLifetime(activity: android.app.Activity): Boolean = billing.buyLifetime(activity)

    /** The subscription, on either of its plans: a month at a time, or three months at a time. */
    fun subscribe(activity: android.app.Activity, plan: SubscriptionPlan): Boolean = billing.subscribe(activity, plan)

    /**
     * Begins the trial the best way this phone can. When Play has the free-trial subscription it
     * shows its own sheet - the "7 days free, then the monthly price" one - and the week is
     * Google's to count. Until that product exists, the week is counted here instead, which is
     * what happens today. Returns true if Play took over.
     */
    fun startTrialViaPlayOrLocally(activity: android.app.Activity?): Boolean {
        if (activity != null && billing.startPlayTrial(activity)) return true
        startTrial()
        return false
    }

    /** Hides an app from the drawer, or brings it back. */
    fun toggleHidden(key: String) = store.update { current ->
        val hidden = current.hiddenApps
        current.copy(hiddenApps = if (key in hidden) hidden - key else hidden + key)
    }

    /** The last PIN asked for: one sealed after it, by a slower hash, is not put in over it. */
    private var pinAsked = 0

    /** Seals the PIN away from the main thread (the hash takes a moment on purpose). */
    fun setHiddenPin(pin: String) {
        val asked = ++pinAsked
        viewModelScope.launch {
            val sealed = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { com.gabriel.zenithui.data.HiddenPin.seal(pin) }
            if (asked == pinAsked) store.update { it.copy(hiddenPin = sealed) }
        }
    }

    /**
     * A hidden-apps PIN kept as typed (by a Zenith from before the hash, or in an old backup) is
     * kept from now on only as its hash: worked out away from the main thread, and put in only if
     * the PIN has not been changed meanwhile.
     */
    private fun sealHiddenPin() {
        val plain = settings.value.hiddenPin
        if (!com.gabriel.zenithui.data.HiddenPin.isPlain(plain)) return
        viewModelScope.launch {
            val sealed = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { com.gabriel.zenithui.data.HiddenPin.seal(plain) }
            store.update { if (it.hiddenPin == plain) it.copy(hiddenPin = sealed) else it }
        }
    }

    fun backupText(): String = Backup.encode(store.config())

    /**
     * Puts a backup back. The trial, the purchase and any day of Plus bought with aura are
     * deliberately taken from the phone you are restoring onto, never from the file, so a backup
     * can neither hand out Plus nor take it away from someone who paid. A backup [fromAccount] was sent without the hidden-apps PIN, so
     * the one on this phone stays.
     */
    fun restoreBackup(text: String, fromAccount: Boolean = false): Boolean {
        val backup = Backup.decode(text) ?: return false
        forgetUndo()
        val current = settings.value
        val restored = backup.settings
        // The backup's Looks and themes join the ones saved here; one in both is the backup's.
        val back = backup.over(store.config())
        store.replace(
            back.copy(
                // The day of Plus left is the phone's, as the trial and the purchase are.
                settings = AuraShop.restoring(restored, current).copy(
                    plusTrialStart = current.plusTrialStart,
                    plusPurchased = current.plusPurchased,
                    hiddenPin = if (fromAccount) current.hiddenPin else restored.hiddenPin,
                    // A photo chosen as an icon on another phone is not on this one: that app has its own again.
                    appEdits = restored.appEdits
                        .mapValues { (_, edit) ->
                            val lost = IconSource.parse(edit.icon) is IconSource.Photo && !icons.hasPhoto(edit.icon)
                            if (lost) edit.copy(icon = "") else edit
                        }
                        .filterValues { !it.isEmpty },
                    onboarded = true,
                ),
            ),
        )
        upgradeLayout()
        tidyWidgetIds()
        sealHiddenPin()
        viewModelScope.launch { icons.configure(restored.iconPack, restored.iconShape) }
        return true
    }

    // ---------------------------------------------------------------- the account
    //
    // Each of these asks the server for something and answers with why it did not happen, in
    // words for the person, or with null when it did. None of them is ever called in a build
    // with no server, and none of them sends anything until somebody makes an account or signs in.
    //
    // They are seen through even if the page that asked is closed half way: an account the
    // server has made, or a code it has counted, must not be lost on its way back to the phone.
    // And they take turns, so that what the server says is taken in the order it was said.

    private val accountTurn = Mutex()

    private suspend fun <T> seenThrough(work: suspend () -> T): T =
        viewModelScope.async { accountTurn.withLock { work() } }.await()

    suspend fun createAccount(username: String, password: String): String? = seenThrough {
        if (accounts.signed.value != null) return@seenThrough null
        ensureReferralCode()
        entered(server.createAccount(username.trim().lowercase(), password, settings.value.referralCode), email = null)
    }

    suspend fun signIn(username: String, password: String): String? = seenThrough {
        if (accounts.signed.value != null) return@seenThrough null
        entered(server.signIn(username.trim().lowercase(), password), email = null)
    }

    /** [idToken] is what Google handed the phone; [email] is only for showing who is signed in. */
    suspend fun signInWithGoogle(idToken: String, email: String?): String? = seenThrough {
        if (accounts.signed.value != null) return@seenThrough null
        ensureReferralCode()
        entered(server.signInWithGoogle(idToken, settings.value.referralCode), email)
    }

    private fun entered(reply: Reply<SignedIn>, email: String?): String? {
        if (reply !is Reply.Ok) return reply.problem()
        accounts.signIn(reply.value.token, reply.value.account, email)
        settle(reply.value.account)
        accountLooked = SystemClock.elapsedRealtime()
        return null
    }

    /** Brings this phone into line with the account: see [AccountRules.settle]. */
    private fun settle(account: Account) = store.update { AccountRules.settle(it, account) }

    private var accountLooked = 0L
    private var accountLooking = false

    /**
     * Asks the server how the account stands, if it has not been asked in the last few minutes
     * (or [now] is true). Called when the home screen comes back: it is how a friend using your
     * code reaches your phone.
     */
    fun refreshAccount(now: Boolean = false) {
        if (accounts.signed.value == null || accountLooking) return
        val moment = SystemClock.elapsedRealtime()
        if (!now && accountLooked != 0L && moment - accountLooked < ACCOUNT_LOOK_EVERY_MS) return
        accountLooked = moment
        accountLooking = true
        viewModelScope.launch {
            try {
                accountTurn.withLock {
                    // Whoever is signed in by the time it is this one's turn.
                    val signed = accounts.signed.value ?: return@withLock
                    when (val reply = server.me(signed.token)) {
                        is Reply.Ok -> {
                            accounts.update(reply.value)
                            settle(reply.value)
                        }
                        // The account was deleted somewhere else, or this sign-in was left unused too long.
                        is Reply.Refused -> if (reply.signedOut) accounts.signOut()
                        // Out of reach: look again in a minute, not in ten.
                        is Reply.Unreachable -> accountLooked = moment - ACCOUNT_LOOK_EVERY_MS + ACCOUNT_LOOK_AGAIN_MS
                    }
                }
            } finally {
                accountLooking = false
            }
        }
    }

    /** Signs this phone out. What is on the phone stays; so does the account. */
    suspend fun signOut(): Unit = seenThrough {
        val signed = accounts.signed.value ?: return@seenThrough
        accounts.signOut()
        // Told so that the key stops working there too; if it cannot be reached, it is forgotten here all the same.
        server.signOut(signed.token)
    }

    /**
     * Deletes the account from the server, with its code and its backup. Nothing on the phone is
     * touched. Null when it is gone.
     */
    suspend fun deleteAccount(password: String?): String? = seenThrough {
        val signed = accounts.signed.value ?: return@seenThrough null
        when (val reply = server.deleteAccount(signed.token, password)) {
            is Reply.Ok -> {
                accounts.signOut()
                null
            }
            is Reply.Refused -> if (reply.signedOut) {
                // The server no longer knows this sign-in, so it deleted nothing: say so, rather
                // than leave somebody believing an account is gone that is still there.
                accounts.signOut()
                "You had been signed out, so nothing was deleted. Sign in again to delete the account."
            } else {
                reply.problem()
            }
            is Reply.Unreachable -> reply.problem()
        }
    }

    /**
     * Sends the home screen to the account, in place of whatever backup was there. The hidden-apps
     * PIN and the purchase stay on the phone: see [AccountRules.forAccount].
     */
    suspend fun backUpToAccount(): String? = seenThrough {
        val signed = accounts.signed.value ?: return@seenThrough SIGN_IN_FIRST
        when (val reply = server.saveBackup(signed.token, Backup.encode(store.config().copy(settings = AccountRules.forAccount(settings.value)), readable = false))) {
            is Reply.Ok -> {
                accounts.update(signed.account.copy(backupAt = reply.value))
                null
            }
            else -> lost(reply)
        }
    }

    /** Fetches the account's backup and puts it back, as [restoreBackup] does a file. */
    suspend fun restoreFromAccount(): String? = seenThrough {
        val signed = accounts.signed.value ?: return@seenThrough SIGN_IN_FIRST
        when (val reply = server.loadBackup(signed.token)) {
            is Reply.Ok -> if (restoreBackup(reply.value.text, fromAccount = true)) {
                // The backup carries the code and the counts it was made with; the account's are the ones that hold.
                settle(signed.account)
                null
            } else {
                "The backup in your account could not be read."
            }
            else -> lost(reply)
        }
    }

    /**
     * Uses a friend's code. With a server it is the server that says whether the code is real and
     * counts it for the friend; without one it is the old rule, where any well-made code will do.
     */
    suspend fun redeemAuraCode(code: String): String? {
        if (!server.isSetUp) return redeemReferral(code)
        return seenThrough {
            val cleaned = Aura.cleanCode(code)
            val signed = accounts.signed.value
            when {
                settings.value.referredBy.isNotEmpty() -> "You have already used a code."
                !Aura.isWellFormedCode(cleaned) -> "That is not a Zenith code."
                signed == null -> "Sign in to your Zenith account to use a code."
                else -> when (val reply = server.redeem(signed.token, cleaned)) {
                    is Reply.Ok -> {
                        accounts.update(reply.value)
                        store.update { AuraShop.earn(it, Aura.REFERRAL_REWARD, System.currentTimeMillis()).settings.copy(referredBy = cleaned) }
                        null
                    }
                    else -> lost(reply)
                }
            }
        }
    }

    /** A reply that is not a yes, in words; and if it says this phone is no longer signed in, it is signed out. */
    private fun lost(reply: Reply<*>): String? {
        if (reply is Reply.Refused && reply.signedOut) accounts.signOut()
        return reply.problem()
    }

    // ---------------------------------------------------------------- Looks

    /** The Looks saved on this phone, newest first. */
    val looks: StateFlow<List<com.gabriel.zenithui.data.Look>> = store.looks

    private val _lookPut = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)

    /** A Look has just been put on: the home screen arrives again, as after an unlock. */
    val lookPut = _lookPut.receiveAsFlow()

    private val _lookDue = MutableStateFlow<com.gabriel.zenithui.data.Look?>(null)

    /** A Look the schedule wants on, waiting for a moment when nothing is under your finger. */
    val lookDue: StateFlow<com.gabriel.zenithui.data.Look?> = _lookDue.asStateFlow()

    /** Saves the home screen as it is now as a Look called [name], first in the list. */
    fun saveLook(name: String): com.gabriel.zenithui.data.Look {
        val look = com.gabriel.zenithui.data.Looks.capture(settings.value, layout.value, name, LayoutBuilder.newId(), System.currentTimeMillis())
        store.setLooks((listOf(look) + looks.value).take(com.gabriel.zenithui.data.Looks.MOST))
        store.update { it.copy(activeLook = look.id) }
        return look
    }

    /** Saves the home screen as it is now over the Look [id], keeping its name, its place and its code. */
    fun updateLook(id: String) {
        store.setLooks(looks.value.map { old ->
            if (old.id != id) old
            else com.gabriel.zenithui.data.Looks.capture(settings.value, layout.value, old.name, old.id, System.currentTimeMillis())
                .copy(shared = old.shared, sharedAt = old.sharedAt)
        })
        store.update { it.copy(activeLook = id) }
    }

    fun renameLook(id: String, name: String) =
        store.setLooks(looks.value.map { if (it.id == id && name.isNotBlank()) it.copy(name = name.trim().take(30)) else it })

    fun deleteLook(id: String) {
        // A shared one stops being shared as well. Offline, its code works on until the account goes.
        val gone = looks.value.firstOrNull { it.id == id }
        val signed = accounts.signed.value
        if (gone != null && gone.shared.isNotEmpty() && signed != null) viewModelScope.launch { server.deleteLook(signed.token, gone.shared) }
        store.setLooks(looks.value.filterNot { it.id == id })
        store.update { it.copy(lookRules = it.lookRules.filterNot { rule -> rule.lookId == id }, activeLook = if (it.activeLook == id) "" else it.activeLook) }
        // What only that Look held goes with it: other apps' widgets, and photos chosen as icons.
        tidyWidgetIds()
        icons.tidyPhotos(photosInUse())
    }

    /** The last size the grid was worked out for, so a Look made on another screen is fitted to this one. */
    private var screenDp: Pair<Float, Float>? = null

    /**
     * Puts [look] on: what it keeps put into the settings, its layout on the page, its wallpaper
     * design painted again in its colours, and the home screen arriving afresh. A Look somebody
     * else made ([fromElsewhere]) is fitted to this phone first: apps not installed here are left
     * out, and a Plus wallpaper without Plus keeps the wallpaper there is.
     */
    fun applyLook(look: com.gabriel.zenithui.data.Look, fromElsewhere: Boolean = false) {
        forgetUndo()
        val current = settings.value
        var (next, items) = com.gabriel.zenithui.data.Looks.apply(current, look)
        if (fromElsewhere) {
            val installed = repository.apps.value.map { it.key }.toSet()
            val fitted = com.gabriel.zenithui.data.Looks.keepInstalled(next, items, installed)
            next = fitted.first
            items = fitted.second
        }
        val design = WallStyle.byName(next.wallpaperStyle)
        if (design != null && !AuraShop.ownsDesign(current, plus.value.active, design)) {
            next = next.copy(wallpaperStyle = current.wallpaperStyle, wallpaperPalette = current.wallpaperPalette)
        }
        next = next.copy(
            activeLook = if (fromElsewhere) "" else look.id,
            onboarded = true,
            paletteOccasion = "",
            // A photo chosen as an icon that is not on this phone: that app has its own again.
            appEdits = next.appEdits
                .mapValues { (_, edit) -> if (IconSource.parse(edit.icon) is IconSource.Photo && !icons.hasPhoto(edit.icon)) edit.copy(icon = "") else edit }
                .filterValues { !it.isEmpty },
        )
        _lookDue.value = null
        store.restore(next, items)
        upgradeLayout()
        screenDp?.let { (w, h) -> resolveGrid(w, h) }
        tidyWidgetIds()
        viewModelScope.launch { icons.configure(next.iconPack, next.iconShape) }
        if (next.wallpaperStyle.isNotEmpty()) {
            noteBeforeLive(WallStyle.byName(next.wallpaperStyle), current)
            director.request()
        }
        _lookPut.trySend(Unit)
    }

    /** The schedule's time for a Look has come: it goes on now if it is not on already. */
    private fun checkSchedule(now: Boolean) {
        if (!plus.value.active) return
        val clock = java.time.LocalDateTime.now()
        checkLooks(clock, now)
    }

    private fun checkLooks(clock: java.time.LocalDateTime, now: Boolean) {
        val s = settings.value
        if (s.lookRules.isEmpty()) return
        val (rule, occasion) = com.gabriel.zenithui.data.LookSchedule.due(s.lookRules, clock, s.lookOccasion) ?: return
        val look = looks.value.firstOrNull { it.id == rule.lookId } ?: return
        store.update { it.copy(lookOccasion = occasion) }
        if (s.activeLook == look.id) return
        if (now) applyLook(look) else _lookDue.value = look
    }

    private var scheduleJob: kotlinx.coroutines.Job? = null

    private fun followSchedule(showing: Boolean) {
        scheduleJob?.cancel()
        if (!showing) return
        // Coming home is a moment with nothing under the finger yet: what is due goes on at once.
        checkSchedule(now = true)
        scheduleJob = viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(30_000)
                checkSchedule(now = false)
            }
        }
    }

    /** The home screen is idle: whatever the schedule was waiting to put on goes on. */
    fun applyDueLook() {
        _lookDue.value?.let { applyLook(it) }
    }

    fun setLookRules(rules: List<com.gabriel.zenithui.data.LookRule>) = store.update { it.copy(lookRules = rules, lookOccasion = "") }

    // ---------------------------------------------------------------- the glass studio

    fun setGlassTuning(tuning: com.gabriel.zenithui.data.GlassTuning) = store.update { it.copy(glassTuning = tuning) }

    /** One of Zenith's widgets, or a folder, in a colour of its own, as ARGB, or as it was again with 0. */
    fun setItemColour(id: String, colour: Long) = store.setLayout(
        layout.value.map {
            when {
                it.id != id -> it
                it is WidgetCell -> it.copy(accent = colour)
                it is FolderCell -> it.copy(colour = colour)
                else -> it
            }
        }
    )

    /**
     * Works out the colours in the wallpaper, which are the "wallpaper" colour set a design can be
     * painted in: from Zenith's copy of it, or, without one, from the colours Android reads in it.
     * Never for one of Zenith's own designs: those are painted from a colour set, and a set taken
     * from them would only chase its own tail.
     */
    private fun readWallpaperPalette(levels: com.gabriel.zenithui.data.GlassLevels?) {
        if (settings.value.wallpaperStyle.isNotEmpty()) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val fromCopy = levels?.let { copy ->
                runCatching {
                    val image = copy.frost
                    val pixels = IntArray(image.width * image.height)
                    image.readPixels(pixels)
                    com.gabriel.zenithui.data.WallpaperPalette.fromPixels(pixels)
                }.getOrNull()
            }
            val picked = fromCopy ?: runCatching {
                val colours = android.app.WallpaperManager.getInstance(getApplication<Application>())
                    .getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM) ?: return@runCatching null
                com.gabriel.zenithui.data.WallpaperPalette.pick(
                    listOfNotNull(
                        colours.primaryColor.toArgb() to 0.6f,
                        colours.secondaryColor?.let { it.toArgb() to 0.25f },
                        colours.tertiaryColor?.let { it.toArgb() to 0.15f },
                    )
                )
            }.getOrNull() ?: return@launch
            fun long(argb: Int) = argb.toLong() and 0xFFFFFFFFL
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                val s = settings.value
                if (s.wallpaperStyle.isNotEmpty()) return@withContext
                if (s.wallAccent == long(picked.accent) && s.wallAccentAlt == long(picked.accentAlt) &&
                    s.wallBackdrop == long(picked.backdrop) && s.wallDark == picked.dark
                ) return@withContext
                store.update {
                    it.copy(wallAccent = long(picked.accent), wallAccentAlt = long(picked.accentAlt), wallBackdrop = long(picked.backdrop), wallDark = picked.dark)
                }
            }
        }
    }

    /**
     * Shares the Look [id] from the account, without what is personal in it. Answers with its
     * code, or why not. One shared already answers with the code it has; [again] takes that code
     * back and shares the Look as it is now under a new one.
     */
    suspend fun shareLook(id: String, again: Boolean = false): Pair<String?, String?> = seenThrough {
        val look = looks.value.firstOrNull { it.id == id } ?: return@seenThrough null to "That Look is not here any more."
        if (look.shared.isNotEmpty() && !again) return@seenThrough look.shared to null
        val signed = accounts.signed.value ?: return@seenThrough null to SIGN_IN_FIRST
        val sending = com.gabriel.zenithui.data.Looks.forSharing(look).toJson().toString()
        when (val reply = server.shareLook(signed.token, sending)) {
            is Reply.Ok -> {
                // The new code is out before the old one is taken back: a share never ends with none.
                if (look.shared.isNotEmpty()) server.deleteLook(signed.token, look.shared)
                store.setLooks(store.looks.value.map { if (it.id == id) it.copy(shared = reply.value, sharedAt = System.currentTimeMillis()) else it })
                reply.value to null
            }
            else -> null to lost(reply)
        }
    }

    /** Takes back the code the Look [id] was shared under: it opens nothing any more. Answers with why not, or null. */
    suspend fun stopSharingLook(id: String): String? = seenThrough {
        val look = looks.value.firstOrNull { it.id == id } ?: return@seenThrough null
        if (look.shared.isEmpty()) return@seenThrough null
        val signed = accounts.signed.value ?: return@seenThrough SIGN_IN_FIRST
        val reply = server.deleteLook(signed.token, look.shared)
        // Gone from the server already is as good as taken back.
        if (reply is Reply.Ok || (reply is Reply.Refused && reply.error == "no_look")) {
            store.setLooks(store.looks.value.map { if (it.id == id) it.copy(shared = "", sharedAt = 0L) else it })
            null
        } else {
            lost(reply)
        }
    }

    /** Opens a Look somebody shared, by its code, and puts it on. Needs no account. Answers with why not, or null. */
    suspend fun openLookCode(code: String): String? = seenThrough {
        val cleaned = code.uppercase().filter { it.isLetterOrDigit() }.removePrefix("LOOK")
        if (cleaned.length != 6) return@seenThrough "A Look's code is LOOK- and six letters and numbers."
        when (val reply = sharedLook(cleaned)) {
            is Reply.Ok -> {
                val look = strangersLook(reply.value) ?: return@seenThrough "That code is for something that is not a Look."
                applyLook(look, fromElsewhere = true)
                null
            }
            else -> reply.problem()
        }
    }

    /** The Looks the server's keeper chose to show, or none when there is no server or no answer. */
    suspend fun featuredLooks(): List<com.gabriel.zenithui.data.server.SharedLook> =
        (server.featuredLooks() as? Reply.Ok)?.value.orEmpty()

    /**
     * Zenith Connect's Featured shelf: each Look the server's keeper features, with the Look it
     * is, read as a stranger's (see [strangersLook]). Null when the server could not be reached, or
     * this build has none; none when it answered no and nothing is kept on the phone.
     */
    suspend fun featuredShelf(): List<Pair<com.gabriel.zenithui.data.server.SharedLook, com.gabriel.zenithui.data.Look>>? {
        if (!server.isSetUp) return null
        return when (val reply = featured.load()) {
            is Reply.Ok -> reply.value.mapNotNull { one ->
                val look = one.look?.let(::strangersLook) ?: return@mapNotNull null
                com.gabriel.zenithui.data.server.SharedLook(one.code, one.name) to look
            }
            is Reply.Refused -> emptyList()
            is Reply.Unreachable -> null
        }
    }

    /** A shared Look's JSON by its code: from the Featured shelf on this phone when it is on it, else from the server. */
    private suspend fun sharedLook(code: String): Reply<String> = featured.look(code)?.let { Reply.Ok(it) } ?: server.openLook(code)

    /**
     * A Look somebody shared, by its code, without putting it on: Zenith Connect shows it first.
     * Needs no account. Answers with the Look, or with why not.
     */
    suspend fun lookByCode(code: String): Pair<com.gabriel.zenithui.data.Look?, String?> {
        val cleaned = code.uppercase().filter { it.isLetterOrDigit() }.removePrefix("LOOK")
        if (cleaned.length != 6) return null to "A Look's code is LOOK- and six letters and numbers."
        return when (val reply = sharedLook(cleaned)) {
            is Reply.Ok -> {
                val look = strangersLook(reply.value)
                if (look == null) null to "That code is for something that is not a Look." else look to null
            }
            else -> null to reply.problem()
        }
    }

    /**
     * A Look somebody shared, as the server handed it over: read as a stranger's word
     * (Looks.fromElsewhere), and fitted to the apps on this phone. Null when it is not a Look.
     */
    private fun strangersLook(text: String): com.gabriel.zenithui.data.Look? {
        val look = runCatching { com.gabriel.zenithui.data.Look.fromJson(org.json.JSONObject(text)) }.getOrNull() ?: return null
        // Apps not read yet is not knowing what this phone has, rather than it having none.
        val installed = repository.apps.value.mapTo(HashSet()) { it.key }.takeIf { it.isNotEmpty() }
        return runCatching { com.gabriel.zenithui.data.Looks.fromElsewhere(look, installed) }.getOrNull()
    }

    // ---------------------------------------------------------------- Zenith Connect

    /**
     * What Zenith Connect put on last, and the home screen as it was just before: kept while it can
     * be taken off again, so Undo puts back exactly what was there, other apps' widgets and all
     * (they are held while it is, see [heldWidgetIds]). In memory only: once Zenith starts again it
     * is gone, as an undo is.
     */
    private class ConnectBefore(val name: String, val look: com.gabriel.zenithui.data.Look, val activeLook: String)

    private var connectBefore: ConnectBefore? = null
    private val _connectWorn = MutableStateFlow<String?>(null)

    /** The name of what Connect put on last, while Undo can still take it off; null with nothing to take off. */
    val connectWorn: StateFlow<String?> = _connectWorn.asStateFlow()

    /**
     * Puts on what Connect worked out (ConnectApply.wear): [settings] and [layout] as a Look keeps
     * them, called [name]. [lookId] is the saved Look it is, for one of yours with all of it taken,
     * and empty otherwise; [fromElsewhere] when it brings somebody else's pages, which are fitted to
     * this phone as they go on. What was there before can be put back with [takeOffConnect].
     */
    fun wearFromConnect(name: String, settings: String, layout: String, lookId: String, fromElsewhere: Boolean) {
        val now = System.currentTimeMillis()
        val current = this.settings.value
        connectBefore = ConnectBefore(
            name,
            com.gabriel.zenithui.data.Looks.capture(current, this.layout.value, name, CONNECT_BEFORE, now),
            current.activeLook,
        )
        applyLook(com.gabriel.zenithui.data.Look(lookId, name, settings, layout, now), fromElsewhere)
        _connectWorn.value = name
    }

    /** Takes off what Connect put on last: the home screen goes back to exactly what it was. False with nothing to take off. */
    fun takeOffConnect(): Boolean {
        val before = connectBefore ?: return false
        connectBefore = null
        _connectWorn.value = null
        applyLook(before.look)
        store.update { it.copy(activeLook = before.activeLook) }
        return true
    }

    private companion object {
        const val ACCOUNT_LOOK_EVERY_MS = 10 * 60 * 1000L
        const val ACCOUNT_LOOK_AGAIN_MS = 60 * 1000L
        const val SIGN_IN_FIRST = "Sign in to your Zenith account first."

        /** The id the home screen is kept under while Zenith Connect can put it back. */
        const val CONNECT_BEFORE = "connect-before"

        /** As many photos as the frame holds, and the longest side each is kept at. */
        const val FRAME_MOST = 12
        const val FRAME_SIDE = 1440

        /** How long "Optimizing Zenith" waits for setup's screen to draw the glass and the blur. */
        const val GRAPHICS_WAIT_MS = 2_000L
    }

    override fun onCleared() {
        forgetUndo()
        wallpaperSource.stopWatching()
        director.stop()
        repository.stopObserving()
        super.onCleared()
    }

    fun refreshWallpaper() = viewModelScope.launch { wallpaperSource.refresh() }

    /**
     * Makes one of Zenith's designs the wallpaper, painted in the colour set [colours] (its id) and
     * from now on changing between light and dark with Zenith; on the lock screen too if [lockToo].
     * The set is always written, so the wallpaper never depends on paletteId, which nothing sets
     * any more.
     */
    fun setWallpaper(style: WallStyle, colours: String, lockToo: Boolean) {
        noteBeforeLive(style, settings.value)
        store.update {
            it.copy(
                wallpaperStyle = style.name,
                wallpaperPalette = colours,
                wallpaperLock = lockToo,
            )
        }
        director.request()
    }

    /** A photo is the wallpaper now: no design of Zenith's is in use, and nothing follows light and dark. */
    fun photoWallpaperSet() = store.update { it.copy(wallpaperStyle = "") }

    /** Whether the home screen is on show, which is when a new wallpaper can be faded in. */
    fun homeShowing(showing: Boolean) {
        director.homeShowing = showing
        if (showing) {
            _visits.value += 1
            refreshWeather()
        }
        followSchedule(showing)
    }

    // ---------------------------------------------------------------- widgets' own things

    private val _visits = MutableStateFlow(0)

    /** How many times the home screen has been come back to: the photo frame moves on with it. */
    val visits: StateFlow<Int> = _visits.asStateFlow()

    private val weather = com.gabriel.zenithui.data.WeatherRepository(application)

    /** The Weather widget's forecast, for the place chosen, once there is one. */
    val forecast = weather.forecast

    /** Fetches the forecast if a place has been chosen and the last one is old. Sends nothing otherwise. */
    fun refreshWeather(force: Boolean = false) {
        val s = settings.value
        if (s.weatherPlace.isBlank()) return
        viewModelScope.launch { weather.refresh(s.weatherPlace, s.weatherLat, s.weatherLon, s.weatherUnits, force) }
    }

    suspend fun searchPlaces(query: String): List<com.gabriel.zenithui.data.Place> = weather.search(query)

    /** The Weather widget's place, and its units; a place of null stops the widget asking for any. */
    fun setWeather(place: com.gabriel.zenithui.data.Place?, units: String) {
        store.update {
            it.copy(
                weatherPlace = place?.name.orEmpty(),
                weatherLat = place?.lat ?: 0.0,
                weatherLon = place?.lon ?: 0.0,
                weatherUnits = units,
            )
        }
        refreshWeather(force = true)
    }

    /** Where the Photo frame's pictures are kept. */
    val frameDir = java.io.File(application.filesDir, "frame").apply { mkdirs() }

    /**
     * Keeps the photos at [uris] for the Photo frame, each no bigger than a screen, in place of
     * those it had. False when none of them could be read.
     */
    suspend fun keepFramePhotos(uris: List<android.net.Uri>): Boolean {
        val kept = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            uris.take(FRAME_MOST).mapIndexedNotNull { index, uri ->
                runCatching {
                    val source = android.graphics.ImageDecoder.createSource(getApplication<Application>().contentResolver, uri)
                    val picture = android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                        val longest = maxOf(info.size.width, info.size.height)
                        if (longest > FRAME_SIDE) decoder.setTargetSampleSize(longest / FRAME_SIDE)
                    }
                    val name = "frame-${System.currentTimeMillis()}-$index.jpg"
                    java.io.File(frameDir, name).outputStream().use { picture.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) }
                    name
                }.getOrNull()
            }
        }
        if (kept.isEmpty()) return false
        val before = settings.value.framePhotos
        store.update { it.copy(framePhotos = kept) }
        before.filterNot { it in kept }.forEach { old ->
            runCatching { com.gabriel.zenithui.data.FramePhotos.fileIn(frameDir, old)?.delete() }
        }
        return true
    }

    // ---------------------------------------------------------------- widgets you make

    /** Where the photos on the widgets you made are kept. */
    val madeDir = java.io.File(application.filesDir, "made").apply { mkdirs() }

    /** Keeps [design] under Your widgets, new or changed; every copy of it on the home screen shows it as it is now. */
    fun keepMadeWidget(design: MadeWidget) = store.update { it.copy(madeWidgets = MadeWidgets.saved(it.madeWidgets, design)) }

    /**
     * Keeps [design] and puts it on the first page with room for it, at its own size; that page, or
     * null when no page has room.
     */
    fun addMadeWidget(design: MadeWidget): Int? {
        keepMadeWidget(design)
        return change("${design.name.ifBlank { MadeWidgets.spec(design.type).title }} added") {
            addWidgetNow(design.type, design.spanX, design.rows * ROW_UNITS)
        }
    }

    /**
     * Deletes the widget you made with the id [id], and every copy of it on the home screen and in
     * stacks. Undo can bring none of them back, as there is nothing left to draw them from.
     */
    fun deleteMadeWidget(id: String) {
        val type = MadeWidgets.typeOf(id)
        fun holds(item: HomeItem): Boolean = when (item) {
            is WidgetCell -> item.type == type
            is StackCell -> item.members.any { !it.hosted && it.type == type }
            else -> false
        }
        val before = layout.value
        val after = MadeWidgets.withoutDesign(before, id)
        // The page goes first, so no copy is ever drawn without its design.
        if (after != before) store.setLayout(after)
        if (undoHolds().any(::holds)) forgetUndo()
        store.update { s -> s.copy(madeWidgets = s.madeWidgets.filterNot { it.id == id }) }
        tidyMadePhotos()
    }

    /**
     * Keeps the photo at [uri] for a widget you made, no bigger than a screen: its name, or null when
     * it could not be read. One that can be seen through stays so.
     */
    suspend fun keepMadePhoto(uri: android.net.Uri): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val source = android.graphics.ImageDecoder.createSource(getApplication<Application>().contentResolver, uri)
            val picture = android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > FRAME_SIDE) decoder.setTargetSampleSize(longest / FRAME_SIDE)
            }
            val clear = picture.hasAlpha()
            val name = "made-${System.currentTimeMillis()}.${if (clear) "png" else "jpg"}"
            java.io.File(madeDir, name).outputStream().use {
                if (clear) picture.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                else picture.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it)
            }
            picture.recycle()
            name
        }.getOrNull()
    }

    /** Lets go of every photo that no widget you made shows any more. */
    fun tidyMadePhotos() {
        val shown = MadeWidgets.photos(settings.value.madeWidgets)
        madeDir.listFiles()?.filter { it.name !in shown }?.forEach { runCatching { it.delete() } }
    }

    /** What the Countdown counts down to; a [day] of 0 clears it. */
    fun setCountdown(title: String, day: Long) = store.update {
        it.copy(countdownTitle = title.trim(), countdownDay = day, countdownFrom = java.time.LocalDate.now().toEpochDay())
    }

    fun refreshApps() = viewModelScope.launch {
        repository.refresh()
        repository.refreshWork()
    }

    /**
     * Puts the layout back in line: anything overlapping, off the grid or between rows is moved
     * to the nearest place it fits. Returns how many items had to move.
     */
    fun tidyUp(): Int {
        val current = settings.value
        val before = layout.value
        val after = LayoutBuilder.settle(before, current.columns, current.rows, free = current.freeform && plus.value.active)
        val was = before.associateBy { it.id }
        val moved = after.count { was[it.id] != it }
        if (moved > 0) store.setLayout(after)
        return moved
    }

    // ---------------------------------------------------------------- onboarding

    /** The real work behind the setup screen: read the device, then compose a home screen. */
    suspend fun buildHome(
        name: String,
        appearance: String,
        widgets: List<String>,
        density: GridDensity,
        columns: Int,
        rows: Int,
        /** The theme setup's Theme step chose: it becomes your theme, the one Zenith starts in. */
        theme: String = com.gabriel.zenithui.data.Themes.DEFAULT,
    ) {
        val installed = repository.refresh()
        val dock = repository.suggestedDock(LayoutBuilder.setupDockSize(columns))
        val items = LayoutBuilder.build(repository, installed, widgets, columns, rows, dock)
        store.update {
            // A home screen built in setup is on the new look from the first, and is never asked
            // about it: the iPhone's icon shape, colour widgets and the glass dock, shown. Its grid
            // is the one picked in setup, which starts on the iPhone's.
            NewLook.apply(it).copy(
                userName = name.trim(),
                appearance = appearance,
                theme = com.gabriel.zenithui.data.Themes.byId(theme).id,
                gridDensity = density.id,
                columns = columns,
                rows = rows,
                dock = dock,
                // Still written, for Looks and backups, though setup no longer offers Search and the
                // home screen draws no bar for it: Search is its pill, always there.
                searchBar = Widgets.Search.type in widgets,
                // Built just now, so already under today's rules. Without this a rerun of setup
                // left the version behind, and the next launch upgraded the new layout as if it
                // were an old one — every widget four times too tall, every app below the page.
                layoutVersion = LayoutTidy.VERSION,
            )
        }
        store.setLayout(items)
        // Saved here rather than through updateSettings, so the icons are told their shape here
        // too. Setup has drawn them in it already (previewNewLook), and then this changes nothing.
        settings.value.let { saved -> icons.configure(saved.iconPack, saved.iconShape) }
        wallpaperSource.refresh()
    }

    private val _optimizing = MutableStateFlow<Optimizing?>(null)

    /** How far setup's "Optimizing Zenith" has got ([optimize]), or null before it has started. */
    val optimizing: StateFlow<Optimizing?> = _optimizing.asStateFlow()

    private var optimizeJob: kotlinx.coroutines.Job? = null

    /** Set by setup's screen once it has drawn the glass and the blur ([graphicsWarmed]). */
    private val graphicsWarm = kotlinx.coroutines.CompletableDeferred<Unit>()

    /** Setup's screen has drawn the glass and the blur once: see GraphicsWarmUp. */
    fun graphicsWarmed() {
        graphicsWarm.complete(Unit)
    }

    /**
     * Starts setup's "Optimizing Zenith" ([optimize]) in the view model's own time, so it carries on
     * if setup moves on before it is done. Asked again while it runs, it does nothing.
     */
    fun startOptimizing() {
        if (optimizeJob?.isActive == true) return
        optimizeJob = viewModelScope.launch { optimize() }
    }

    /**
     * What the first home screen, the first swipe into the drawer and the first sheet would
     * otherwise work out as they appear, done now, each job saying how far it has got
     * ([optimizing]; the jobs are [OptimizeJob]'s). Run again, it finds
     * most of it done and is quick.
     */
    private suspend fun optimize() {
        fun report(job: OptimizeJob, done: Int, total: Int) = _optimizing.update { it?.with(job, done, total) }
        _optimizing.value = Optimizing.start(
            apps = apps.value.size + repository.workApps.value.size,
            startedAtMs = SystemClock.elapsedRealtime(),
        )
        // Every app and its name, A to Z, as the drawer lists them.
        var keys = (apps.value + repository.workApps.value).map { it.key }
        optimizeStep(OptimizeJob.APPS) {
            val installed = repository.refresh()
            repository.refreshWork()
            keys = (installed + repository.workApps.value).map { it.key }
        }
        report(OptimizeJob.ICONS, 0, keys.size)
        report(OptimizeJob.DRAWER, 0, keys.size)

        // Every icon at the drawer's size, kept in memory: the drawer never draws one as it moves.
        // Until the drawer has been laid out its size is worked out from the grid setup chose.
        optimizeStep(OptimizeJob.ICONS) {
            if (!drawerMeasured) drawerIconPx.value = guessDrawerIconPx()
            val glyphs = com.gabriel.zenithui.data.IconStyles.of(settings.value.iconStyle) != com.gabriel.zenithui.data.IconStyles.ORIGINAL
            icons.warm(purpose = "drawer", keys = keys, sizePx = drawerIconPx.value, glyphs = glyphs) { done, total ->
                report(OptimizeJob.ICONS, done, total)
            }
        }
        // From here the drawer keeps them, drawing again only what changes.
        drawerIconsWanted.value = true

        // Each icon's colour, so the drawer's By colour has nothing to work out the first time.
        optimizeStep(OptimizeJob.DRAWER) {
            icons.colours(keys) { done, total -> report(OptimizeJob.DRAWER, done, total) }
        }

        // The wallpaper's softened copies, which the glass bends and the frost shows.
        optimizeStep(OptimizeJob.GLASS) { wallpaperSource.refresh() }

        // The glass's shader and the blur, drawn once by setup's screen; a phone that has not drawn
        // them in a moment is not waited for, since the first pane will draw them anyway.
        optimizeStep(OptimizeJob.GRAPHICS) {
            kotlinx.coroutines.withTimeoutOrNull(GRAPHICS_WAIT_MS) { graphicsWarm.await() }
        }

        // What setup chose, on disk rather than on its way there.
        optimizeStep(OptimizeJob.SAVE) { store.save() }
    }

    /**
     * One of [optimize]'s jobs, counted as done when it ends, however it ends. One that fails is not
     * worth stopping setup over: what it would have done gets done the first time it is needed, as
     * it always was before there was a step for it.
     */
    private suspend fun optimizeStep(job: OptimizeJob, work: suspend () -> Unit) {
        try {
            work()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failed: Exception) {
            android.util.Log.w("ZenithOptimize", "$job did not finish", failed)
        }
        _optimizing.update { at -> at?.let { it.with(job, it.of(job).total, it.of(job).total) } }
    }

    /**
     * Setup shows the home screen it is about to build, which is on the new look, so its icons are
     * drawn in the new look's shape from the first, rather than changing shape as the home screen
     * is put together. Nothing is saved: building the home screen saves the look.
     */
    fun previewNewLook() {
        val look = NewLook.apply(settings.value)
        viewModelScope.launch { icons.configure(look.iconPack, look.iconShape) }
    }

    /** Set when setup has just finished, so the home screen's first appearance gets its entrance. */
    private var homeEntrancePending = false

    fun consumeHomeEntrance(): Boolean = homeEntrancePending.also { homeEntrancePending = false }

    /**
     * Set when setup grew its preview into the home screen: for that first moment the page has
     * to be laid out exactly like the preview, so anything extra waits until the hand-off is over.
     */
    private var setupHandoffPending = false

    fun consumeSetupHandoff(): Boolean = setupHandoffPending.also { setupHandoffPending = false }

    /**
     * Setup is done. [entrance] plays the home screen's own arrival; setup passes false when it
     * has already grown its preview into the home screen, so the two do not play on top of each other.
     */
    fun markOnboarded(entrance: Boolean = true) {
        homeEntrancePending = entrance
        setupHandoffPending = !entrance
        drawerIconsWanted.value = true
        store.update { it.copy(onboarded = true) }
    }

    fun resetEverything() {
        // Nothing taken off can come back onto a home screen that is starting again.
        letGo?.cancel()
        letGo = null
        history = EditHistory()
        lingering = null
        _undoable.value = null
        store.reset()
        // Every other app's widget goes with the layout it was on.
        runCatching { widgetHost.deleteHost() }
        viewModelScope.launch { icons.configure("", "squircle") }
    }

    /**
     * Gives back the number of every other app's widget that nothing on the page holds any more —
     * left by a restored backup, or by an add that never finished — so Android stops keeping it up
     * to date. Never while a widget is on its way in.
     */
    private fun tidyWidgetIds() {
        if (pending != null) return
        val held = heldWidgetIds(includeLooks = true)
        runCatching { widgetHost.appWidgetIds }.getOrNull()?.forEach { id ->
            if (id !in held) runCatching { widgetHost.deleteAppWidgetId(id) }
        }
    }

    /**
     * The numbers of other apps' widgets on the page and, with [includeLooks], in the Looks saved
     * on this phone: a widget a Look holds must still be there when that Look is put on again.
     */
    private fun heldWidgetIds(includeLooks: Boolean): Set<Int> {
        fun of(items: List<HomeItem>) = items.flatMap { item ->
            when (item) {
                is HostedWidgetCell -> listOf(item.appWidgetId)
                is StackCell -> item.members.filter { it.hosted }.map { it.appWidgetId }
                else -> emptyList()
            }
        }
        // Read from the store, which is there from the first line: this runs while init does.
        // And the home screen as it was before Zenith Connect put something on, while Undo can bring it back.
        val inLooks = if (!includeLooks) emptyList() else (store.looks.value + listOfNotNull(connectBefore?.look)).flatMap { look ->
            of(com.gabriel.zenithui.data.Looks.apply(ZenithSettings(), look).second)
        }
        // What Undo can still put back holds its widgets too.
        return (of(layout.value + undoHolds()) + inLooks).toSet()
    }

    // ---------------------------------------------------------------- ways of coming home you make

    /** Keeps [design] under your own in Coming home, new or changed, without putting it in use. */
    fun keepMadeArrival(design: com.gabriel.zenithui.data.MadeArrival) =
        store.update { it.copy(madeArrivals = com.gabriel.zenithui.data.MadeArrivals.saved(it.madeArrivals, design)) }

    /** Keeps [design] and makes it what Coming home is. */
    fun useMadeArrival(design: com.gabriel.zenithui.data.MadeArrival) = store.update { com.gabriel.zenithui.data.MadeArrivals.used(it, design) }

    /** Deletes the one of yours with the id [id]; coming home on it, Zenith comes home on Liquid again. */
    fun deleteMadeArrival(id: String) = store.update { com.gabriel.zenithui.data.MadeArrivals.deleted(it, id) }

    // ---------------------------------------------------------------- settings

    fun updateSettings(transform: (ZenithSettings) -> ZenithSettings) {
        val before = settings.value
        store.update(transform)
        val after = settings.value
        if (after.iconPack != before.iconPack || after.iconShape != before.iconShape) {
            viewModelScope.launch { icons.configure(after.iconPack, after.iconShape) }
        }
        val gridChanged = after.columns != before.columns || after.rows != before.rows
        // Leaving free placement puts everything back on the grid in one go, instead of leaving
        // half-cell offsets and odd sizes behind for the next drag to trip over.
        val leftFreePlacement = before.freeform && !after.freeform
        if (gridChanged || leftFreePlacement) {
            val settled = LayoutBuilder.settle(layout.value, after.columns, after.rows, free = after.freeform && plus.value.active)
            if (settled != layout.value) store.setLayout(settled)
        }
    }

    /**
     * Re-derives the grid for the screen we are actually on. Called whenever the window changes
     * size — a fold opening, a rotation, a tablet — so cells keep the size the user asked for
     * instead of stretching to fill whatever glass they are on.
     */
    fun resolveGrid(widthDp: Float, heightDp: Float) {
        screenDp = widthDp to heightDp
        val current = settings.value
        val (columns, rows) = GridDensity.resolve(current.gridDensity, current.gridColumns, current.gridRows, widthDp, heightDp)
        if (columns == current.columns && rows == current.rows) return
        // Settled into the new grid, and turning back puts everything left alone where it was: a
        // tablet turned, or a folding phone opened, is not reshuffled each time (see GridTurns).
        val context = getApplication<Application>()
        val (items, turn) = GridTurns.turn(
            last = GridTurns.last(context),
            current = layout.value,
            fromColumns = current.columns,
            fromRows = current.rows,
            columns = columns,
            rows = rows,
            free = current.freeform && plus.value.active,
        )
        store.restore(current.copy(columns = columns, rows = rows), items)
        GridTurns.keep(context, turn)
    }

    fun setNote(text: String) = store.update { it.copy(note = text) }

    // ---------------------------------------------------------------- launching

    /**
     * Opens an app, or runs a shortcut when [key] is one. [sourceBounds] and [options] let its
     * window grow out of the icon that was touched. False when it could not be opened.
     */
    fun open(key: String, sourceBounds: android.graphics.Rect? = null, options: android.os.Bundle? = null): Boolean {
        if (ShortcutKeys.isShortcut(key)) return repository.startShortcut(key, sourceBounds, options)
        if (com.gabriel.zenithui.data.WorkKeys.isWork(key)) return repository.launchWork(key, sourceBounds, options)
        if (!repository.launch(key, sourceBounds, options)) {
            refreshApps()
            return false
        }
        noteLaunch(key)
        return true
    }

    /**
     * A built-in app opened inside Zenith (see [com.gabriel.zenithui.data.BuiltInApps]): the home
     * screen shows it itself, and it is counted for Suggestions and Most used as any app is.
     */
    fun openedBuiltIn(key: String) = noteLaunch(key)

    private fun noteLaunch(key: String) {
        // Remembered for the library's Suggestions, kept short: only the latest dozen matter. And
        // counted, for the drawer's Most used.
        store.update {
            it.copy(
                recentLaunches = (listOf(key) + (it.recentLaunches - key)).take(12),
                launchCounts = com.gabriel.zenithui.data.DrawerSort.counted(it.launchCounts, key),
            )
        }
    }

    /**
     * Zenith's own apps go onto the home screen once, as a newly installed app would: on the first
     * page with room, the first time a Zenith that is already set up has them. Taken off, they stay
     * in the drawer. A Zenith still being set up gets them the next time it starts, so nothing is
     * added under setup's own hand-off into the home screen.
     */
    private fun placeBuiltIns() {
        if (!settings.value.onboarded) return
        val prefs = getApplication<Application>().getSharedPreferences(BUILT_IN_PREFS, android.content.Context.MODE_PRIVATE)
        val placed = prefs.getStringSet(BUILT_IN_PLACED, emptySet()).orEmpty()
        val onHome = buildSet {
            layout.value.forEach { item ->
                when (item) {
                    is AppCell -> add(item.key)
                    is com.gabriel.zenithui.data.FolderCell -> addAll(item.keys)
                    else -> Unit
                }
            }
            addAll(settings.value.dock)
        }
        val due = com.gabriel.zenithui.data.BuiltInApps.all.map { it.key }
            .filter { com.gabriel.zenithui.data.BuiltInApps.needsPlacing(it, placed, it in onHome) }
        if (due.isEmpty()) return
        // Once, whether or not a page had room: with none, it is in the drawer.
        due.forEach { addAppToFirstFreeSlot(it) }
        prefs.edit().putStringSet(BUILT_IN_PLACED, placed + due).apply()
    }

    // ---------------------------------------------------------------- one app's own name and icon

    /** Changes what is shown for one app: its name, its picture, whether its name shows. */
    fun editApp(key: String, transform: (AppEdit) -> AppEdit) {
        val before = settings.value.appEdits[key] ?: AppEdit()
        val after = transform(before)
        store.update { it.copy(appEdits = AppEdits.with(it.appEdits, key, after)) }
        // A photo nobody uses any more is not kept; a saved Look that still shows it is somebody.
        if (before.icon != after.icon && before.icon !in photosInUse()) icons.forgetPhoto(before.icon)
    }

    /** Every photo chosen as an icon that the home screen, or a Look saved on this phone, shows. */
    private fun photosInUse(): Set<String> =
        (listOf(settings.value.appEdits) + (store.looks.value + listOfNotNull(connectBefore?.look)).map { com.gabriel.zenithui.data.Looks.apply(ZenithSettings(), it).first.appEdits })
            .flatMap { AppEdits.icons(it).values }
            .filter { IconSource.parse(it) is IconSource.Photo }
            .toSet()

    /** Takes the photo at [uri] as [key]'s icon. False when it could not be read. */
    suspend fun choosePhotoIcon(key: String, uri: android.net.Uri): Boolean {
        val kept = icons.keepPhoto(uri) ?: return false
        editApp(key) { it.copy(icon = IconSource.photo(kept)) }
        return true
    }

    /** An app's own name, as it came, whatever you have called it. */
    fun originalLabel(key: String): String = repository.byKey(key)?.label ?: key.substringBefore('/').substringAfterLast('.')

    // ---------------------------------------------------------------- other apps' widgets

    /** What Android has to be asked, by the activity, while a widget is being added. */
    sealed interface WidgetAsk {
        /** Its permission to put this widget on the home screen. */
        data class Bind(val id: Int, val info: android.appwidget.AppWidgetProviderInfo) : WidgetAsk
        /** The widget's own set-up screen. */
        data class Configure(val id: Int) : WidgetAsk
    }

    private val _widgetAsks = kotlinx.coroutines.channels.Channel<WidgetAsk>(kotlinx.coroutines.channels.Channel.BUFFERED)
    val widgetAsks = _widgetAsks.receiveAsFlow()

    private val _widgetPlaced = kotlinx.coroutines.channels.Channel<Int>(kotlinx.coroutines.channels.Channel.CONFLATED)

    /** The page a widget has just gone onto, for the home screen to turn to. */
    val widgetPlaced = _widgetPlaced.receiveAsFlow()

    /** One widget on its way in: its number, what it is, its size, and where it is going. */
    private data class PendingWidget(
        val id: Int,
        val info: android.appwidget.AppWidgetProviderInfo,
        val spanX: Int,
        val spanY: Int,
        /** A widget or stack it is to be stacked on, rather than a spot of its own. */
        val stackOnto: String? = null,
        /** A widget whose place it takes, after a restore on another phone. */
        val replacing: String? = null,
    )

    private var pending: PendingWidget? = null

    /** One cell's width and one whole row's height on the page, in dp, as the grid was last drawn. */
    private var cellDp = 80f
    private var rowDp = 100f

    /** And its icons' size, in dp: a widget is drawn from the icons in its first cell to those in its last. */
    private var iconDp = com.gabriel.zenithui.data.HomeGeometry.iconSizeDp(cellDp, rowDp, showLabels = true)

    fun noteCellSize(cellWidthDp: Float, rowHeightDp: Float, iconSizeDp: Float) {
        if (cellWidthDp > 0f) cellDp = cellWidthDp
        if (rowHeightDp > 0f) rowDp = rowHeightDp
        if (iconSizeDp > 0f) iconDp = iconSizeDp
    }

    /**
     * Starts putting another app's widget on the home screen: on a spot of its own, onto a widget
     * or stack ([stackOnto]), or in place of one that did not come through a restore ([replacing]).
     * Android may want to be asked first, and the widget may have a set-up screen; each of those
     * comes to the activity through [widgetAsks], and its answer back through [widgetBound] and
     * [widgetConfigured].
     */
    fun addHostedWidget(info: android.appwidget.AppWidgetProviderInfo, stackOnto: String? = null, replacing: String? = null) {
        cancelPendingWidget()
        val s = settings.value
        val target = layout.value.firstOrNull { it.id == (stackOnto ?: replacing) }
        val (spanX, spanY) = if (target != null) {
            target.spanX to target.spanY
        } else {
            val targetX = if (android.os.Build.VERSION.SDK_INT >= 31) info.targetCellWidth else 0
            val targetY = if (android.os.Build.VERSION.SDK_INT >= 31) info.targetCellHeight else 0
            com.gabriel.zenithui.data.HostedSizes.spanFor(info.minWidth, info.minHeight, targetX, targetY, cellDp, rowDp, iconDp, s.columns, s.rows)
        }
        val id = runCatching { widgetHost.allocateAppWidgetId() }.getOrNull() ?: return
        pending = PendingWidget(id, info, spanX, spanY, stackOnto, replacing)
        val bound = runCatching { widgetManager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null) }.getOrDefault(false)
        if (bound) afterBind() else _widgetAsks.trySend(WidgetAsk.Bind(id, info))
    }

    /** Android's answer to whether the widget may be put on the home screen. */
    fun widgetBound(ok: Boolean) {
        if (ok) afterBind() else cancelPendingWidget()
    }

    /** The widget's set-up screen is done: [ok] when it was finished rather than backed out of. */
    fun widgetConfigured(ok: Boolean) {
        if (ok) placePendingWidget() else cancelPendingWidget()
    }

    private fun afterBind() {
        val waiting = pending ?: return
        // From Android 12 a widget can say its set-up is only a choice, to be made later.
        val optional = android.os.Build.VERSION.SDK_INT >= 31 &&
            waiting.info.widgetFeatures and android.appwidget.AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0
        if (waiting.info.configure != null && !optional) _widgetAsks.trySend(WidgetAsk.Configure(waiting.id)) else placePendingWidget()
    }

    private fun placePendingWidget() {
        val waiting = pending ?: return
        pending = null
        val provider = waiting.info.provider.flattenToString()
        val member = StackMember(LayoutBuilder.newId(), appWidgetId = waiting.id, provider = provider)
        val items = layout.value
        val onto = waiting.stackOnto?.let { id -> items.firstOrNull { it.id == id } }
        val replaced = waiting.replacing?.let { id -> items.firstOrNull { it.id == id } }
        when {
            onto != null -> {
                val stacked = StackRules.stack(onto, member, LayoutBuilder.newId())
                if (stacked == null) {
                    runCatching { widgetHost.deleteAppWidgetId(waiting.id) }
                    return
                }
                store.mutateLayout { all -> all.map { if (it.id == onto.id) stacked else it } }
                _widgetPlaced.trySend(onto.page)
            }
            replaced is HostedWidgetCell -> {
                store.mutateLayout { all -> all.map { if (it.id == replaced.id) replaced.copy(appWidgetId = waiting.id, provider = provider) else it } }
                _widgetPlaced.trySend(replaced.page)
            }
            replaced is StackCell -> {
                // A stack keeps its place; the one member that did not come through is put back.
                val lost = replaced.members.indexOfFirst { it.hosted && it.provider == provider && widgetManager.getAppWidgetInfo(it.appWidgetId) == null }
                val members = replaced.members.mapIndexed { i, m -> if (i == lost) m.copy(appWidgetId = waiting.id) else m }
                store.mutateLayout { all -> all.map { if (it.id == replaced.id) replaced.copy(members = members) else it } }
                _widgetPlaced.trySend(replaced.page)
            }
            else -> {
                val slot = firstFreeSlot(waiting.spanX, waiting.spanY, rowStep())
                if (slot == null) {
                    runCatching { widgetHost.deleteAppWidgetId(waiting.id) }
                    return
                }
                store.mutateLayout { all ->
                    all + HostedWidgetCell(member.id, slot.first, slot.second, slot.third, waiting.spanX, waiting.spanY, waiting.id, provider)
                }
                _widgetPlaced.trySend(slot.first)
            }
        }
    }

    private fun cancelPendingWidget() {
        val waiting = pending ?: return
        pending = null
        runCatching { widgetHost.deleteAppWidgetId(waiting.id) }
    }

    /** Puts one of Zenith's own widgets onto the widget or stack [ontoId]. False when it cannot take more. */
    fun stackWidget(type: String, ontoId: String): Boolean {
        val onto = layout.value.firstOrNull { it.id == ontoId } ?: return false
        val stacked = StackRules.stack(onto, StackMember(LayoutBuilder.newId(), type = type), LayoutBuilder.newId()) ?: return false
        store.mutateLayout { all -> all.map { if (it.id == ontoId) stacked else it } }
        return true
    }

    /**
     * Takes the member at [index] out of stack [stackId] onto a spot of its own on the same page,
     * the nearest there is. False when the page has no room for it.
     */
    fun unstack(stackId: String, index: Int): Boolean {
        val stack = layout.value.firstOrNull { it.id == stackId } as? StackCell ?: return false
        val member = stack.members.getOrNull(index) ?: return false
        val rest = StackRules.without(stack, index) ?: return false
        val s = settings.value
        val grid = PageGrid(s.columns, s.rows * ROW_UNITS)
        (layout.value.filter { it.page == stack.page && it.id != stackId } + rest).forEach { grid.occupyItem(it) }
        val slot = grid.findSlot(stack.spanX, stack.spanY, rowStep()) ?: return false
        val alone = StackRules.alone(stack, member).moved(stack.page, slot.first, slot.second)
        store.mutateLayout { all -> all.map { if (it.id == stackId) rest else it } + alone }
        return true
    }

    /** Turns stack [stackId] so the member at [index] is the one shown first. */
    fun bringToTop(stackId: String, index: Int) = store.mutateLayout { all ->
        all.map { if (it.id == stackId && it is StackCell) StackRules.bringToTop(it, index) else it }
    }

    /** A pane of glass behind another app's widget, or none. */
    fun setHostedGlass(id: String, glass: Boolean) = store.mutateLayout { all ->
        all.map { if (it.id == id && it is HostedWidgetCell) it.copy(glass = glass) else it }
    }

    /**
     * Resizes another app's widget, or a stack, where it stands: never smaller than its widget
     * says it can be, and only into room that is free.
     */
    fun resizeHosted(id: String, spanX: Int, spanY: Int): Boolean = change("${nameOf(id)} resized") { resizeHostedNow(id, spanX, spanY) }

    private fun resizeHostedNow(id: String, spanX: Int, spanY: Int): Boolean {
        val item = layout.value.firstOrNull { it.id == id } ?: return false
        val s = settings.value
        val (minX, minY) = when (item) {
            is HostedWidgetCell -> widgetManager.getAppWidgetInfo(item.appWidgetId)?.let { info ->
                com.gabriel.zenithui.data.HostedSizes.minSpan(
                    info.minResizeWidth.takeIf { it > 0 } ?: info.minWidth,
                    info.minResizeHeight.takeIf { it > 0 } ?: info.minHeight,
                    cellDp, rowDp, iconDp, s.columns, s.rows,
                )
            } ?: (1 to ROW_UNITS)
            else -> 1 to ROW_UNITS
        }
        val free = s.freeform && plus.value.active
        val targetX = spanX.coerceIn(minX, s.columns)
        val targetY = (if (free) spanY else LayoutBuilder.wholeRows(spanY)).coerceIn(minY, s.rows * ROW_UNITS)
        if (targetX == item.spanX && targetY == item.spanY) return false
        if (!isSlotFree(item.page, item.col, item.row, targetX, targetY, id)) return false
        store.mutateLayout { all ->
            all.map {
                when {
                    it.id != id -> it
                    it is HostedWidgetCell -> it.copy(spanX = targetX, spanY = targetY)
                    it is StackCell -> it.copy(spanX = targetX, spanY = targetY)
                    else -> it
                }
            }
        }
        return true
    }

    // ---------------------------------------------------------------- shortcuts

    suspend fun shortcuts(packageName: String): List<AppShortcut> = repository.shortcuts(packageName)

    /** Puts one of an app's shortcuts on the first free spot and keeps it pinned. Returns the page. */
    fun addShortcut(shortcut: AppShortcut): Int? {
        val slot = firstFreeSlot(1, ROW_UNITS, rowStep()) ?: return null
        repository.pinShortcut(shortcut.key, pinned = true)
        store.mutateLayout { items ->
            items + ShortcutCell(LayoutBuilder.newId(), slot.first, slot.second, slot.third, shortcut.packageName, shortcut.id, shortcut.label)
        }
        return slot.first
    }

    fun openAppInfo(key: String) =
        if (com.gabriel.zenithui.data.WorkKeys.isWork(key)) repository.openWorkAppInfo(key) else repository.openAppInfo(key)

    /** The work profile's apps, for the drawer's Work tab. */
    val workApps = repository.workApps

    /** Every app's shortcuts, for the drawer's search to look through. Asked once each time it opens. */
    suspend fun allShortcuts(): List<AppShortcut> = repository.allShortcuts()

    fun uninstall(key: String) = repository.uninstall(key)

    // ---------------------------------------------------------------- home editing

    /** Whole rows, unless Plus free placement is in effect. */
    private fun rowStep(): Int = if (settings.value.freeform && plus.value.active) 1 else ROW_UNITS

    /** The page as the drop planner sees it; [colWidthInRowUnits] is measured from the grid on screen. */
    fun dropPage(colWidthInRowUnits: Float): DropPlanner.Page =
        DropPlanner.pageFor(settings.value, settings.value.freeform && plus.value.active, colWidthInRowUnits)

    /**
     * Lets item [id] go on [page] as [plan] says: it takes the plan's spot, and everything the plan
     * moves aside moves with it, all in one change, so nothing is ever seen half moved. [dx] and
     * [dy] are a free-placement offset to keep within the spot.
     */
    fun applyDrop(id: String, page: Int, plan: DropPlanner.Plan, dx: Float = 0f, dy: Float = 0f) = change(movedTo(id, page)) {
        store.mutateLayout { items ->
            items.map { item ->
                val aside = plan.moves[item.id]
                when {
                    item.id == id -> item.moved(page, plan.target.col, plan.target.row).let {
                        if (dx != 0f || dy != 0f) it.nudged(dx, dy) else it
                    }
                    aside != null && item.page == page -> item.moved(page, aside.col, aside.row)
                    else -> item
                }
            }
        }
    }

    fun moveItem(id: String, page: Int, col: Int, row: Int) = change(movedTo(id, page)) {
        store.mutateLayout { items -> items.map { if (it.id == id) it.moved(page, col, row) else it } }
    }

    /**
     * Takes [id] off the home screen. It can be put back with [undo]: for [UNDO_MS], or while the
     * home screen is still being edited, so what it holds — another app's widget's number, a
     * shortcut's pin — is kept until then.
     */
    fun removeItem(id: String) = removeItems(listOf(id))

    /** Takes [ids] off the home screen together: one Undo puts them all back. */
    fun removeItems(ids: List<String>) {
        val gone = layout.value.filter { it.id in ids }
        if (gone.isEmpty()) return
        val label = if (gone.size == 1) "${EditSteps.nameOf(gone.single(), appsByKey())} removed" else "${gone.size} things removed"
        change(label, removal = true) { store.mutateLayout { items -> items.filterNot { it.id in ids } } }
    }

    // ---------------------------------------------------------------- undo

    /**
     * Makes [block] one change Undo can take back, named [label] once it is done ("Mail moved").
     * While the home screen is edited every change is one, taken back in turn; otherwise only
     * something taken off it is, for [UNDO_MS], as it always was. A change made inside another is
     * part of that one, and a change that changes nothing is none.
     */
    fun <T> change(label: () -> String, removal: Boolean = false, block: () -> T): T {
        beginChange()
        try {
            return block()
        } finally {
            endChange(label, removal)
        }
    }

    fun <T> change(label: String, removal: Boolean = false, block: () -> T): T = change({ label }, removal, block)

    /**
     * A change that takes a while to make, as pulling a widget's corner does: everything changed
     * until [endChange] is one change, however many steps it went through on the way.
     */
    fun beginChange() {
        if (changing++ == 0) changeBefore = arrangement()
    }

    /** Ends what [beginChange] began, naming it [label] once it is done. */
    fun endChange(label: () -> String, removal: Boolean = false) {
        if (changing == 0 || --changing > 0) return
        val before = changeBefore ?: return
        changeBefore = null
        val step = EditSteps.of(label(), before, arrangement()) ?: return
        when {
            editing -> history = history.with(step)
            removal -> linger(step)
            else -> return
        }
        offerUndo()
    }

    /** What the item [id] is called in Undo's words, as it is now. */
    fun nameOf(id: String): String = layout.value.firstOrNull { it.id == id }?.let { EditSteps.nameOf(it, appsByKey()) } ?: "Item"

    /**
     * Edit mode began or ended. Ending it keeps its last change for the usual [UNDO_MS] and lets go
     * of the rest; beginning it again while that can still be taken back carries it on.
     */
    fun setEditing(on: Boolean) {
        if (on == editing) return
        editing = on
        if (on) {
            lingering?.let { history = EditHistory(listOf(it)) }
            lingering = null
            letGo?.cancel()
            letGo = null
        } else {
            val last = history.newest
            val earlier = history.steps.dropLast(1)
            history = EditHistory()
            if (last != null) linger(last)
            release(earlier)
        }
        offerUndo()
    }

    /**
     * Takes back the newest change: in edit mode the last one made, and the one before on the next
     * tap; otherwise the one left over. Answers with what it put back or moved back, as it now is,
     * for the screen to turn to and show coming back; empty with nothing to take back.
     */
    fun undo(): List<HomeItem> {
        val step = history.takeNewest()?.let { (newest, rest) ->
            history = rest
            newest
        } ?: lingering?.also {
            lingering = null
            letGo?.cancel()
            letGo = null
        } ?: return emptyList()
        val s = settings.value
        val now = arrangement()
        val back = EditSteps.undo(step, now, s.columns, s.rows)
        if (back.dock != now.dock || back.pages != now.pages) {
            store.restore(s.copy(dock = back.dock, pages = back.pages), back.items)
        } else {
            store.setLayout(back.items)
        }
        // What the change had put on and is gone again lets go of what it held.
        release(listOf(step))
        offerUndo()
        val was = now.items.toSet()
        return back.items.filter { it !in was }
    }

    private fun arrangement() = Arrangement(layout.value, settings.value.dock, settings.value.pages)

    private fun appsByKey(): Map<String, AppInfo> = apps.value.associateBy { it.key }

    /** "Mail moved", or "Mail moved to page 2" when it went to another page. */
    private fun movedTo(id: String, page: Int): () -> String {
        val item = layout.value.firstOrNull { it.id == id }
        return {
            val name = item?.let { EditSteps.nameOf(it, appsByKey()) } ?: "Item"
            if (item != null && item.page != page) "$name moved to page ${page + 1}" else "$name moved"
        }
    }

    /** [step] is the one Undo offers for [UNDO_MS]; the one it offered before is past taking back. */
    private fun linger(step: EditStep) {
        val old = lingering
        lingering = step
        letGo?.cancel()
        letGo = viewModelScope.launch {
            kotlinx.coroutines.delay(UNDO_MS)
            val gone = lingering ?: return@launch
            lingering = null
            letGo = null
            release(listOf(gone))
            offerUndo()
        }
        if (old != null) release(listOf(old))
    }

    private fun offerUndo() {
        val newest = history.newest
        val left = lingering
        _undoable.value = when {
            editing && newest != null -> Undoable(newest.label, history.more, timed = false, key = newest)
            left != null -> Undoable(left.label, 0, timed = true, key = left)
            else -> null
        }
    }

    /** Everything Undo could still put back or take off. */
    private fun undoHolds(): List<HomeItem> = history.holds() + (lingering?.let { it.before.items + it.after.items } ?: emptyList())

    /** Nothing done before can be taken back: the home screen has been replaced, or is going. */
    private fun forgetUndo() {
        val all = history.steps + listOfNotNull(lingering)
        history = EditHistory()
        lingering = null
        letGo?.cancel()
        letGo = null
        release(all)
        offerUndo()
    }

    // ---------------------------------------------------------------- the page overview

    /** Page [from] moved to [to], everything on it going with it. */
    fun movePage(from: Int, to: Int) = change("Pages moved") {
        store.setLayout(com.gabriel.zenithui.data.PageOrder.move(layout.value, from, to))
    }

    /** Page [page] taken away, and all that is on it; the pages after it close up. */
    fun removePage(page: Int) = change("Page ${page + 1} taken away", removal = true) {
        val s = settings.value
        val count = maxOf((layout.value.maxOfOrNull { it.page } ?: 0) + 1, s.pages)
        if (count <= 1) return@change
        val (kept, _) = com.gabriel.zenithui.data.PageOrder.remove(layout.value, page)
        store.restore(s.copy(pages = (count - 1).coerceAtLeast(1)), kept)
        // What only that page held — shortcuts' pins, other apps' widgets — is let go once Undo can
        // no longer bring the page back: see [release].
    }

    /**
     * Lets go of what [steps] held that nothing can bring back any more: another app's widget's
     * number, so Android stops keeping it up to date, and a shortcut's pin, so its app may tidy it
     * away. Kept while it is on the home screen, in a saved Look, or in a change Undo can still
     * take back.
     */
    private fun release(steps: List<EditStep>) {
        if (steps.isEmpty()) return
        val stillHeld = heldWidgetIds(includeLooks = true)
        val holding = layout.value + undoHolds()
        val seen = HashSet<String>()
        for (gone in steps.flatMap { it.before.items + it.after.items }) {
            if (!seen.add(gone.id)) continue
            if (gone is ShortcutCell && holding.none { it is ShortcutCell && it.key == gone.key }) {
                repository.pinShortcut(gone.key, pinned = false)
            }
            when (gone) {
                is HostedWidgetCell -> if (gone.appWidgetId !in stillHeld) runCatching { widgetHost.deleteAppWidgetId(gone.appWidgetId) }
                is StackCell -> gone.members.filter { it.hosted && it.appWidgetId !in stillHeld }.forEach { runCatching { widgetHost.deleteAppWidgetId(it.appWidgetId) } }
                else -> Unit
            }
        }
    }

    /**
     * The icons gathered while [mainId] was carried, put down round where it landed: each in the
     * free spot nearest it on its page, in the order they were gathered. One with no room left on
     * that page stays where it was.
     */
    fun landBeside(mainId: String, gathered: List<String>) = change("${gathered.size + 1} things moved") {
        val s = settings.value
        store.mutateLayout { items -> LayoutBuilder.landBeside(items, mainId, gathered, s.columns, s.rows, rowStep()) }
    }

    /** Puts an app in the first opening anywhere, and says which page that turned out to be. */
    fun addAppToFirstFreeSlot(key: String): Int? {
        val parts = key.split('/', limit = 2)
        if (parts.size != 2) return null
        val slot = firstFreeSlot(1, ROW_UNITS, rowStep()) ?: return null
        store.mutateLayout { items ->
            items + AppCell(LayoutBuilder.newId(), slot.first, slot.second, slot.third, parts[0], parts[1])
        }
        return slot.first
    }

    /**
     * Puts a widget on the first page with room for it and returns that page, or null when no
     * page has room. With no size given it is the widget's ordinary one; any size asked for is
     * fitted to what the widget and the grid allow. [wantY] is in row units.
     */
    fun addWidget(type: String, wantX: Int? = null, wantY: Int? = null): Int? =
        change("${Widgets.byType(type)?.title ?: "Widget"} added") { addWidgetNow(type, wantX, wantY) }

    private fun addWidgetNow(type: String, wantX: Int?, wantY: Int?): Int? {
        val spec = Widgets.byType(type) ?: return null
        val s = settings.value
        val (spanX, spanY) = if (wantX != null && wantY != null) {
            Widgets.clampSpan(spec, wantX, wantY, s.columns, s.rows)
        } else {
            Widgets.defaultSpan(spec, s.columns, s.rows)
        }
        val slot = firstFreeSlot(spanX, spanY, rowStep()) ?: return null
        store.mutateLayout { items ->
            items + WidgetCell(LayoutBuilder.newId(), slot.first, slot.second, slot.third, spec.type, spanX, spanY)
        }
        return slot.first
    }

    /** Resizes a widget where it stands, in whole rows unless free placement is on, refusing sizes that would overlap or overflow. */
    fun resizeWidget(id: String, spanX: Int, spanY: Int): Boolean = change("${nameOf(id)} resized") { resizeWidgetNow(id, spanX, spanY) }

    private fun resizeWidgetNow(id: String, spanX: Int, spanY: Int): Boolean {
        val widget = layout.value.firstOrNull { it.id == id } as? WidgetCell ?: return false
        val spec = Widgets.byType(widget.type) ?: return false
        val s = settings.value
        // Free placement drops each widget's designed range: anything from one unit up to the
        // whole page. Staying clear of other items still applies.
        val (targetX, targetY) = if (s.freeform && plus.value.active) {
            spanX.coerceIn(1, s.columns) to spanY.coerceIn(1, s.rows * ROW_UNITS)
        } else {
            Widgets.clampSpan(spec, spanX, LayoutBuilder.wholeRows(spanY), s.columns, s.rows)
        }
        if (targetX == widget.spanX && targetY == widget.spanY) return false
        if (!isSlotFree(widget.page, widget.col, widget.row, targetX, targetY, id)) return false
        store.mutateLayout { items ->
            items.map { if (it.id == id) widget.copy(spanX = targetX, spanY = targetY) else it }
        }
        return true
    }

    /**
     * Gives a widget one of the gallery's named sizes while it is on the page: where it stands if
     * there is room, otherwise the closest opening on its page. False when the page has no room.
     */
    fun resizeWidgetTo(id: String, spanX: Int, spanY: Int): Boolean = change("${nameOf(id)} resized") { resizeWidgetToNow(id, spanX, spanY) }

    private fun resizeWidgetToNow(id: String, spanX: Int, spanY: Int): Boolean {
        val widget = layout.value.firstOrNull { it.id == id } as? WidgetCell ?: return false
        val spec = Widgets.byType(widget.type) ?: return false
        val s = settings.value
        val (targetX, targetY) = Widgets.clampSpan(spec, spanX, LayoutBuilder.wholeRows(spanY), s.columns, s.rows)
        val next = Reshape.resized(layout.value, id, targetX, targetY, s.columns, s.rows, rowStep()) ?: return false
        if (next != layout.value) store.setLayout(next)
        return true
    }

    /**
     * Resizes an app icon where it stands, for its corner: [spanX] columns wide and [rows]
     * whole rows tall, anything up to the whole page. 1 by 1 is an ordinary icon; anything bigger is
     * a super icon, stretched to fill it. It never moves the icon — it is under your finger — so a
     * size with no room is refused, and false comes back.
     */
    fun resizeApp(id: String, spanX: Int, rows: Int): Boolean = change("${nameOf(id)} resized") { resizeAppNow(id, spanX, rows) }

    private fun resizeAppNow(id: String, spanX: Int, rows: Int): Boolean {
        val app = layout.value.firstOrNull { it.id == id } as? AppCell ?: return false
        val s = settings.value
        val sx = spanX.coerceIn(1, s.columns)
        val sy = rows.coerceIn(1, s.rows) * ROW_UNITS
        if (sx == app.spanX && sy == app.spanY) return false
        if (!isSlotFree(app.page, app.col, app.row, sx, sy, id)) return false
        store.mutateLayout { items -> items.map { if (it.id == id) app.copy(spanX = sx, spanY = sy) else it } }
        return true
    }

    // ---------------------------------------------------------------- pages

    /** How many pages the pager should show: the ones in use, or more if you asked for them. */
    fun pageCount(): Int {
        val used = (layout.value.maxOfOrNull { it.page } ?: 0) + 1
        return maxOf(used, settings.value.pages).coerceIn(1, LayoutBuilder.MAX_PAGES)
    }

    /**
     * Adds an empty page at the end and returns its index, or null when there is no room — which
     * includes the case where the last page is already empty, so nobody ends up with a run of
     * blank pages by leaning on the edge of the screen.
     */
    fun addPage(): Int? {
        val next = pageCount()
        if (next >= LayoutBuilder.MAX_PAGES) return null
        if (next > 1 && layout.value.none { it.page == next - 1 }) return null
        store.update { it.copy(pages = next + 1) }
        return next
    }

    /** The first opening on one particular page, for an item that has been carried onto it. */
    fun freeSlotOnPage(page: Int, spanX: Int, spanY: Int, rowStep: Int, ignoreId: String?): Pair<Int, Int>? {
        val s = settings.value
        val grid = PageGrid(s.columns, s.rows * ROW_UNITS)
        layout.value.filter { it.page == page && it.id != ignoreId }
            .forEach { grid.occupyItem(it) }
        return grid.findSlot(spanX, spanY, rowStep)
    }

    /**
     * Forgets trailing pages nobody put anything on, so an empty page you swiped away from does
     * not linger for ever. [keep] is the page you are looking at, which is never taken away
     * underneath you.
     */
    fun trimPages(keep: Int) {
        val used = (layout.value.maxOfOrNull { it.page } ?: 0) + 1
        val target = maxOf(1, used, keep + 1)
        if (target < settings.value.pages) store.update { it.copy(pages = target) }
    }

    /**
     * The first opening on [startPage] or any page after it — a brand new page if every one is
     * full. For a drop onto a full page: the item goes on to the next page with room rather than
     * quietly returning to where it came from.
     */
    fun firstFreeSlotFrom(startPage: Int, spanX: Int, spanY: Int, rowStep: Int, ignoreId: String?): Triple<Int, Int, Int>? {
        val s = settings.value
        val items = layout.value.filter { it.id != ignoreId }
        for (page in LayoutBuilder.pagesToTry(items.maxOfOrNull { it.page } ?: 0, from = startPage)) {
            val grid = PageGrid(s.columns, s.rows * ROW_UNITS)
            items.filter { it.page == page }.forEach { grid.occupyItem(it) }
            val slot = grid.findSlot(spanX, spanY, rowStep) ?: continue
            return Triple(page, slot.first, slot.second)
        }
        return null
    }

    /**
     * Returns page/col/row of the first opening big enough for the given span, in row units, on
     * a new page if the ones in use are full. Null when every page there can be is full.
     */
    fun firstFreeSlot(spanX: Int, spanY: Int, rowStep: Int = 1): Triple<Int, Int, Int>? {
        val s = settings.value
        return LayoutBuilder.firstFreeSlot(layout.value, s.columns, s.rows, spanX, spanY, rowStep)
    }

    fun isSlotFree(page: Int, col: Int, row: Int, spanX: Int, spanY: Int, ignoreId: String?): Boolean {
        val s = settings.value
        val rows = s.rows * ROW_UNITS
        if (col < 0 || row < 0 || col + spanX > s.columns || row + spanY > rows) return false
        val grid = PageGrid(s.columns, rows)
        layout.value.filter { it.page == page && it.id != ignoreId }
            .forEach { grid.occupyItem(it) }
        return grid.isFree(col, row, spanX, spanY)
    }

    /** Drop one app onto another to make a folder; drop onto a folder to add to it. */
    fun combine(draggedId: String, targetId: String) = change(combined(draggedId, targetId)) { combineNow(draggedId, targetId) }

    /** "Folder made", or "Mail moved" for an app put in a folder that was already there. */
    private fun combined(draggedId: String, targetId: String): () -> String {
        val name = nameOf(draggedId)
        val intoFolder = layout.value.firstOrNull { it.id == targetId } is FolderCell
        val before = layout.value.mapTo(HashSet()) { it.id }
        return {
            val made = layout.value.firstOrNull { it is FolderCell && it.id !in before } as? FolderCell
            if (intoFolder || made == null) "$name moved" else "${made.title.ifBlank { "Folder" }} made"
        }
    }

    private fun combineNow(draggedId: String, targetId: String) = store.mutateLayout { items ->
        val dragged = items.firstOrNull { it.id == draggedId } ?: return@mutateLayout items
        val target = items.firstOrNull { it.id == targetId } ?: return@mutateLayout items
        when {
            target is FolderCell && dragged is AppCell ->
                items.filterNot { it.id == draggedId }
                    .map { if (it.id == targetId) target.copy(keys = (target.keys + dragged.key).distinct()) else it }

            target is AppCell && dragged is AppCell ->
                items.filterNot { it.id == draggedId || it.id == targetId } + FolderCell(
                    id = LayoutBuilder.newId(),
                    page = target.page, col = target.col, row = target.row,
                    title = "Folder",
                    keys = listOf(target.key, dragged.key),
                )

            else -> items
        }
    }

    fun renameFolder(id: String, title: String) = store.mutateLayout { items ->
        items.map { if (it.id == id && it is FolderCell) it.copy(title = title) else it }
    }

    /**
     * Takes one app out of a folder and puts it back on the page, rather than throwing it away.
     * A folder left holding one app becomes that app again; an empty one disappears.
     */
    fun removeFromFolder(folderId: String, key: String) =
        change("${appsByKey()[key]?.label ?: "App"} moved") { removeFromFolderNow(folderId, key) }

    private fun removeFromFolderNow(folderId: String, key: String) = store.mutateLayout { items ->
        val folder = items.firstOrNull { it.id == folderId } as? FolderCell ?: return@mutateLayout items
        val keys = folder.keys.filterNot { it == key }
        val s = settings.value

        // Give the app that just came out a cell of its own on the same page.
        fun rehome(base: List<HomeItem>): List<HomeItem> {
            val parts = key.split('/', limit = 2)
            if (parts.size != 2) return base
            val grid = PageGrid(s.columns, s.rows * ROW_UNITS)
            base.filter { it.page == folder.page }
                .forEach { grid.occupyItem(it) }
            val slot = grid.findSlot(1, ROW_UNITS, rowStep()) ?: return base
            return base + AppCell(
                LayoutBuilder.newId(), folder.page, slot.first, slot.second, parts[0], parts[1],
            )
        }

        when {
            keys.isEmpty() -> rehome(items.filterNot { it.id == folderId })

            keys.size == 1 -> {
                val parts = keys.first().split('/', limit = 2)
                if (parts.size != 2) items else rehome(
                    items.map {
                        if (it.id == folderId) {
                            AppCell(folder.id, folder.page, folder.col, folder.row, parts[0], parts[1])
                        } else {
                            it
                        }
                    }
                )
            }

            else -> rehome(items.map { if (it.id == folderId) folder.copy(keys = keys) else it })
        }
    }

    // ---------------------------------------------------------------- dock

    private fun dockLimit(): Int = LayoutBuilder.dockLimit(settings.value.columns)

    /**
     * Adds [key] to the dock or takes it off. False when it was to be added and the dock is full.
     * Taken off, it is a removal Undo can take back, as one taken off a page is.
     */
    fun toggleDock(key: String): Boolean {
        val dock = settings.value.dock
        if (key !in dock && dock.size >= dockLimit()) return false
        val leaving = key in dock
        val name = { appsByKey()[key]?.label ?: "App" }
        change({ if (leaving) "${name()} removed" else "${name()} added" }, removal = leaving) {
            store.update { it.copy(dock = if (key in it.dock) it.dock - key else it.dock + key) }
        }
        return true
    }

    fun setDock(keys: List<String>) = store.update { it.copy(dock = keys.take(dockLimit())) }

    /**
     * Takes an app off the home screen and slots it into the dock at [index]. False when the dock
     * is already full, in which case the app stays exactly where it was.
     */
    fun moveToDock(itemId: String, index: Int): Boolean = change("${nameOf(itemId)} moved") { moveToDockNow(itemId, index) }

    private fun moveToDockNow(itemId: String, index: Int): Boolean {
        val cell = layout.value.firstOrNull { it.id == itemId } as? AppCell ?: return false
        val dock = settings.value.dock
        if (cell.key !in dock) {
            if (dock.size >= dockLimit()) return false
            store.update { current ->
                current.copy(dock = current.dock.toMutableList().apply { add(index.coerceIn(0, size), cell.key) })
            }
        }
        removeItem(itemId)
        return true
    }

    /** Moves a dock icon from one position to another. */
    fun moveInDock(from: Int, to: Int) =
        change("${settings.value.dock.getOrNull(from)?.let { appsByKey()[it]?.label } ?: "App"} moved") { moveInDockNow(from, to) }

    private fun moveInDockNow(from: Int, to: Int) = store.update { current ->
        if (from !in current.dock.indices) return@update current
        val dock = current.dock.toMutableList()
        val key = dock.removeAt(from)
        dock.add(to.coerceIn(0, dock.size), key)
        current.copy(dock = dock)
    }

    /**
     * Lifts an app out of the dock onto [page], where it was let go — its cell's corner at
     * [exactCol], [exactRow] — with whatever is there stepping aside, just as on the home screen.
     * Where nothing can make room it takes the nearest opening on the page. On a page with no room
     * at all it stays in the dock, as it would on a phone, and null comes back; otherwise the id of
     * the icon now on the page.
     */
    fun moveDockToHome(key: String, page: Int, exactCol: Float, exactRow: Float, colWidthInRowUnits: Float): String? =
        change("${appsByKey()[key]?.label ?: "App"} moved") { moveDockToHomeNow(key, page, exactCol, exactRow, colWidthInRowUnits) }

    private fun moveDockToHomeNow(key: String, page: Int, exactCol: Float, exactRow: Float, colWidthInRowUnits: Float): String? {
        val parts = key.split('/', limit = 2)
        if (parts.size != 2) return null
        val arriving = AppCell(LayoutBuilder.newId(), page, 0, 0, parts[0], parts[1])
        val onPage = layout.value.filter { it.page == page }
        val grid = dropPage(colWidthInRowUnits)
        val plan = DropPlanner.plan(onPage, arriving, exactCol, exactRow, grid)
            ?: DropPlanner.opening(onPage, arriving, exactCol, exactRow, grid)?.let { DropPlanner.Plan(it, exact = false) }
            ?: return null
        store.update { it.copy(dock = it.dock - key) }
        store.mutateLayout { items ->
            items.map { item ->
                val aside = plan.moves[item.id]
                if (aside != null && item.page == page) item.moved(page, aside.col, aside.row) else item
            } + arriving.moved(page, plan.target.col, plan.target.row)
        }
        return arriving.id
    }
}

/** Where Zenith remembers which of its own apps it has already put on the home screen (see placeBuiltIns). */
private const val BUILT_IN_PREFS = "zenith_builtins"
private const val BUILT_IN_PLACED = "placed"
