package com.elite2048.game

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun BluetoothGamePanel(onRole: (Int) -> Unit = {}) {
    val context = LocalContext.current
    val adapter = remember { BluetoothAdapter.getDefaultAdapter() }
    var status by remember { mutableStateOf(if (BluetoothMusicSync.connected) "Connected" else "Not connected") }
    var devices by remember { mutableStateOf(emptyList<BluetoothDevice>()) }
    var show by remember { mutableStateOf(false) }
    val permissions = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN) else emptyArray()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) devices = runCatching { adapter?.bondedDevices?.toList() ?: emptyList() }.getOrDefault(emptyList())
        else status = "Bluetooth permission denied"
    }
    fun loadDevices() {
        if (adapter == null) { status = "Bluetooth unavailable"; return }
        if (Build.VERSION.SDK_INT >= 31 && permissions.any { context.checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED }) launcher.launch(permissions)
        else devices = runCatching { adapter.bondedDevices.toList() }.getOrDefault(emptyList())
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text("BLUETOOTH MULTIPLAYER", color = androidx.compose.ui.graphics.Color(0xFF8EEAD3))
        Text(status, color = androidx.compose.ui.graphics.Color(0xFFB7C7DA))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                loadDevices()
                if (adapter != null && (Build.VERSION.SDK_INT < 31 || permissions.all { context.checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED }))
                    onRole(1); BluetoothMusicSync.host(adapter) { status = it }
                status = "Waiting for opponent…"
            }, modifier = Modifier.weight(1f)) { Text("Host game") }
            OutlinedButton(onClick = { loadDevices(); show = true }, modifier = Modifier.weight(1f)) { Text("Join game") }
        }
    }
    if (show) AlertDialog(onDismissRequest = { show = false }, title = { Text("Paired phones") },
        text = { Column { if (devices.isEmpty()) Text("Pair both phones in Android Bluetooth settings first.") else devices.forEach { device ->
            TextButton(onClick = { if (adapter != null) onRole(2); BluetoothMusicSync.connect(device) { status = it }; status = "Connecting…"; show = false }) {
                Text(device.name ?: device.address)
            }
        } } },
        confirmButton = { TextButton(onClick = { show = false }) { Text("Close") } },
        dismissButton = { TextButton(onClick = { context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) }) { Text("Settings") } })
}
