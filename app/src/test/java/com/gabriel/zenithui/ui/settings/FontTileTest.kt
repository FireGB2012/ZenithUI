package com.gabriel.zenithui.ui.settings

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Test

class FontTileTest {

    /** Where the ring's spring has its inset, frame by frame at 60 Hz for two seconds, as Compose springs it. */
    private fun springing(from: Dp, to: Dp): List<Dp> {
        val spring = FONT_RING_SPRING.vectorize(Dp.VectorConverter)
        return (0..120).map { frame ->
            spring.getValueFromNanos(
                playTimeNanos = frame * 16_666_667L,
                initialValue = AnimationVector1D(from.value),
                targetValue = AnimationVector1D(to.value),
                initialVelocity = AnimationVector1D(0f),
            ).value.dp
        }
    }

    @Test
    fun `a font's ring never stands in by less than nothing, chosen or let go`() {
        // The spring bounces: let go, it swings a fifth of a dp below nothing on its way back, and
        // padding below nothing throws. Every change of Font or Numbers in Settings > Look crashed
        // Zenith on 4.0.2 (Play Console).
        val letGo = springing(FONT_RING_INSET, 0.dp)
        assertTrue("the spring no longer dips below nothing, so this no longer tests that", letGo.any { it < 0.dp })
        for (frame in letGo + springing(0.dp, FONT_RING_INSET)) {
            assertTrue("$frame", fontRingInset(frame) >= 0.dp)
        }
    }
}
