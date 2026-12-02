package com.farlight.rootesp.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.LocalSocket
import android.net.LocalSocketAddress
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.farlight.rootesp.model.EspFrame
import com.farlight.rootesp.model.EspSettings
import com.farlight.rootesp.model.UE4OffsetsConfig
import com.farlight.rootesp.overlay.EspCanvasView
import com.farlight.rootesp.overlay.FloatingMenuController
import com.farlight.rootesp.root.RootManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.DataInputStream
import java.io.File

class EspOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.farlight.rootesp.START"
        const val ACTION_STOP = "com.farlight.rootesp.STOP"
        const val EXTRA_DEMO_MODE = "demo_mode"
        const val SOCKET_NAME = "farlight84_esp_ipc"
        private const val CHANNEL_ID = "farlight_esp_channel"
        private const val NOTIF_ID = 8401

        @Volatile
        var isRunning: Boolean = false
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var readerJob: Job? = null

    private lateinit var windowManager: WindowManager
    private var canvasView: EspCanvasView? = null
    private var menuController: FloatingMenuController? = null

    private val settings = EspSettings()
    private var offsets = UE4OffsetsConfig()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        loadSavedOffsets()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val demoFlag = intent?.getBooleanExtra(EXTRA_DEMO_MODE, false) ?: false
        settings.demoMode = demoFlag
        offsets.demoMode = demoFlag

        startForegroundNotification()
        syncScreenDimensions()
        setupOverlayViews()

        isRunning = true
        scope.launch {
            saveAndPushOffsets(offsets)
            RootManager.startDaemon(applicationContext)
            delay(300)
            startIpcReaderLoop()
        }

        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        readerJob?.cancel()
        scope.cancel()
        menuController?.hide()
        canvasView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        canvasView = null
        RootManager.stopDaemon()
        super.onDestroy()
    }

    private fun startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Farlight84 Root ESP",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }

        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Farlight84 Root ESP Active")
            .setContentText("Read-only KernelSU external overlay berjalan")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()

        startForeground(NOTIF_ID, notif)
    }

    private fun syncScreenDimensions() {
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(dm)
        offsets.screenWidth = maxOf(dm.widthPixels, dm.heightPixels)
        offsets.screenHeight = minOf(dm.widthPixels, dm.heightPixels)
    }

    private fun setupOverlayViews() {
        if (canvasView != null) return

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val canvasParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val view = EspCanvasView(this, settings)
        canvasView = view
        windowManager.addView(view, canvasParams)

        val menu = FloatingMenuController(
            context = this,
            windowManager = windowManager,
            settings = settings,
            offsets = offsets,
            onOffsetsApplied = { updated ->
                scope.launch {
                    syncScreenDimensions()
                    saveAndPushOffsets(updated)
                }
            },
            onSettingsChanged = {
                canvasView?.postInvalidate()
            },
            onStopRequested = {
                stopSelf()
            }
        )
        menuController = menu
        menu.show()
    }

    private fun startIpcReaderLoop() {
        readerJob?.cancel()
        readerJob = scope.launch {
            val headerBuf = ByteArray(EspFrame.HEADER_SIZE)
            while (isActive) {
                var socket: LocalSocket? = null
                try {
                    socket = LocalSocket()
                    socket.connect(LocalSocketAddress(SOCKET_NAME, LocalSocketAddress.Namespace.ABSTRACT))
                    val input = DataInputStream(socket.inputStream)

                    while (isActive) {
                        input.readFully(headerBuf)
                        val meta = EspFrame.parseHeader(headerBuf) ?: break
                        val bodyLen = meta.entityCount * EspFrame.ENTITY_SIZE
                        val bodyBuf = ByteArray(bodyLen)
                        if (bodyLen > 0) {
                            input.readFully(bodyBuf)
                        }
                        val frame = EspFrame.parseEntities(meta, bodyBuf)
                        canvasView?.updateFrame(frame)
                    }
                } catch (_: Exception) {
                    delay(400)
                } finally {
                    try {
                        socket?.close()
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    private fun offsetsFile(): File = File(filesDir, "offsets.json")

    private fun loadSavedOffsets() {
        try {
            val f = offsetsFile()
            if (f.exists()) {
                offsets = UE4OffsetsConfig.fromJson(f.readText())
            }
        } catch (_: Exception) {
        }
    }

    private fun saveAndPushOffsets(cfg: UE4OffsetsConfig) {
        val json = cfg.toJson()
        try {
            offsetsFile().writeText(json)
        } catch (_: Exception) {
        }
        RootManager.writeOffsetsConfig(json)
    }
}
