package com.cdh.dlstool.tool.outside

import android.graphics.Bitmap
import android.util.Log
import com.cdh.dlstool.tool.GameAction
import com.cdh.dlstool.tool.GameArea
import com.cdh.dlstool.tool.GameEvent
import com.cdh.dlstool.tool.ScreenTap
import com.cdh.dlstool.tool.ScreenText
import com.cdh.dlstool.tool.TextHit
import com.cdh.dlstool.tool.normalized
import kotlin.math.abs

class EnterMatchRoundEvent : GameEvent {
    override val id: String = "enter_match_round"
    override val area: GameArea = GameArea.OUTSIDE_MENU

    private var step = Step.TEAM
    private var backTries = 0

    fun onPlayingChanged(playing: Boolean) {
        if (playing && step == Step.DONE) {
            step = Step.TEAM
            backTries = 0
        }
    }

    override fun findTap(screen: ScreenText): ScreenTap? = null

    override fun findAction(
        screen: ScreenText,
        bitmap: Bitmap,
        scaleX: Float,
        scaleY: Float,
    ): GameAction? {
        alignToScreen(screen)
        val action = when (step) {
            Step.TEAM -> {
                val team = screen.homeTeamButton() ?: return null
                if (screen.playButton() == null) return null
                step = Step.BEST_TEAM
                GameAction.Tap(team.centerX, team.centerY)
            }
            Step.BEST_TEAM -> {
                val best = screen.bestTeamButton() ?: return null
                step = Step.BACK
                GameAction.Tap((best.best.centerX + best.team.centerX) / 2f, best.team.centerY)
            }
            Step.BACK -> {
                step = Step.PLAY
                backTries = 1
                GameAction.Back
            }
            Step.PLAY -> {
                val play = screen.playButton()
                if (play != null) {
                    step = Step.DONE
                    GameAction.Tap(play.centerX, play.centerY)
                } else if (screen.bestTeamButton() != null && backTries < 3) {
                    backTries++
                    GameAction.Back
                } else {
                    return null
                }
            }
            Step.DONE -> return null
        }
        Log.i(TAG, "round step=$step action=$action")
        return action
    }

    private fun alignToScreen(screen: ScreenText) {
        if (step == Step.DONE) return
        val onLineup = screen.bestTeamButton() != null
        val onHome = screen.homeTeamButton() != null && screen.playButton() != null
        if (onLineup && !onHome && step == Step.TEAM) {
            step = Step.BEST_TEAM
        }
        if (onHome && (step == Step.BACK || step == Step.PLAY)) {
            step = Step.PLAY
        }
    }

    private enum class Step {
        TEAM,
        BEST_TEAM,
        BACK,
        PLAY,
        DONE,
    }

    private companion object {
        const val TAG = "DlsTool"
    }
}

private data class BestTeamPair(
    val best: TextHit,
    val team: TextHit,
)

private fun ScreenText.homeTeamButton(): TextHit? {
    return hits
        .filter { it.text.normalized() == "TEAM" && !it.isBesideBest(this) }
        .maxByOrNull { it.centerY }
}

private fun ScreenText.playButton(): TextHit? {
    return hits
        .filter { it.text.normalized() == "PLAY" }
        .maxByOrNull { it.centerY }
}

private fun ScreenText.bestTeamButton(): BestTeamPair? {
    hits.firstOrNull { it.text.normalized() == "BESTTEAM" }?.let { return BestTeamPair(it, it) }
    val teams = hits.filter { it.text.normalized() == "TEAM" }
    for (team in teams) {
        val best = hits.firstOrNull {
            it.text.normalized() == "BEST" &&
                it.isSameRow(team) &&
                it.centerX < team.centerX
        } ?: continue
        return BestTeamPair(best, team)
    }
    return null
}

private fun TextHit.isBesideBest(screen: ScreenText): Boolean {
    return screen.hits.any {
        it.text.normalized() == "BEST" && it.isSameRow(this) && it.centerX < centerX
    }
}

private fun TextHit.isSameRow(other: TextHit): Boolean {
    return abs(centerY - other.centerY) <= 48f
}
