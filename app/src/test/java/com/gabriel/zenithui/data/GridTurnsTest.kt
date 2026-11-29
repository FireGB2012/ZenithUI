package com.gabriel.zenithui.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GridTurnsTest {

    private fun app(n: Int, col: Int, row: Int, page: Int = 0): HomeItem =
        AppCell(id = "a$n", page = page, col = col, row = row * ROW_UNITS, packageName = "p$n", className = "p$n.Main")

    /**
     * An 11-inch tablet's first page upright, 8 by 7, full to the last row: three widgets across the
     * top, five rows of apps, and a folder low down.
     */
    private fun upright(): List<HomeItem> {
        val items = mutableListOf<HomeItem>(
            WidgetCell("clock", 0, 0, 0, "clock", 2, 2 * ROW_UNITS),
            WidgetCell("weather", 0, 2, 0, "weather", 4, 2 * ROW_UNITS),
            WidgetCell("calendar", 0, 6, 0, "calendar", 2, 2 * ROW_UNITS),
        )
        var n = 0
        for (r in 2 until 7) for (c in 0 until 8) if (r < 6 || c < 4) items += app(n++, c, r)
        items += FolderCell(id = "folder", page = 0, col = 4, row = 6 * ROW_UNITS, title = "Social", keys = listOf("x/x.Main", "y/y.Main"))
        return items
    }

    /** Turns [items] from 8 x 7 to 12 x 4 and back, the way resolveGrid does, with [whileSideways] done on its side. */
    private fun sidewaysAndBack(items: List<HomeItem>, whileSideways: (List<HomeItem>) -> List<HomeItem> = { it }): List<HomeItem> {
        val (sideways, turn) = GridTurns.turn(null, items, 8, 7, 12, 4, free = false)
        val (back, _) = GridTurns.turn(turn, whileSideways(sideways), 12, 4, 8, 7, free = false)
        return back
    }

    @Test
    fun `settling alone does not survive a turn and back`() {
        // What Zenith did before: the home screen settled into each grid in turn.
        val items = upright()
        val back = LayoutBuilder.settle(LayoutBuilder.settle(items, 12, 4, free = false), 8, 7, free = false)
        assertTrue(back.count { it !in items } > 20)
    }

    @Test
    fun `turned on its side and back, everything is where it was`() {
        val items = upright()
        assertEquals(items, sidewaysAndBack(items))
    }

    @Test
    fun `on its side it is settled into the wider grid`() {
        val (sideways, turn) = GridTurns.turn(null, upright(), 8, 7, 12, 4, free = false)
        assertEquals(LayoutBuilder.settle(upright(), 12, 4, free = false), sideways)
        assertEquals(8 to 7, turn.columns to turn.rows)
        assertEquals(upright(), turn.before)
        assertEquals(sideways, turn.after)
    }

    @Test
    fun `turning back and forth again and again changes nothing`() {
        val items = upright()
        var layout = items
        var turn: GridTurn? = null
        repeat(4) {
            val (sideways, away) = GridTurns.turn(turn, layout, 8, 7, 12, 4, free = false)
            val (back, home) = GridTurns.turn(away, sideways, 12, 4, 8, 7, free = false)
            layout = back
            turn = home
        }
        assertEquals(items, layout)
    }

    @Test
    fun `something moved while on its side keeps the move, and the rest go home`() {
        val items = upright()
        val back = sidewaysAndBack(items) { sideways ->
            // a0 moved into the free corner at the far right of the bottom row.
            sideways.map { if (it.id == "a0") it.moved(0, 11, 3 * ROW_UNITS) else it }
        }
        val moved = back.first { it.id == "a0" }
        // It cannot stay at column 11 on eight columns, so it went as near as there was room.
        assertTrue(moved != items.first { it.id == "a0" })
        // And nothing else was put out by it.
        assertEquals(items.filter { it.id != "a0" }, back.filter { it.id != "a0" }.filter { it in items })
        assertEquals(items.size - 1, back.count { it in items })
    }

    @Test
    fun `something changed but not moved on its side goes home as it is now`() {
        val items = upright()
        val back = sidewaysAndBack(items) { sideways ->
            sideways.map {
                when (it.id) {
                    // A third app put in the folder and the folder renamed; a widget given a colour.
                    "folder" -> (it as FolderCell).copy(title = "Friends", keys = it.keys + "z/z.Main")
                    "weather" -> (it as WidgetCell).copy(accent = 0xFF4FB2FFL)
                    else -> it
                }
            }
        }
        val folder = back.first { it.id == "folder" } as FolderCell
        val weather = back.first { it.id == "weather" } as WidgetCell
        assertEquals(Triple(0, 4, 6 * ROW_UNITS), Triple(folder.page, folder.col, folder.row))
        assertEquals("Friends", folder.title)
        assertEquals(3, folder.keys.size)
        assertEquals(Triple(0, 2, 0), Triple(weather.page, weather.col, weather.row))
        assertEquals(4 to 2 * ROW_UNITS, weather.spanX to weather.spanY)
        assertEquals(0xFF4FB2FFL, weather.accent)
        assertEquals(items.filter { it.id != "folder" && it.id != "weather" }, back.filter { it.id != "folder" && it.id != "weather" })
    }

    @Test
    fun `an app added while on its side stays, and the rest go home`() {
        val items = upright()
        val back = sidewaysAndBack(items) { sideways -> sideways + app(99, 11, 3) }
        assertEquals(items.size + 1, back.size)
        assertTrue(items.all { it in back })
        val added = back.first { it.id == "a99" }
        assertTrue(added.col < 8)
    }

    @Test
    fun `an app taken off while on its side stays off`() {
        val items = upright()
        val back = sidewaysAndBack(items) { sideways -> sideways.filter { it.id != "a5" } }
        assertEquals(items.filter { it.id != "a5" }, back)
    }

    @Test
    fun `a turn kept from another grid is not used`() {
        val items = upright()
        val (sideways, _) = GridTurns.turn(null, items, 8, 7, 12, 4, free = false)
        val other = GridTurn(6, 5, items, sideways)
        val (back, _) = GridTurns.turn(other, sideways, 12, 4, 8, 7, free = false)
        assertEquals(LayoutBuilder.settle(sideways, 8, 7, free = false), back)
    }

    @Test
    fun `unfolded and folded again, the phone's home screen is as it was`() {
        // A Fold: four across folded, eight by five open.
        val folded = listOf(
            WidgetCell("clock", 0, 0, 0, "clock", 2, 2 * ROW_UNITS),
        ) + (0 until 16).map { app(it, it % 4, 2 + it / 4) }
        val (open, turn) = GridTurns.turn(null, folded, 4, 6, 8, 5, free = false)
        val (shut, _) = GridTurns.turn(turn, open, 8, 5, 4, 6, free = false)
        assertEquals(folded, shut)
    }

    @Test
    fun `a turn is kept as text and read back`() {
        val items = upright()
        val (sideways, turn) = GridTurns.turn(null, items, 8, 7, 12, 4, free = false)
        val read = GridTurn.fromJson(JSONObject(turn.toJson().toString()))
        assertEquals(turn, read)
        assertEquals(sideways, read!!.after)
        assertNull(GridTurn.fromJson(JSONObject("{}")))
        assertNull(GridTurn.fromJson(JSONObject("""{"columns": 0, "rows": 7, "before": [], "after": []}""")))
    }
}
