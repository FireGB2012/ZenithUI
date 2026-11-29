package com.gabriel.zenithui.data

import android.content.Context
import org.json.JSONObject

/**
 * The last time the screen turned, unfolded or folded and the grid changed with it: the grid it
 * turned away from, the home screen as it stood on that grid, and the home screen as the turn left
 * it on the new one. Kept so that turning back puts the home screen back ([GridTurns]).
 */
data class GridTurn(
    val columns: Int,
    val rows: Int,
    val before: List<HomeItem>,
    val after: List<HomeItem>,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("columns", columns)
        .put("rows", rows)
        .put("before", ZenithConfig.layoutJson(before))
        .put("after", ZenithConfig.layoutJson(after))

    companion object {
        /** A turn kept as text, or null when there is none to be read in it. */
        fun fromJson(json: JSONObject): GridTurn? {
            val columns = json.optInt("columns", 0)
            val rows = json.optInt("rows", 0)
            if (columns !in GridDensity.MIN_COLUMNS..GridDensity.MAX_COLUMNS) return null
            if (rows !in GridDensity.MIN_ROWS..GridDensity.MAX_ROWS) return null
            val before = json.optJSONArray("before") ?: return null
            val after = json.optJSONArray("after") ?: return null
            return GridTurn(columns, rows, ZenithConfig.layoutFrom(before), ZenithConfig.layoutFrom(after))
        }
    }
}

/**
 * Turning a tablet, or opening and closing a folding phone, without the home screen being shuffled.
 *
 * Zenith's grid is worked out from the screen ([GridDensity]): an 11-inch tablet is eight by seven
 * upright and twelve by four on its side, and an unfolded phone is not the phone folded. On each
 * change of grid the home screen is settled into the new one ([LayoutBuilder.settle]), and settling
 * into fewer rows or columns moves things; settled back, they do not find their way home. Android 16
 * turns every app on a tablet whatever it asks for, so this happened every time one was turned.
 *
 * So the home screen from before a turn is kept, with the grid it was on, and coming back to that
 * grid puts everything that still stands where the turn left it back where it was. Anything moved,
 * resized or added in the meantime stays as it is now, and is settled in around the rest.
 */
object GridTurns {

    /**
     * The home screen for a [columns] by [rows] grid, coming to it from [current] on a [fromColumns]
     * by [fromRows] one, and the turn to keep for the next time. [last] is the turn kept before: if
     * it was away from this very grid, whatever still stands where it left it goes back where it was.
     */
    fun turn(
        last: GridTurn?,
        current: List<HomeItem>,
        fromColumns: Int,
        fromRows: Int,
        columns: Int,
        rows: Int,
        free: Boolean,
    ): Pair<List<HomeItem>, GridTurn> {
        val home = last?.takeIf { it.columns == columns && it.rows == rows }?.let { untouched(it, current) }.orEmpty()
        val restored = current.map { home[it.id] ?: it }
        // What goes home is put down first, so nothing that moved in the meantime can take its place.
        val settled = LayoutBuilder.settle(restored, columns, rows, free, first = home.keys)
        return settled to GridTurn(fromColumns, fromRows, current, settled)
    }

    /**
     * Each thing in [current] that still stands where [turn] left it, put back where it stood
     * before the turn, by id. Only its place goes back: a folder given another app or a widget given
     * a colour since keeps that.
     */
    private fun untouched(turn: GridTurn, current: List<HomeItem>): Map<String, HomeItem> {
        val was = turn.before.associateBy { it.id }
        val left = turn.after.associateBy { it.id }
        return buildMap {
            for (item in current) {
                val before = was[item.id] ?: continue
                val after = left[item.id] ?: continue
                if (item.place() == after.place()) put(item.id, item.placedAs(before))
            }
        }
    }

    /** Where a thing stands and how big it is: what a turn changes, and all it puts back. */
    private data class Place(val page: Int, val col: Int, val row: Int, val spanX: Int, val spanY: Int, val dx: Float, val dy: Float)

    private fun HomeItem.place() = Place(page, col, row, spanX, spanY, dx, dy)

    /** This thing where [at] stands and at its size, and otherwise as it is. */
    private fun HomeItem.placedAs(at: HomeItem): HomeItem =
        when (val moved = moved(at.page, at.col, at.row).nudged(at.dx, at.dy)) {
            is AppCell -> moved.copy(spanX = at.spanX, spanY = at.spanY)
            is WidgetCell -> moved.copy(spanX = at.spanX, spanY = at.spanY)
            is HostedWidgetCell -> moved.copy(spanX = at.spanX, spanY = at.spanY)
            is StackCell -> moved.copy(spanX = at.spanX, spanY = at.spanY)
            // Always one cell.
            is FolderCell, is ShortcutCell -> moved
        }

    // ------------------------------------------------------------ on the phone

    // A file of its own: the turn is this screen's, and nothing else is written with it.
    private const val PREFS = "zenith_grid_turn"
    private const val TURN = "turn"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The turn kept on this phone, or null when there is none to be read. */
    fun last(context: Context): GridTurn? = runCatching {
        prefs(context).getString(TURN, null)?.let { GridTurn.fromJson(JSONObject(it)) }
    }.getOrNull()

    /** Keeps [turn] for the next time the grid changes, Zenith closed in between or not. */
    fun keep(context: Context, turn: GridTurn) {
        runCatching { prefs(context).edit().putString(TURN, turn.toJson().toString()).apply() }
    }
}
