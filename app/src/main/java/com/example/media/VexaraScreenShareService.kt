package com.example.media

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.VexaraApp
import kotlin.math.max
import kotlin.math.roundToInt

class VexaraScreenShareService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private var captureWidth: Int = 720
    private var captureHeight: Int = 1280
    private var captureDensityDpi: Int = 320

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopProjectionInternal("Screen sharing stopped by user.")
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                // Android 14+ requirement: must enter foreground BEFORE getMediaProjection()
                ensureForegroundNotification()

                if (resultCode != Activity.RESULT_OK || resultData == null) {
                    sessionManager()?.markSessionError("Screen share consent was declined.")
                    stopSelfAndForeground()
                    return START_NOT_STICKY
                }

                startProjection(resultCode, resultData)
                return START_NOT_STICKY
            }
            else -> {
                stopSelfAndForeground()
                return START_NOT_STICKY
            }
        }
    }

    private fun startProjection(resultCode: Int, resultData: Intent) {
        releaseMediaResources()

        val manager = getSystemService(MediaProjectionManager::class.java)
        val projection = runCatching {
            manager.getMediaProjection(resultCode, resultData)
        }.getOrNull()

        if (projection == null) {
            sessionManager()?.markSessionError("Could not start MediaProjection session.")
            stopSelfAndForeground()
            return
        }

        val (rawW, rawH) = resolveDisplayDimensions()
        val scale = minOf(1f, 720f / max(rawW, rawH).coerceAtLeast(1).toFloat())
        captureWidth = (rawW * scale).roundToInt().coerceAtLeast(360)
        captureHeight = (rawH * scale).roundToInt().coerceAtLeast(360)
        captureDensityDpi = resources.configuration.densityDpi.coerceAtLeast(160)

        val cb = object : MediaProjection.Callback() {
            override fun onStop() {
                mainHandler.post {
                    stopProjectionInternal("Screen sharing ended by Android system.")
                }
            }

            override fun onCapturedContentResize(width: Int, height: Int) {
                if (width <= 0 || height <= 0) return
                val resizeScale = minOf(1f, 720f / max(width, height).toFloat())
                val nextW = (width * resizeScale).roundToInt().coerceAtLeast(320)
                val nextH = (height * resizeScale).roundToInt().coerceAtLeast(320)
                if (nextW != captureWidth || nextH != captureHeight) {
                    mainHandler.post {
                        resizeVirtualDisplay(nextW, nextH)
                    }
                }
            }
        }
        projectionCallback = cb
        projection.registerCallback(cb, mainHandler)

        val reader = ImageReader.newInstance(captureWidth, captureHeight, PixelFormat.RGBA_8888, 2)
        val display = runCatching {
            projection.createVirtualDisplay(
                "VexaraScreenShare",
                captureWidth,
                captureHeight,
                captureDensityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                mainHandler,
            )
        }.getOrElse { err ->
            reader.close()
            projection.unregisterCallback(cb)
            projection.stop()
            sessionManager()?.markSessionError("Virtual display error: ${err.localizedMessage ?: "Permission rejected"}")
            stopSelfAndForeground()
            return
        }

        mediaProjection = projection
        imageReader = reader
        virtualDisplay = display

        sessionManager()?.markSessionActive(
            width = captureWidth,
            height = captureHeight,
            onGrabFrame = ::grabLatestScreenJpeg,
            onStopRequested = {
                mainHandler.post { stopProjectionInternal("Screen sharing stopped.") }
            },
        )
    }

    private fun resizeVirtualDisplay(nextW: Int, nextH: Int) {
        val display = virtualDisplay ?: return
        val oldReader = imageReader
        val newReader = ImageReader.newInstance(nextW, nextH, PixelFormat.RGBA_8888, 2)
        captureWidth = nextW
        captureHeight = nextH
        display.resize(nextW, nextH, captureDensityDpi)
        display.surface = newReader.surface
        imageReader = newReader
        oldReader?.close()
        sessionManager()?.updateDimensions(nextW, nextH)
    }

    private fun grabLatestScreenJpeg(): ByteArray? {
        val reader = imageReader ?: return null
        val image = runCatching { reader.acquireLatestImage() }.getOrNull() ?: return null
        return image.use { img ->
            CameraImageUtils.rgbaImageToJpegBytes(img, maxDimension = 1024, quality = 80)
        }
    }

    private fun stopProjectionInternal(reason: String) {
        releaseMediaResources()
        sessionManager()?.markSessionStopped(reason)
        stopSelfAndForeground()
    }

    private fun releaseMediaResources() {
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        val cb = projectionCallback
        if (cb != null) {
            runCatching { mediaProjection?.unregisterCallback(cb) }
        }
        projectionCallback = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
    }

    private fun stopSelfAndForeground() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureForegroundNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.screen_share_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.screen_share_channel_desc)
        }
        nm.createNotificationChannel(channel)

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, VexaraScreenShareService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("VEXARA AI 3.0 • Screen Share Active")
            .setContentText("Explicit Android MediaProjection is running. Tap Stop to end.")
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(0, "Stop Sharing", stopPending)
            .build()

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun resolveDisplayDimensions(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            bounds.width().coerceAtLeast(360) to bounds.height().coerceAtLeast(360)
        } else {
            val dm = resources.displayMetrics
            dm.widthPixels.coerceAtLeast(360) to dm.heightPixels.coerceAtLeast(360)
        }
    }

    private fun sessionManager(): ScreenShareSessionManager? {
        return (application as? VexaraApp)?.container?.screenShareSessionManager
    }

    override fun onDestroy() {
        releaseMediaResources()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "vexara_screen_share_channel"
        private const val NOTIFICATION_ID = 3001
        private const val ACTION_START = "com.example.media.ACTION_START_SCREEN_SHARE"
        private const val ACTION_STOP = "com.example.media.ACTION_STOP_SCREEN_SHARE"
        private const val EXTRA_RESULT_CODE = "extra_result_code"
        private const val EXTRA_RESULT_DATA = "extra_result_data"

        fun createStartIntent(context: Context, resultCode: Int, data: Intent): Intent {
            return Intent(context, VexaraScreenShareService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
        }

        fun createStopIntent(context: Context): Intent {
            return Intent(context, VexaraScreenShareService::class.java).apply {
                action = ACTION_STOP
            }
        }
    }
}
