package com.cdh.dlstool.tool

import android.graphics.Bitmap
import android.os.SystemClock
import com.cdh.dlstool.tool.match.DefensePressureEvent
import com.cdh.dlstool.tool.match.TapToSkipEvent
import com.cdh.dlstool.tool.outside.CloseDreamPointBoostsEvent
import com.cdh.dlstool.tool.outside.DiscardTopPicksEvent
import com.cdh.dlstool.tool.outside.EnterMatchRoundEvent

object GameEventRegistry {
    private val enterMatchRound = EnterMatchRoundEvent()
    private val events: List<GameEvent> = listOf(
        CloseDreamPointBoostsEvent(),
        DefensePressureEvent(),
        DiscardTopPicksEvent(),
        TapToSkipEvent(),
        enterMatchRound,
    )

    fun forArea(area: GameArea): List<GameEvent> = events.filter { it.area == area }

    fun all(): List<GameEvent> = events

    fun onPlayingChanged(playing: Boolean) {
        enterMatchRound.onPlayingChanged(playing)
    }
}

class GameEventRunner(
    private val events: List<GameEvent>,
) {
    private val lastTapAt = mutableMapOf<String, Long>()

    fun nextAction(
        screen: ScreenText,
        bitmap: Bitmap,
        scaleX: Float,
        scaleY: Float,
        now: Long = SystemClock.uptimeMillis(),
    ): GameAction? {
        for (event in events) {
            val last = lastTapAt[event.id] ?: 0L
            if (now - last < event.cooldownMs) continue
            val action = event.findAction(screen, bitmap, scaleX, scaleY) ?: continue
            lastTapAt[event.id] = now
            return action
        }
        return null
    }
}
