package com.cdh.dlstool.tool.outside

import com.cdh.dlstool.tool.GameArea
import com.cdh.dlstool.tool.GameEvent
import com.cdh.dlstool.tool.ScreenTap
import com.cdh.dlstool.tool.ScreenText

class DiscardTopPicksEvent : GameEvent {
    override val id: String = "discard_top_picks"
    override val area: GameArea = GameArea.OUTSIDE_MENU

    override fun findTap(screen: ScreenText): ScreenTap? {
        if (!screen.has("KEEP")) return null
        val discard = screen.findButton("DISCARD") ?: return null
        return ScreenTap(discard.centerX, discard.centerY)
    }
}
