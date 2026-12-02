package com.gabriel.zenithui.ui.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickTogglesTest {

    @Test
    fun `a lit control's symbol is white, as Control Center has it`() {
        for (tone in listOf(Tone.Blue, Tone.Green, Tone.Orange, Tone.Indigo)) {
            for (dark in listOf(true, false)) {
                assertEquals("$tone, dark $dark", Color.White, litInk(tone.lit(dark)))
            }
        }
    }

    @Test
    fun `but dark where its colour is too light for white`() {
        for (dark in listOf(true, false)) {
            assertNotEquals("Yellow, dark $dark", Color.White, litInk(Tone.Yellow.lit(dark)))
        }
        // The torch is white in Dark, so its symbol is dark; in Light it is near-black, a white
        // torch being lost on a white card, and its symbol white again.
        assertNotEquals(Color.White, litInk(Tone.Light.lit(dark = true)))
        assertEquals(Color.White, litInk(Tone.Light.lit(dark = false)))
    }

    @Test
    fun `a no glass torch lights up in a colour, since its symbol is white while it is off`() {
        assertNotEquals(Color.White, Tone.Light.lit(dark = true, bare = true))
    }

    @Test
    fun `a tile's disc never starts less than nothing from its round end, however short the tile`() {
        // A disc is never under 30 dp, so in a tile shorter than that the room before it came out
        // below nothing, which padding does not allow: the widget crashed on 4.0.2 (Play Console).
        for (tenths in 0..1000) {
            val height = (tenths / 10f).dp
            assertTrue("$height", tileLead(height) >= 0.dp)
        }
        // A tile with room is as it was: its disc as far from the end as from the top and bottom.
        assertEquals(10f, tileLead(50.dp).value, 0.001f)
        assertEquals(12f, tileLead(60.dp).value, 0.001f)
        assertEquals(20f, tileLead(80.dp).value, 0.001f)
    }
}
