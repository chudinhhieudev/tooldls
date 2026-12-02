package com.cdh.dlstool.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.cdh.dlstool.permission.openAccessibilitySettings
import com.cdh.dlstool.permission.openBatterySettings
import com.cdh.dlstool.permission.openOverlaySettings
import com.cdh.dlstool.permission.readPermissionSnapshot

@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(readPermissionSnapshot(context)) }
    val activity = context as? ComponentActivity

    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                snapshot = readPermissionSnapshot(context)
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
            }
            Text("Cấp quyền", style = MaterialTheme.typography.headlineMedium)
        }
        Text(
            text = "Đã cấp ${snapshot.grantedCount}/3. Mỗi mục mở trang cài đặt của hệ thống để bạn tự bật.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PermissionCard(
            title = "Trợ năng",
            detail = "Bật dịch vụ DLS Tool trong Trợ năng.",
            granted = snapshot.accessibility,
            icon = Icons.Filled.AccessibilityNew,
            onOpen = { openAccessibilitySettings(context) },
        )
        PermissionCard(
            title = "Hiển thị trên ứng dụng khác",
            detail = "Cho phép lớp phủ hiện lên trên các ứng dụng khác.",
            granted = snapshot.overlay,
            icon = Icons.Filled.Layers,
            onOpen = { openOverlaySettings(context) },
        )
        PermissionCard(
            title = "Bỏ hạn chế tối ưu pin",
            detail = "Để ứng dụng không bị hệ thống dừng khi chạy nền.",
            granted = snapshot.battery,
            icon = Icons.Filled.BatteryChargingFull,
            onOpen = { openBatterySettings(context) },
        )
    }
}

@Composable
private fun PermissionCard(
    title: String,
    detail: String,
    granted: Boolean,
    icon: ImageVector,
    onOpen: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusLabel(granted)
                if (granted) {
                    TextButton(onClick = onOpen) { Text("Mở cài đặt") }
                } else {
                    Button(onClick = onOpen) { Text("Cấp quyền") }
                }
            }
        }
    }
}

@Composable
private fun StatusLabel(granted: Boolean) {
    val color = if (granted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (granted) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = color,
            )
        }
        Text(
            text = if (granted) "Đã cấp" else "Chưa cấp",
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}
