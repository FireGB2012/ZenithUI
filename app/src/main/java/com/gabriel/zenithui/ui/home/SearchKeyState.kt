package com.gabriel.zenithui.ui.home

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp

// The Search key's rule, kept apart from drawing it so it can be checked without a screen: where its
// glass is while it stretches into the search field and shrinks back into the key.

/**
 * Where the key's glass is, [progress] of the way from the [key] to the search [field]: 0 is the key
 * and 1 the field, and each edge moves straight from one to the other, so half way is half way on
 * every edge. The spring it rides on carries it a little past either end before it settles, and the
 * glass goes with it, past the field or the key in proportion: that is the wobble. The glass is
 * painted at this rectangle, rather than the key being stretched by a layer, because a stretched
 * layer would thicken the rim, bend the edge and magnify the wallpaper.
 */
fun keyToField(progress: Float, key: Rect, field: Rect): Rect = lerp(key, field, progress)

/**
 * Where the field's own words may show while its glass stretches out of the key or shrinks back into
 * it, in the field's own pixels: only inside the glass, which is at [glass] while the field is at
 * [field], both in the window's pixels. The key stands at the end of the dock, so the glass sweeps
 * across the field from there and up to it, and the words come into view as it covers them, never on
 * the page beside it.
 */
fun wordsWindow(glass: Rect, field: Rect): Rect = glass.translate(-field.left, -field.top)
