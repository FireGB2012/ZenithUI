package com.gabriel.zenithui.ui.home

import androidx.compose.ui.geometry.Rect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// The Search key's rules, kept apart from drawing it so they can be checked without a screen: where
// its glass is while it pours out of the key into the search field and back into the key.

/**
 * Where the key's glass is, [progress] of the way from the [key] to the search [field]: 0 is the key
 * and 1 the field. It pours rather than slides: the edges going the way the glass goes set off first
 * and the edges behind follow ([POUR_LEAD]), so on its way it is drawn out long, like a drop pulled
 * out of the dock, and it closes up again as it gets there. Going back, the same edges hang back, so
 * the field is drawn into the key foot first, the rest of it following.
 *
 * The spring it rides on carries it a little past either end before it settles, and the glass goes
 * with it, past the field or the key in proportion: that is the wobble. Past the field it is wider
 * than the field and squashes, shorter for it; past the key, narrower than the key, it stands up
 * taller, a quarter at most ([SQUASH_MOST]), and never squeezed to under four fifths of the key
 * ([SQUEEZE_MOST]), as a drop does landing and being swallowed. The glass is painted at this
 * rectangle, rather than the key being stretched by a layer, because a stretched layer would thicken
 * the rim, bend the edge and magnify the wallpaper.
 */
fun keyToField(progress: Float, key: Rect, field: Rect): Rect {
    // Into the key no further than [SQUEEZE_MOST] of its width: the field is far wider than the key,
    // so a little of its way back is a lot of the key's.
    val widen = field.width - key.width
    val progress = if (progress < 0f && widen > 0f) maxOf(progress, -SQUEEZE_MOST * key.width / widen) else progress
    // How far ahead the leading edges are and the trailing ones behind: none at either end, most half
    // way. Under a third (1 / pi) of the way, so that every edge only ever goes one way.
    val bump = sin(PI * progress.coerceIn(0f, 1f)).toFloat()
    val across = POUR_LEAD * bump
    // Up or down, a little: the field can ride a long way up on the keyboard, and the glass would be
    // drawn out into a tower. Never more than [POUR_TALLER] of a key taller than it would be.
    val rise = abs(field.center.y - key.center.y) + abs(field.height - key.height)
    val down = minOf(POUR_LEAD, if (rise > 0f) POUR_TALLER * key.height / (2f * rise) else 0f) * bump
    val leftward = field.center.x <= key.center.x
    val upward = field.center.y <= key.center.y
    fun edge(from: Float, to: Float, lead: Float) = from + (to - from) * (progress + lead)
    val glass = Rect(
        left = edge(key.left, field.left, if (leftward) across else -across),
        top = edge(key.top, field.top, if (upward) down else -down),
        right = edge(key.right, field.right, if (leftward) -across else across),
        bottom = edge(key.bottom, field.bottom, if (upward) -down else down),
    )
    // Past either end: squashed against the field, or stood up in the key.
    val past = when {
        progress > 1f && field.width > 0f -> glass.width / field.width - 1f
        progress < 0f && key.width > 0f -> glass.width / key.width - 1f
        else -> 0f
    }
    if (past == 0f) return glass
    val tall = glass.height * (1f - SQUASH * past).coerceIn(1f / SQUASH_MOST, SQUASH_MOST)
    val middle = glass.center.y
    return Rect(glass.left, middle - tall / 2f, glass.right, middle + tall / 2f)
}

/** How far ahead of the even pace the leading edges of the pouring glass get, half way: over a fifth. */
const val POUR_LEAD = 0.22f

/** How much taller than a key the pouring glass may be drawn out going up or down, at most. */
const val POUR_TALLER = 0.6f

/** How much shorter the glass gets for each part wider it is than where it lands, and the reverse. */
const val SQUASH = 2.5f

/** The most the glass squashes or stands up past either end: a quarter. */
const val SQUASH_MOST = 1.25f

/** The most of the key's width the glass is squeezed by, carried on into the key: a fifth. */
const val SQUEEZE_MOST = 0.2f

/**
 * Where the field's own words may show while its glass stretches out of the key or shrinks back into
 * it, in the field's own pixels: only inside the glass, which is at [glass] while the field is at
 * [field], both in the window's pixels. The key stands at the end of the dock, so the glass sweeps
 * across the field from there and up to it, and the words come into view as it covers them, never on
 * the page beside it.
 */
fun wordsWindow(glass: Rect, field: Rect): Rect = glass.translate(-field.left, -field.top)
