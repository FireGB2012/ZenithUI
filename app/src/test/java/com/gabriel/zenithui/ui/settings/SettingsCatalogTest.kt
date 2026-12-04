package com.gabriel.zenithui.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCatalogTest {

    private fun found(query: String): List<String> = SettingsCatalog.search(query).map { it.id }

    @Test
    fun `every option has an id of its own`() {
        val ids = SettingsCatalog.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `every page has something on it`() {
        SettingsPage.entries.forEach { page ->
            assertTrue(page.name, SettingsCatalog.on(page).isNotEmpty())
        }
        assertEquals(SettingsCatalog.entries.size, SettingsPage.entries.sumOf { SettingsCatalog.on(it).size })
    }

    @Test
    fun `an option is found by its own title, and comes first`() {
        SettingsCatalog.entries.forEach { entry ->
            assertEquals(entry.title, entry.id, found(entry.title).firstOrNull())
            // However it is typed.
            assertEquals(entry.title, entry.id, found("  ${entry.title.uppercase()} ").firstOrNull())
        }
    }

    @Test
    fun `the top line, the page dots and the search bar are not offered any more`() {
        // The home screen no longer draws them. Their settings are kept, for old backups and
        // Looks, but there is nothing in Settings to find or change.
        val ids = SettingsCatalog.entries.map { it.id }
        listOf("header", "indicator", "searchBar").forEach { assertTrue(it, it !in ids) }
        assertTrue("header" !in found("greeting"))
        assertTrue("indicator" !in found("page dots"))
        assertTrue("searchBar" !in found("search bar"))
    }

    @Test
    fun `an option is found by the start of a word`() {
        assertEquals("wallpaper", found("wall").first())
        assertTrue("iconShape" in found("sha"))
        // Not by the middle of one.
        assertTrue("wallpaper" !in found("paper"))
    }

    @Test
    fun `an option is found by other words for it`() {
        assertEquals("appearance", found("dark").first())
        assertEquals("appearance", found("night").first())
        assertEquals("haptics", found("vibrate").first())
        assertEquals("keepLoaded", found("battery").first())
        assertEquals("performance", found("lag").first())
        assertEquals("performance", found("fps").first())
        assertEquals("performance", found("smooth").first())
        assertEquals("reset", found("start over").first())
    }

    @Test
    fun `a title that matches comes before a keyword that does`() {
        val glass = found("glass")
        assertEquals("glass", glass.first())
        assertTrue("openAnimation" in glass)
    }

    @Test
    fun `a page's name finds what is on it`() {
        val motion = found("motion")
        SettingsCatalog.on(SettingsPage.Motion).forEach { assertTrue(it.id, it.id in motion) }
    }

    @Test
    fun `every word typed has to match`() {
        assertEquals(listOf("iconPack"), found("icon pack"))
        assertEquals(emptyList<String>(), found("icon zzz"))
    }

    @Test
    fun `nothing typed, or nothing like it, finds nothing`() {
        assertEquals(emptyList<String>(), found(""))
        assertEquals(emptyList<String>(), found("   "))
        assertEquals(emptyList<String>(), found("zzz"))
    }

    @Test
    fun `only Zenith Plus opens a sheet, and it is in the catalog all the same`() {
        assertEquals(listOf(SettingsPage.Plus), SettingsPage.entries.filter { it.opensSheet })
        assertEquals("plus", found("subscription").first())
    }

    @Test
    fun `Aura is a page of its own, and what is on it can be searched for`() {
        assertEquals("aura", found("streak").first())
        assertEquals("auraCode", found("share").first())
        assertEquals("auraRedeem", found("redeem").first())
        assertEquals("auraLevels", found("level").first())
        assertTrue("auraLevels" in found("unlock"))
        assertEquals("auraFlame", found("flame colour").first())
        assertEquals("auraShop", found("spend").first())
        assertTrue("auraShop" in found("buy"))
        assertTrue("auraShop" in found("plus day"))
        SettingsCatalog.on(SettingsPage.Aura).forEach { assertTrue(it.id, it.id.startsWith("aura")) }
    }

    @Test
    fun `advanced animation settings is a page of Motion, and what is on it can be searched for`() {
        // The way in is on the Motion page, and found by what people call it.
        assertEquals(SettingsPage.Motion, SettingsCatalog.entries.first { it.id == "advancedMotion" }.page)
        assertEquals("advancedMotion", found("advanced").first())
        assertTrue("advancedMotion" in found("tuning"))
        // What is on the page itself.
        assertEquals("motionStyle", found("preset").first())
        assertEquals("motionSpeed", found("animation speed").first())
        assertEquals("motionClose", found("landing").first())
        assertEquals("motionHome", found("zoom").first())
        assertTrue("motionOpen" in found("stiffness") && "motionClose" in found("damping"))
        // Coming home's own numbers, found after the choice of how it comes.
        assertEquals(listOf("arrival", "motionArrive"), found("coming home"))
        assertTrue("motionArrive" in found("wave") && "arrival" in found("liquid"))
        SettingsCatalog.on(SettingsPage.AdvancedMotion).forEach { assertTrue(it.id, it.id.startsWith("motion")) }
    }

    @Test
    fun `the themes are found by name, and so is your favourite`() {
        listOf("theme", "liquid glass", "aurora", "frost", "clean", "favourite", "favorite").forEach {
            assertEquals(it, "theme", found(it).first())
        }
        assertEquals(SettingsPage.Theme, SettingsCatalog.entries.first { it.id == "theme" }.page)
    }

    @Test
    fun `the Notch's size and position are found by what people would call them`() {
        assertEquals("islandFit", found("notch size").first())
        assertEquals("islandFit", found("notch position").first())
        assertTrue("islandFit" in found("nudge"))
        assertEquals(SettingsPage.Island, SettingsCatalog.entries.first { it.id == "islandFit" }.page)
    }

    @Test
    fun `the Notch's style and its drop are found by what people would call them`() {
        assertEquals("islandStyle", found("notch glass").first())
        assertEquals("islandStyle", found("notch black").first())
        assertEquals("islandDrop", found("notch tap").first())
        assertEquals("islandDrop", found("notch drop").first())
        // Liquid Glass is still the theme first.
        assertEquals("theme", found("liquid glass").first())
        listOf("islandStyle", "islandDrop").forEach { id -> assertEquals(SettingsPage.Island, SettingsCatalog.entries.first { it.id == id }.page) }
    }

    @Test
    fun `the account and its backup are found when the build has a server`() {
        assertEquals("account", SettingsCatalog.search("sign in").first().id)
        assertTrue("account" in SettingsCatalog.search("google").map { it.id })
        assertEquals("accountDelete", SettingsCatalog.search("delete account").first().id)
        assertEquals(listOf("cloudBackup", "cloudRestore"), SettingsCatalog.search("cloud").map { it.id })
        assertEquals(SettingsPage.Backup, SettingsCatalog.search("cloud").first().page)
    }

    @Test
    fun `a build with no server has no account to find, and nothing else goes missing`() {
        assertEquals(emptyList<SettingsEntry>(), SettingsCatalog.search("sign in", server = false))
        assertEquals(emptyList<SettingsEntry>(), SettingsCatalog.search("cloud", server = false))
        assertEquals(emptyList<SettingsEntry>(), SettingsCatalog.on(SettingsPage.Account, server = false))
        // What was there before accounts is found either way.
        assertEquals(listOf("backup", "restore", "reset"), SettingsCatalog.on(SettingsPage.Backup, server = false).map { it.id })
        assertEquals("backup", SettingsCatalog.search("back up", server = false).first().id)
        assertEquals(SettingsCatalog.search("haptics"), SettingsCatalog.search("haptics", server = false))
    }

    @Test
    fun `a copy of Zenith without an accessibility helper has no row for it to find, and nothing else goes missing`() {
        val none = emptySet<Helper>()
        assertEquals(emptyList<SettingsEntry>(), SettingsCatalog.search("lock helper", helpers = none))
        assertEquals(emptyList<SettingsEntry>(), SettingsCatalog.search("app pictures", helpers = none))
        assertTrue("lockHelper" !in SettingsCatalog.on(SettingsPage.Gestures, helpers = none).map { it.id })
        assertTrue("appPictures" !in SettingsCatalog.on(SettingsPage.Motion, helpers = none).map { it.id })
        // One without the other: each row goes with its own helper.
        assertEquals("lockHelper", SettingsCatalog.search("lock helper", helpers = setOf(Helper.Lock)).first().id)
        assertEquals(emptyList<SettingsEntry>(), SettingsCatalog.search("app pictures", helpers = setOf(Helper.Lock)))
        assertEquals("appPictures", SettingsCatalog.search("app pictures", helpers = setOf(Helper.Pictures)).first().id)
        // With both, as before; and what needs neither is found either way.
        assertEquals("lockHelper", SettingsCatalog.search("lock helper").first().id)
        assertEquals("appPictures", SettingsCatalog.search("app pictures").first().id)
        assertEquals(SettingsCatalog.search("haptics"), SettingsCatalog.search("haptics", helpers = none))
        assertEquals(SettingsCatalog.on(SettingsPage.Home), SettingsCatalog.on(SettingsPage.Home, helpers = none))
    }
}
