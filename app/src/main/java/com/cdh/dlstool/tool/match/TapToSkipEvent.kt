package com.cdh.dlstool.tool.match

import com.cdh.dlstool.tool.GameArea
import com.cdh.dlstool.tool.GameEvent
import com.cdh.dlstool.tool.ScreenTap
import com.cdh.dlstool.tool.ScreenText
import com.cdh.dlstool.tool.TextHit
import com.cdh.dlstool.tool.normalized
import kotlin.math.abs

class TapToSkipEvent : GameEvent {
    override val id: String = "tap_to_skip"
    override val area: GameArea = GameArea.MATCH_INTRO

    override fun findTap(screen: ScreenText): ScreenTap? {
        val phrase = screen.findButton("TAPTO SKIP")
        if (phrase != null) return ScreenTap(phrase.centerX, phrase.centerY)
        val words = screen.tapToSkipWords() ?: return null
        val left = words.minOf { it.left }
        val right = words.maxOf { it.right }
        val top = words.minOf { it.top }
        val bottom = words.maxOf { it.bottom }
        return ScreenTap((left + right) / 2f, (top + bottom) / 2f)
    }
}

private fun ScreenText.tapToSkipWords(): List<TextHit>? {
    val taps = hits.filter { it.text.normalized() == "TAP" }
    val skips = hits.filter { it.text.normalized() == "SKIP" }
    for (tap in taps) {
        val skip = skips.firstOrNull { it.isSameRow(tap) && it.centerX > tap.centerX } ?: continue
        val to = hits.firstOrNull {
            it.text.normalized() == "TO" &&
                it.isSameRow(tap) &&
                it.centerX > tap.centerX &&
                it.centerX < skip.centerX
        } ?: continue
        return listOf(tap, to, skip)
    }
    return null
}

private fun TextHit.isSameRow(other: TextHit): Boolean = abs(centerY - other.centerY) <= 48f
