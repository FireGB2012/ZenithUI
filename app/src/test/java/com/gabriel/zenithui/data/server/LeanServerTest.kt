package com.gabriel.zenithui.data.server

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The app's client spends as few megabytes as it can: it asks for gzip and reads it, sends
 * backups and Looks gzipped, and asks for Connect's Featured shelf whole, once, then only whether
 * it changed. Against a stand-in server ([FakeServer]), so a server from before all that, and one
 * that answers with something it never should, can be tried too. The real server is tried in
 * ZenithServerTest.
 */
class LeanServerTest {

    private fun <T> Reply<T>.yes(): T = (this as? Reply.Ok)?.value ?: error("expected a yes, got $this")
    private fun Reply<*>.no(): Reply.Refused = this as? Reply.Refused ?: error("expected a no, got $this")
    private fun server(fake: FakeServer) = ZenithServer(fake.address, allowPlainHttp = true)

    /** A backup as the app sends one: long, and mostly the same few words over and over. */
    private val backup = """{"format":"zenith-ui-backup","version":1,"settings":{"userName":"Gabriel ÆØÅ ✨"},"layout":[""" +
        (0 until 60).joinToString(",") { """{"type":"app","id":"a$it","page":0,"x":${it % 5},"y":${it / 5},"packageName":"com.example.app$it","className":".Main"}""" } +
        "]}"
    private val look = """{"format":"zenith-look","name":"Night ✨","settings":"{}","layout":"[]"}"""

    @Test
    fun `the app asks for gzip and reads it`() = runBlocking {
        FakeServer { FakeServer.gzip(200, """{"ok":true,"name":"zenith","google":true}""") }.use { fake ->
            assertEquals(true, server(fake).health().yes())
            assertEquals("gzip", fake.asked.single().header("Accept-Encoding"))
        }
        // A server that does not gzip is read as it always was.
        FakeServer { FakeServer.json(200, """{"ok":true,"google":false}""") }.use { fake ->
            assertEquals(false, server(fake).health().yes())
        }
    }

    @Test
    fun `an answer that unpacks to more than any answer may be is out of reach`() = runBlocking {
        // A few kilobytes that unpack to megabytes: the app stops reading at the most it ever reads.
        val bomb = """{"ok":true,"google":true,"pad":"${"a".repeat(3 * 1024 * 1024)}"}"""
        FakeServer { FakeServer.gzip(200, bomb) }.use { fake ->
            assertEquals(Reply.Unreachable(Reply.NO_ANSWER), server(fake).health())
        }
        // Something that says it is gzip and is not.
        FakeServer { FakeServer.Answered(200, """{"ok":true}""".toByteArray(), listOf("Content-Encoding" to "gzip")) }.use { fake ->
            assertEquals(Reply.Unreachable(Reply.NO_ANSWER), server(fake).health())
        }
    }

    @Test
    fun `a backup and a Look go up gzipped`() = runBlocking {
        FakeServer { asked ->
            if (asked.path == "/v1/backup") FakeServer.json(200, """{"savedAt":1791132740824}""") else FakeServer.json(201, """{"code":"BCDFGH"}""")
        }.use { fake ->
            val server = server(fake)
            assertEquals(1791132740824L, server.saveBackup("token", backup).yes())
            assertEquals("BCDFGH", server.shareLook("token", look).yes())
            assertEquals(listOf("gzip", "gzip"), fake.asked.map { it.header("Content-Encoding") })
            // Unpacked, exactly what was sent, letters that are not ASCII and all.
            assertEquals(listOf(backup, look), fake.asked.map { it.text })
            assertTrue("a backup gzipped is a small part of it", fake.asked[0].body.size * 5 < backup.toByteArray().size)
        }
    }

    @Test
    fun `a server from before gzip is sent uploads as they are, from then on`() = runBlocking {
        // What the server said to a gzipped upload before it could read one.
        FakeServer { asked ->
            if (asked.header("Content-Encoding") == "gzip") FakeServer.json(400, """{"error":"bad_json","message":"A backup is JSON."}""")
            else FakeServer.json(200, """{"savedAt":1791132740824}""")
        }.use { fake ->
            val server = server(fake)
            assertEquals(1791132740824L, server.saveBackup("token", backup).yes())
            assertEquals(listOf("gzip", null), fake.asked.map { it.header("Content-Encoding") })
            assertEquals(backup, fake.asked[1].text)
            fake.asked.clear()
            assertEquals(1791132740824L, server.saveBackup("token", backup).yes())
            assertEquals(listOf<String?>(null), fake.asked.map { it.header("Content-Encoding") })
        }
    }

    @Test
    fun `a no to a gzipped upload that is about something else is not asked again`() = runBlocking {
        FakeServer { FakeServer.json(401, """{"error":"signed_out","message":"Sign in again."}""") }.use { fake ->
            assertTrue(server(fake).saveBackup("token", backup).no().signedOut)
            assertEquals(1, fake.asked.size)
        }
    }

    @Test
    fun `the Featured shelf comes whole in one ask, and after that the server only says it is the same`() = runBlocking {
        val shelf = """{"looks":[{"code":"BCDFGH","name":"Night ✨","look":{"format":"zenith-look","name":"Night ✨"}},{"code":"CDFGHJ","name":"Day"}]}"""
        FakeServer { asked ->
            if (asked.header("If-None-Match") == "\"t1\"") FakeServer.Answered(304, headers = listOf("ETag" to "\"t1\""))
            else FakeServer.gzip(200, shelf, "ETag" to "\"t1\"")
        }.use { fake ->
            val server = server(fake)
            val fresh = server.featuredShelf(null).yes() as Shelf.Fresh
            assertEquals("\"t1\"", fresh.tag)
            assertEquals(listOf("BCDFGH" to "Night ✨", "CDFGHJ" to "Day"), fresh.looks.map { it.code to it.name })
            assertEquals("Night ✨", JSONObject(fresh.looks[0].look!!).getString("name"))
            // One the server could not fit is named by its code alone, to be opened by it.
            assertNull(fresh.looks[1].look)
            assertEquals(Shelf.Same, server.featuredShelf(fresh.tag).yes())
            assertEquals(listOf("/v1/looks/featured?full=1", "/v1/looks/featured?full=1"), fake.asked.map { it.path })
            assertEquals(listOf(null, "\"t1\""), fake.asked.map { it.header("If-None-Match") })
        }
    }

    @Test
    fun `a server from before the shelf sends codes and names, and no tag`() = runBlocking {
        FakeServer { FakeServer.json(200, """{"looks":[{"code":"BCDFGH","name":"Night"},{"code":"nope","name":"Bad"},{"code":"CDFGHJ","name":"Two\nlines"},{"code":"BCDFGH","name":"Again"}]}""") }.use { fake ->
            val fresh = server(fake).featuredShelf(null).yes() as Shelf.Fresh
            assertNull(fresh.tag)
            // Only real codes, each once, under names that are one line.
            assertEquals(listOf(FeaturedLook("BCDFGH", "Night", null), FeaturedLook("CDFGHJ", "Two lines", null)), fresh.looks)
            // And the list Settings shows reads the same way.
            assertEquals(listOf(SharedLook("BCDFGH", "Night"), SharedLook("CDFGHJ", "Two lines")), server(fake).featuredLooks().yes())
        }
    }

    @Test
    fun `a tag that could not be sent back as it came is not kept`() = runBlocking {
        for (bad in listOf("t1", "\"with space\"", "\"" + "a".repeat(200) + "\"", "\"\"")) {
            FakeServer { FakeServer.json(200, """{"looks":[]}""", "ETag" to bad) }.use { fake ->
                assertNull(bad, (server(fake).featuredShelf(null).yes() as Shelf.Fresh).tag)
            }
        }
        assertEquals("W/\"t1\"", Shelf.tagOf("W/\"t1\""))
        assertNull(Shelf.tagOf("\"t1\"\r\nX-Other: 1"))
    }

    @Test
    fun `nothing changed is no answer when nothing was asked about`() = runBlocking {
        FakeServer { FakeServer.Answered(304) }.use { fake ->
            assertEquals(Reply.Unreachable(), server(fake).featuredShelf(null))
        }
    }
}
