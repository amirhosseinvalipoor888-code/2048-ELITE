package com.elite2048.game

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.unit.dp

@Composable
internal fun BluetoothGamePanel(onConnected: () -> Unit = {}, onRole: (Int) -> Unit = {}) {
    val context = LocalContext.current
    val adapter = remember { BluetoothAdapter.getDefaultAdapter() }
    var status by remember { mutableStateOf(if (BluetoothMusicSync.connected) "Connected" else "Not connected") }
    var devices by remember { mutableStateOf(emptyList<BluetoothDevice>()) }
    var showDevices by remember { mutableStateOf(false) }
    var useWifi by remember { mutableStateOf(true) }
    var hostAddresses by remember { mutableStateOf(BluetoothMusicSync.localIpv4Addresses()) }
    var remoteIp by remember { mutableStateOf("") }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    fun report(message: String) {
        mainHandler.post {
            status = message
            if (message.startsWith("Connected:")) { setMultiplayerImmersive(context, true); onConnected() }
            if (message == "Disconnected") setMultiplayerImmersive(context, false)
        }
    }

    val permissions = if (Build.VERSION.SDK_INT >= 31) arrayOf(
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.BLUETOOTH_SCAN
    ) else emptyArray()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.all { it }) {
            devices = runCatching { adapter?.bondedDevices?.toList() ?: emptyList() }
                .getOrDefault(emptyList())
            status = "Bluetooth ready. Tap Host or Join again."
        } else status = "Bluetooth permission denied"
    }

    fun bluetoothPermissionGranted(): Boolean =
        Build.VERSION.SDK_INT < 31 || permissions.all {
            context.checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }

    fun requestBluetoothPermission() {
        if (!bluetoothPermissionGranted()) permissionLauncher.launch(permissions)
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(18.dp))
        .background(Brush.linearGradient(listOf(Color(0xDD172532),Color(0xCC0A111C),Color(0xDD171323)))).border(1.dp, Brush.linearGradient(listOf(Color(0x8879F5ED),Color(0x445C6C9C),Color(0x668D65FF))), RoundedCornerShape(18.dp)).padding(14.dp)) {
        Text("LOCAL MULTIPLAYER", color = androidx.compose.ui.graphics.Color(0xFF8EEAD3))
        Text(
            status,
            color = androidx.compose.ui.graphics.Color(0xFFB7C7DA),
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = useWifi, onClick = { useWifi = true }, label = { Text("Wi-Fi / Hotspot") })
            FilterChip(selected = !useWifi, onClick = { useWifi = false }, label = { Text("Bluetooth") })
        }

        if (useWifi) {
            Text(
                "Both phones must be connected to the same Wi-Fi network, or the second phone must join the first phone's hotspot. Internet is not required.",
                color = androidx.compose.ui.graphics.Color(0xFF9AABC8),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 6.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDCCBFF)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x887D77A8)),
                    onClick = {
                        onRole(1)
                        hostAddresses = BluetoothMusicSync.localIpv4Addresses()
                        status = if (hostAddresses.isEmpty()) {
                            "Starting host… If using hotspot, turn it on before hosting."
                        } else {
                            "Your local IP: " + hostAddresses.joinToString()
                        }
                        BluetoothMusicSync.hostWifi { report(it) }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Host game") }
                OutlinedButton(
                    onClick = {
                        if (remoteIp.isBlank()) status = "Enter the host phone's local IP address."
                        else {
                            onRole(2)
                            status = "Connecting to $remoteIp…"
                            BluetoothMusicSync.connectWifi(remoteIp) { report(it) }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Join game") }
            }
            OutlinedTextField(
                value = remoteIp,
                onValueChange = { remoteIp = it },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                singleLine = true,
                label = { Text("Host IP address") },
                placeholder = { Text("e.g. 192.168.43.1") }
            )
            TextButton(onClick = { hostAddresses = BluetoothMusicSync.localIpv4Addresses() }) {
                Text("Refresh this phone's IP address")
            }
            if (hostAddresses.isNotEmpty()) {
                Text(
                    "This phone's local IP: " + hostAddresses.joinToString(),
                    color = androidx.compose.ui.graphics.Color(0xFF8EEAD3),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                "Host port: ${BluetoothMusicSync.WIFI_PORT} • Enter the host phone's IP on the other phone. On a hotspot, use the address shown on the phone running Host game.",
                color = androidx.compose.ui.graphics.Color(0xFF8195AE),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 5.dp)
            )
        } else {
            Text(
                "Pair the phones in Android Bluetooth settings first. Bluetooth works without internet.",
                color = androidx.compose.ui.graphics.Color(0xFF9AABC8),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 6.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (adapter == null) status = "Bluetooth is not available on this device."
                        else if (!bluetoothPermissionGranted()) requestBluetoothPermission()
                        else {
                            onRole(1)
                            BluetoothMusicSync.host(adapter) { report(it) }
                            status = "Waiting for Bluetooth opponent…"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Host game") }
                OutlinedButton(
                    onClick = {
                        if (adapter == null) status = "Bluetooth is not available on this device."
                        else if (!bluetoothPermissionGranted()) requestBluetoothPermission()
                        else {
                            devices = runCatching { adapter.bondedDevices.toList() }
                                .getOrDefault(emptyList())
                            showDevices = true
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Join game") }
            }
            TextButton(
                onClick = { context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) }
            ) { Text("Open Bluetooth settings") }
        }
    }

    if (showDevices) {
        AlertDialog(
            onDismissRequest = { showDevices = false },
            title = { Text("Paired phones") },
            text = {
                Column {
                    if (devices.isEmpty()) {
                        Text("No paired phones found. Pair both phones in Android Bluetooth settings, then return.")
                    } else devices.forEach { device ->
                        TextButton(onClick = {
                            if (adapter != null) {
                                onRole(2)
                                status = "Connecting…"
                                BluetoothMusicSync.connect(device) { report(it) }
                            }
                            showDevices = false
                        }) { Text(device.name ?: device.address) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDevices = false }) { Text("Close") } },
            dismissButton = {
                TextButton(onClick = {
                    context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                }) { Text("Settings") }
            }
        )
    }
}
