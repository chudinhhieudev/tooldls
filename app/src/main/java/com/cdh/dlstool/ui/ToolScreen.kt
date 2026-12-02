package com.cdh.dlstool.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cdh.dlstool.game.openDlsGame
import com.cdh.dlstool.overlay.ToolController
import com.cdh.dlstool.permission.readPermissionSnapshot

@Composable
fun ToolScreen(onPermissionsRequired: () -> Unit) {
    val context = LocalContext.current
    val enabled by ToolController.running.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Công cụ", style = MaterialTheme.typography.headlineMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(if (enabled) "Đang bật" else "Đang tắt")
            Switch(
                checked = enabled,
                onCheckedChange = { turnOn ->
                    if (!turnOn) {
                        ToolController.stop(context)
                        return@Switch
                    }
                    if (!readPermissionSnapshot(context).allGranted) {
                        onPermissionsRequired()
                        return@Switch
                    }
                    ToolController.start(context)
                    openDlsGame(context)
                },
            )
        }
    }
}
