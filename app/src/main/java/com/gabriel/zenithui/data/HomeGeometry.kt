package com.gabriel.zenithui.data

import kotlin.math.roundToInt

/** A rectangle in whole pixels, measured from the top left corner of whatever it sits in. */
data class PxRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

/**
 * Where everything on a home page sits, in whole pixels. The page, the drop hint, the resize
 * outline, the names under widgets and the dock all ask the same object, so two edges that should
 * meet are one number rather than two roundings of it.
 *
 * Every cell is the same whole number of pixels wide and every row the same number tall. Pixels
 * left over when the page does not divide evenly are shared between the outer edges ([originX],
 * [originY]) rather than making some cells a pixel bigger than their neighbours.
 *
 * The iPhone grid ([rowRatio]) is the exception: its rows are never taller than an iPhone's, so on
 * a tall phone it stands at the top of the page, as an iPhone's does, and the room it does not need
 * is left under its last row, above the page dots.
 */
class HomeGeometry(
    /** The page area in pixels: the screen less the page's own margins. */
    val width: Int,
    val height: Int,
    val columns: Int,
    val rows: Int,
    /** Pixels per dp. */
    val density: Float,
    val showLabels: Boolean,
    /**
     * The tallest a row may be, as a multiple of a column's width, or 0 for as tall as the page
     * allows. The iPhone grid passes [IPHONE_ROW_RATIO] ([rowRatioFor]).
     */
    val rowRatio: Float = 0f,
) {
    // A page always has at least one column and one row: a saved value of nothing, from a damaged
    // backup, must not stop the home screen from being drawn at all.
    val cellWidth: Int = width / columns.coerceAtLeast(1)

    /** As tall as the page allows a row to be. */
    private val fullRow: Int = height / rows.coerceAtLeast(1)

    val rowHeight: Int =
        if (rowRatio > 0f) minOf(fullRow, (cellWidth * rowRatio).roundToInt()).coerceAtLeast(1) else fullRow

    /** A row unit, a quarter of a row. Only free placement puts anything between rows. */
    val unitHeight: Float = rowHeight / ROW_UNITS.toFloat()

    val gridWidth: Int = cellWidth * columns
    val gridHeight: Int = rowHeight * rows

    /**
     * The grid's top left corner inside the page area. Rows kept to an iPhone's height stand at
     * the top, with what is left under them. A page with fewer pixels than rows, as Android can
     * measure it for a frame, still has its grid start inside it: the home page pads by these, and
     * padding below nothing throws.
     */
    val originX: Int = ((width - gridWidth) / 2).coerceAtLeast(0)
    val originY: Int = (if (rowHeight < fullRow) 0 else (height - gridHeight) / 2).coerceAtLeast(0)

    /** The icon size in dp, as it is handed to an icon, and the pixels that comes to. */
    val iconDp: Float = iconSizeDp(cellWidth / density, rowHeight / density, showLabels)
    val icon: Int = (iconDp * density).roundToInt()

    /** The strip a label is written in under an icon; nothing when labels are off. */
    val label: Int = if (showLabels) (LABEL_DP * density).roundToInt() else 0

    /** From a cell's left edge to its icon, and from the icon to the cell's right edge. */
    val sideInset: Int = ((cellWidth - icon) / 2).coerceAtLeast(0)
    val sideInsetEnd: Int = (cellWidth - icon - sideInset).coerceAtLeast(0)

    /** From a row's top edge to its icons. */
    val topInset: Int = ((rowHeight - icon - label) / 2).coerceAtLeast(0)

    /** From the bottom of a row's labels to the bottom edge of the row. */
    val underInset: Int = (rowHeight - topInset - icon - label).coerceAtLeast(0)

    /**
     * From the bottom of a widget a whole number of rows tall to the bottom edge of its last row:
     * the strip its name is written in, and the gap under that.
     */
    val underWidget: Int = label + underInset

    /** Where an icon is drawn inside its own cell. */
    val iconFrame: PxRect = PxRect(sideInset, topInset, sideInset + icon, topInset + icon)

    /**
     * How far a widget on the iPhone grid reaches past the icons at its sides: half of what a row
     * is taller than a column is wide, a few dp, as an iPhone's widgets stand a little wider than
     * the icons above them. That makes one two icons across and two down exactly square, as an
     * iPhone's Small is, and Medium and Large come out in an iPhone's proportions too. On every
     * other grid widgets end at their icons' edges, so this is nothing.
     */
    val widgetReach: Int =
        if (rowRatio > 0f) ((rowHeight - cellWidth) / 2).coerceIn(0, minOf(sideInset, sideInsetEnd)) else 0

    /** The page's left line, the left edge of the first column's icons, from the grid's left edge. */
    val leftLine: Int get() = sideInset

    /** The page's right line, the right edge of the last column's icons, from the grid's left edge. */
    val rightLine: Int get() = gridWidth - sideInsetEnd

    /**
     * Where a widget [spanX] columns wide and [spanY] row units tall is drawn inside the cells it
     * covers: from the left edge of the icon in its first column to the right edge of the icon in
     * its last (and on the iPhone grid [widgetReach] further each side), and from the top of the
     * icons in its first row to the bottom of the icons in its last, as on an iPhone. Its name goes
     * under it in the strip the icons beside it have theirs in ([widgetNameStrip]). One shorter
     * than a row, which only free placement allows, keeps its whole height.
     */
    fun widgetFrame(spanX: Int, spanY: Int): PxRect {
        val bottom = (spanY * unitHeight).roundToInt()
        val left = sideInset - widgetReach
        val right = spanX * cellWidth - sideInsetEnd + widgetReach
        return if (spanY >= ROW_UNITS) {
            PxRect(left, topInset, right, bottom - underWidget)
        } else {
            PxRect(left, 0, right, bottom)
        }
    }

    /**
     * Where a widget's name is written, inside the cells the widget covers: straight under its
     * [widgetFrame] and as wide as it, in the same strip as the names of the icons in its last
     * row, so the gap under it is the gap under theirs. It is empty when labels are off, and for a
     * widget shorter than a row, whose frame takes all of its height.
     */
    fun widgetNameStrip(spanX: Int, spanY: Int): PxRect {
        val frame = widgetFrame(spanX, spanY)
        val strip = if (spanY >= ROW_UNITS) label else 0
        return PxRect(frame.left, frame.bottom, frame.right, frame.bottom + strip)
    }

    /**
     * Where a super icon [spanX] columns wide and [rowsTall] rows tall is drawn inside the cells
     * it covers. It runs from the left edge of the icon in its first column to the right edge of
     * the icon in its last. Going down, each row past the first adds a column's width rather than
     * a whole row, so it keeps a wide one's proportions: a 2 by 2 is square. It sits centred
     * between the top of the icons in its first row and the bottom of the icons in its last.
     */
    fun superIconFrame(spanX: Int, rowsTall: Int): PxRect {
        val span = rowHeight * (rowsTall - 1) + icon
        val height = minOf(cellWidth * (rowsTall - 1) + icon, span)
        val top = topInset + (span - height) / 2
        return PxRect(sideInset, top, sideInset + cellWidth * (spanX - 1) + icon, top + height)
    }

    /**
     * How big a dock icon is with [apps] apps and the Search key after them, on a screen
     * [screenWidthPx] wide: the page's icon size while there is a column for each of them, and
     * otherwise as big as it can be with the slab shared out evenly between them and the key's
     * smaller glass ([dockPacks]), a gap of [DOCK_GAP_SHARE] of an icon between any two and at either
     * end. Never bigger than the page's.
     */
    fun dockIcon(apps: Int, screenWidthPx: Int): Int {
        if (!dockPacks(apps)) return icon
        val places = dockPlaces(apps)
        val slab = fullSlab(screenWidthPx, density)
        val shares = apps.coerceAtLeast(0) + SEARCH_KEY_SHARE + (places + 1) * DOCK_GAP_SHARE
        return minOf(icon, (slab / shares).toInt()).coerceAtLeast(1)
    }

    /**
     * Whether a dock of [apps] apps and the Search key packs them along its slab rather than standing
     * them under the page: when there are more of them than columns, as with an app for each column.
     */
    fun dockPacks(apps: Int): Boolean = dockPlaces(apps) > columns

    /**
     * The left edge of place [index] of [count] in a dock that stands under the page, from the
     * grid's left edge, for no more places than columns: they share out the grid's width equally,
     * each in the middle of its share, and the dock's slab stands a little wider round them. With
     * one place for each column a share is a column, so each is under the icons above it; with
     * fewer they spread across the dock.
     */
    fun dockIconLeft(index: Int, count: Int): Int {
        // One for each column: on the page's own lines exactly, with no rounding of its own.
        if (count == columns) return sideInset + index * cellWidth
        val share = gridWidth.toFloat() / count.coerceAtLeast(1)
        return ((index + 0.5f) * share - icon / 2f).roundToInt()
    }

    /**
     * The left edge of place [index] in a dock in [style] with [apps] apps, from the left edge of a
     * screen [screenWidthPx] wide with this page centred above it, as the home screen and its
     * previews lay the page out. Places 0 to [apps] - 1 are the apps, in order, and place [apps] is
     * the Search key, after them: each place is [dockIcon] square, and the key ([dockKey]) stands in
     * the middle of its own.
     *
     * With no more places than columns they stand where [dockIconLeft] puts them under the page, so
     * with one for each column each is under the icons above it. With more, as with an app for each
     * column and the key, they close up along the whole slab, evenly ([dockPacks]). A floating dock
     * that closes up round fewer than four places ([dockHugs]) has them side by side in the middle of
     * its slab, as far apart as a full slab's four and with the margin above and below them at its
     * ends too. Where they close up, the gaps are measured from the key's glass, not its place, so
     * the gap before the key and after it is the gap between two apps. An empty dock keeps the key
     * under the page's last column, at its end, and the words asking for an app before it.
     */
    fun dockIconX(style: String, index: Int, apps: Int, screenWidthPx: Int): Int {
        val pageLeft = (screenWidthPx - width) / 2 + originX
        val size = dockIcon(apps, screenWidthPx)
        val key = dockKey(size)
        // The key's place starts this far before its glass, which stands in the middle of it.
        val keyInset = if (index >= apps) (size - key) / 2 else 0
        return when {
            dockHugs(style, apps) -> {
                val slab = dockSlabWidth(style, apps, screenWidthPx, size, density)
                (screenWidthPx - slab) / 2 + dockMargin(size, density) + index * dockPitch(screenWidthPx, size, density) - keyInset
            }
            apps <= 0 -> pageLeft + (columns - 1) * cellWidth + sideInset
            dockPacks(apps) -> {
                val slab = fullSlab(screenWidthPx, density)
                val gap = (slab - apps * size - key) / (dockPlaces(apps) + 1f)
                (screenWidthPx - slab) / 2 + (gap * (index + 1) + size * index).roundToInt() - keyInset
            }
            else -> pageLeft + dockIconLeft(index, dockPlaces(apps))
        }
    }

    /**
     * With no dock, the Search key stands in the band over where the dock would be, [keyPx] across,
     * in the middle of the page's last column: its left edge from the left edge of a screen
     * [screenWidthPx] wide, as [dockIconX] measures.
     */
    fun bandKeyX(screenWidthPx: Int, keyPx: Int): Int =
        (screenWidthPx - width) / 2 + originX + (columns - 1) * cellWidth + (cellWidth - keyPx) / 2

    companion object {
        /** The height of the strip an 11sp label sits in, in dp. */
        const val LABEL_DP = 20f

        /**
         * How tall an iPhone's rows are against how wide its columns are: 98 pt to 90 on an
         * iPhone 15 Pro, 106 to 97 on a Pro Max, from the sizes of its widgets. A taller phone
         * leaves the room under its last row rather than spreading the rows apart.
         */
        const val IPHONE_ROW_RATIO = 1.09f

        /**
         * The [rowRatio] for a page on grid [gridDensity] with [columns] columns: an iPhone's on the
         * iPhone grid, as it is on a phone, and nothing otherwise, so every other grid fills its page
         * as it always has. On a tablet the iPhone grid is Balanced, with more than four columns.
         */
        fun rowRatioFor(gridDensity: String, columns: Int): Float =
            if (gridDensity == GridDensity.Four.id && columns == GridDensity.BASE_COLUMNS) IPHONE_ROW_RATIO else 0f

        /**
         * The band between the page and the dock that the page dots stand in, in dp. Like the dock
         * it is a fixed height rather than one taken from the page: the page's rows are worked out
         * from what the band and the dock leave, so a band sized from the page would change the
         * rows, which would change the band, and the two would never settle.
         */
        const val SEARCH_BAND_DP = 44f

        /** How big the Search key is, in dp, standing in the band when there is no dock. */
        const val SEARCH_BAND_KEY_DP = 36f

        /**
         * How big the Search key in the dock is against the icons beside it: a round key a little
         * smaller than they are, so it reads as a key and not as one more app.
         */
        const val SEARCH_KEY_SHARE = 0.8f

        /** The Search key's size in a dock whose icons are [iconPx] square. */
        fun dockKey(iconPx: Int): Int = (iconPx * SEARCH_KEY_SHARE).roundToInt()

        /**
         * The places in a dock of [apps] apps: one for each, and the Search key's after them. A dock
         * always has the key, even with no apps in it.
         */
        fun dockPlaces(apps: Int): Int = apps.coerceAtLeast(0) + 1

        /**
         * The gap between two places in a dock that packs them along its slab, and at its ends,
         * against an icon: a fifth of one. Before and after the Search key it is measured from the
         * key's glass, so it is the same gap there.
         */
        const val DOCK_GAP_SHARE = 0.2f

        /**
         * How tall the floating glass dock is, in dp: the biggest icon a page can have, 78 dp, with
         * 12 dp above and below it. It does not follow the page, for the band's reason: on a cramped
         * page the icons shrink to fit their rows, and a dock that shrank with them would hand the
         * page more room, the icons would grow again, and the two would chase each other.
         */
        const val DOCK_HEIGHT_DP = 102f

        /** How far the floating dock stands in from the left and right edges of the screen, in dp. */
        const val DOCK_SIDE_INSET_DP = 10f

        /** The floating dock's corners, as round as an iPhone's, in dp. */
        const val DOCK_CORNER_DP = 36f

        /** The corners of every widget, whatever its size, in dp. */
        const val WIDGET_CORNER_DP = 22f

        /** A full slab: four places, one under each column of the iPhone grid. */
        const val DOCK_APPS = 4

        /**
         * Whether a dock in [style] closes up round its [apps] and the Search key rather than
         * spanning the screen: a floating one with fewer places than a full slab's four. An empty one
         * keeps its whole width, which the words asking for an app need.
         */
        fun dockHugs(style: String, apps: Int): Boolean = style == "floating" && apps >= 1 && dockPlaces(apps) < DOCK_APPS

        /**
         * How wide the dock's slab of glass is, in pixels, on a screen [screenWidthPx] wide, with
         * [apps] apps and the Search key. Glass spans the screen less [DOCK_SIDE_INSET_DP] each side
         * however many apps it holds, as on an iPhone. Floating is the same slab until its apps and
         * the key are fewer than four, when it closes up round them ([dockHugs]): its apps [iconPx]
         * each and the key's smaller glass ([dockKey]), as far apart as a full slab's four, with the
         * margin above and below them at its ends too. Icons only ("none") draws no glass, and this
         * is then the row its icons stand in, the same as Glass. Nothing is ever wider than Glass.
         */
        fun dockSlabWidth(style: String, apps: Int, screenWidthPx: Int, iconPx: Int, density: Float): Int {
            val full = fullSlab(screenWidthPx, density)
            if (!dockHugs(style, apps)) return full
            val hug = 2 * dockMargin(iconPx, density) + apps * dockPitch(screenWidthPx, iconPx, density) + dockKey(iconPx)
            return hug.coerceAtMost(full)
        }

        /** The slab across the screen, less its inset each side. */
        private fun fullSlab(screenWidthPx: Int, density: Float): Int =
            (screenWidthPx - 2 * (DOCK_SIDE_INSET_DP * density).roundToInt()).coerceAtLeast(0)

        /** Above and below the dock's icons inside its slab, and at the ends of a slab that hugs them. */
        private fun dockMargin(iconPx: Int, density: Float): Int =
            (((DOCK_HEIGHT_DP * density).roundToInt() - iconPx) / 2).coerceAtLeast(0)

        /**
         * From one dock icon's left edge to the next's in a slab that hugs them: the spacing a full
         * slab's four would have with the same margin at its ends as above and below them, so a
         * floating dock grows by the same step for each app it takes, up to the full slab.
         */
        private fun dockPitch(screenWidthPx: Int, iconPx: Int, density: Float): Int =
            ((fullSlab(screenWidthPx, density) - 2 * dockMargin(iconPx, density) - iconPx) / (DOCK_APPS - 1)).coerceAtLeast(0)

        /**
         * How big an icon is, worked out from the cell it sits in rather than chosen: nearly three
         * quarters of the cell's width ([ICON_SHARE]), a little bigger than an iPhone's, and more
         * with no names under them ([LARGE_ICON_SHARE]), as an iPhone's Large icons take the room
         * their names had. Kept between sizes that read well, and never so tall that it pushes its
         * label out or so wide that it meets its neighbours.
         */
        fun iconSizeDp(cellWidthDp: Float, rowHeightDp: Float, showLabels: Boolean): Float {
            val labelSpace = if (showLabels) 24f else 4f
            val share = if (showLabels) ICON_SHARE else LARGE_ICON_SHARE
            return minOf(
                (cellWidthDp * share).coerceIn(SMALLEST_ICON_DP, BIGGEST_ICON_DP),
                (rowHeightDp - labelSpace - 8f).coerceAtLeast(28f),
                (cellWidthDp - 8f).coerceAtLeast(28f),
            )
        }

        /** How much of a column's width an icon takes with its name under it, and with none. */
        const val ICON_SHARE = 0.72f
        const val LARGE_ICON_SHARE = 0.8f

        /** The smallest and the biggest an icon on a page is, in dp, whatever its cell. */
        private const val SMALLEST_ICON_DP = 56f
        private const val BIGGEST_ICON_DP = 78f

        /**
         * How big an icon in the drawer is, in a column [cellWidthDp] wide: a little smaller than
         * the page's, as an iPhone's App Library's are, and never smaller than the 60 dp it always
         * was, so five or six columns keep theirs.
         */
        fun drawerIconDp(cellWidthDp: Float): Float = (cellWidthDp * DRAWER_ICON_SHARE).coerceIn(60f, 68f)

        /**
         * How big an icon in the drawer is in [widthDp] of drawer with [columns] across: the dp
         * [drawerIconDp] gives a column, less the grid's margin of [DRAWER_MARGIN_DP] each side.
         */
        fun drawerIconDpIn(widthDp: Float, columns: Int): Float =
            drawerIconDp((widthDp - 2f * DRAWER_MARGIN_DP) / columns.coerceAtLeast(1))

        /**
         * The same in pixels, exactly as an icon of that many dp is drawn on a screen of [density]
         * (rounded as Compose rounds a dp to pixels, and kept between the sizes an icon is ever
         * drawn at). The drawer's icons are drawn ahead of time at this size, so it must be the one
         * the drawer asks for: both work it out here.
         */
        fun drawerIconPx(widthDp: Float, columns: Int, density: Float): Int =
            iconPx(drawerIconDpIn(widthDp, columns), density)

        /** An icon [dp] across in pixels on a screen of [density], as `AppIcon` asks for it. */
        fun iconPx(dp: Float, density: Float): Int = (dp * density).roundToInt().coerceIn(48, 288)

        /** The drawer's grid stands this far in from each side. */
        const val DRAWER_MARGIN_DP = 16f

        private const val DRAWER_ICON_SHARE = 0.68f
    }
}
