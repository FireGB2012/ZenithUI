package com.gabriel.zenithui.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassPlaceTest {

    /** A box on the screen at [at], drawn [grown] times its size: all the glass asks of a place. */
    private class Box(var at: Offset, var grown: Float = 1f, override var isAttached: Boolean = true) : LayoutCoordinates {
        override val size = IntSize(1080, 2340)
        override val providedAlignmentLines: Set<AlignmentLine> = emptySet()
        override val parentLayoutCoordinates: LayoutCoordinates? = null
        override val parentCoordinates: LayoutCoordinates? = null
        override fun windowToLocal(relativeToWindow: Offset) = (relativeToWindow - at) / grown
        override fun localToWindow(relativeToLocal: Offset) = at + relativeToLocal * grown
        override fun localToRoot(relativeToLocal: Offset) = localToWindow(relativeToLocal)
        override fun localPositionOf(sourceCoordinates: LayoutCoordinates, relativeToSource: Offset) =
            windowToLocal(sourceCoordinates.localToWindow(relativeToSource))
        override fun localBoundingBoxOf(sourceCoordinates: LayoutCoordinates, clipBounds: Boolean) = Rect.Zero
        override fun get(alignmentLine: AlignmentLine) = AlignmentLine.Unspecified
    }

    private fun place(moving: () -> Boolean, rests: Box, moves: Box, outer: GlassPlace? = null) =
        GlassAtRest(moving, outer).also {
            it.rests = rests
            it.moves = moves
        }

    @Test
    fun `a place is taken to the nearest whole pixel, and is no place when it is none`() {
        assertEquals(Offset(18f, 2201f), wholePixels(Offset(18.25f, 2200.5f)))
        assertEquals(Offset(-3f, 0f), wholePixels(Offset(-2.6f, 0.49f)))
        assertNull(wholePixels(Offset(Float.NaN, 4f)))
        assertNull(wholePixels(Offset(4f, Float.POSITIVE_INFINITY)))
    }

    @Test
    fun `on the way in, a pane shows the wallpaper of where it will rest, however it is moved or grown`() {
        val rests = Box(Offset(0f, 24f))
        val pane = Offset(54f, 1800f)
        for (from in listOf(Offset(0f, 2340f), Offset(0f, 1170f), Offset(0f, 3f), Offset(540f, 24f), Offset(-1080f, 24f))) {
            for (grown in listOf(0.86f, 0.94f, 1f)) {
                val moves = Box(from, grown)
                val at = moves.localToWindow(pane)
                assertEquals("from $from grown $grown", rests.at + pane, place({ true }, rests, moves).rest(at))
            }
        }
    }

    @Test
    fun `on the way, the same place worked out on every frame is the same place, so nothing is drawn again`() {
        val rests = Box(Offset.Zero)
        val pane = Offset(18f, 2200f)
        for (step in 0 until 200) {
            val moves = Box(Offset(0f, 40f * step / 200f + 0.37f), 0.93f + 0.0003f * step)
            assertEquals(pane, place({ true }, rests, moves).rest(moves.localToWindow(pane)))
        }
    }

    @Test
    fun `still, a pane is where it is, to the fraction`() {
        val moves = Box(Offset(0f, 700f))
        val at = Offset(18.25f, 2200.5f)
        assertEquals(at, place({ false }, Box(Offset.Zero), moves).rest(at))
    }

    @Test
    fun `before it has a place, or once its place has gone, a pane is where it is`() {
        val at = Offset(18.25f, 2200.5f)
        assertEquals(at, GlassAtRest({ true }).rest(at))
        assertEquals(at, place({ true }, Box(Offset.Zero), Box(Offset(0f, 300f), isAttached = false)).rest(at))
        assertEquals(at, place({ true }, Box(Offset.Zero, isAttached = false), Box(Offset(0f, 300f))).rest(at))
    }

    @Test
    fun `inside another place, it keeps that one's hold, and its place while still`() {
        val outer = object : GlassPlace {
            var holding = false
            override val held: Boolean get() = holding
            override fun rest(at: Offset) = at + Offset(1f, 2f)
        }
        val inner = place({ false }, Box(Offset.Zero), Box(Offset(0f, 300f)), outer)
        assertFalse(inner.held)
        outer.holding = true
        assertTrue(inner.held)
        assertEquals(Offset(11f, 22f), inner.rest(Offset(10f, 20f)))
        assertFalse(GlassAtRest({ true }).held)
    }
}
