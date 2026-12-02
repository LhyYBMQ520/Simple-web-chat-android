package com.lcatapi.screensharing

import android.Manifest
import android.app.*
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.*
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import androidx.core.content.ContextCompat
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

class ScreenCaptureService : Service() {
    companion object {
        const val ACTION_START = "com.lcatapi.screensharing.START"
        const val EXTRA_RESULT_CODE = "resultCode"
        const val EXTRA_RESULT_DATA = "resultData"
        const val PORT = 18765

        @Volatile var isRunning = false
        @Volatile var captureWidth = 0
        @Volatile var captureHeight = 0
        @Volatile var captureFps = 0
        @Volatile var systemAudioAvailable = false
        @Volatile private var latestJpeg: ByteArray? = null
        private val frameState = MutableStateFlow<ByteArray?>(null)
        val frames = frameState.asStateFlow()
    }

    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var audioRecord: AudioRecord? = null
    private var server: LocalMediaServer? = null
    private var publisher: WebRtcPublisher? = null
    private val captureThread = HandlerThread("ScreenCaptureFrames").apply { start() }
    private val captureHandler = Handler(captureThread.looper)
    private val audioRunning = AtomicBoolean(false)
    private var audioThread: Thread? = null
    private var frameCount = 0
    private var fpsWindowStart = 0L
    private var stoppingReason = "app_stopped"
    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stoppingReason = "permission_revoked"
            publisher?.sendEnded(stoppingReason)
            stopSelf()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel("screen_capture", "屏幕共享", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val notification = Notification.Builder(this, "screen_capture")
            .setContentTitle("屏幕共享进行中")
            .setContentText("本机 WebRTC：127.0.0.1:$PORT")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else startForeground(1, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_START && !isRunning) {
            try { startCapture(intent) } catch (_: Throwable) {
                stoppingReason = "capture_failed"
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startCapture(intent: Intent) {
        val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_RESULT_DATA)
        data ?: return stopSelf()

        projection = getSystemService(MediaProjectionManager::class.java)
            .getMediaProjection(intent.getIntExtra(EXTRA_RESULT_CODE, 0), data)
        projection?.registerCallback(projectionCallback, captureHandler)

        publisher = WebRtcPublisher(applicationContext)
        server = LocalMediaServer(
            PORT,
            ::buildStatusJson,
            { latestJpeg },
            { isRunning },
            publisher!!
        ).also { it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false) }

        configureCaptureSurface(initial = true)
        startSystemAudio()
        isRunning = true
    }

    @Synchronized
    private fun configureCaptureSurface(initial: Boolean) {
        val metrics = resources.displayMetrics
        val sourceWidth = metrics.widthPixels
        val sourceHeight = metrics.heightPixels
        val scale = minOf(1f, 1280f / maxOf(sourceWidth, sourceHeight))
        val width = ((sourceWidth * scale).roundToInt() / 2 * 2).coerceAtLeast(2)
        val height = ((sourceHeight * scale).roundToInt() / 2 * 2).coerceAtLeast(2)
        val newReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        newReader.setOnImageAvailableListener({ source -> processImage(source, width, height) }, captureHandler)

        if (initial) {
            display = projection?.createVirtualDisplay(
                "ScreenSharing", width, height, metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                newReader.surface, null, captureHandler
            ) ?: throw IllegalStateException("VirtualDisplay creation failed")
        } else {
            display?.surface = null
            display?.resize(width, height, metrics.densityDpi)
            display?.surface = newReader.surface
            reader?.setOnImageAvailableListener(null, null)
            reader?.close()
        }
        reader = newReader
        captureWidth = width
        captureHeight = height
        frameCount = 0
        fpsWindowStart = SystemClock.elapsedRealtime()
    }

    private fun processImage(source: ImageReader, width: Int, height: Int) {
        try {
            source.acquireLatestImage()?.use { image ->
                val plane = image.planes[0]
                val paddedWidth = width + (plane.rowStride - plane.pixelStride * width) / plane.pixelStride
                val padded = Bitmap.createBitmap(paddedWidth, height, Bitmap.Config.ARGB_8888)
                padded.copyPixelsFromBuffer(plane.buffer)
                val bitmap = Bitmap.createBitmap(padded, 0, 0, width, height)
                if (padded !== bitmap) padded.recycle()

                ByteArrayOutputStream().use { output ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 75, output)
                    val jpeg = output.toByteArray()
                    latestJpeg = jpeg
                    frameState.value = jpeg
                }
                publisher?.pushFrame(bitmap, System.nanoTime())
                bitmap.recycle()
                updateFps()
            }
        } catch (_: Throwable) { }
    }

    private fun updateFps() {
        frameCount++
        val now = SystemClock.elapsedRealtime()
        if (now - fpsWindowStart >= 1000) {
            captureFps = (frameCount * 1000f / (now - fpsWindowStart)).roundToInt()
            frameCount = 0
            fpsWindowStart = now
        }
    }

    private fun startSystemAudio() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            systemAudioAvailable = false
            return
        }
        val projection = projection ?: return
        try {
            val sampleRate = 48_000
            val channelMask = AudioFormat.CHANNEL_IN_STEREO
            val minBuffer = AudioRecord.getMinBufferSize(sampleRate, channelMask, AudioFormat.ENCODING_PCM_16BIT)
            val captureConfig = AudioPlaybackCaptureConfiguration.Builder(projection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build()
            audioRecord = AudioRecord.Builder()
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate).setChannelMask(channelMask).build())
                .setBufferSizeInBytes(maxOf(minBuffer * 2, 4096))
                .setAudioPlaybackCaptureConfig(captureConfig)
                .build()
            audioRecord?.startRecording()
            systemAudioAvailable = audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING
            if (!systemAudioAvailable) return
            audioRunning.set(true)
            audioThread = Thread({
                val buffer = ByteArray(maxOf(minBuffer, 3840))
                while (audioRunning.get()) {
                    val count = audioRecord?.read(buffer, 0, buffer.size, AudioRecord.READ_BLOCKING) ?: break
                    if (count > 0) server?.sendAudio(buffer.copyOf(count), System.nanoTime() / 1000, sampleRate, 2)
                }
            }, "SystemAudioCapture").apply { start() }
        } catch (_: Throwable) {
            systemAudioAvailable = false
            try { audioRecord?.release() } catch (_: Throwable) { }
            audioRecord = null
        }
    }

    private fun buildStatusJson(): String = JSONObject()
        .put("running", isRunning)
        .put("port", PORT)
        .put("transport", "webrtc")
        .put("video", isRunning)
        .put("systemAudio", systemAudioAvailable)
        .put("systemAudioTransport", if (systemAudioAvailable) "pcm-websocket" else "none")
        .put("microphone", false)
        .put("width", captureWidth)
        .put("height", captureHeight)
        .put("fps", captureFps)
        .put("audioSampleRate", if (systemAudioAvailable) 48000 else 0)
        .put("audioChannels", if (systemAudioAvailable) 2 else 0)
        .toString()

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (isRunning) captureHandler.post {
            try { configureCaptureSurface(initial = false) } catch (_: Throwable) { }
        }
    }

    override fun onDestroy() {
        isRunning = false
        val serverToStop = server
        val publisherToDispose = publisher
        val shutdownReason = stoppingReason
        server = null
        publisher = null
        audioRunning.set(false)
        try { audioRecord?.stop() } catch (_: Throwable) { }
        audioThread?.interrupt()
        try { audioThread?.join(500) } catch (_: InterruptedException) { }
        try { audioRecord?.release() } catch (_: Throwable) { }
        audioRecord = null
        systemAudioAvailable = false
        Thread({
            try { serverToStop?.closeClients(shutdownReason) } catch (_: Throwable) { }
            try { serverToStop?.stop() } catch (_: Throwable) { }
            try { publisherToDispose?.dispose() } catch (_: Throwable) { }
        }, "LocalMediaShutdown").start()
        latestJpeg = null
        frameState.value = null
        captureWidth = 0
        captureHeight = 0
        captureFps = 0
        try { display?.release() } catch (_: Throwable) { }
        try { reader?.close() } catch (_: Throwable) { }
        try { projection?.unregisterCallback(projectionCallback) } catch (_: Throwable) { }
        try { projection?.stop() } catch (_: Throwable) { }
        display = null
        reader = null
        projection = null
        captureThread.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null
}
