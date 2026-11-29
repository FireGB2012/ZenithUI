package com.gabriel.zenithui.data

import com.gabriel.zenithui.ui.home.FlyIn
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MadeArrivalsTest {

    private val rain = MadeArrival(
        id = "abc123",
        name = "Rain",
        start = ArrivalStarts.TOP,
        spreadMs = 700f,
        move = ArrivalMoves.ABOVE,
        distance = 150f,
        size = 1.2f,
        spin = -45f,
        flip = ArrivalFlips.FORWARD,
        fade = false,
        stiffness = 300f,
        damping = 0.5f,
        light = 0.25f,
    )

    // ------------------------------------------------------------------ written and read back

    @Test
    fun `one you made reads back exactly as it was written`() {
        assertEquals(rain, MadeArrival.fromJson(JSONObject(rain.toJson().toString())))
    }

    @Test
    fun `they travel in the settings, and so in a backup, with Coming home on one of them`() {
        val settings = ZenithSettings(madeArrivals = listOf(rain, rain.copy(id = "def456", name = "Pop")), arrival = rain.style)
        val back = ZenithSettings.fromJson(JSONObject(settings.toJson().toString()))
        assertEquals(settings.madeArrivals, back.madeArrivals)
        assertEquals("made:abc123", back.arrival)
        val config = ZenithConfig(settings = settings)
        assertEquals(settings.madeArrivals, ZenithConfig.parse(config.toJson(0L).toString())?.settings?.madeArrivals)
    }

    @Test
    fun `settings from before there were any read as none`() {
        val old = ZenithSettings().toJson().apply { remove("madeArrivals") }
        assertEquals(emptyList<MadeArrival>(), ZenithSettings.fromJson(old).madeArrivals)
    }

    @Test
    fun `a damaged one is put right rather than lost, inside what can be drawn`() {
        val o = JSONObject()
            .put("id", "x")
            .put("name", "A name\nfar, far longer than anybody would ever want to read")
            .put("start", "sideways")
            .put("spread", 1e9)
            .put("move", "teleport")
            .put("dist", -50)
            .put("size", 40)
            .put("spin", 1e6)
            .put("flip", "twice")
            .put("k", 0)
            .put("d", 7)
            .put("light", -1)
        val read = MadeArrival.fromJson(o)!!
        assertEquals(MadeArrivals.MOST_NAME, read.name.length)
        assertFalse(read.name.contains('\n'))
        assertEquals(ArrivalStarts.MIDDLE, read.start)
        assertEquals(MadeArrivals.MOST_SPREAD_MS, read.spreadMs, 0f)
        assertEquals(ArrivalMoves.MIDDLE, read.move)
        assertEquals(0f, read.distance, 0f)
        assertEquals(MadeArrivals.MOST_SIZE, read.size, 0f)
        assertEquals(MadeArrivals.MOST_SPIN, read.spin, 0f)
        assertEquals(ArrivalFlips.NONE, read.flip)
        assertEquals(MadeArrivals.LEAST_STIFFNESS, read.stiffness, 0f)
        assertEquals(MadeArrivals.MOST_DAMPING, read.damping, 0f)
        assertEquals(0f, read.light, 0f)
    }

    @Test
    fun `a number that is not a number is the number as it comes`() {
        // org.json reads the word NaN as a number: it must never reach a spring or a layer.
        val o = JSONObject("""{"id":"n","spread":NaN,"dist":NaN,"size":NaN,"spin":NaN,"k":NaN,"d":NaN,"light":NaN}""")
        assertEquals(MadeArrival("n"), MadeArrival.fromJson(o))
    }

    @Test
    fun `one with no id is not kept, nor one twice, nor more than there can be`() {
        assertNull(MadeArrival.fromJson(JSONObject().put("name", "Nobody")))
        val list = JSONArray()
        list.put(rain.toJson())
        list.put(rain.copy(name = "Again").toJson())
        repeat(MadeArrivals.MOST + 5) { list.put(rain.copy(id = "id$it").toJson()) }
        val settings = ZenithSettings.fromJson(ZenithSettings().toJson().put("madeArrivals", list))
        assertEquals(MadeArrivals.MOST, settings.madeArrivals.size)
        assertEquals(1, settings.madeArrivals.count { it.id == rain.id })
        assertEquals("Rain", settings.madeArrivals.first().name)
    }

    // ------------------------------------------------------------------ which one is in use

    @Test
    fun `Coming home is one of yours only while it is kept`() {
        val settings = ZenithSettings(madeArrivals = listOf(rain), arrival = rain.style)
        assertEquals(rain, MadeArrivals.inUse(settings))
        assertNull(MadeArrivals.inUse(settings.copy(arrival = "liquid")))
        assertNull(MadeArrivals.inUse(settings.copy(madeArrivals = emptyList())))
        assertNull(MadeArrivals.inUse(settings.copy(arrival = "made:")))
    }

    @Test
    fun `Zenith's own four are the four the home screen knows, and anything else is Liquid among them`() {
        assertEquals(FlyIn.styles, MadeArrivals.BUILT_IN)
        for (style in MadeArrivals.BUILT_IN) assertEquals(style, MadeArrivals.builtIn(style))
        assertEquals("liquid", MadeArrivals.builtIn(rain.style))
        assertEquals("liquid", MadeArrivals.builtIn("made:gone"))
        assertEquals("liquid", MadeArrivals.builtIn("spiral"))
    }

    @Test
    fun `a style is told from an id and back`() {
        assertEquals("made:abc123", MadeArrivals.styleOf("abc123"))
        assertEquals("abc123", MadeArrivals.idOf("made:abc123"))
        assertNull(MadeArrivals.idOf("made:"))
        assertNull(MadeArrivals.idOf("liquid"))
        assertTrue(MadeArrivals.isMade("made:x"))
        assertFalse(MadeArrivals.isMade("cascade"))
    }

    // ------------------------------------------------------------------ keeping, using and deleting

    @Test
    fun `a new one goes first, a changed one stays where it was, and past the most none is added`() {
        val pop = rain.copy(id = "pop", name = "Pop")
        val list = MadeArrivals.saved(listOf(rain), pop)
        assertEquals(listOf("pop", "abc123"), list.map { it.id })
        val renamed = MadeArrivals.saved(list, rain.copy(name = "Drizzle"))
        assertEquals(listOf("pop", "abc123"), renamed.map { it.id })
        assertEquals("Drizzle", renamed[1].name)
        val full = List(MadeArrivals.MOST) { rain.copy(id = "f$it") }
        assertEquals(full, MadeArrivals.saved(full, pop))
        assertFalse(MadeArrivals.canMakeMore(full))
    }

    @Test
    fun `using one keeps it and makes it Coming home`() {
        val used = MadeArrivals.used(ZenithSettings(), rain)
        assertEquals(listOf(rain), used.madeArrivals)
        assertEquals(rain.style, used.arrival)
        // With no room for another, a new one changes nothing, and Coming home stays as it was.
        val full = ZenithSettings(madeArrivals = List(MadeArrivals.MOST) { rain.copy(id = "f$it") }, arrival = "cascade")
        assertEquals(full, MadeArrivals.used(full, rain))
    }

    @Test
    fun `deleting the one in use comes home on Liquid again, and any other leaves Coming home alone`() {
        val pop = rain.copy(id = "pop")
        val settings = ZenithSettings(madeArrivals = listOf(rain, pop), arrival = rain.style)
        val gone = MadeArrivals.deleted(settings, rain.id)
        assertEquals(listOf(pop), gone.madeArrivals)
        assertEquals("liquid", gone.arrival)
        val other = MadeArrivals.deleted(settings, pop.id)
        assertEquals(rain.style, other.arrival)
        assertEquals("below", MadeArrivals.deleted(settings.copy(arrival = "below"), rain.id).arrival)
    }

    @Test
    fun `a new one is called what none of them is`() {
        assertEquals("My animation", MadeArrivals.nextName(emptyList()))
        val one = listOf(rain.copy(name = "My animation"))
        assertEquals("My animation 2", MadeArrivals.nextName(one))
        assertEquals("My animation 3", MadeArrivals.nextName(one + rain.copy(id = "b", name = "My animation 2")))
    }

    @Test
    fun `a name is one line, no longer than a name can be`() {
        assertEquals("Morning rush", MadeArrivals.cleanName("  Morning\n\trush  "))
        assertEquals(MadeArrivals.MOST_NAME, MadeArrivals.cleanName("x".repeat(80)).length)
    }

    // ------------------------------------------------------------------ Looks

    @Test
    fun `a Look keeps one of yours on this phone, and says Liquid on any other`() {
        val settings = ZenithSettings(madeArrivals = listOf(rain), arrival = rain.style)
        val look = Looks.capture(settings, emptyList(), "Mine", "l1", 0L)
        val (worn, _) = Looks.apply(settings.copy(arrival = "below"), look)
        assertEquals(rain.style, worn.arrival)
        assertEquals(rain, MadeArrivals.inUse(worn))
        val shared = Looks.forSharing(look)
        assertEquals("liquid", JSONObject(shared.settings).getString("arrival"))
        val theirs = Looks.fromElsewhere(look)
        assertEquals("liquid", JSONObject(theirs.settings).getString("arrival"))
        // Your own are not in a Look at all: only which one is in use.
        assertFalse(JSONObject(look.settings).has("madeArrivals"))
    }

    @Test
    fun `a Look of Zenith's own four is shared as it is`() {
        val look = Looks.capture(ZenithSettings(arrival = "cascade"), emptyList(), "Mine", "l1", 0L)
        assertEquals("cascade", JSONObject(Looks.forSharing(look).settings).getString("arrival"))
    }

    // ------------------------------------------------------------------ the feel

    @Test
    fun `bounce is said as how far past its place a thing goes`() {
        assertEquals(0f, MadeArrivals.overshoot(1f), 0f)
        // Liquid's spring: a hair, 1.5%, past its place and back.
        assertEquals(0.015f, MadeArrivals.overshoot(0.8f), 0.001f)
        assertEquals(0.163f, MadeArrivals.overshoot(0.5f), 0.002f)
        var last = 1f
        for (step in 0..20) {
            val damping = MadeArrivals.LEAST_DAMPING + step * (1f - MadeArrivals.LEAST_DAMPING) / 20f
            val past = MadeArrivals.overshoot(damping)
            assertTrue("$damping: $past", past <= last)
            last = past
        }
    }

    @Test
    fun `the maker's bounce and speed go both ways, and stay inside what can be kept`() {
        for (damping in listOf(0.25f, 0.5f, 0.8f, 1f)) {
            assertEquals(damping, MadeArrivals.dampingOf(MadeArrivals.bounceOf(damping)), 1e-5f)
        }
        assertEquals(MadeArrivals.MOST_DAMPING, MadeArrivals.dampingOf(0f), 0f)
        assertEquals(MadeArrivals.LEAST_DAMPING, MadeArrivals.dampingOf(1f), 0f)
        assertEquals(1f, MadeArrivals.speedOf(MadeArrivals.BASE_STIFFNESS), 1e-5f)
        for (speed in listOf(MadeArrivals.LEAST_SPEED, 1f, 1.5f, MadeArrivals.MOST_SPEED)) {
            val stiffness = MadeArrivals.stiffnessOf(speed)
            assertEquals(speed, MadeArrivals.speedOf(stiffness), 1e-4f)
            assertTrue(stiffness in MadeArrivals.LEAST_STIFFNESS..MadeArrivals.MOST_STIFFNESS)
        }
    }

    // ------------------------------------------------------------------ where the maker starts

    @Test
    fun `starting from Liquid is Zenith's own Liquid, number for number`() {
        val liquid = ArrivalStarter.LIQUID.madeAs("id", "Name")
        val tuning = AnimationTuning()
        assertEquals(ArrivalStarts.MIDDLE, liquid.start)
        assertEquals(ArrivalMoves.MIDDLE, liquid.move)
        assertEquals(tuning[Tune.ArriveWave], liquid.spreadMs, 0f)
        assertEquals(tuning[Tune.ArriveStiffness], liquid.stiffness, 0f)
        assertEquals(tuning[Tune.ArriveDamping], liquid.damping, 0f)
        assertEquals(tuning[Tune.ArriveFrom], liquid.size, 0f)
        assertEquals(tuning[Tune.ArrivePull], liquid.distance, 0f)
        assertEquals(tuning[Tune.ArriveLight], liquid.light, 0f)
        assertEquals(0f, liquid.spin, 0f)
        assertEquals(ArrivalFlips.NONE, liquid.flip)
        assertTrue(liquid.fade)
    }

    @Test
    fun `every starting point keeps the id and name, is its own, and survives being kept`() {
        val made = ArrivalStarter.entries.map { it.madeAs("id", "Name") }
        assertEquals(made.size, made.toSet().size)
        for ((starter, design) in ArrivalStarter.entries.zip(made)) {
            assertEquals("id", design.id)
            assertEquals("Name", design.name)
            assertEquals(starter, ArrivalStarter.of(design))
            assertEquals(design, MadeArrival.fromJson(JSONObject(design.toJson().toString())))
        }
        assertNull(ArrivalStarter.of(made[0].copy(spin = 12f)))
        assertNotEquals(made[0], made[1])
    }
}
