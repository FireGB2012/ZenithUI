package com.gabriel.zenithui.island

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraHoleTest {

    /** A Galaxy A55's hole, in pixels: 66 across, its middle at 540, 55. */
    private val hole = Rect(507f, 22f, 573f, 88f)

    @Test
    fun `the cut-out's own outline is the hole, however loose the box round it`() {
        // A box from the top of the screen down to the status bar's foot, as some phones report.
        assertEquals(CameraHole(66f, 540f, 55f), CameraHole.of(outline = hole, box = Rect(507f, 0f, 573f, 110f)))
        // A box from the top of the screen down to the hole's foot: its middle is 11 px too high.
        assertEquals(CameraHole(66f, 540f, 55f), CameraHole.of(outline = hole, box = Rect(507f, 0f, 573f, 88f)))
    }

    @Test
    fun `before Android 12 there is only the box, and the hole is as wide as its narrower side`() {
        assertEquals(CameraHole(66f, 540f, 55f), CameraHole.of(outline = null, box = hole))
        assertEquals(CameraHole(66f, 540f, 44f), CameraHole.of(outline = null, box = Rect(507f, 0f, 573f, 88f)))
    }

    @Test
    fun `an outline that is not round, or is not where the box is, is not taken for the hole`() {
        // Two cameras side by side, in a pill-shaped hole: the box, as before.
        val pill = Rect(470f, 22f, 610f, 88f)
        assertEquals(CameraHole(66f, 540f, 55f), CameraHole.of(outline = pill, box = pill))
        // An outline of something else, away from the box.
        assertEquals(CameraHole(66f, 540f, 55f), CameraHole.of(outline = Rect(10f, 10f, 76f, 76f), box = hole))
    }

    @Test
    fun `no camera in the screen, no hole`() {
        assertNull(CameraHole.of(outline = null, box = null))
        assertNull(CameraHole.of(outline = Rect.Zero, box = Rect.Zero))
    }
}
