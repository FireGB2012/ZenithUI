package com.gabriel.zenithui.ui.home

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchKeyTest {

    /** A key at the end of the dock, and the field it stretches into over the keyboard. */
    private val key = Rect(900f, 2100f, 1032f, 2232f)
    private val field = Rect(48f, 1300f, 1032f, 1440f)

    @Test
    fun `the glass is the key at the start and the field at the end`() {
        assertEquals(key, keyToField(0f, key, field))
        assertEquals(field, keyToField(1f, key, field))
    }

    @Test
    fun `half way is half way on every edge`() {
        val half = keyToField(0.5f, key, field)
        assertEquals((key.left + field.left) / 2f, half.left, 0.01f)
        assertEquals((key.top + field.top) / 2f, half.top, 0.01f)
        assertEquals((key.right + field.right) / 2f, half.right, 0.01f)
        assertEquals((key.bottom + field.bottom) / 2f, half.bottom, 0.01f)
    }

    @Test
    fun `carried past either end, the glass goes past in proportion`() {
        // Past the field as it opens...
        val past = keyToField(1.1f, key, field)
        assertEquals(field.left + 0.1f * (field.left - key.left), past.left, 0.01f)
        // ...and a little into the key as it shrinks back, narrower than the key.
        val into = keyToField(-0.1f, key, field)
        assertEquals(true, into.width < key.width)
    }

    @Test
    fun `the field's words show only where its glass has reached`() {
        // Part of the way out of the key at the end of the dock: the glass is over the field's right
        // and below it, and none of the field's left, where its words start, is in it yet.
        val partWay = wordsWindow(keyToField(0.9f, key, field), field)
        assertTrue(partWay.left > 0f)
        assertTrue(partWay.top > 0f)
        // All the way, the glass is the field: its words are wholly shown.
        assertEquals(Rect(0f, 0f, field.width, field.height), wordsWindow(field, field))
        // At the key, none of the field is in the glass.
        val atKey = wordsWindow(key, field)
        assertTrue(atKey.top >= field.height)
    }
}
