package com.cdh.dlstool.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentCallbacks
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.cdh.dlstool.R
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ToolOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var overlayControl: OverlayControl? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var userMoved = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var modeJob: Job? = null
    private val configurationCallbacks = object : ComponentCallbacks {
        override fun onConfigurationChanged(newConfig: Configuration) {
            if (!userMoved) placeAtMark()
        }

        override fun onLowMemory() = Unit
    }

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        registerComponentCallbacks(configurationCallbacks)
        modeJob = scope.launch {
            ToolController.matchSide.collect { side ->
                overlayControl?.showSide(side)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startInForeground()
        if (!showOverlay()) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        unregisterComponentCallbacks(configurationCallbacks)
        modeJob?.cancel()
        scope.cancel()
        hideOverlay()
        ToolController.onServiceStopped()
        super.onDestroy()
    }

    private fun startInForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        )
        manager.createNotificationChannel(channel)
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun showOverlay(): Boolean {
        if (overlayView != null) return true
        if (!Settings.canDrawOverlays(this)) return false
        val manager = getSystemService(WindowManager::class.java)
        val density = resources.displayMetrics.density
        val panelSize = (40 * density).toInt()
        val windowHeight = ((40 + 6 + 28) * density).toInt()
        val params = WindowManager.LayoutParams(
            panelSize,
            windowHeight,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val marked = markedPosition(panelSize)
            x = marked.first
            y = marked.second
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                fitInsetsTypes = 0
                isFitInsetsIgnoringVisibility = true
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val control = createOverlayControl(this)
        control.showSide(ToolController.matchSide.value)
        overlayControl = control
        control.view.setOnClickListener { control.toggle() }
        val panel = control.view
        enableDrag(panel, manager, params)
        return try {
            manager.addView(panel, params)
            windowManager = manager
            overlayView = panel
            overlayParams = params
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    private fun markedPosition(panelSize: Int): Pair<Int, Int> {
        val (screenW, screenH) = screenSize()
        val x = (screenW * 0.032f - panelSize / 2f).toInt()
            .coerceIn(0, (screenW - panelSize).coerceAtLeast(0))
        val y = (screenH * 0.629f - panelSize / 2f).toInt()
            .coerceIn(0, (screenH - panelSize).coerceAtLeast(0))
        return x to y
    }

    private fun screenSize(): Pair<Int, Int> {
        val manager = windowManager ?: getSystemService(WindowManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = manager.currentWindowMetrics.bounds
            return bounds.width() to bounds.height()
        }
        val metrics = resources.displayMetrics
        return metrics.widthPixels to metrics.heightPixels
    }

    private fun placeAtMark() {
        val params = overlayParams ?: return
        val manager = windowManager ?: return
        val view = overlayView ?: return
        val marked = markedPosition(params.width)
        params.x = marked.first
        params.y = marked.second
        try {
            manager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // Cửa sổ đã được gỡ.
        }
    }

    private fun hideOverlay() {
        val view = overlayView ?: return
        overlayView = null
        overlayControl = null
        overlayParams = null
        try {
            windowManager?.removeView(view)
        } catch (_: IllegalArgumentException) {
            // Cửa sổ đã được gỡ.
        }
    }

    private fun enableDrag(root: View, manager: WindowManager, params: WindowManager.LayoutParams) {
        val slop = android.view.ViewConfiguration.get(this).scaledTouchSlop
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var dragging = false
        val listener = View.OnTouchListener { touched, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (!dragging && (abs(dx) > slop || abs(dy) > slop)) {
                        dragging = true
                        userMoved = true
                    }
                    if (dragging) {
                        params.x = startX + dx
                        params.y = startY + dy
                        if (overlayView != null) {
                            manager.updateViewLayout(root, params)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragging) root.performClick()
                    true
                }
                else -> false
            }
        }
        attachTouch(root, listener)
    }

    private fun attachTouch(view: View, listener: View.OnTouchListener) {
        view.setOnTouchListener(listener)
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                attachTouch(view.getChildAt(index), listener)
            }
        }
    }

    private companion object {
        const val CHANNEL_ID = "tool_overlay"
        const val NOTIFICATION_ID = 1001
    }
}
