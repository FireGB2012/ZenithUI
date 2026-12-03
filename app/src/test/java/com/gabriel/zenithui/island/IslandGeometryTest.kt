package com.gabriel.zenithui.island

import androidx.compose.ui.unit.dp
import com.gabriel.zenithui.data.NotchFit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandGeometryTest {

    private val phone = IslandGeometry.typical(392.dp)

    /** A Galaxy A55, as read off its screenshots: a hole 23.5 dp across, 19.6 dp down, under a status bar 39 dp tall. */
    private val a55 = IslandGeometry(hole = 23.5.dp, holeX = 192.dp, holeY = 19.6.dp, statusBar = 39.dp, width = 384.dp)

    @Test
    fun `as it is made, the Notch sits on the camera`() {
        assertEquals(27.dp, phone.height)
        assertEquals(196.dp, phone.centreX)
        assertEquals(phone.holeY - phone.height / 2, phone.top)
    }

    @Test
    fun `taller and wider are shares of its own size`() {
        val fitted = phone.copy(fit = NotchFit(width = 1.2f, height = 1.2f))
        assertEquals(phone.height * 1.2f, fitted.height)
        assertEquals(phone.widest * 1.2f, fitted.widest)
        // Still on the camera: it grows from its middle.
        assertEquals(phone.centreX, fitted.centreX)
        assertEquals(fitted.holeY - fitted.height / 2, fitted.top)
    }

    @Test
    fun `a nudge moves it that many dp from the camera`() {
        val fitted = phone.copy(fit = NotchFit(x = 6f, y = -3f))
        assertEquals(phone.centreX + 6.dp, fitted.centreX)
        assertEquals(phone.top - 3.dp, fitted.top)
    }

    @Test
    fun `whatever it is asked, it never leaves the top of the screen`() {
        val high = phone.copy(holeY = 6.dp, fit = NotchFit(height = 1.35f, y = -6f))
        assertEquals(0.dp, high.top)
        val edge = phone.copy(holeX = 20.dp, fit = NotchFit(x = -12f))
        assertTrue(edge.centreX >= edge.height)
        val wide = IslandGeometry.typical(300.dp).copy(fit = NotchFit(width = 1.4f))
        assertTrue(wide.widest <= wide.width - 24.dp)
    }

    @Test
    fun `on a Galaxy A55 the status bar covers all of the Notch, so a finger cannot reach it`() {
        assertTrue(a55.top + a55.height < a55.statusBar)
        assertFalse(a55.reachable)
        // Where the status bar ends above the Notch's middle, a finger reaches the Notch itself.
        assertTrue(a55.copy(statusBar = 12.dp).reachable)
    }

    @Test
    fun `where the Notch cannot be reached, a drop hangs from its middle to just under the status bar`() {
        val drop = a55.drop!!
        assertEquals(a55.centreX, drop.x)
        assertEquals(a55.statusBar + 3.dp, drop.y)
        assertEquals(22.dp, drop.size)
        // It runs out of the Notch: its top is in the Notch's foot, so the two are joined.
        assertTrue(drop.top <= a55.top + a55.height)
        // Where the Notch can be reached, there is none.
        assertNull(a55.copy(statusBar = 12.dp).drop)
    }

    @Test
    fun `the drop follows the Notch when it is nudged sideways, but not up or down`() {
        val nudged = a55.copy(fit = NotchFit(x = 6f, y = -3f))
        assertEquals(a55.centreX + 6.dp, nudged.drop!!.x)
        assertEquals(a55.drop!!.y, nudged.drop!!.y)
    }

    @Test
    fun `a tap lands on the drop from a little round it, and only there`() {
        val drop = a55.drop!!
        // From the status bar's foot, which keeps every touch above it, to 10 dp under the drop.
        assertEquals(a55.statusBar, drop.tapTop)
        assertEquals(drop.y + 11.dp + 10.dp, drop.tapFoot)
        assertEquals(22.dp + 20.dp, drop.tapWidth)
    }
}
