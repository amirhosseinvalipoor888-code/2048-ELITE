package com.elite2048.game

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID
import kotlin.concurrent.thread

internal object BluetoothMusicSync {
    private val serviceId: UUID = UUID.fromString("8f4b9e50-7b6e-4e31-a1b1-2048e117a001")
    @Volatile private var socket: BluetoothSocket? = null
    @Volatile private var server: BluetoothServerSocket? = null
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
                val srv = adapter.listenUsingRfcommWithServiceRecord("ELITE Arcade Music", serviceId)
                server = srv
                status("Waiting for another device…")
                val accepted = srv.accept()
                server = null
                attach(accepted, status)
            } catch (e: Exception) { status("Bluetooth host error: " + (e.message ?: "connection failed")) }
        }
    }

    fun connect(device: BluetoothDevice, status: (String) -> Unit) {
        close()
        thread(name = "elite-bt-connect") {
            try {
                val s = device.createRfcommSocketToServiceRecord(serviceId)
                s.connect()
                attach(s, status)
            } catch (e: Exception) { status("Connection failed: " + (e.message ?: "try pairing both phones first")) }
        }
    }

    private fun attach(s: BluetoothSocket, status: (String) -> Unit) {
        socket = s
        writer = OutputStreamWriter(s.outputStream, Charsets.UTF_8)
        status("Connected: " + (s.remoteDevice.name ?: "Bluetooth device"))
        thread(name = "elite-bt-reader") {
            try {
                val reader = BufferedReader(InputStreamReader(s.inputStream, Charsets.UTF_8))
                while (s.isConnected) {
                    val line = reader.readLine() ?: break
                    if (runCatching { org.json.JSONObject(line).optString("type").startsWith("game_") }.getOrDefault(false)) gameListener?.invoke(line)
                    else commandListener?.invoke(line)
                }
            } catch (_: Exception) { }
            connected = false\n            status("Bluetooth disconnected")
        }
    }

    @Synchronized fun send(command: String) {
        try { writer?.apply { write(command); write("\n"); flush() } } catch (_: Exception) { }
    }

    fun close() {
        try { server?.close() } catch (_: Exception) { }
        try { socket?.close() } catch (_: Exception) { }
        server = null; socket = null; writer = null; connected = false
    }
}
