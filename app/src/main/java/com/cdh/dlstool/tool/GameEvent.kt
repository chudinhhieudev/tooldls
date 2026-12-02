package com.cdh.dlstool.tool

import android.graphics.Bitmap

interface GameEvent {
    val id: String
    val area: GameArea
    val cooldownMs: Long
        get() = 1200L

    fun findTap(screen: ScreenText): ScreenTap?

    fun findTap(
        screen: ScreenText,
        bitmap: Bitmap,
        scaleX: Float,
        scaleY: Float,
    ): ScreenTap? = findTap(screen)

    fun findAction(
        screen: ScreenText,
        bitmap: Bitmap,
        scaleX: Float,
        scaleY: Float,
    ): GameAction? = findTap(screen, bitmap, scaleX, scaleY)?.let { GameAction.Tap(it.x, it.y) }
}

sealed interface GameAction {
    data class Tap(val x: Float, val y: Float) : GameAction

    data object Back : GameAction

    data class Defend(
        val fromX: Float,
        val fromY: Float,
        val toX: Float,
        val toY: Float,
        val buttonX: Float?,
        val buttonY: Float?,
    ) : GameAction

    data object Idle : GameAction
}
