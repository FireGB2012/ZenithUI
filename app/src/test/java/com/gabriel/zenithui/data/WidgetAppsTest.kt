package com.gabriel.zenithui.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** The gallery's From your apps card, near the top of Widgets: what it says and whose icons it shows. */
class WidgetAppsTest {

    @Test
    fun `it says how many widgets there are from how many apps`() {
        assertEquals("34 widgets from 12 of your apps.", WidgetApps.line(apps = 12, widgets = 34))
        assertEquals("2 widgets from 2 of your apps.", WidgetApps.line(apps = 2, widgets = 2))
    }

    @Test
    fun `one app, or one widget, is said as one`() {
        assertEquals("3 widgets from one of your apps.", WidgetApps.line(apps = 1, widgets = 3))
        assertEquals("1 widget from one of your apps.", WidgetApps.line(apps = 1, widgets = 1))
    }

    @Test
    fun `before the apps are counted, and when none has any, it still says what it is`() {
        assertEquals("The widgets your other apps offer.", WidgetApps.line(apps = null, widgets = 0))
        assertEquals("None of your apps offers a widget yet.", WidgetApps.line(apps = 0, widgets = 0))
    }

    @Test
    fun `the icons are of the apps with the most widgets, A to Z among equals`() {
        // A to Z, as the list below has them, each with how many widgets it offers.
        val apps = listOf("Calendar" to 6, "Chrome" to 3, "Clock" to 5, "Gmail" to 1, "Google" to 8, "Spotify" to 1, "Weather" to 3)
        assertEquals(listOf("Google", "Calendar", "Clock", "Chrome"), WidgetApps.faces(apps, { it.second }).map { it.first })
    }

    @Test
    fun `fewer apps than icons shows them all, and none shows none`() {
        val apps = listOf("Gmail" to 1, "Spotify" to 2)
        assertEquals(listOf("Spotify", "Gmail"), WidgetApps.faces(apps, { it.second }).map { it.first })
        assertEquals(emptyList<Pair<String, Int>>(), WidgetApps.faces(emptyList<Pair<String, Int>>(), { it.second }))
        assertEquals(1, WidgetApps.faces(apps, { it.second }, most = 1).size)
    }
}
