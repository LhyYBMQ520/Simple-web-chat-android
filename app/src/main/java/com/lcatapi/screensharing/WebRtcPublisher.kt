package com.lcatapi.screensharing

import android.content.Context
import android.graphics.Bitmap
import org.json.JSONObject
import org.webrtc.*
import java.util.concurrent.atomic.AtomicReference

class WebRtcPublisher(context: Context) : LocalMediaServer.SignalingHandler {
    private val sender = AtomicReference<(String) -> Unit>()
    private val eglBase = EglBase.create()
    private val factory: PeerConnectionFactory
    private val videoSource: VideoSource
    private val videoTrack: VideoTrack
    private var peer: PeerConnection? = null
    private val pendingLocalIce = mutableListOf<IceCandidate>()
    private val pendingRemoteIce = mutableListOf<IceCandidate>()
    @Volatile private var offerSent = false
    @Volatile private var remoteDescriptionSet = false

    init {
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
                .createInitializationOptions()
        )
        factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
            .createPeerConnectionFactory()
        videoSource = factory.createVideoSource(true)
        videoSource.setIsScreencast(true)
        videoTrack = factory.createVideoTrack("android-screen-video", videoSource)
    }

    override fun onOpen(sender: (String) -> Unit) {
        this.sender.set(sender)
        sendState("ready")
    }

    override fun onMessage(message: String) {
        try {
            val json = JSONObject(message)
            when (json.optString("type")) {
                "ready" -> createOffer()
                "answer" -> setAnswer(json.optString("sdp"))
                "ice" -> addIce(json.optJSONObject("candidate"))
                "close" -> closePeer()
            }
        } catch (_: Exception) {
            sendError("INVALID_SIGNAL", "无法解析 WebRTC 信令")
        }
    }

    override fun onClose() {
        sender.set(null)
        closePeer()
    }

    fun pushFrame(bitmap: Bitmap, timestampNs: Long) {
        if (peer == null) return
        val buffer = bitmapToI420(bitmap)
        val frame = VideoFrame(buffer, 0, timestampNs)
        videoSource.capturerObserver.onFrameCaptured(frame)
        frame.release()
    }

    fun sendEnded(reason: String) {
        send(JSONObject().put("type", "ended").put("reason", reason).toString())
    }

    fun dispose() {
        closePeer()
        videoTrack.dispose()
        videoSource.dispose()
        factory.dispose()
        eglBase.release()
    }

    private fun createOffer() {
        closePeer()
        val config = PeerConnection.RTCConfiguration(emptyList()).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }
        val connection = factory.createPeerConnection(config, object : PeerConnection.Observer {
            override fun onIceCandidate(candidate: IceCandidate) {
                synchronized(pendingLocalIce) {
                    if (offerSent) sendIce(candidate) else pendingLocalIce += candidate
                }
            }
            override fun onConnectionChange(state: PeerConnection.PeerConnectionState) {
                sendState(state.name.lowercase())
            }
            override fun onSignalingChange(state: PeerConnection.SignalingState) = Unit
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) = Unit
            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) = Unit
            override fun onIceCandidatesRemoved(candidates: Array<IceCandidate>) = Unit
            override fun onAddStream(stream: MediaStream) = Unit
            override fun onRemoveStream(stream: MediaStream) = Unit
            override fun onDataChannel(channel: DataChannel) = Unit
            override fun onRenegotiationNeeded() = Unit
        })
        if (connection == null) {
            sendError("PEER_CONNECTION_FAILED", "无法创建本机 PeerConnection")
            return
        }
        peer = connection
        connection.setAudioPlayout(false)
        connection.setAudioRecording(false)
        connection.addTrack(videoTrack, listOf("android-screen"))
        connection.createOffer(object : SimpleSdpObserver() {
                override fun onCreateSuccess(description: SessionDescription) {
                    connection.setLocalDescription(object : SimpleSdpObserver() {
                        override fun onSetSuccess() {
                            send(JSONObject().put("type", "offer").put("sdp", description.description).toString())
                            synchronized(pendingLocalIce) {
                                offerSent = true
                                pendingLocalIce.forEach(::sendIce)
                                pendingLocalIce.clear()
                            }
                        }
                    }, description)
                }
        }, MediaConstraints())
    }

    private fun setAnswer(sdp: String) {
        if (sdp.isBlank()) return sendError("INVALID_ANSWER", "Answer SDP 为空")
        peer?.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescriptionSet = true
                synchronized(pendingRemoteIce) {
                    pendingRemoteIce.forEach { peer?.addIceCandidate(it) }
                    pendingRemoteIce.clear()
                }
            }
        }, SessionDescription(SessionDescription.Type.ANSWER, sdp))
    }

    private fun addIce(candidate: JSONObject?) {
        candidate ?: return
        val ice = IceCandidate(
            candidate.optString("sdpMid").takeIf { it.isNotEmpty() },
            candidate.optInt("sdpMLineIndex", 0),
            candidate.optString("candidate")
        )
        if (remoteDescriptionSet) peer?.addIceCandidate(ice)
        else synchronized(pendingRemoteIce) { pendingRemoteIce += ice }
    }

    private fun closePeer() {
        peer?.close()
        peer?.dispose()
        peer = null
        offerSent = false
        remoteDescriptionSet = false
        synchronized(pendingLocalIce) { pendingLocalIce.clear() }
        synchronized(pendingRemoteIce) { pendingRemoteIce.clear() }
    }

    private fun sendState(state: String) = send(JSONObject().put("type", "state").put("state", state).toString())
    private fun sendIce(candidate: IceCandidate) {
        send(JSONObject().put("type", "ice").put("candidate", JSONObject()
            .put("candidate", candidate.sdp).put("sdpMid", candidate.sdpMid)
            .put("sdpMLineIndex", candidate.sdpMLineIndex)).toString())
    }
    private fun sendError(code: String, message: String) = send(
        JSONObject().put("type", "error").put("error", code).put("message", message).toString()
    )
    private fun send(message: String) {
        val currentSender = sender.get() ?: return
        try {
            currentSender(message)
        } catch (_: Throwable) {
            sender.compareAndSet(currentSender, null)
        }
    }

    private fun bitmapToI420(bitmap: Bitmap): JavaI420Buffer {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val output = JavaI420Buffer.allocate(width, height)
        val y = output.dataY
        val u = output.dataU
        val v = output.dataV
        for (row in 0 until height) {
            for (column in 0 until width) {
                val color = pixels[row * width + column]
                val red = color shr 16 and 0xff
                val green = color shr 8 and 0xff
                val blue = color and 0xff
                val yy = ((66 * red + 129 * green + 25 * blue + 128) shr 8) + 16
                y.put(row * output.strideY + column, yy.coerceIn(0, 255).toByte())
            }
        }
        for (row in 0 until height step 2) {
            for (column in 0 until width step 2) {
                var red = 0; var green = 0; var blue = 0; var count = 0
                for (dy in 0..1) for (dx in 0..1) {
                    if (row + dy < height && column + dx < width) {
                        val color = pixels[(row + dy) * width + column + dx]
                        red += color shr 16 and 0xff; green += color shr 8 and 0xff; blue += color and 0xff; count++
                    }
                }
                red /= count; green /= count; blue /= count
                val uu = ((-38 * red - 74 * green + 112 * blue + 128) shr 8) + 128
                val vv = ((112 * red - 94 * green - 18 * blue + 128) shr 8) + 128
                val index = (row / 2) * output.strideU + column / 2
                u.put(index, uu.coerceIn(0, 255).toByte())
                v.put(index, vv.coerceIn(0, 255).toByte())
            }
        }
        return output
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(description: SessionDescription) = Unit
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(error: String) = Unit
        override fun onSetFailure(error: String) = Unit
    }
}
