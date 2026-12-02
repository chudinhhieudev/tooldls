package com.cdh.dlstool.tool.match

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import com.cdh.dlstool.overlay.MatchSide
import com.cdh.dlstool.overlay.ToolController
import com.cdh.dlstool.tool.GameAction
import com.cdh.dlstool.tool.GameArea
import com.cdh.dlstool.tool.GameEvent
import com.cdh.dlstool.tool.ScreenTap
import com.cdh.dlstool.tool.ScreenText
import com.cdh.dlstool.tool.TextHit
import com.cdh.dlstool.tool.normalized
import kotlin.math.abs

class DefensePressureEvent : GameEvent {
    override val id: String = "defense_pressure"
    override val area: GameArea = GameArea.IN_MATCH
    override val cooldownMs: Long = 0L

    private var lastMode: String? = null

    override fun findTap(screen: ScreenText): ScreenTap? = null

    override fun findAction(
        screen: ScreenText,
        bitmap: Bitmap,
        scaleX: Float,
        scaleY: Float,
    ): GameAction? {
        val screenW = bitmap.width * scaleX
        val screenH = bitmap.height * scaleY
        if (!screen.inMatch(screenW, screenH)) {
            lastMode = null
            ToolController.setMatchSide(null)
            return null
        }
        val fromX = screenW * JOYSTICK_X
        val fromY = screenH * JOYSTICK_Y
        val toY = fromY - screenH * DRAG_UP
        if (screen.hasPhrase("LOFTED", "KICK")) {
            logMode("defense")
            val button = screen.buttonB(screenW, screenH)
            return GameAction.Defend(
                fromX = fromX,
                fromY = fromY,
                toX = fromX,
                toY = toY,
                buttonX = button?.centerX ?: screenW * BUTTON_B_X,
                buttonY = button?.centerY ?: screenH * BUTTON_B_Y,
            )
        }
        val shoot = bitmap.ballInPenaltyBox()
        logMode(if (shoot) "attack-shoot" else "attack")
        val button = if (shoot) screen.buttonA(screenW, screenH) else null
        return GameAction.Defend(
            fromX = fromX,
            fromY = fromY,
            toX = fromX,
            toY = toY,
            buttonX = button?.centerX ?: if (shoot) screenW * BUTTON_A_X else null,
            buttonY = button?.centerY ?: if (shoot) screenH * BUTTON_A_Y else null,
        )
    }

    private fun logMode(mode: String) {
        val side = if (mode.startsWith("attack")) MatchSide.ATTACK else MatchSide.DEFENSE
        ToolController.setMatchSide(side)
        if (lastMode == mode) return
        lastMode = mode
        Log.i(TAG, "match mode=$mode")
    }

    private companion object {
        const val TAG = "DlsTool"
        const val JOYSTICK_X = 0.181f
        const val JOYSTICK_Y = 0.720f
        const val DRAG_UP = 0.145f
        const val BUTTON_B_X = 0.86f
        const val BUTTON_B_Y = 0.78f
        const val BUTTON_A_X = 0.915f
        const val BUTTON_A_Y = 0.80f
        const val BOX_L = 0.477f
        const val BOX_T = 0.690f
        const val BOX_R = 0.548f
        const val BOX_B = 0.770f
    }
}

private fun Bitmap.ballInPenaltyBox(): Boolean {
    val left = (width * 0.477f).toInt().coerceIn(0, width - 1)
    val top = (height * 0.690f).toInt().coerceIn(0, height - 1)
    val right = (width * 0.548f).toInt().coerceIn(left + 1, width)
    val bottom = (height * 0.770f).toInt().coerceIn(top + 1, height)
    val padX = ((right - left) * 0.1f).toInt().coerceAtLeast(1)
    val padY = ((bottom - top) * 0.1f).toInt().coerceAtLeast(1)
    val x0 = left + padX
    val y0 = top + padY
    val x1 = (right - padX).coerceAtLeast(x0 + 1)
    val y1 = (bottom - padY).coerceAtLeast(y0 + 1)
    val gridW = x1 - x0
    val gridH = y1 - y0
    val seen = BooleanArray(gridW * gridH)
    fun at(x: Int, y: Int) = (y - y0) * gridW + (x - x0)
    val scale = height / 426f
    val minCount = (6f * scale * scale).toInt().coerceAtLeast(6)
    val maxSpan = (8f * scale).toInt().coerceAtLeast(6)
    val spanSlack = (3f * scale).toInt().coerceAtLeast(2)
    for (y in y0 until y1) {
        for (x in x0 until x1) {
            val start = at(x, y)
            if (seen[start] || !isBallPixel(x, y)) continue
            var count = 0
            var minX = x
            var maxX = x
            var minY = y
            var maxY = y
            val stack = ArrayDeque<Int>()
            stack.add(x)
            stack.add(y)
            seen[start] = true
            while (stack.isNotEmpty()) {
                val cy = stack.removeLast()
                val cx = stack.removeLast()
                count++
                if (cx < minX) minX = cx
                if (cx > maxX) maxX = cx
                if (cy < minY) minY = cy
                if (cy > maxY) maxY = cy
                for (ny in (cy - 1)..(cy + 1)) {
                    for (nx in (cx - 1)..(cx + 1)) {
                        if (nx !in x0 until x1 || ny !in y0 until y1) continue
                        val index = at(nx, ny)
                        if (seen[index] || !isBallPixel(nx, ny)) continue
                        seen[index] = true
                        stack.add(nx)
                        stack.add(ny)
                    }
                }
            }
            val spanX = maxX - minX + 1
            val spanY = maxY - minY + 1
            if (count >= minCount && spanX <= maxSpan && spanY <= maxSpan && abs(spanX - spanY) <= spanSlack) {
                return true
            }
        }
    }
    return false
}

private fun Bitmap.isBallPixel(x: Int, y: Int): Boolean {
    val color = getPixel(x, y)
    val red = Color.red(color)
    val green = Color.green(color)
    val blue = Color.blue(color)
    return red > 210 && green > 210 && blue > 200 && abs(red - green) < 35 && abs(green - blue) < 35
}

private val clockText = Regex("""\d{1,2}:\d{2}""")

private fun ScreenText.inMatch(screenW: Float, screenH: Float): Boolean {
    if (hasPhrase("LOW", "KICK") || hasPhrase("HARD", "KICK") || hasPhrase("LOFTED", "KICK")) return true
    if (hasPhrase("PRESSURE") || hasPhrase("SLIDE", "TACKLE")) return true
    return hasClock() && buttonB(screenW, screenH) != null
}

private fun ScreenText.hasClock(): Boolean = hits.any { clockText.containsMatchIn(it.text) }

private fun ScreenText.hasPhrase(vararg parts: String): Boolean {
    if (findButton(parts.joinToString(separator = "")) != null) return true
    if (parts.size == 1) return false
    val starts = hits.filter { it.text.normalized() == parts[0] }
    for (start in starts) {
        var previous = start
        var matched = true
        for (part in parts.drop(1)) {
            val next = hits.firstOrNull {
                it.text.normalized() == part &&
                    it.isSameRow(start) &&
                    it.centerX > previous.centerX
            }
            if (next == null) {
                matched = false
                break
            }
            previous = next
        }
        if (matched) return true
    }
    return false
}

private fun ScreenText.buttonA(screenW: Float, screenH: Float): TextHit? {
    return hits
        .filter {
            it.text.normalized() == "A" &&
                it.centerX > screenW * 0.75f &&
                it.centerY > screenH * 0.5f
        }
        .maxByOrNull { it.centerX }
}

private fun ScreenText.buttonB(screenW: Float, screenH: Float): TextHit? {
    return hits
        .filter {
            it.text.normalized() == "B" &&
                it.centerX > screenW * 0.65f &&
                it.centerY > screenH * 0.5f
        }
        .maxByOrNull { it.centerX + it.centerY }
}

private fun TextHit.isSameRow(other: TextHit): Boolean = abs(centerY - other.centerY) <= 48f
