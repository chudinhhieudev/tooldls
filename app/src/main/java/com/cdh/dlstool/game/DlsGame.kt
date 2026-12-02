package com.cdh.dlstool.game

import android.content.Context

const val DLS_PACKAGE = "com.firsttouchgames.dls7"

fun openDlsGame(context: Context): Boolean {
    val launch = context.packageManager.getLaunchIntentForPackage(DLS_PACKAGE) ?: return false
    context.startActivity(launch)
    return true
}
