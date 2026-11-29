package com.gabriel.zenithui.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import com.gabriel.zenithui.data.AnimationTuning
import com.gabriel.zenithui.data.ArrivalFlips
import com.gabriel.zenithui.data.ArrivalMoves
import com.gabriel.zenithui.data.ArrivalStarter
import com.gabriel.zenithui.data.ArrivalStarts
import com.gabriel.zenithui.data.MadeArrival
import com.gabriel.zenithui.ui.theme.RingStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class MadeArrivalWaveTest {

    /** A Galaxy A55's screen, 1080 by 2340 pixels at 2.625 to the dp. */
    private val screen = Size(1080f, 2340f)
    private val dp = 2.625f
    private val middle = Offset(540f, 1170f)
    private val tuning = AnimationTuning()

    /** Where the light from [at] runs to: past the farthest corner, as GlassRing.reachFrom has it. */
    private fun reach(at: Offset): Float =
        hypot(maxOf(at.x, screen.width - at.x), maxOf(at.y, screen.height - at.y)) + 2f * 36f * dp

    private fun made(design: MadeArrival, from: Offset = middle, t: AnimationTuning = tuning, seed: Int = 0) =
        LiquidArrival.wave(design, from, screen, t, dp, seed) { at, _ -> reach(at) }

    private val design = MadeArrival(id = "m", name = "Mine")

    /** The middles of a home screen's icons: four columns, six rows, and a dock. */
    private val places: List<Offset> = buildList {
        for (row in 0 until 6) for (col in 0 until 4) add(Offset(135f + col * 270f, 300f + row * 300f))
        for (col in 0 until 4) add(Offset(135f + col * 270f, 2150f))
    }

    private fun met(wave: LiquidWave, at: Offset) = LiquidSpot().also { it.meet(wave) { at } }

    // ------------------------------------------------------------------ Liquid, made

    @Test
    fun `made from Liquid, it comes home exactly as Zenith's own Liquid does`() {
        for (t in listOf(tuning, tuning.paced(2f), tuning.paced(0.6f))) {
            for (from in listOf(middle, Offset(405f, 1500f), Offset(100f, 2150f))) {
                val ours = made(ArrivalStarter.LIQUID.madeAs("m", "Mine"), from, t)
                val theirs = LiquidArrival.wave(from, t, dp) { reach(from) }
                assertEquals(theirs.centre, ours.centre)
                assertEquals(theirs.reach, ours.reach, 0f)
                assertEquals(theirs.runMs, ours.runMs, 0.01f)
                assertEquals(theirs.leadMs, ours.leadMs, 0.01f)
                assertEquals(theirs.totalMs, ours.totalMs, 0.01f)
                assertEquals(theirs.stiffness, ours.stiffness, 0.01f)
                assertEquals(theirs.damping, ours.damping, 0f)
                assertEquals(theirs.light.durationMs, ours.light.durationMs, 0.01f)
                assertEquals(theirs.light.peak, ours.light.peak, 0f)
                for (at in places) {
                    val a = met(theirs, at)
                    val b = met(ours, at)
                    assertEquals("$at", a.delayMs, b.delayMs, 0.01f)
                    assertEquals("$at", a.startX, b.startX, 0.01f)
                    assertEquals("$at", a.startY, b.startY, 0.01f)
                    for (clock in listOf(0f, 120f, 300f, 600f, 900f)) {
                        val out = b.out(clock)
                        assertEquals(a.out(clock), out, 1e-4f)
                        assertEquals(theirs.scaleAt(out), ours.scaleAt(out), 1e-5f)
                        assertEquals(LiquidArrival.alphaAt(out), ours.alphaOf(out), 1e-5f)
                        assertEquals(0f, ours.spinAt(out), 0f)
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ what comes in first

    @Test
    fun `from the top, each row sets off together, the top first, the bottom by the end`() {
        val wave = made(design.copy(start = ArrivalStarts.TOP, move = ArrivalMoves.ABOVE, spreadMs = 600f))
        val rows = places.groupBy { it.y }.toSortedMap()
        val firsts = rows.values.map { row -> row.map { met(wave, it).delayMs }.also { d -> assertTrue(d.all { it == d[0] }) }.first() }
        firsts.zipWithNext { above, below -> assertTrue("$above before $below", above < below) }
        assertEquals(0f, met(wave, Offset(540f, 0f)).delayMs, 0f)
        assertEquals(600f, met(wave, Offset(540f, screen.height)).delayMs, 0.01f)
        // Nothing waits on a light to keep step with: the top row is not held back.
        assertEquals(0f, wave.leadMs, 0f)
    }

    @Test
    fun `from the bottom, the left and the right, the edge named first`() {
        val low = Offset(540f, 2000f)
        val high = Offset(540f, 300f)
        val left = Offset(100f, 1000f)
        val right = Offset(1000f, 1000f)
        val bottom = made(design.copy(start = ArrivalStarts.BOTTOM))
        assertTrue(met(bottom, low).delayMs < met(bottom, high).delayMs)
        val fromLeft = made(design.copy(start = ArrivalStarts.LEFT))
        assertTrue(met(fromLeft, left).delayMs < met(fromLeft, right).delayMs)
        val fromRight = made(design.copy(start = ArrivalStarts.RIGHT))
        assertTrue(met(fromRight, right).delayMs < met(fromRight, left).delayMs)
    }

    @Test
    fun `from the edges, the farther from the middle, the sooner`() {
        val wave = made(design.copy(start = ArrivalStarts.EDGES))
        val corner = met(wave, Offset(135f, 300f)).delayMs
        val near = met(wave, Offset(405f, 1200f)).delayMs
        assertTrue("$corner before $near", corner < near)
        assertEquals(wave.runMs, met(wave, middle).delayMs, 0.01f)
    }

    @Test
    fun `all at once, everything sets off together, and the arrival is one spring long`() {
        val wave = made(design.copy(start = ArrivalStarts.TOGETHER, spreadMs = 900f))
        for (at in places) assertEquals(0f, met(wave, at).delayMs, 0f)
        assertEquals(wave.settleMs, wave.totalMs, 0.01f)
    }

    @Test
    fun `shuffled, each sets off in its own time, and another order on another arrival`() {
        val shuffled = design.copy(start = ArrivalStarts.SHUFFLE, spreadMs = 650f)
        val one = made(shuffled, seed = 1)
        val again = made(shuffled, seed = 1)
        val another = made(shuffled, seed = 2)
        val delays = places.map { met(one, it).delayMs }
        assertTrue(delays.all { it in 0f..650f })
        assertTrue("spread out", delays.toSet().size > places.size / 2)
        assertEquals(delays, places.map { met(again, it).delayMs })
        assertNotEquals(delays, places.map { met(another, it).delayMs })
    }

    @Test
    fun `whatever comes in first, the arrival lasts until the last thing is still`() {
        for (start in ArrivalStarts.all) for (spread in listOf(0f, 300f, 1500f)) {
            val wave = made(design.copy(start = start, spreadMs = spread))
            for (at in places + listOf(Offset(0f, 0f), Offset(screen.width, screen.height))) {
                val spot = met(wave, at)
                assertTrue("$start/$spread at $at: ${spot.delayMs}", spot.delayMs >= 0f)
                assertTrue("$start/$spread at $at", spot.delayMs + wave.settleMs <= wave.totalMs + 0.01f)
                assertEquals(0f, spot.out(wave.totalMs), 0.003f)
            }
        }
    }

    // ------------------------------------------------------------------ where each thing comes from

    @Test
    fun `below, above, the left and the right are the whole distance that way`() {
        val far = 100f
        val at = Offset(300f, 700f)
        fun start(move: String) = met(made(design.copy(move = move, distance = far)), at).let { it.startX to it.startY }
        assertEquals(0f to far * dp, start(ArrivalMoves.BELOW))
        assertEquals(0f to -far * dp, start(ArrivalMoves.ABOVE))
        assertEquals(-far * dp to 0f, start(ArrivalMoves.LEFT))
        assertEquals(far * dp to 0f, start(ArrivalMoves.RIGHT))
        assertEquals(0f to 0f, start(ArrivalMoves.PLACE))
    }

    @Test
    fun `towards the middle or out from it, as far as the distance once far enough out`() {
        val at = Offset(135f, 300f)
        val outward = (at - middle) / (at - middle).getDistance()
        for (start in listOf(ArrivalStarts.MIDDLE, ArrivalStarts.TOP)) {
            val towards = met(made(design.copy(start = start, move = ArrivalMoves.MIDDLE, distance = 80f)), at)
            val away = met(made(design.copy(start = start, move = ArrivalMoves.OUTSIDE, distance = 80f)), at)
            assertTrue(towards.startX * outward.x + towards.startY * outward.y < 0f)
            assertTrue(away.startX * outward.x + away.startY * outward.y > 0f)
            assertEquals(80f * dp, hypot(towards.startX, towards.startY), 0.5f)
            assertEquals(80f * dp, hypot(away.startX, away.startY), 0.5f)
        }
        // Right at the middle there is no way to come from: it stays where it is.
        val still = met(made(design.copy(move = ArrivalMoves.OUTSIDE, distance = 80f)), middle)
        assertEquals(0f, still.startX, 0f)
        assertEquals(0f, still.startY, 0f)
    }

    // ------------------------------------------------------------------ how it is turned, and the light

    @Test
    fun `it is turned as far as set as it sets off, and none in its place`() {
        val wave = made(design.copy(spin = -90f, flip = ArrivalFlips.SIDE))
        assertEquals(-90f, wave.spinAt(1f), 0f)
        assertEquals(0f, wave.spinAt(0f), 0f)
        assertEquals(LiquidArrival.FLIP_DEGREES, wave.flipYAt(1f), 0f)
        assertEquals(0f, wave.flipXAt(1f), 0f)
        val forwards = made(design.copy(flip = ArrivalFlips.FORWARD))
        assertEquals(LiquidArrival.FLIP_DEGREES, forwards.flipXAt(1f), 0f)
        assertEquals(0f, forwards.flipYAt(1f), 0f)
    }

    @Test
    fun `fading in it starts clear, and not fading it is there all along`() {
        assertEquals(0f, made(design).alphaOf(1f), 0f)
        assertEquals(1f, made(design.copy(fade = false)).alphaOf(1f), 0f)
        assertEquals(1f, made(design.copy(fade = false)).alphaOf(0.4f), 0f)
    }

    @Test
    fun `its light runs from where it starts, as bright as set`() {
        assertEquals(Offset(540f, 0f), made(design.copy(start = ArrivalStarts.TOP)).centre)
        assertEquals(Offset(540f, screen.height), made(design.copy(start = ArrivalStarts.BOTTOM)).centre)
        assertEquals(Offset(0f, 1170f), made(design.copy(start = ArrivalStarts.LEFT)).centre)
        assertEquals(Offset(screen.width, 1170f), made(design.copy(start = ArrivalStarts.RIGHT)).centre)
        val icon = Offset(405f, 1500f)
        for (start in listOf(ArrivalStarts.MIDDLE, ArrivalStarts.EDGES, ArrivalStarts.SHUFFLE, ArrivalStarts.TOGETHER)) {
            assertEquals(icon, made(design.copy(start = start), from = icon).centre)
        }
        assertEquals(0.25f, made(design.copy(light = 0.25f)).light.peak, 0f)
        // All at once there is still a moment of light to see.
        assertTrue(made(design.copy(start = ArrivalStarts.TOGETHER, spreadMs = 0f)).light.durationMs >= LiquidArrival.LEAST_LIGHT_MS)
    }

    @Test
    fun `the Speed of Advanced animation settings runs one you made as it runs Liquid`() {
        val slow = made(design.copy(start = ArrivalStarts.TOP, spreadMs = 800f, stiffness = 300f))
        val quick = made(design.copy(start = ArrivalStarts.TOP, spreadMs = 800f, stiffness = 300f), t = tuning.paced(2f))
        assertEquals(slow.runMs / 2f, quick.runMs, 0.5f)
        assertEquals(slow.stiffness * 4f, quick.stiffness, 1f)
    }

    // ------------------------------------------------------------------ on a layer

    @Test
    fun `on a layer, one made is moved, grown, turned and faded as its wave has it`() {
        val wave = made(design.copy(move = ArrivalMoves.BELOW, distance = 40f, size = 0.5f, spin = 30f, flip = ArrivalFlips.FORWARD))
        val spot = met(wave, Offset(135f, 300f))
        val layer = GraphicsLayerScope().apply { arriveOn(wave, spot, 0.5f) }
        assertEquals(20f * dp, layer.translationY, 0.01f)
        assertEquals(0.75f, layer.scaleX, 1e-5f)
        assertEquals(0.75f, layer.alpha, 1e-5f)
        assertEquals(15f, layer.rotationZ, 1e-5f)
        assertEquals(LiquidArrival.FLIP_DEGREES / 2f, layer.rotationX, 1e-5f)
        assertEquals(0f, layer.rotationY, 0f)
        // Liquid's own sets only what Liquid always set.
        val liquid = LiquidArrival.wave(middle, tuning, dp) { reach(middle) }
        val plain = GraphicsLayerScope().apply { arriveOn(liquid, met(liquid, Offset(135f, 300f)), 0.5f) }
        assertEquals(0f, plain.rotationZ, 0f)
        assertEquals(0f, plain.rotationX, 0f)
    }

    @Test
    fun `the light a made one runs is Zenith's coming home light`() {
        val wave = made(design.copy(spreadMs = 700f, light = 0.5f))
        val expected = RingStyle.arrive(700f, 0.5f)
        assertEquals(expected.durationMs, wave.light.durationMs, 0f)
        assertEquals(expected.band, wave.light.band, 0f)
        assertEquals(expected.line, wave.light.line, 0f)
        assertEquals(expected.spreadAt(0.3f), wave.light.spreadAt(0.3f), 0f)
    }
}
