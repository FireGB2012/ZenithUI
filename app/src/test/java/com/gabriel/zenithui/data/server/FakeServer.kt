package com.gabriel.zenithui.data.server

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * A stand-in for Zenith's server, for what the real one never does: being the one from before
 * gzip, answering with a gzip bomb, saying no on purpose. Answers each request with [answer], one
 * request to a connection, and writes down what it was asked in [asked].
 */
class FakeServer(@Volatile var answer: (Asked) -> Answered) : AutoCloseable {

    class Asked(val method: String, val path: String, private val headers: Map<String, String>, val body: ByteArray) {
        fun header(name: String): String? = headers[name.lowercase()]

        /** The body as text, unpacked if it came gzipped. */
        val text: String
            get() = (if (header("Content-Encoding") == "gzip") GZIPInputStream(body.inputStream()).use { it.readBytes() } else body)
                .toString(Charsets.UTF_8)
    }

    class Answered(val status: Int, val body: ByteArray = ByteArray(0), val headers: List<Pair<String, String>> = emptyList())

    private val socket = ServerSocket(0, 50, InetAddress.getLoopbackAddress())

    /** Where it listens, for ZenithServer(address, allowPlainHttp = true). */
    val address = "http://127.0.0.1:${socket.localPort}"

    val asked = CopyOnWriteArrayList<Asked>()

    init {
        Thread {
            while (true) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                runCatching { client.use(::serve) }
            }
        }.apply { isDaemon = true }.start()
    }

    private fun serve(client: Socket) {
        val input = client.getInputStream()
        val head = input.readHead()
        val lines = head.split("\r\n")
        val (method, path) = lines.first().split(" ").let { it[0] to it[1] }
        val headers = lines.drop(1).filter { ':' in it }.associate { it.substringBefore(':').trim().lowercase() to it.substringAfter(':').trim() }
        val length = headers["content-length"]?.toIntOrNull() ?: 0
        val body = ByteArray(length)
        var read = 0
        while (read < length) {
            val n = input.read(body, read, length - read)
            if (n < 0) break
            read += n
        }
        val one = Asked(method, path, headers, body)
        asked.add(one)
        val reply = answer(one)
        val out = ByteArrayOutputStream()
        out.write("HTTP/1.1 ${reply.status} Fake\r\n".toByteArray())
        reply.headers.forEach { (name, value) -> out.write("$name: $value\r\n".toByteArray()) }
        out.write("Content-Length: ${reply.body.size}\r\nConnection: close\r\n\r\n".toByteArray())
        out.write(reply.body)
        client.getOutputStream().apply {
            write(out.toByteArray())
            flush()
        }
    }

    private fun InputStream.readHead(): String {
        val out = ByteArrayOutputStream()
        var last4 = 0
        while (true) {
            val b = read()
            if (b < 0) break
            out.write(b)
            last4 = (last4 shl 8) or b
            if (last4 == 0x0D0A0D0A) break
        }
        return out.toString(Charsets.ISO_8859_1.name()).trimEnd()
    }

    override fun close() {
        socket.close()
    }

    companion object {
        fun gzipped(text: String): ByteArray = ByteArrayOutputStream().also { out ->
            GZIPOutputStream(out).use { it.write(text.toByteArray(Charsets.UTF_8)) }
        }.toByteArray()

        /** JSON, as it is. */
        fun json(status: Int, text: String, vararg headers: Pair<String, String>) =
            Answered(status, text.toByteArray(Charsets.UTF_8), listOf("Content-Type" to "application/json") + headers)

        /** JSON, gzipped on the way, as the server sends it to a phone that reads gzip. */
        fun gzip(status: Int, text: String, vararg headers: Pair<String, String>) =
            Answered(status, gzipped(text), listOf("Content-Type" to "application/json", "Content-Encoding" to "gzip") + headers)
    }
}
