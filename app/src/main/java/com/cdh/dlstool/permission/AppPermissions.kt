package com.cdh.dlstool.permission

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.cdh.dlstool.service.DlsAccessibilityService

private const val ACTION_ACCESSIBILITY_DETAILS_SETTINGS =
    "android.settings.ACCESSIBILITY_DETAILS_SETTINGS"

data class PermissionSnapshot(
    val accessibility: Boolean,
    val overlay: Boolean,
    val battery: Boolean,
) {
    val grantedCount: Int
        get() = listOf(accessibility, overlay, battery).count { it }

    val allGranted: Boolean
        get() = accessibility && overlay && battery
}

fun readPermissionSnapshot(context: Context): PermissionSnapshot {
    return PermissionSnapshot(
        accessibility = isAccessibilityEnabled(context),
        overlay = Settings.canDrawOverlays(context),
        battery = isIgnoringBatteryOptimizations(context),
    )
}

fun openAccessibilitySettings(context: Context) {
    val flatName = ComponentName(context, DlsAccessibilityService::class.java).flattenToString()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val details = Intent(ACTION_ACCESSIBILITY_DETAILS_SETTINGS).apply {
            putExtra(Intent.EXTRA_COMPONENT_NAME, flatName)
            data = Uri.parse("package:$flatName")
        }
        if (launch(context, details)) return
    }
    launch(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
}

fun openOverlaySettings(context: Context) {
    val direct = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    )
    if (!launch(context, direct)) {
        launch(context, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
    }
}

fun openBatterySettings(context: Context) {
    if (isIgnoringBatteryOptimizations(context)) {
        launch(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        return
    }
    val request = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:${context.packageName}"),
    )
    if (!launch(context, request)) {
        launch(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}

private fun isAccessibilityEnabled(context: Context): Boolean {
    val expected = ComponentName(context, DlsAccessibilityService::class.java).flattenToString()
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ).orEmpty()
    return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(PowerManager::class.java) ?: return false
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

private fun launch(context: Context, intent: Intent): Boolean {
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
