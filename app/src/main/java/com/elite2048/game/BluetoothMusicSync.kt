package com.elite2048.game

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import java.io.BufferedReader
import java.io.Closeable
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import kotlin.concurrent.thread

/**
 * One newline-delimited JSON channel shared by game-state and music-control messages.
 * Supports Bluetooth RFCOMM and ordinary local TCP networks (same Wi-Fi or phone hotspot).
 * No internet service is used; both phones must be on the same local network.
 */
internal object BluetoothMusicSync {
    private val serviceId: UUID = UUID.fromString("8f4b9e50-7b6e-4e31-a1b1-2048e117a001")
    const val WIFI_PORT = 38482

    @Volatile private var connection: Closeable? = null
    @Volatile private var bluetoothServer: BluetoothServerSocket? = null
    @Volatile private var wifiServer: ServerSocket? = null
    @Volatile private var writer: OutputStreamWriter? = null
    @Volatile private var commandListener: ((String) -> Unit)? = null
    @Volatile private var gameListener: ((String) -> Unit)? = null
    @Volatile var connected: Boolean = false
        private set

    fun setCommandListener(listener: (String) -> Unit) { commandListener = listener }
    fun setGameListener(listener: ((String) -> Unit)?) { gameListener = listener }
    fun sendGame(command: String) = send(command)

    fun host(adapter: BluetoothAdapter, status: (String) -> Unit) {
        close()
        thread(name = "elite-bt-host") {
            try {
                val srv = adapter.listenUsingRfcommWithServiceRecord("ELITE Arcade", serviceId)
                bluetoothServer = srv
                status("Waiting for Bluetooth opponent…")
                val accepted = srv.accept()
                bluetoothServer = null
                attach(accepted.inputStream, accepted.outputStream, accepted,
                    accepted.remoteDevice.name ?: "Bluetooth device", status)
            } catch (e: Exception) {
                status("Bluetooth host error: " + (e.message ?: "connection failed"))
            }
        }
    }

    fun connect(device: BluetoothDevice, status: (String) -> Unit) {
        close()
        thread(name = "elite-bt-connect") {
            try {
                val s = device.createRfcommSocketToServiceRecord(serviceId)
                s.connect()
                attach(s.inputStream, s.outputStream, s,
                    device.name ?: "Bluetooth device", status)
            } catch (e: Exception) {
                status("Bluetooth connection failed: " + (e.message ?: "pair both phones first"))
            }
        }
    }

    fun hostWifi(status: (String) -> Unit) {
        close()
        thread(name = "elite-wifi-host") {
            try {
                val srv = ServerSocket(WIFI_PORT)
                srv.reuseAddress = true
                wifiServer = srv
                status("Waiting on local network • port $WIFI_PORT")
                val accepted = srv.accept()
                wifiServer = null
                attach(accepted.getInputStream(), accepted.getOutputStream(), accepted,
                    accepted.inetAddress.hostAddress ?: "Wi-Fi device", status)
            } catch (e: Exception) {
                status("Wi-Fi host error: " + (e.message ?: "could not start server"))
            }
        }
    }

    fun connectWifi(host: String, status: (String) -> Unit) {
        close()
        thread(name = "elite-wifi-connect") {
            try {
                val s = Socket()
                s.connect(java.net.InetSocketAddress(host.trim(), WIFI_PORT), 12000)
                attach(s.getInputStream(), s.getOutputStream(), s,
                    host.trim(), status)
            } catch (e: Exception) {
                status("Wi-Fi connection failed: " + (e.message ?: "check the IP and hotspot"))
            }
        }
    }

    fun localIpv4Addresses(): List<String> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .mapNotNull { it.hostAddress }
            .filter { it != "127.0.0.1" }
            .distinct()
    }.getOrDefault(emptyList())

    private fun attach(
        input: InputStream,
        output: OutputStream,
        closeable: Closeable,
        peerName: String,
        status: (String) -> Unit
    ) {
        connection = closeable
        writer = OutputStreamWriter(output, Charsets.UTF_8)
        connected = true
        status("Connected: $peerName")
        thread(name = "elite-local-reader") {
            try {
                val reader = BufferedReader(InputStreamReader(input, Charsets.UTF_8))
                while (true) {
                    val line = reader.readLine() ?: break
                    val isGame = runCatching {
                        org.json.JSONObject(line).optString("type").startsWith("game_")
                    }.getOrDefault(false)
                    if (isGame) gameListener?.invoke(line) else commandListener?.invoke(line)
                }
            } catch (_: Exception) {
                // A closed local connection ends the reader loop.
            } finally {
                if (connection === closeable) {
                    connected = false
                    connection = null
                    writer = null
                    status("Disconnected")
                }
            }
        }
    }

    @Synchronized fun send(command: String) {
        try {
            writer?.apply {
                write(command)
                write("\n")
                flush()
            }
        } catch (_: Exception) { }
    }

    fun close() {
        try { bluetoothServer?.close() } catch (_: Exception) { }
        try { wifiServer?.close() } catch (_: Exception) { }
        try { connection?.close() } catch (_: Exception) { }
        bluetoothServer = null
        wifiServer = null
        connection = null
        writer = null
        connected = false
    }
}
