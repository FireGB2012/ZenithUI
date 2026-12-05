package com.gabriel.zenithui.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

class HomeGeometryTest {

    /** Every grid a phone can end up with, at three densities, on pages that do not divide evenly. */
    private fun everyPage(check: (HomeGeometry) -> Unit) {
        for (density in listOf(2.0f, 2.625f, 3.5f)) {
            for (columns in 3..6) for (rows in 4..7) for (labels in listOf(true, false)) {
                for (widthDp in listOf(336f, 387.4f, 411f)) for (heightDp in listOf(560f, 657.3f, 720f)) {
                    check(HomeGeometry((widthDp * density).toInt(), (heightDp * density).toInt(), columns, rows, density, labels))
                }
            }
        }
    }

    /** The Pixel 10a's page: 1080 px less the page margins, at 2.625 px per dp, 4 by 5. */
    private val pixel = HomeGeometry(width = 1016, height = 1724, columns = 4, rows = 5, density = 2.625f, showLabels = true)

    /**
     * The Pixel 10a's page on the iPhone grid, 4 by 6, at 2.625 px per dp, as the emulator measured
     * it: its 1080 px screen less the page margins, 1017 px, and the 1785 px (680 dp) of its 2424
     * that the status bar, the Search band and the dock leave.
     */
    private val iphone = HomeGeometry(
        width = 1017, height = 1785, columns = 4, rows = 6, density = 2.625f, showLabels = true,
        rowRatio = HomeGeometry.IPHONE_ROW_RATIO,
    )

    @Test
    fun `every cell is the same size and the spare pixels are shared between the edges`() = everyPage { g ->
        assertEquals(g.width / g.columns, g.cellWidth)
        assertEquals(g.height / g.rows, g.rowHeight)
        assertEquals(g.cellWidth * g.columns, g.gridWidth)
        assertEquals(g.rowHeight * g.rows, g.gridHeight)
        assertTrue(g.originX >= 0 && g.width - g.gridWidth - g.originX * 2 in 0..1)
        assertTrue(g.originY >= 0 && g.height - g.gridHeight - g.originY * 2 in 0..1)
        assertEquals(g.rowHeight.toFloat(), g.unitHeight * ROW_UNITS, 0.001f)
    }

    @Test
    fun `an icon sits inside its cell with its label under it`() = everyPage { g ->
        val icon = g.iconFrame
        assertEquals(g.icon, icon.width)
        assertEquals(g.icon, icon.height)
        assertTrue(icon.left >= 0 && icon.right <= g.cellWidth)
        assertTrue(icon.top >= 0 && icon.bottom + g.label <= g.rowHeight)
        assertEquals(g.cellWidth, g.sideInset + g.icon + g.sideInsetEnd)
        assertEquals(g.rowHeight, g.topInset + g.icon + g.label + g.underInset)
    }

    @Test
    fun `a widget runs from icon edge to icon edge`() = everyPage { g ->
        for (spanX in 1..g.columns) {
            val widget = g.widgetFrame(spanX, 2 * ROW_UNITS)
            assertEquals(g.iconFrame.left, widget.left)
            assertEquals((spanX - 1) * g.cellWidth + g.iconFrame.right, widget.right)
        }
    }

    @Test
    fun `a widget runs from the top of its first icons to the bottom of its last icons`() = everyPage { g ->
        for (rows in 1..g.rows) {
            val widget = g.widgetFrame(2, rows * ROW_UNITS)
            assertEquals(g.iconFrame.top, widget.top)
            assertEquals((rows - 1) * g.rowHeight + g.iconFrame.bottom, widget.bottom)
        }
    }

    @Test
    fun `a widget's name sits in the strip under its last icons, as wide as the widget`() = everyPage { g ->
        for (spanX in 1..g.columns) for (rows in 1..g.rows) {
            val widget = g.widgetFrame(spanX, rows * ROW_UNITS)
            val name = g.widgetNameStrip(spanX, rows * ROW_UNITS)
            // Straight under the widget and as wide as it...
            assertEquals(widget.left, name.left)
            assertEquals(widget.right, name.right)
            assertEquals(widget.bottom, name.top)
            // ...in the strip the names of the icons beside it are written in, with the same gap
            // under it as under theirs.
            assertEquals((rows - 1) * g.rowHeight + g.iconFrame.bottom, name.top)
            assertEquals(g.label, name.height)
            assertEquals(g.underInset, rows * g.rowHeight - name.bottom)
            assertEquals(g.underWidget, rows * g.rowHeight - widget.bottom)
        }
    }

    @Test
    fun `with labels off a widget ends where its last icons end`() {
        val g = HomeGeometry(1016, 1724, 4, 5, 2.625f, showLabels = false)
        assertEquals(0, g.label)
        assertEquals(g.rowHeight + g.iconFrame.bottom, g.widgetFrame(2, 2 * ROW_UNITS).bottom)
    }

    @Test
    fun `a widget shorter than a row keeps its whole height`() {
        // Free placement only: a strip half a row tall.
        val strip = pixel.widgetFrame(4, 2)
        assertEquals(0, strip.top)
        assertEquals((2 * pixel.unitHeight).roundToInt(), strip.bottom)
        assertEquals(pixel.iconFrame.left, strip.left)
        // That leaves no room under it for a name.
        assertEquals(0, pixel.widgetNameStrip(4, 2).height)
    }

    @Test
    fun `on the iPhone grid a row is no taller than an iPhone's, a little over a column`() {
        // The page could give each of its six rows 297 px, 1.17 columns; an iPhone's rows are 1.09.
        assertEquals(254, iphone.cellWidth)
        assertEquals((254 * HomeGeometry.IPHONE_ROW_RATIO).roundToInt(), iphone.rowHeight)
        assertEquals(1.09f, iphone.rowHeight.toFloat() / iphone.cellWidth, 0.01f)
    }

    @Test
    fun `the iPhone grid sits at the top of the page with the room it does not need above the page dots`() {
        assertEquals(0, iphone.originY)
        assertEquals(iphone.rowHeight * 6, iphone.gridHeight)
        // 123 px, 47 dp, all of it under the last row, as an iPhone leaves it above its Search.
        assertEquals(1785 - 6 * iphone.rowHeight, iphone.height - iphone.gridHeight - iphone.originY)
        assertTrue(iphone.height - iphone.gridHeight > 100)
    }

    @Test
    fun `a 2x2 widget on the iPhone grid is square, as an iPhone's Small is`() {
        val small = iphone.widgetFrame(2, 2 * ROW_UNITS)
        assertTrue("${small.width} x ${small.height}", abs(small.width - small.height) <= 1)
        // Medium and Large come out in an iPhone's proportions too: 338 x 158 and 338 x 354 pt.
        val medium = iphone.widgetFrame(4, 2 * ROW_UNITS)
        assertEquals(338f / 158f, medium.width.toFloat() / medium.height, 0.05f)
        val large = iphone.widgetFrame(4, 4 * ROW_UNITS)
        assertEquals(354f / 338f, large.height.toFloat() / large.width, 0.03f)
    }

    @Test
    fun `an iPhone widget reaches a few dp past its icons at the sides and stays in its cells`() {
        val reach = iphone.widgetReach
        // Half of what a row is taller than a column: 11 px, about 4 dp, as an iPhone's widgets
        // stand a little wider than the icons above them.
        assertEquals((iphone.rowHeight - iphone.cellWidth) / 2, reach)
        assertTrue(reach in 1..(6 * 2.625f).toInt())
        for (spanX in 1..4) for (rows in 1..6) {
            val frame = iphone.widgetFrame(spanX, rows * ROW_UNITS)
            assertEquals(iphone.iconFrame.left - reach, frame.left)
            assertEquals((spanX - 1) * iphone.cellWidth + iphone.iconFrame.right + reach, frame.right)
            assertTrue(frame.left >= 0 && frame.right <= spanX * iphone.cellWidth)
            // Its name is as wide as it, in the strip the icons' names are in.
            val name = iphone.widgetNameStrip(spanX, rows * ROW_UNITS)
            assertEquals(frame.left, name.left)
            assertEquals(frame.right, name.right)
            assertEquals((rows - 1) * iphone.rowHeight + iphone.iconFrame.bottom, name.top)
        }
    }

    @Test
    fun `a page too short for iPhone rows keeps the rows it has, shared out as always`() {
        // A 360 x 740 dp phone's page: the rows it can hold are already shorter than an iPhone's.
        val short = HomeGeometry(
            width = 882, height = 1300, columns = 4, rows = 6, density = 2.625f, showLabels = true,
            rowRatio = HomeGeometry.IPHONE_ROW_RATIO,
        )
        assertEquals(1300 / 6, short.rowHeight)
        assertTrue(short.height - short.gridHeight - short.originY * 2 in 0..1)
        // Its rows are not taller than its columns, so its widgets reach no further than their icons.
        assertEquals(0, short.widgetReach)
    }

    @Test
    fun `only the iPhone grid on a phone asks for iPhone rows`() {
        assertEquals(HomeGeometry.IPHONE_ROW_RATIO, HomeGeometry.rowRatioFor("four", 4), 0f)
        // On a tablet "four" is Balanced, with Balanced's columns and rows.
        assertEquals(0f, HomeGeometry.rowRatioFor("four", 6), 0f)
        for (id in listOf("compact", "balanced", "roomy", "custom", "")) {
            assertEquals(0f, HomeGeometry.rowRatioFor(id, 4), 0f)
        }
    }

    @Test
    fun `every other grid fills its page and its widgets end at their icons`() = everyPage { g ->
        assertEquals(0, g.widgetReach)
        assertEquals(g.height / g.rows, g.rowHeight)
    }

    @Test
    fun `a super icon spans icon edge to icon edge and one row of it is an icon tall`() = everyPage { g ->
        val wide = g.superIconFrame(spanX = 2, rowsTall = 1)
        assertEquals(g.iconFrame.left, wide.left)
        assertEquals(g.cellWidth + g.iconFrame.right, wide.right)
        assertEquals(g.iconFrame.top, wide.top)
        assertEquals(g.iconFrame.bottom, wide.bottom)
        // Two by two sits between the top of its first icons and the bottom of its last.
        val square = g.superIconFrame(spanX = 2, rowsTall = 2)
        assertTrue(square.top >= g.iconFrame.top && square.bottom <= g.rowHeight + g.iconFrame.bottom)
        assertTrue(square.height <= square.width)
    }

    @Test
    fun `a dock with one app for each column stands under the columns`() = everyPage { g ->
        for (index in 0 until g.columns) {
            assertEquals(index * g.cellWidth + g.iconFrame.left, g.dockIconLeft(index, g.columns))
        }
    }

    @Test
    fun `a smaller dock shares the whole bar out equally between its apps`() = everyPage { g ->
        for (count in 1 until g.columns) {
            val lefts = (0 until count).map { g.dockIconLeft(it, count) }
            // The bar is the grid's width whatever it holds: each app stands in the middle of
            // its share of that, give or take a pixel of rounding.
            lefts.forEachIndexed { index, left ->
                assertEquals((index + 0.5f) * g.gridWidth / count, left + g.icon / 2f, 1f)
            }
            // So they are as far from the left edge as from the right...
            assertTrue(abs(lefts.first() - (g.gridWidth - lefts.last() - g.icon)) <= 1)
            // ...and further apart than the columns above them, not huddled on the same spacing.
            lefts.zipWithNext().forEach { (a, b) -> assertTrue("$count apps on ${g.columns} columns", b - a > g.cellWidth) }
        }
    }

    @Test
    fun `a single app stands in the middle of the bar`() = everyPage { g ->
        assertTrue(abs(g.dockIconLeft(0, 1) + g.icon / 2f - g.gridWidth / 2f) <= 1f)
    }

    /** The screen a page [g] is laid out on: the home screen and its previews stand it 12 dp in from each side. */
    private fun screenOf(g: HomeGeometry): Int = g.width + 2 * (12f * g.density).roundToInt()

    /**
     * What can be seen of each place in a dock in [style] with [apps] apps on a screen [screen] wide,
     * from its left edge to its right: each app's icon, and after them the Search key's glass, which
     * stands in the middle of its place.
     */
    private fun HomeGeometry.dockGlass(style: String, apps: Int, screen: Int): List<Pair<Int, Int>> {
        val size = dockIcon(apps, screen)
        val key = HomeGeometry.dockKey(size)
        return (0..apps).map { index ->
            val left = dockIconX(style, index, apps, screen)
            if (index < apps) left to left + size else (left + (size - key) / 2).let { it to it + key }
        }
    }

    @Test
    fun `dock icons are the page's size whenever there is a column for each app and the Search key`() = everyPage { g ->
        for (apps in 0 until g.columns) assertEquals(g.icon, g.dockIcon(apps, screenOf(g)))
    }

    @Test
    fun `a dock with more places than columns shares its slab out evenly, the Search key last`() = everyPage { g ->
        val screen = screenOf(g)
        val slab = HomeGeometry.dockSlabWidth("glass", 0, screen, 0, g.density)
        val slabLeft = (screen - slab) / 2
        // From a full dock, an app for each column and the key after them, to the most it takes.
        for (apps in g.columns..LayoutBuilder.dockLimit(g.columns)) {
            val size = g.dockIcon(apps, screen)
            val glass = g.dockGlass("glass", apps, screen)
            // Never bigger than the page's icons...
            assertTrue("$apps apps on ${g.columns} columns: $size against ${g.icon}", size in 1..g.icon)
            // ...with the same gap between any two, the icons and the key's smaller glass alike, as
            // at either end of the slab, give or take a pixel...
            val gaps = glass.zipWithNext { a, b -> b.first - a.second } +
                (glass.first().first - slabLeft) + (slabLeft + slab - glass.last().second)
            assertTrue("$apps apps on ${g.columns} columns: gaps $gaps", gaps.max() - gaps.min() <= 1)
            // ...and that gap a fifth of an icon or more, so they never crowd.
            assertTrue("$apps apps on ${g.columns} columns: gaps $gaps", gaps.min() >= (HomeGeometry.DOCK_GAP_SHARE * size).toInt() - 1)
            // Icons only, and a full floating dock, stand them in the same places.
            val lefts = (0..apps).map { g.dockIconX("glass", it, apps, screen) }
            for (style in listOf("none", "floating")) assertEquals(lefts, (0..apps).map { g.dockIconX(style, it, apps, screen) })
        }
    }

    @Test
    fun `four apps and the Search key keep nearly the page's icon size on a phone like Gabriel's`() {
        // The Galaxy A55's iPhone grid: its 1080 px at 2.8125 px a dp, 34 px in from each side.
        val a55 = HomeGeometry(
            width = 1012, height = 1700, columns = 4, rows = 6, density = 2.8125f, showLabels = true,
            rowRatio = HomeGeometry.IPHONE_ROW_RATIO,
        )
        val size = a55.dockIcon(4, 1080)
        // A little smaller than the page's icons, and no more than that...
        assertTrue("$size against ${a55.icon}", size < a55.icon && size >= 0.92f * a55.icon)
        // ...over 10 dp apart, the key's glass too...
        val glass = a55.dockGlass("glass", 4, 1080)
        glass.zipWithNext().forEach { (a, b) -> assertTrue("$glass", b.first - a.second >= 10f * a55.density) }
        // ...and the apps a little closer together than the columns.
        glass.take(4).zipWithNext().forEach { (a, b) -> assertTrue("$glass", b.first - a.first < a55.cellWidth) }
    }

    @Test
    fun `the Search key is a round key smaller than an app, in the dock's last place`() = everyPage { g ->
        val screen = screenOf(g)
        for (style in listOf("glass", "floating", "none")) for (apps in 0..LayoutBuilder.dockLimit(g.columns)) {
            val size = g.dockIcon(apps, screen)
            // A key, not one more app: smaller than the icons beside it, and not by much.
            val key = HomeGeometry.dockKey(size)
            assertTrue(key < size && key > size / 2)
            // After every app, with a gap before it...
            val glass = g.dockGlass(style, apps, screen)
            val keyGlass = glass.last()
            for (index in 0 until apps) assertTrue("$style, $apps apps: $glass", glass[index].second < keyGlass.first)
            // ...and on the slab, as is the square it is laid out in.
            val slab = HomeGeometry.dockSlabWidth(style, apps, screen, size, g.density)
            val slabLeft = (screen - slab) / 2
            val place = g.dockIconX(style, apps, apps, screen)
            assertTrue("$style, $apps apps: $glass", keyGlass.first >= slabLeft && keyGlass.second <= slabLeft + slab)
            assertTrue("$style, $apps apps: $place", place >= slabLeft && place + size <= slabLeft + slab)
        }
    }

    @Test
    fun `an empty dock keeps the Search key at its end, under the page's last column`() = everyPage { g ->
        val screen = screenOf(g)
        val pageLeft = (screen - g.width) / 2 + g.originX
        for (style in listOf("glass", "floating", "none")) {
            assertEquals(pageLeft + (g.columns - 1) * g.cellWidth + g.iconFrame.left, g.dockIconX(style, 0, 0, screen))
            // The whole slab, for the words asking for an app.
            assertEquals(screen - 2 * (10f * g.density).roundToInt(), HomeGeometry.dockSlabWidth(style, 0, screen, g.icon, g.density))
        }
    }

    @Test
    fun `with no dock the Search key stands in the band, under the page's last column`() = everyPage { g ->
        val screen = screenOf(g)
        val key = (HomeGeometry.SEARCH_BAND_KEY_DP * g.density).roundToInt()
        val pageLeft = (screen - g.width) / 2 + g.originX
        assertEquals(pageLeft + (g.columns - 0.5f) * g.cellWidth, g.bandKeyX(screen, key) + key / 2f, 1f)
    }

    @Test
    fun `a grid saved with no columns or rows does not divide by nothing`() {
        val broken = HomeGeometry(1016, 1724, columns = 0, rows = 0, density = 2.625f, showLabels = true)
        assertTrue(broken.cellWidth > 0 && broken.rowHeight > 0)
        assertTrue(broken.icon > 0)
    }

    @Test
    fun `a page with less room than its rows still starts its grid inside it`() {
        // Android can measure the page at next to nothing for a frame, in a small window or split
        // screen. The iPhone grid kept its rows a pixel tall all the same and stood them above the
        // page, and the home screen crashed on the padding below nothing (4.0.2, Play Console).
        for (ratio in listOf(0f, HomeGeometry.IPHONE_ROW_RATIO)) {
            for (width in 0..8) for (height in 0..8) {
                val g = HomeGeometry(width, height, columns = 4, rows = 6, density = 2.625f, showLabels = true, rowRatio = ratio)
                assertTrue("$width x $height, row ratio $ratio: ${g.originX}, ${g.originY}", g.originX >= 0 && g.originY >= 0)
            }
        }
    }

    @Test
    fun `the floating dock has room for the biggest icon, and the band for the Search key`() {
        // Neither follows the page, so they are sized for the biggest icon a page can have. A dock
        // that shrank with icons shrinking to fit cramped rows would hand the page more room, the
        // icons would grow again, and the two would chase each other on every frame.
        val biggest = HomeGeometry.iconSizeDp(Float.MAX_VALUE, Float.MAX_VALUE, showLabels = true)
        assertEquals(78f, biggest, 0f)
        // Larger icons, with no names, are no bigger than that at their biggest, so the dock holds them too.
        assertEquals(biggest, HomeGeometry.iconSizeDp(Float.MAX_VALUE, Float.MAX_VALUE, showLabels = false), 0f)
        assertTrue(HomeGeometry.DOCK_HEIGHT_DP >= biggest + 2 * 12f)
        assertTrue(HomeGeometry.DOCK_CORNER_DP <= HomeGeometry.DOCK_HEIGHT_DP / 2)
        // With no dock the key stands in the band, with room round it.
        assertTrue(HomeGeometry.SEARCH_BAND_KEY_DP <= HomeGeometry.SEARCH_BAND_DP - 2 * 4f)
    }

    /** Three phones: the Pixel 10a, a small one and a large one, each screen's width and density. */
    private val screens = listOf(1080 to 2.625f, 720 to 2f, 1440 to 3.5f)

    @Test
    fun `the glass dock spans the screen less its insets`() {
        for ((screen, density) in screens) {
            val icon = (65.8f * density).roundToInt()
            val inset = (10f * density).roundToInt()
            // However many apps it holds, as on an iPhone.
            for (icons in 0..6) {
                assertEquals(screen - 2 * inset, HomeGeometry.dockSlabWidth("glass", icons, screen, icon, density))
            }
        }
    }

    @Test
    fun `a floating dock hugs its apps and the Search key while they are fewer than four`() {
        for ((screen, density) in screens) {
            val icon = (65.8f * density).roundToInt()
            val glass = HomeGeometry.dockSlabWidth("glass", 4, screen, icon, density)
            fun floating(apps: Int) = HomeGeometry.dockSlabWidth("floating", apps, screen, icon, density)
            // One app or two and the key: it closes up round them, and grows with each one more...
            assertTrue(floating(1) < floating(2) && floating(2) < glass)
            // ...it is never wider than the glass dock, and three apps and the key are a full one...
            for (apps in 0..6) assertTrue(floating(apps) <= glass)
            for (apps in 3..6) assertEquals(glass, floating(apps))
            // ...as is an empty one, which needs the room for the words asking for an app.
            assertEquals(glass, floating(0))
            // Icons only draws no pane: this is the row its icons stand in, the glass dock's.
            for (apps in 0..6) assertEquals(glass, HomeGeometry.dockSlabWidth("none", apps, screen, icon, density))
        }
    }

    @Test
    fun `with a place for each column, the apps and the Search key stand under the page's columns`() = everyPage { g ->
        val screen = screenOf(g)
        val pageLeft = (screen - g.width) / 2 + g.originX
        // An app for every column but the last, and the key under that one. Floating closes up round
        // fewer than four, so it only spans the screen with three apps or more.
        val apps = g.columns - 1
        val styles = if (apps + 1 >= HomeGeometry.DOCK_APPS) listOf("glass", "none", "floating") else listOf("glass", "none")
        for (style in styles) for (index in 0..apps) {
            assertEquals(pageLeft + index * g.cellWidth + g.iconFrame.left, g.dockIconX(style, index, apps, screen))
        }
        // With fewer, the glass dock and Icons only share the page's width out between them as before,
        // the key in the last share.
        for (fewer in 1 until apps) for (index in 0..fewer) {
            assertEquals(pageLeft + g.dockIconLeft(index, fewer + 1), g.dockIconX("glass", index, fewer, screen))
            assertEquals(pageLeft + g.dockIconLeft(index, fewer + 1), g.dockIconX("none", index, fewer, screen))
        }
    }

    @Test
    fun `a floating dock closes up round its apps and the Search key, with an even margin all round`() {
        // The Pixel 10a's iPhone grid as the home screen lays it out, 32 px in from each side.
        val g = HomeGeometry(width = 1080 - 2 * 32, height = 1820, columns = 4, rows = 6, density = 2.625f, showLabels = true)
        val margin = ((HomeGeometry.DOCK_HEIGHT_DP * g.density).roundToInt() - g.icon) / 2
        val gaps = HashSet<Int>()
        for (apps in 1..2) {
            val size = g.dockIcon(apps, 1080)
            val slab = HomeGeometry.dockSlabWidth("floating", apps, 1080, size, g.density)
            val slabLeft = (1080 - slab) / 2
            val glass = g.dockGlass("floating", apps, 1080)
            // Its ends are as far from its first app and from the key's glass as its top and bottom
            // are from its icons, give or take a pixel...
            assertEquals(margin.toFloat(), (glass.first().first - slabLeft).toFloat(), 1f)
            assertEquals(margin.toFloat(), (slabLeft + slab - glass.last().second).toFloat(), 1f)
            // ...and its apps and the key stand side by side, never touching, the same gap between
            // any two however many there are.
            glass.zipWithNext().forEach { (a, b) ->
                assertTrue(b.first > a.second)
                gaps += b.first - a.second
            }
        }
        assertEquals(1, gaps.size)
        // Three apps and the key are a full floating dock, the glass dock, under the columns.
        for (index in 0..3) assertEquals(g.dockIconX("glass", index, 3, 1080), g.dockIconX("floating", index, 3, 1080))
    }

    @Test
    fun `the page's left and right lines are the outer icon edges`() = everyPage { g ->
        assertEquals(g.iconFrame.left, g.leftLine)
        assertEquals((g.columns - 1) * g.cellWidth + g.iconFrame.right, g.rightLine)
    }

    @Test
    fun `icons are nearly three quarters of a cell, between 56 and 78 dp`() {
        // Bigger than an iPhone's, as asked: 0.72 of a column, 69.7 dp of the Pixel 10a's 96.8 dp
        // columns, where they were 0.64 and 61.9 dp...
        assertEquals(0.72f * iphone.cellWidth / iphone.density, iphone.iconDp, 0.001f)
        assertEquals(183, iphone.icon)
        // ...and never less than 56 dp or more than 78...
        assertEquals(56f, HomeGeometry.iconSizeDp(70f, 131f, showLabels = true), 0.001f)
        assertEquals(78f, HomeGeometry.iconSizeDp(120f, 180f, showLabels = true), 0.001f)
        // ...never so tall that the label is pushed out of the row, where with labels off the row
        // gives the icon that room back...
        assertEquals(48f, HomeGeometry.iconSizeDp(96.8f, 80f, showLabels = true), 0.001f)
        assertEquals(80f - 4f - 8f, HomeGeometry.iconSizeDp(96.8f, 80f, showLabels = false), 0.001f)
        // ...and never wider than its cell less a margin.
        assertEquals(48f, HomeGeometry.iconSizeDp(56f, 131f, showLabels = true), 0.001f)
    }

    @Test
    fun `larger icons, with no names, are larger`() {
        // As an iPhone's Large icons are: they take the room their names had, 0.8 of a column,
        // 77.4 dp on the Pixel 10a's iPhone grid against 69.7 with names.
        val large = HomeGeometry(
            width = 1017, height = 1785, columns = 4, rows = 6, density = 2.625f, showLabels = false,
            rowRatio = HomeGeometry.IPHONE_ROW_RATIO,
        )
        assertEquals(0.8f * large.cellWidth / large.density, large.iconDp, 0.001f)
        assertTrue(large.icon > iphone.icon)
        // Every page still has room for them: the same rules as with names hold without.
        everyPage { g ->
            if (!g.showLabels) {
                val named = HomeGeometry(g.width, g.height, g.columns, g.rows, g.density, showLabels = true)
                assertTrue(g.icon >= named.icon)
            }
        }
    }

    @Test
    fun `the drawer's icons are bigger where it has the room, and never smaller than they were`() {
        // Four across a 411 dp phone, less the drawer's margins: 0.68 of a column, 64.4 dp.
        assertEquals(0.68f * 94.75f, HomeGeometry.drawerIconDp(94.75f), 0.001f)
        // Five or six across keep the 60 dp they always had...
        assertEquals(60f, HomeGeometry.drawerIconDp(75.8f), 0f)
        assertEquals(60f, HomeGeometry.drawerIconDp(63f), 0f)
        // ...and on a tablet's wide columns they stop at 68.
        assertEquals(68f, HomeGeometry.drawerIconDp(160f), 0f)
    }

    @Test
    fun `the drawer's icons are drawn ahead at exactly the size the drawer asks for them`() {
        // Four across a 411 dp phone: its columns less the 16 dp margins each side.
        assertEquals(HomeGeometry.drawerIconDp((411f - 32f) / 4), HomeGeometry.drawerIconDpIn(411f, 4), 0f)
        // In pixels as Compose rounds a dp: 64.43 dp at 2.625 px a dp is 169 px.
        val dp = HomeGeometry.drawerIconDpIn(411f, 4)
        assertEquals((dp * 2.625f).roundToInt(), HomeGeometry.drawerIconPx(411f, 4, 2.625f))
        // Never smaller or bigger than an icon is ever drawn at, and no crash with no columns yet.
        assertEquals(48, HomeGeometry.iconPx(10f, 1f))
        assertEquals(288, HomeGeometry.iconPx(68f, 6f))
        assertTrue(HomeGeometry.drawerIconPx(411f, 0, 2.625f) in 48..288)
    }
}
