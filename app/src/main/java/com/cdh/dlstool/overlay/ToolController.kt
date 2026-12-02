package com.cdh.dlstool.overlay

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ToolController {
    private val runningState = MutableStateFlow(false)
    val running: StateFlow<Boolean> = runningState.asStateFlow()

    private val playingState = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = playingState.asStateFlow()

    private val matchSideState = MutableStateFlow<MatchSide?>(null)
    val matchSide: StateFlow<MatchSide?> = matchSideState.asStateFlow()

    fun setPlaying(playing: Boolean) {
        playingState.value = playing
        if (!playing) matchSideState.value = null
    }

    fun setMatchSide(side: MatchSide?) {
        matchSideState.value = side
    }

    fun start(context: Context) {
        val app = context.applicationContext
        runningState.value = true
        ContextCompat.startForegroundService(app, Intent(app, ToolOverlayService::class.java))
    }

    fun stop(context: Context) {
        val app = context.applicationContext
        runningState.value = false
        playingState.value = false
        matchSideState.value = null
        app.stopService(Intent(app, ToolOverlayService::class.java))
    }

    fun onServiceStopped() {
        runningState.value = false
        playingState.value = false
        matchSideState.value = null
    }
}

enum class MatchSide {
    ATTACK,
    DEFENSE,
}
