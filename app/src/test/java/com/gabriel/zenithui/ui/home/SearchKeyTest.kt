package com.gabriel.zenithui.ui.home

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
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
    fun `it pours out of the key, the edges going furthest setting off first and the rest following`() {
        val half = keyToField(0.5f, key, field)
        val even = lerp(key, field, 0.5f)
        // The left edge, which has the field's whole width to cover, is well ahead of half way...
        assertTrue("${half.left} against ${even.left}", half.left < even.left - 0.15f * (key.left - field.left))
        // ...and the glass, going up to the field, leads with its top and trails its foot behind it.
        assertTrue(half.top < even.top)
        assertTrue(half.bottom > even.bottom)
        // Drawn out, but never more than a little over half a key taller than its even self.
        assertTrue(half.height <= even.height + 0.6f * key.height + 0.5f)
        // Still between the key and the field.
        assertTrue(half.left >= field.left && half.right <= key.right)
    }

    @Test
    fun `every edge goes one way only, out and back`() {
        var last = keyToField(0f, key, field)
        for (step in 1..100) {
            val now = keyToField(step / 100f, key, field)
            assertTrue("left at $step", now.left <= last.left)
            assertTrue("top at $step", now.top <= last.top)
            assertTrue("bottom at $step", now.bottom <= last.bottom)
            assertTrue("well formed at $step", now.width > 0f && now.height > 0f)
            last = now
        }
    }

    @Test
    fun `carried past the field it squashes, and squeezed into the key it stands up`() {
        // Past the field as it lands: wider than the field and shorter, like a drop landing.
        val past = keyToField(1.06f, key, field)
        assertTrue(past.width > field.width)
        assertTrue(past.height < field.height)
        assertEquals(field.center.y, past.center.y, 0.5f + 0.06f * (key.center.y - field.center.y))
        // A little into the key as it shrinks back: narrower than the key and taller, by a quarter
        // at most.
        val into = keyToField(-0.06f, key, field)
        assertTrue(into.width < key.width)
        assertTrue(into.height > key.height)
        assertTrue(into.height <= key.height * 1.25f + 0.5f)
        // However far the spring carries it into the key, it is never squeezed to under four fifths
        // of the key's width: the field is far wider than the key, and a little of its way is a lot
        // of the key's.
        for (step in 1..20) assertTrue(keyToField(-step / 100f, key, field).width >= 0.8f * key.width - 0.5f)
        assertEquals(key.center.y, into.center.y, 0.5f + 0.06f * (key.center.y - field.center.y))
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
