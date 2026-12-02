package com.gabriel.zenithui.data.server

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Connect's Featured shelf, kept on the phone: fetched whole once, then only asked about, and a
 * Look in it is never fetched again, since a Look never changes under its code.
 */
class FeaturedShelfTest {

    private val file = File.createTempFile("zenith-featured-", ".json").also { it.delete() }

    @After
    fun tidy() {
        file.delete()
        File(file.path + ".new").delete()
    }

    private fun <T> Reply<T>.yes(): T = (this as? Reply.Ok)?.value ?: error("expected a yes, got $this")
    private fun server(fake: FakeServer) = ZenithServer(fake.address, allowPlainHttp = true)
    private fun look(name: String) = """{"format":"zenith-look","name":"$name","settings":"{}","layout":"[]"}"""
    private fun nameIn(look: FeaturedLook) = JSONObject(look.look!!).getString("name")

    /** The shelf whole, as the server sends it now. */
    private fun whole(vararg looks: Pair<String, String>) =
        """{"looks":[${looks.joinToString(",") { (code, name) -> """{"code":"$code","name":"$name","look":${look(name)}}""" }}]}"""

    /** The real server's way: the shelf whole, with its tag, and only "the same" to a phone that has it. */
    private fun shelfServer(tag: String, shelf: () -> String) = FakeServer { asked ->
        if (asked.header("If-None-Match") == tag) FakeServer.Answered(304, headers = listOf("ETag" to tag))
        else FakeServer.gzip(200, shelf(), "ETag" to tag)
    }

    @Test
    fun `the shelf is fetched whole once, and after that only asked about`() = runBlocking {
        shelfServer("\"t1\"") { whole("BCDFGH" to "Night", "CDFGHJ" to "Day") }.use { fake ->
            val shelf = FeaturedShelf(server(fake), file)
            assertEquals(listOf("Night", "Day"), shelf.load().yes().map(::nameIn))
            assertEquals(listOf("Night", "Day"), shelf.load().yes().map(::nameIn))
            // Zenith started again holds it too.
            assertEquals(listOf("Night", "Day"), FeaturedShelf(server(fake), file).load().yes().map(::nameIn))
            assertEquals(listOf(null, "\"t1\"", "\"t1\""), fake.asked.map { it.header("If-None-Match") })
        }
    }

    @Test
    fun `a Look on the shelf opens from it, without asking`() = runBlocking {
        shelfServer("\"t1\"") { whole("BCDFGH" to "Night") }.use { fake ->
            val shelf = FeaturedShelf(server(fake), file)
            assertNull(shelf.look("BCDFGH"))
            shelf.load().yes()
            assertEquals("Night", JSONObject(shelf.look("BCDFGH")!!).getString("name"))
            assertNull(shelf.look("CDFGHJ"))
            assertEquals("Night", JSONObject(FeaturedShelf(server(fake), file).look("BCDFGH")!!).getString("name"))
            assertEquals(1, fake.asked.size)
        }
    }

    @Test
    fun `from a server that sends codes only, each Look is fetched by its code once`() = runBlocking {
        val featured = AtomicReference(listOf("BCDFGH" to "Night", "CDFGHJ" to "Day"))
        FakeServer { asked ->
            val code = asked.path.substringAfter("code=", "")
            when {
                asked.path.startsWith("/v1/looks/featured") ->
                    FakeServer.json(200, """{"looks":[${featured.get().joinToString(",") { (c, n) -> """{"code":"$c","name":"$n"}""" }}]}""")
                featured.get().any { it.first == code } -> FakeServer.json(200, look(featured.get().first { it.first == code }.second))
                else -> FakeServer.json(404, """{"error":"no_look","message":"Nobody has shared a Look with that code."}""")
            }
        }.use { fake ->
            val shelf = FeaturedShelf(server(fake), file)
            assertEquals(listOf("Night", "Day"), shelf.load().yes().map(::nameIn))
            assertEquals(3, fake.asked.size)
            fake.asked.clear()
            assertEquals(listOf("Night", "Day"), shelf.load().yes().map(::nameIn))
            assertEquals(listOf("/v1/looks/featured?full=1"), fake.asked.map { it.path })
            fake.asked.clear()
            featured.set(listOf("DFGHJK" to "Dusk") + featured.get())
            assertEquals(listOf("Dusk", "Night", "Day"), shelf.load().yes().map(::nameIn))
            assertEquals(listOf("/v1/looks/featured?full=1", "/v1/look?code=DFGHJK"), fake.asked.map { it.path })
        }
    }

    @Test
    fun `no more Looks are fetched than the shelf shows`() = runBlocking {
        val codes = listOf("BCDFGH", "CDFGHJ", "DFGHJK", "FGHJKL", "GHJKLM")
        FakeServer { asked ->
            if (asked.path.startsWith("/v1/looks/featured")) FakeServer.json(200, """{"looks":[${codes.joinToString(",") { """{"code":"$it","name":"$it"}""" }}]}""")
            else FakeServer.json(200, look(asked.path.substringAfter("code=")))
        }.use { fake ->
            assertEquals(codes.take(3), FeaturedShelf(server(fake), file, most = 3).load().yes().map(::nameIn))
            assertEquals(4, fake.asked.size)
        }
    }

    @Test
    fun `a Look that could not be fetched is asked for again next time`() = runBlocking {
        val busy = AtomicBoolean(true)
        FakeServer { asked ->
            when {
                asked.path.startsWith("/v1/looks/featured") ->
                    if (asked.header("If-None-Match") == "\"t1\"") FakeServer.Answered(304, headers = listOf("ETag" to "\"t1\""))
                    // One Look too big to fit in the answer: named by its code alone.
                    else FakeServer.gzip(200, """{"looks":[{"code":"BCDFGH","name":"Night","look":${look("Night")}},{"code":"CDFGHJ","name":"Big"}]}""", "ETag" to "\"t1\"")
                busy.get() -> FakeServer.json(503, """{"error":"busy","message":"Busy. Try again."}""")
                else -> FakeServer.json(200, look("Big"))
            }
        }.use { fake ->
            val shelf = FeaturedShelf(server(fake), file)
            assertEquals(listOf("Night"), shelf.load().yes().map(::nameIn))
            busy.set(false)
            assertEquals(listOf("Night", "Big"), shelf.load().yes().map(::nameIn))
            // Whole now: from here on only asked about.
            assertEquals(listOf("Night", "Big"), shelf.load().yes().map(::nameIn))
            assertEquals(listOf(null, null, "\"t1\""), fake.asked.filter { it.path.startsWith("/v1/looks/featured") }.map { it.header("If-None-Match") })
        }
    }

    @Test
    fun `a no from the server shows the shelf last held, and no answer shows none`() = runBlocking {
        val refusing = AtomicBoolean(true)
        FakeServer {
            if (refusing.get()) FakeServer.json(429, """{"error":"slow_down","message":"Too many tries."}""")
            else FakeServer.gzip(200, whole("BCDFGH" to "Night"), "ETag" to "\"t1\"")
        }.use { fake ->
            val shelf = FeaturedShelf(server(fake), file)
            // Nothing held yet: the no is passed on.
            assertEquals("slow_down", (shelf.load() as Reply.Refused).error)
            refusing.set(false)
            shelf.load().yes()
            refusing.set(true)
            assertEquals(listOf("Night"), shelf.load().yes().map(::nameIn))
        }
        // The server gone: out of reach, whatever is held.
        assertEquals(Reply.Unreachable(Reply.NO_ANSWER), FeaturedShelf(ZenithServer("http://127.0.0.1:9", allowPlainHttp = true), file).load())
    }

    @Test
    fun `a copy on the phone that is not a whole shelf is as good as none`() = runBlocking {
        shelfServer("\"t1\"") { whole("BCDFGH" to "Night") }.use { fake ->
            val broken = listOf(
                "not JSON",
                " ".repeat(3 * 1024 * 1024),
                // A tag that would break the request it is sent back in.
                """{"tag":"\"t1\"\r\nX-Other: 1","looks":[]}""",
                // Under the right tag, but not all there.
                """{"tag":"\"t1\"","looks":[{"code":"BCDFGH","name":"Night"}]}""",
                """{"tag":"\"t1\"","looks":[{"code":"nope","name":"Night","look":${look("Night")}}]}""",
            )
            for (copy in broken) {
                file.writeText(copy)
                fake.asked.clear()
                assertEquals(listOf("Night"), FeaturedShelf(server(fake), file).load().yes().map(::nameIn))
                assertEquals(listOf<String?>(null), fake.asked.map { it.header("If-None-Match") })
            }
            // Fetched whole, it is kept whole.
            fake.asked.clear()
            assertEquals(listOf("Night"), FeaturedShelf(server(fake), file).load().yes().map(::nameIn))
            assertEquals(listOf("\"t1\""), fake.asked.map { it.header("If-None-Match") })
        }
    }
}
