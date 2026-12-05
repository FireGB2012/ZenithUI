package com.gabriel.zenithui.data

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloseRulesTest {

    private fun route(
        style: String = CloseRules.INTO_ICON,
        asked: Boolean = false,
        target: Boolean = true,
        picture: Boolean = false,
        recent: Boolean = true,
        cardFrom: Float = 0f,
    ) = CloseRules.route(style, asked, target, picture, recent, cardFrom)

    @Test
    fun `when Android asks where the icon is, the real window goes into it`() {
        assertEquals(CloseRoute.Handshake, route(asked = true))
        // Ahead of a picture, which would only play the close a second time.
        assertEquals(CloseRoute.Handshake, route(asked = true, picture = true))
        // Asked, with no icon to give, Android is told there is none and does its own: the app
        // still goes some way of Zenith's after it, never nothing.
        assertEquals(CloseRoute.Picture, route(asked = true, target = false, picture = true))
        assertEquals(CloseRoute.Card, route(asked = true, target = false))
    }

    @Test
    fun `without Android's question, a picture of the app shrinks into its icon, or the middle`() {
        assertEquals(CloseRoute.Picture, route(picture = true))
        assertEquals(CloseRoute.Picture, route(picture = true, target = false))
        assertEquals(CloseRoute.Picture, route(picture = true, cardFrom = 0.6f))
    }

    @Test
    fun `with neither, the app's card shrinks into its icon, or the middle`() {
        // What a Galaxy, or any phone with buttons, gets from a copy of Zenith with no picture helper.
        assertEquals(CloseRoute.Card, route())
        // Left at Auto, or set to a size: the card is there either way.
        assertEquals(CloseRoute.Card, route(cardFrom = 0.004f))
        assertEquals(CloseRoute.Card, route(cardFrom = 0.4f))
        // No icon on show: into the middle of the screen, fading as it goes, as a picture does.
        assertEquals(CloseRoute.Card, route(target = false))
        // However long ago it was opened: Zenith knows it is the app closing (CloseRules.whoCloses).
        assertEquals(CloseRoute.Card, route(recent = false))
        assertEquals(CloseRoute.Card, route(recent = false, target = false, cardFrom = 0.4f))
        assertEquals(CloseRoute.Picture, route(recent = false, picture = true))
    }

    @Test
    fun `into its icon, an app Zenith knows is closing always closes some way of Zenith's`() {
        for (asked in listOf(false, true)) for (target in listOf(false, true)) for (picture in listOf(false, true)) {
            for (recent in listOf(false, true)) for (cardFrom in listOf(0f, 0.4f, 1f)) {
                val way = route(asked = asked, target = target, picture = picture, recent = recent, cardFrom = cardFrom)
                assertTrue("$asked $target $picture $recent $cardFrom: $way", way != CloseRoute.None && way != CloseRoute.Land)
            }
        }
    }

    @Test
    fun `back from an app the card starts from the whole screen unless it is set to a size`() {
        // The app as it was left, going back into its icon: Android's own close has taken the app
        // away by the time it starts (AndroidClose), so it does not carry on from part way.
        assertEquals(1f, CloseRules.CARD_START, 0f)
        assertEquals(CloseRules.CARD_START, CloseRules.cardStart(0f), 0f)
        assertEquals(CloseRules.CARD_START, CloseRules.cardStart(0.004f), 0f)
        assertEquals(0.4f, CloseRules.cardStart(0.4f), 0f)
        assertEquals(1f, CloseRules.cardStart(1f), 0f)
        // As big as a picture of the app starts.
        assertEquals(Tune.ClosePicture.own, CloseRules.CARD_START, 0f)
    }

    @Test
    fun `the glass a closing app goes home on wears its colour thickly while it fills the screen, and turns to glass as it shrinks`() {
        assertEquals(CloseRules.COAT_FULL, CloseRules.coatAt(1f), 0.0001f)
        assertEquals(CloseRules.COAT_ICON, CloseRules.coatAt(0f), 0.0001f)
        // Thick enough at full size to read as the app, thin enough at its icon to read as glass.
        assertTrue(CloseRules.COAT_FULL in 0.75f..0.95f)
        assertTrue(CloseRules.COAT_ICON in 0.4f..0.7f)
        // A spring carrying it a little past either end changes nothing.
        assertEquals(CloseRules.COAT_FULL, CloseRules.coatAt(1.05f), 0.0001f)
        assertEquals(CloseRules.COAT_ICON, CloseRules.coatAt(-0.03f), 0.0001f)
        // Thinning steadily all the way in, never thickening again.
        var last = 2f
        for (i in 100 downTo 0) {
            val coat = CloseRules.coatAt(i / 100f)
            assertTrue(coat <= last)
            last = coat
        }
    }

    @Test
    fun `the icon takes the card as it all but fills it, and the card melts into it in a few frames`() {
        // Near enough that the card is about the icon's size, not so near that the spring's last
        // creep keeps the icon waiting.
        assertTrue(CloseRules.GULP_AT in 0.005f..0.05f)
        assertTrue(CloseRules.MELT_MS in 60..200)
    }

    @Test
    fun `an icon taking a closing app lights up as far as it is pressed in, and not as it bounces back`() {
        assertEquals(0f, CloseRules.gulpLight(0f, 0.12f), 0f)
        assertEquals(1f, CloseRules.gulpLight(-0.12f, 0.12f), 0.0001f)
        assertEquals(0.5f, CloseRules.gulpLight(-0.06f, 0.12f), 0.0001f)
        // Springing back a little past its size it is dark again.
        assertEquals(0f, CloseRules.gulpLight(0.02f, 0.12f), 0f)
        // A spring sent a hair past its mark is no brighter than at the mark.
        assertEquals(1f, CloseRules.gulpLight(-0.13f, 0.12f), 0f)
        // With no jelly at all there is no light either.
        assertEquals(0f, CloseRules.gulpLight(-0.05f, 0f), 0f)
    }

    @Test
    fun `the card goes up at once and waits only on a phone that shows Zenith late, for a card or a picture`() {
        val late = AndroidClose.Plan(atLeastMs = 600, atMostMs = 900, listens = true, cardFirst = true)
        val prompt = AndroidClose.Plan(atLeastMs = 400, atMostMs = 800, listens = true)
        assertTrue(CloseRules.cardFirst(late, CloseRoute.Card))
        assertTrue(CloseRules.cardFirst(late, CloseRoute.Picture))
        // A phone that shows Zenith as it is: the home screen waits empty, and the card goes up after.
        assertFalse(CloseRules.cardFirst(prompt, CloseRoute.Card))
        assertFalse(CloseRules.cardFirst(prompt, CloseRoute.Picture))
        // Nothing waited for (movement reduced, Android's animations off): no card held up either.
        assertFalse(CloseRules.cardFirst(null, CloseRoute.Card))
        for (route in listOf(CloseRoute.Land, CloseRoute.Handshake, CloseRoute.None, null)) {
            assertFalse("$route", CloseRules.cardFirst(late, route))
        }
    }

    @Test
    fun `Plain closes as it did before, whatever Android or the helper offers`() {
        assertEquals(CloseRoute.Land, route(style = CloseRules.PLAIN, asked = true, picture = true))
        assertEquals(CloseRoute.Card, route(style = CloseRules.PLAIN, picture = true, cardFrom = 0.5f))
        assertEquals(CloseRoute.None, route(style = CloseRules.PLAIN, target = false, picture = true))
        // A style this version has not heard of is Zenith's own.
        assertEquals(CloseRoute.Handshake, route(style = "somethingNew", asked = true))
    }

    @Test
    fun `the picture comes in over the way out and goes over the same stretch on the way back`() {
        assertEquals(0f, CloseRules.pictureShare(0f), 0f)
        assertEquals(0f, CloseRules.pictureShare(CloseRules.PICTURE_FROM), 0f)
        assertEquals(1f, CloseRules.pictureShare(CloseRules.PICTURE_TO), 0f)
        assertEquals(1f, CloseRules.pictureShare(1.04f), 0f)
        assertEquals(0.5f, CloseRules.pictureShare((CloseRules.PICTURE_FROM + CloseRules.PICTURE_TO) / 2f), 0.001f)
        // Always on its way in as the card grows.
        var last = -1f
        for (i in 0..100) {
            val share = CloseRules.pictureShare(i / 100f)
            assertTrue(share >= last)
            last = share
        }
    }

    @Test
    fun `a closing card fades in over its first stretch, so it never pops up over the home screen`() {
        assertEquals(0f, CloseRules.closingAlpha(0.92f, from = 0.92f), 0f)
        assertEquals(0.5f, CloseRules.closingAlpha(0.92f - CloseRules.CLOSE_FADE_IN / 2f, from = 0.92f), 0.001f)
        assertEquals(1f, CloseRules.closingAlpha(0.92f - CloseRules.CLOSE_FADE_IN, from = 0.92f), 0f)
        assertEquals(1f, CloseRules.closingAlpha(0f, from = 0.92f), 0f)
        // A spring carrying it a little past the icon keeps it whole.
        assertEquals(1f, CloseRules.closingAlpha(-0.03f, from = 0.92f), 0f)
    }

    @Test
    fun `one that fills the screen is solid from its first frame, the app back as it was left`() {
        // Held up full size while a phone that shows Zenith late shows a still picture of it: faded
        // in, that picture would be the empty home screen behind it.
        assertEquals(1f, CloseRules.closingAlpha(1f, from = 1f), 0f)
        assertEquals(1f, CloseRules.closingAlpha(1.03f, from = 1f), 0f)
        assertEquals(1f, CloseRules.closingAlpha(0.5f, from = 1f), 0f)
        assertEquals(1f, CloseRules.closingAlpha(-0.02f, from = 1f), 0f)
    }

    @Test
    fun `with no icon to go into, it fades out over its last stretch`() {
        assertEquals(1f, CloseRules.vanishAlpha(1f), 0f)
        assertEquals(1f, CloseRules.vanishAlpha(CloseRules.VANISH), 0f)
        assertEquals(0.5f, CloseRules.vanishAlpha(CloseRules.VANISH / 2f), 0.001f)
        assertEquals(0f, CloseRules.vanishAlpha(0f), 0f)
        assertEquals(0f, CloseRules.vanishAlpha(-0.05f), 0f)
    }

    @Test
    fun `a picture fills the card without being stretched, keeping its middle`() {
        // A 576 by 1280 picture into a square: all of its width, the middle of its height.
        assertEquals(CloseRules.Crop(0, 352, 576, 576), CloseRules.coverCrop(576, 1280, 168f, 168f))
        // Into a card the shape of the screen it was taken on: all of it.
        assertEquals(CloseRules.Crop(0, 0, 576, 1280), CloseRules.coverCrop(576, 1280, 1080f, 2400f))
        // Into a card wider than it: all of its height, the middle of its width.
        assertEquals(CloseRules.Crop(144, 0, 288, 1280), CloseRules.coverCrop(576, 1280, 300f, 1333.3334f))
        // Nothing to fill, or nothing to fill it with.
        assertEquals(CloseRules.Crop(0, 0, 576, 1280), CloseRules.coverCrop(576, 1280, 0f, 0f))
        assertEquals(CloseRules.Crop(0, 0, 0, 0), CloseRules.coverCrop(0, 0, 100f, 100f))
    }

    @Test
    fun `an app with no icon on show goes into the middle of the screen`() {
        assertEquals(Rect(510f, 1170f, 570f, 1230f), CloseRules.middle(1080f, 2400f, 60f))
    }

    @Test
    fun `two keys are the same app when they are the same package in the same profile`() {
        assertTrue(CloseRules.sameApp("com.example.mail/.Main", "com.example.mail/.Compose"))
        assertTrue(CloseRules.sameApp("shortcut:com.example.mail/compose/new", "com.example.mail/.Main"))
        assertTrue(CloseRules.sameApp("work:com.example.mail/.Main", "work:com.example.mail/.Inbox"))
        assertFalse(CloseRules.sameApp("work:com.example.mail/.Main", "com.example.mail/.Main"))
        assertFalse(CloseRules.sameApp("com.example.mail/.Main", "com.example.maps/.Main"))
    }

    private val mail = "com.example.mail/.Main"
    private val maps = "com.example.maps/.Main"
    private val notes = "com.example.notes/.Main"

    @Test
    fun `the app Android was told about is the one closing, whatever else says otherwise`() {
        val pick = CloseRules.whoCloses(answered = mail, named = maps, seen = maps, opened = notes, remembered = notes)
        assertEquals(CloseRules.Pick(mail, CloseSource.Answered), pick)
    }

    @Test
    fun `then the one Android named, then the one the helper saw, ahead of the one Zenith opened`() {
        // Opened from a notification, or from the app Zenith opened, or switched to: the one in front.
        assertEquals(CloseRules.Pick(maps, CloseSource.Named), CloseRules.whoCloses(null, maps, notes, mail, mail))
        assertEquals(CloseRules.Pick(maps, CloseSource.Seen), CloseRules.whoCloses(null, null, maps, mail, mail))
    }

    @Test
    fun `named as the app Zenith opened, the key of the icon it was opened from is kept`() {
        // Android names the screen of it that was in front, which may not be the one its icon opens.
        val compose = "com.example.mail/.Compose"
        assertEquals(CloseRules.Pick(mail, CloseSource.Named), CloseRules.whoCloses(null, compose, null, mail, null))
        assertEquals(CloseRules.Pick(mail, CloseSource.Named), CloseRules.whoCloses(null, compose, null, null, mail))
        assertEquals(CloseRules.Pick(mail, CloseSource.Seen), CloseRules.whoCloses(null, null, compose, mail, null))
        // The work profile's copy of it is another app.
        val work = "work:com.example.mail/.Main"
        assertEquals(CloseRules.Pick(work, CloseSource.Named), CloseRules.whoCloses(null, work, null, mail, mail))
    }

    @Test
    fun `told nothing, the app Zenith opened on its card, then the last one it opened any way`() {
        assertEquals(CloseRules.Pick(mail, CloseSource.Opened), CloseRules.whoCloses(null, null, null, mail, maps))
        assertEquals(CloseRules.Pick(maps, CloseSource.Remembered), CloseRules.whoCloses(null, null, null, null, maps))
        // Nothing at all: an app Zenith knows nothing of, and the home screen comes in on its own.
        assertEquals(null, CloseRules.whoCloses(null, null, null, null, null))
    }

    @Test
    fun `Android's question names the app closing only if it was asked since Zenith was covered, and lately`() {
        assertTrue(CloseRules.namedFresh(at = 1_000, coveredAt = 500, now = 1_200))
        assertTrue(CloseRules.namedFresh(at = 1_000, coveredAt = 500, now = 1_000 + CloseRules.NAMED_FRESH_MS))
        // A Zenith started afresh is asked a second or more after it was shown.
        assertTrue(CloseRules.NAMED_FRESH_MS >= 2_000L)
        // Asked about an earlier visit, before this one covered Zenith.
        assertFalse(CloseRules.namedFresh(at = 400, coveredAt = 500, now = 1_200))
        assertFalse(CloseRules.namedFresh(at = 500, coveredAt = 500, now = 1_200))
        // Long ago, or a clock that has gone backwards.
        assertFalse(CloseRules.namedFresh(at = 1_000, coveredAt = 500, now = 1_001 + CloseRules.NAMED_FRESH_MS))
        assertFalse(CloseRules.namedFresh(at = 1_000, coveredAt = 500, now = 900))
    }

    @Test
    fun `an app that opened as the screen went off, closed after the unlock, is waited out like any other`() {
        // Covered with the screen on: an app.
        assertTrue(CloseRules.fromApp(coveredByApp = true, homeAt = 0, coveredAt = 500, known = false))
        // Covered with the screen off, then sent home with an app to close: it came up behind the lock.
        assertTrue(CloseRules.fromApp(coveredByApp = false, homeAt = 900, coveredAt = 500, known = true))
        // A plain unlock sends nothing home; a home press from before does not count.
        assertFalse(CloseRules.fromApp(coveredByApp = false, homeAt = 0, coveredAt = 500, known = true))
        assertFalse(CloseRules.fromApp(coveredByApp = false, homeAt = 400, coveredAt = 500, known = true))
        // Sent home with nothing Zenith knows of to close: the home screen is there at once.
        assertFalse(CloseRules.fromApp(coveredByApp = false, homeAt = 900, coveredAt = 500, known = false))
    }

    @Test
    fun `a phone that twice in a row never says the window got there is not told where icons are any more`() {
        assertTrue(CloseRules.trustsHandshake(0))
        // Once could be a close cut short.
        assertTrue(CloseRules.trustsHandshake(1))
        assertFalse(CloseRules.trustsHandshake(2))
        assertFalse(CloseRules.trustsHandshake(7))
        assertEquals(2, CloseRules.HANDSHAKE_MISSES)
    }

    @Test
    fun `a card held up for Android's close is let go of before long, whatever happens`() {
        val late = AndroidClose.Plan(atLeastMs = 600, atMostMs = 900, listens = true, cardFirst = true)
        assertEquals(900L + CloseRules.HOLD_SLACK_MS, CloseRules.holdCap(late))
        assertEquals(CloseRules.HOLD_SLACK_MS, CloseRules.holdCap(null))
        // Long enough for Android's word to be late, never so long the screen looks stuck.
        assertTrue(CloseRules.HOLD_SLACK_MS in 500L..3_000L)
    }

    @Test
    fun `a closing card is never kept from going up for long by its icon`() {
        // About a quarter of a second: a few frames, then its own colour.
        assertTrue(CloseRules.ICON_WAIT_MS in 100L..400L)
    }

    @Test
    fun `a card left up by an app that came over Zenith without covering it goes back into its icon`() {
        assertTrue(CloseRules.cameBackOver(away = false, opening = true, launched = true, settled = true))
        // Covered after all: it closes the usual way as Zenith comes forward.
        assertFalse(CloseRules.cameBackOver(away = true, opening = true, launched = true, settled = true))
        // Still growing, or the app not yet asked to open: its own check sees to it.
        assertFalse(CloseRules.cameBackOver(away = false, opening = true, launched = true, settled = false))
        assertFalse(CloseRules.cameBackOver(away = false, opening = true, launched = false, settled = true))
        // No card opening an app (one closing, or none).
        assertFalse(CloseRules.cameBackOver(away = false, opening = false, launched = true, settled = true))
    }

    @Test
    fun `which app a key opens`() {
        assertEquals("com.example.mail", CloseRules.packageOf("com.example.mail/com.example.mail.Main"))
        assertEquals("com.example.mail", CloseRules.packageOf("work:com.example.mail/com.example.mail.Main"))
        assertEquals("com.example.mail", CloseRules.packageOf("shortcut:com.example.mail/compose/new"))
        assertEquals("", CloseRules.packageOf("shortcut:broken"))
        assertTrue(CloseRules.isWork("work:com.example.mail/com.example.mail.Main"))
        assertTrue(!CloseRules.isWork("com.example.mail/com.example.mail.Main"))
        assertEquals("com.example.mail/.Main", CloseRules.keyOf("com.example.mail", ".Main", work = false))
        assertEquals("work:com.example.mail/.Main", CloseRules.keyOf("com.example.mail", ".Main", work = true))
    }
}
