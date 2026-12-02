package com.lcatapi.screensharing

import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoWSD
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicReference

class LocalMediaServer(
    port: Int,
    private val statusProvider: () -> String,
    private val frameProvider: () -> ByteArray?,
    private val runningProvider: () -> Boolean,
    private val signaling: SignalingHandler
) : NanoWSD("127.0.0.1", port) {

    interface SignalingHandler {
        fun onOpen(sender: (String) -> Unit)
        fun onMessage(message: String)
        fun onClose()
    }

    private val activeSocket = AtomicReference<MediaWebSocket?>()

    override fun openWebSocket(handshake: IHTTPSession): WebSocket = MediaWebSocket(handshake)

    override fun serveHttp(session: IHTTPSession): Response {
        val origin = session.headers["origin"] ?: "*"
        if (session.method == Method.OPTIONS) {
            return newFixedLengthResponse(Response.Status.NO_CONTENT, "text/plain", "").withCors(origin)
        }
        return when (session.uri) {
            "/status" -> newFixedLengthResponse(Response.Status.OK, "application/json", statusProvider())
                .withCors(origin).apply { addHeader("Cache-Control", "no-store") }
            "/mjpeg" -> newChunkedResponse(
                Response.Status.OK,
                "multipart/x-mixed-replace; boundary=frame",
                MjpegInputStream(frameProvider, runningProvider)
            ).withCors(origin).apply { addHeader("Cache-Control", "no-store") }
            else -> newFixedLengthResponse(
                Response.Status.NOT_FOUND,
                "application/json",
                "{\"error\":\"NOT_FOUND\"}"
            ).withCors(origin)
        }
    }

    fun sendAudio(pcm: ByteArray, timestampUs: Long, sampleRate: Int, channels: Int) {
        val packet = ByteBuffer.allocate(20 + pcm.size).order(ByteOrder.LITTLE_ENDIAN)
            .put(byteArrayOf('A'.code.toByte(), 'P'.code.toByte(), 'C'.code.toByte(), 'M'.code.toByte()))
            .put(1).put(channels.toByte()).putShort(16)
            .putInt(sampleRate).putLong(timestampUs).put(pcm).array()
        try { activeSocket.get()?.send(packet) } catch (_: IOException) { }
    }

    fun sendEvent(message: String) {
        try { activeSocket.get()?.send(message) } catch (_: IOException) { }
    }

    fun closeClients(reason: String) {
        val socket = activeSocket.getAndSet(null) ?: return
        try { socket.send("{\"type\":\"ended\",\"reason\":\"$reason\"}") } catch (_: IOException) { }
        signaling.onClose()
        try { socket.close(WebSocketFrame.CloseCode.NormalClosure, reason, false) } catch (_: IOException) { }
    }

    private fun Response.withCors(origin: String): Response = apply {
        addHeader("Access-Control-Allow-Origin", origin)
        addHeader("Access-Control-Allow-Methods", "GET, OPTIONS")
        addHeader("Access-Control-Allow-Headers", "Content-Type")
        addHeader("Access-Control-Allow-Private-Network", "true")
        addHeader("Vary", "Origin")
    }

    private inner class MediaWebSocket(handshake: IHTTPSession) : WebSocket(handshake) {
        override fun onOpen() {
            if (handshakeRequest.uri != "/webrtc") {
                try { close(WebSocketFrame.CloseCode.PolicyViolation, "invalid_path", false) } catch (_: IOException) { }
                return
            }
            activeSocket.getAndSet(this)?.let {
                try { it.close(WebSocketFrame.CloseCode.NormalClosure, "replaced", false) } catch (_: IOException) { }
            }
            signaling.onOpen(::send)
        }
        override fun onMessage(message: WebSocketFrame) {
            if (message.opCode == WebSocketFrame.OpCode.Text) signaling.onMessage(message.textPayload)
        }
        override fun onClose(code: WebSocketFrame.CloseCode, reason: String, initiatedByRemote: Boolean) {
            if (activeSocket.compareAndSet(this, null)) signaling.onClose()
        }
        override fun onPong(pong: WebSocketFrame) = Unit
        override fun onException(exception: IOException) {
            if (activeSocket.compareAndSet(this, null)) signaling.onClose()
        }
    }

    private class MjpegInputStream(
        private val frameProvider: () -> ByteArray?,
        private val runningProvider: () -> Boolean
    ) : InputStream() {
        private var current = ByteArray(0)
        private var offset = 0
        private var previous: ByteArray? = null

        override fun read(): Int {
            val one = ByteArray(1)
            return if (read(one, 0, 1) == 1) one[0].toInt() and 0xff else -1
        }

        override fun read(buffer: ByteArray, off: Int, len: Int): Int {
            while (offset >= current.size) {
                if (!runningProvider()) return -1
                val jpeg = frameProvider()
                if (jpeg == null || jpeg === previous) {
                    try { Thread.sleep(20) } catch (_: InterruptedException) { return -1 }
                    continue
                }
                previous = jpeg
                val header = "--frame\r\nContent-Type: image/jpeg\r\nContent-Length: ${jpeg.size}\r\n\r\n".toByteArray()
                current = header + jpeg + "\r\n".toByteArray()
                offset = 0
            }
            val count = minOf(len, current.size - offset)
            current.copyInto(buffer, off, offset, offset + count)
            offset += count
            return count
        }
    }
}
