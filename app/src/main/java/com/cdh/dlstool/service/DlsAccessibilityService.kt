package com.cdh.dlstool.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Build
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.cdh.dlstool.overlay.ToolController
import com.cdh.dlstool.tool.GameAction
import com.cdh.dlstool.tool.GameEventRegistry
import com.cdh.dlstool.tool.GameEventRunner
import com.cdh.dlstool.tool.ScreenOcr
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

class DlsAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ocr = ScreenOcr()
    private val runner = GameEventRunner(GameEventRegistry.all())
    private var scanJob: Job? = null
    private var stickStroke: GestureDescription.StrokeDescription? = null
    private var buttonStroke: GestureDescription.StrokeDescription? = null
    private var holdJob: Job? = null
    private var defendMisses = 0
    private var stickX = 0f
    private var stickY = 0f
    private var buttonX = 0f
    private var buttonY = 0f
    private var holdingButton = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        scope.launch {
            ToolController.playing.collect { playing ->
                Log.i(TAG, "playing=$playing")
                GameEventRegistry.onPlayingChanged(playing)
                if (playing) {
                    startScanning()
                } else {
                    scanJob?.cancel()
                    releaseHold()
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        scanJob?.cancel()
        releaseHold()
        scope.cancel()
        ocr.close()
        super.onDestroy()
    }

    private fun startScanning() {
        if (scanJob?.isActive == true) return
        scanJob = scope.launch {
            while (isActive && ToolController.playing.value) {
                val bitmap = captureScreen()
                if (bitmap != null) {
                    val shotWidth = bitmap.width
                    val shotHeight = bitmap.height
                    val scaleX = resources.displayMetrics.widthPixels / shotWidth.toFloat()
                    val scaleY = resources.displayMetrics.heightPixels / shotHeight.toFloat()
                    val screen = ocr.read(bitmap, scaleX, scaleY)
                    val seen = screen.hits.joinToString(separator = " | ") { it.text }.take(500)
                    val action = runner.nextAction(screen, bitmap, scaleX, scaleY)
                    bitmap.recycle()
                    Log.i(TAG, "shot=${shotWidth}x${shotHeight} scale=$scaleX,$scaleY action=$action text=$seen")
                    when (action) {
                        is GameAction.Tap -> {
                            releaseHold()
                            dispatchTap(action.x, action.y)
                        }
                        is GameAction.Defend -> {
                            defendMisses = 0
                            dispatchDefend(action)
                        }
                        GameAction.Back -> {
                            releaseHold()
                            val sent = performGlobalAction(GLOBAL_ACTION_BACK)
                            Log.i(TAG, "back=$sent")
                        }
                        GameAction.Idle -> {
                            defendMisses = 0
                            releaseHold()
                        }
                        null -> {
                            if (stickStroke != null && ++defendMisses >= 2) releaseHold()
                        }
                    }
                }
                delay(SCAN_INTERVAL_MS)
            }
        }
    }

    private suspend fun captureScreen(): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return suspendCancellableCoroutine { continuation ->
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                ContextCompat.getMainExecutor(this),
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        val hardwareBitmap = Bitmap.wrapHardwareBuffer(
                            screenshot.hardwareBuffer,
                            screenshot.colorSpace,
                        )
                        screenshot.hardwareBuffer.close()
                        val bitmap = hardwareBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                        hardwareBitmap?.recycle()
                        if (continuation.isActive) continuation.resume(bitmap)
                    }

                    override fun onFailure(errorCode: Int) {
                        Log.w(TAG, "screenshot failed code=$errorCode")
                        if (continuation.isActive) continuation.resume(null)
                    }
                },
            )
        }
    }

    private fun dispatchTap(x: Float, y: Float) {
        val metrics = resources.displayMetrics
        val tapX = x.coerceIn(1f, metrics.widthPixels - 1f)
        val tapY = y.coerceIn(1f, metrics.heightPixels - 1f)
        val path = Path().apply {
            moveTo(tapX, tapY)
            lineTo(tapX + 1f, tapY + 1f)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, TAP_DURATION_MS)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        val sent = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    Log.i(TAG, "tap completed x=$tapX y=$tapY")
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    Log.w(TAG, "tap cancelled x=$tapX y=$tapY")
                }
            },
            null,
        )
        Log.i(TAG, "tap dispatch=$sent x=$tapX y=$tapY")
    }

    private fun dispatchDefend(action: GameAction.Defend) {
        if (stickStroke != null && holdsSameButton(action)) return
        if (stickStroke != null) releaseHold()
        val metrics = resources.displayMetrics
        val maxX = metrics.widthPixels - 1f
        val maxY = metrics.heightPixels - 1f
        val fromX = action.fromX.coerceIn(1f, maxX)
        val fromY = action.fromY.coerceIn(1f, maxY)
        stickX = fromX
        stickY = action.toY.coerceIn(1f, maxY)
        val rawButtonX = action.buttonX
        val rawButtonY = action.buttonY
        if (rawButtonX != null && rawButtonY != null) {
            holdingButton = true
            buttonX = rawButtonX.coerceIn(1f, maxX)
            buttonY = rawButtonY.coerceIn(1f, maxY)
        } else {
            holdingButton = false
        }
        val drag = Path().apply {
            moveTo(fromX, fromY)
            lineTo(stickX, stickY)
        }
        stickStroke = GestureDescription.StrokeDescription(drag, 0, DRAG_MS, true)
        buttonStroke = if (holdingButton) {
            GestureDescription.StrokeDescription(holdPath(buttonX, buttonY), 0, DRAG_MS, true)
        } else {
            null
        }
        val sent = dispatchHold()
        Log.i(TAG, "defend hold start=$sent stick=$fromX,$fromY->$stickX,$stickY button=$holdingButton")
        if (!sent) {
            stickStroke = null
            buttonStroke = null
            holdingButton = false
            return
        }
        holdJob = scope.launch {
            delay(DRAG_MS - 80)
            while (isActive && stickStroke != null) {
                if (!continueHold()) break
                delay(HOLD_SLICE_MS - 250)
            }
        }
    }

    private fun holdsSameButton(action: GameAction.Defend): Boolean {
        val wantsButton = action.buttonX != null && action.buttonY != null
        if (wantsButton != holdingButton) return false
        if (!wantsButton) return true
        val nextX = action.buttonX ?: return false
        val nextY = action.buttonY ?: return false
        return kotlin.math.abs(nextX - buttonX) < 90f && kotlin.math.abs(nextY - buttonY) < 90f
    }

    private fun continueHold(): Boolean {
        val stick = stickStroke ?: return false
        val button = buttonStroke
        stickStroke = stick.continueStroke(holdPath(stickX, stickY), 0, HOLD_SLICE_MS, true)
        if (button != null) {
            buttonStroke = button.continueStroke(holdPath(buttonX, buttonY), 0, HOLD_SLICE_MS, true)
        }
        val sent = dispatchHold()
        Log.i(TAG, "defend hold continue=$sent")
        if (!sent) {
            stickStroke = null
            buttonStroke = null
            holdingButton = false
            return false
        }
        return true
    }

    private fun dispatchHold(): Boolean {
        val stick = stickStroke ?: return false
        val button = buttonStroke
        val builder = GestureDescription.Builder().addStroke(stick)
        if (button != null) builder.addStroke(button)
        return dispatchGesture(builder.build(), null, null)
    }

    private fun releaseHold() {
        val stick = stickStroke
        val button = buttonStroke
        holdJob?.cancel()
        holdJob = null
        stickStroke = null
        buttonStroke = null
        holdingButton = false
        defendMisses = 0
        if (stick == null) return
        val builder = GestureDescription.Builder()
            .addStroke(stick.continueStroke(holdPath(stickX, stickY), 0, 40, false))
        if (button != null) {
            builder.addStroke(button.continueStroke(holdPath(buttonX, buttonY), 0, 40, false))
        }
        val sent = dispatchGesture(builder.build(), null, null)
        Log.i(TAG, "defend release=$sent")
    }

    private fun holdPath(x: Float, y: Float): Path = Path().apply {
        moveTo(x, y)
        lineTo(x, y - 1f)
        lineTo(x, y)
    }

    private companion object {
        const val TAG = "DlsTool"
        const val SCAN_INTERVAL_MS = 700L
        const val TAP_DURATION_MS = 50L
        const val DRAG_MS = 280L
        const val HOLD_SLICE_MS = 1800L
    }
}
