package com.cdh.dlstool.tool.outside

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import com.cdh.dlstool.tool.GameArea
import com.cdh.dlstool.tool.GameEvent
import com.cdh.dlstool.tool.ScreenTap
import com.cdh.dlstool.tool.ScreenText
import com.cdh.dlstool.tool.TextHit
import com.cdh.dlstool.tool.normalized
import kotlin.math.abs

class CloseDreamPointBoostsEvent : GameEvent {
    override val id: String = "close_dream_point_boosts"
    override val area: GameArea = GameArea.OUTSIDE_MENU

    override fun findTap(screen: ScreenText): ScreenTap? = null

    override fun findTap(
        screen: ScreenText,
        bitmap: Bitmap,
        scaleX: Float,
        scaleY: Float,
    ): ScreenTap? {
        val title = screen.dreamPointBoostsTitle() ?: return null
        val header = bitmap.headerBar(
            titleX = (title.centerX / scaleX).toInt(),
            titleY = (title.centerY / scaleY).toInt(),
        ) ?: return null
        val height = (header.bottom - header.top).coerceAtLeast(1)
        val tap = ScreenTap(
            x = (header.right - height / 2f) * scaleX,
            y = (header.top + header.bottom) / 2f * scaleY,
        )
        Log.i(
            TAG,
            "modal header=${header.left},${header.top},${header.right},${header.bottom} tap=$tap",
        )
        return tap
    }

    private companion object {
        const val TAG = "DlsTool"
    }
}

private data class HeaderBar(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
)

private fun ScreenText.dreamPointBoostsTitle(): TextHit? {
    for (dream in hits.filter { it.text.normalized() == "DREAM" }) {
        val row = hits.filter { abs(it.centerY - dream.centerY) <= 36f }
        val point = row
            .filter { it.text.normalized() == "POINT" && it.left >= dream.left }
            .minByOrNull { it.left }
            ?: continue
        val boosts = row
            .filter { it.text.normalized() == "BOOSTS" && it.left >= point.left }
            .minByOrNull { it.left }
            ?: continue
        return TextHit(
            text = "DREAM POINT BOOSTS",
            left = dream.left,
            top = minOf(dream.top, point.top, boosts.top),
            right = boosts.right,
            bottom = maxOf(dream.bottom, point.bottom, boosts.bottom),
        )
    }
    return null
}

private fun Bitmap.headerBar(titleX: Int, titleY: Int): HeaderBar? {
    val yStart = (titleY - 120).coerceAtLeast(0)
    val yEnd = (titleY + 120).coerceAtMost(height - 1)
    var bestLen = 0
    var bestLeft = 0
    var bestRight = 0
    var bestY = titleY.coerceIn(0, height - 1)
    val row = IntArray(width)
    var y = yStart
    while (y <= yEnd) {
        getPixels(row, 0, width, 0, y, width, 1)
        var run = 0
        var start = 0
        for (x in row.indices) {
            if (isHeaderColor(row[x])) {
                if (run == 0) start = x
                run++
                if (run > bestLen) {
                    bestLen = run
                    bestLeft = start
                    bestRight = start + run - 1
                    bestY = y
                }
            } else {
                run = 0
            }
        }
        y += 4
    }
    if (bestLen < width * 0.25f) return null
    val minCoverage = ((bestRight - bestLeft) * 0.45f).toInt()
    val top = headerEdge(bestY, -1, bestLeft, bestRight, minCoverage)
    val bottom = headerEdge(bestY, 1, bestLeft, bestRight, minCoverage)
    return HeaderBar(bestLeft, top, bestRight, bottom)
}

private fun Bitmap.headerEdge(
    startY: Int,
    step: Int,
    left: Int,
    right: Int,
    minCoverage: Int,
): Int {
    var lastGood = startY
    var y = startY
    var gap = 0
    while (gap <= 70) {
        y += step
        if (y < 0 || y >= height) break
        if (headerCoverage(y, left, right) >= minCoverage) {
            lastGood = y
            gap = 0
        } else {
            gap++
        }
    }
    return lastGood
}

private fun Bitmap.headerCoverage(y: Int, left: Int, right: Int): Int {
    var count = 0
    var x = left
    while (x <= right) {
        if (isHeaderColor(getPixel(x, y))) count += 3
        x += 3
    }
    return count
}

private fun isHeaderColor(color: Int): Boolean {
    val red = Color.red(color)
    val green = Color.green(color)
    val blue = Color.blue(color)
    return red > 150 && green < 130 && blue < 170 && red > green + 40 && red > blue + 15
}
