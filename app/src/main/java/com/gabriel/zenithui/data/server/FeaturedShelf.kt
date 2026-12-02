package com.gabriel.zenithui.data.server

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Zenith Connect's Featured shelf, kept on the phone in [file] (the cache folder). Connect asks
 * for it each time it opens; while the shelf is the same, the server says so in a few hundred
 * bytes and what is kept here is shown. A Look never changes under its code, so one held here is
 * never fetched again, from a server that sends whole shelves or one that sends codes only.
 *
 * Kept exactly as the server sent it. Every Look on it is a stranger's and is read through
 * Looks.fromElsewhere each time it is shown (ZenithViewModel.strangersLook), never once and kept
 * that way, so a copy here can never hold more than the server could send.
 */
class FeaturedShelf(
    private val server: ZenithServer,
    private val file: File?,
    /** How many Looks the shelf shows: no more are fetched or kept. */
    private val most: Int = MOST_SHOWN,
) {
    /** A shelf, and the tag it came with: none when it was not whole, so it is asked for whole again. */
    private class Held(val tag: String?, val looks: List<FeaturedLook>)

    private val asking = Mutex()

    @Volatile
    private var held: Held? = null

    @Volatile
    private var fileRead = false

    /**
     * The shelf as it is now, each Look on it as JSON, newest first. Unreachable when the server
     * could not be reached; when it answered no (busy, too many asks), the shelf last held if
     * there is one, and the no if there is not.
     */
    suspend fun load(): Reply<List<FeaturedLook>> = asking.withLock {
        val before = held()
        when (val reply = server.featuredShelf(before?.tag)) {
            is Reply.Ok -> when (val shelf = reply.value) {
                // Only ever said to the tag of a shelf held here.
                Shelf.Same -> Reply.Ok(before?.looks.orEmpty())
                is Shelf.Fresh -> {
                    val wanted = shelf.looks.take(most)
                    val looks = filled(wanted, before)
                    // A Look that could not be fetched is asked for next time: not whole, no tag.
                    keep(Held(shelf.tag.takeIf { looks.size == wanted.size }, looks))
                    Reply.Ok(looks)
                }
            }
            is Reply.Refused -> before?.let { Reply.Ok(it.looks) } ?: reply
            is Reply.Unreachable -> reply
        }
    }

    /** A Look on the shelf held here, by its code, as the server sent it; null when it is not on it. */
    suspend fun look(code: String): String? = held()?.looks?.firstOrNull { it.code == code }?.look

    /**
     * [looks] with every Look in it: the server's, then one held already under the same code,
     * then one fetched by its code, all at once. One that cannot be had is left off.
     */
    private suspend fun filled(looks: List<FeaturedLook>, before: Held?): List<FeaturedLook> = coroutineScope {
        val known = before?.looks.orEmpty().associateBy { it.code }
        looks.map { one ->
            async {
                when {
                    one.look != null -> one
                    known[one.code]?.look != null -> one.copy(look = known.getValue(one.code).look)
                    else -> (server.openLook(one.code) as? Reply.Ok)?.value
                        ?.takeIf { text -> runCatching { JSONObject(text) }.isSuccess }
                        ?.let { one.copy(look = it) }
                }
            }
        }.awaitAll().filterNotNull()
    }

    private suspend fun held(): Held? {
        if (!fileRead) {
            val fromFile = withContext(Dispatchers.IO) { readFile() }
            synchronized(this) {
                if (!fileRead) {
                    held = fromFile
                    fileRead = true
                }
            }
        }
        return held
    }

    private suspend fun keep(shelf: Held) {
        synchronized(this) {
            held = shelf
            fileRead = true
        }
        withContext(Dispatchers.IO) { writeFile(shelf) }
    }

    /** The shelf kept in [file], or none when there is none or it is not a whole shelf. Never throws. */
    private fun readFile(): Held? = runCatching {
        val file = file ?: return null
        if (!file.isFile || file.length() > MOST_FILE) return null
        val o = JSONObject(file.readText())
        val looks = FeaturedLook.listFrom(o)
        // Anything passed over in reading it, and the copy is not the shelf the tag names.
        val whole = looks.size == o.getJSONArray("looks").length() && looks.all { it.look != null }
        Held(if (whole) Shelf.tagOf(o.optString("tag")) else null, looks.filter { it.look != null })
    }.getOrNull()

    /** Writes [shelf] to [file] in the shape the server sends one, whole or not at all. */
    private fun writeFile(shelf: Held) {
        val file = file ?: return
        runCatching {
            val looks = JSONArray()
            shelf.looks.forEach { one ->
                looks.put(JSONObject().put("code", one.code).put("name", one.name).put("look", JSONObject(one.look!!)))
            }
            val text = JSONObject().put("tag", shelf.tag ?: "").put("looks", looks).toString()
            val next = File(file.path + ".new")
            next.writeText(text)
            if (!next.renameTo(file)) {
                file.delete()
                next.renameTo(file)
            }
        }
    }

    companion object {
        /** What Connect's Featured shelf shows. */
        const val MOST_SHOWN = 12

        /** No shelf kept is anywhere near this: the server sends no more than three quarters of a megabyte of one. */
        private const val MOST_FILE = 2L * 1024 * 1024
    }
}
