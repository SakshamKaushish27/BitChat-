package com.example.bitchat

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {

    private val bluetoothAdapter: BluetoothAdapter? =
        BluetoothAdapter.getDefaultAdapter()

    private var serverSocket: BluetoothServerSocket? = null
    private var clientSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var inputStream: InputStream? = null

    private val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val appName = "BitChat"

    // State variables (mutable, can be updated)
    private val statusState = mutableStateOf("📡 Waiting for connections...")
    private val connectedDeviceState = mutableStateOf("")
    private val chatMessagesState = mutableStateListOf<String>()

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestPermissionsIfNeeded()
        startBluetoothServer()

        setContent {
            BitChatApp()
        }
    }

    // ============================================================================
    // BLUETOOTH SERVER
    // ============================================================================

    private fun startBluetoothServer() {
        thread {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.BLUETOOTH_CONNECT
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        return@thread
                    }
                }

                serverSocket = bluetoothAdapter?.listenUsingRfcommWithServiceRecord(
                    appName,
                    uuid
                )

                statusState.value = "📡 Waiting for connections..."
                println("✅ Bluetooth Server Started - Waiting for connections")

                while (true) {
                    try {
                        val socket: BluetoothSocket = serverSocket!!.accept()
                        println("✅ Client connected!")

                        statusState.value = "✅ Connected!"
                        connectedDeviceState.value = socket.remoteDevice.name ?: "Unknown Device"

                        clientSocket = socket
                        outputStream = socket.outputStream
                        inputStream = socket.inputStream

                        listenForMessages()

                    } catch (e: Exception) {
                        println("❌ Accept failed: ${e.message}")
                    }
                }

            } catch (e: Exception) {
                println("❌ Server error: ${e.message}")
                statusState.value = "Server error: ${e.message}"
            }
        }
    }

    // ============================================================================
    // BLUETOOTH CLIENT
    // ============================================================================

    private fun connectToDevice(device: BluetoothDevice) {
        thread {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.BLUETOOTH_CONNECT
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        statusState.value = "Permission denied"
                        return@thread
                    }
                }

                statusState.value = "🔗 Connecting to ${device.name}..."

                clientSocket = device.createRfcommSocketToServiceRecord(uuid)
                bluetoothAdapter?.cancelDiscovery()
                clientSocket?.connect()

                outputStream = clientSocket?.outputStream
                inputStream = clientSocket?.inputStream

                statusState.value = "✅ Connected to ${device.name}"
                connectedDeviceState.value = device.name ?: "Unknown Device"

                println("✅ Connected to ${device.name}")

                listenForMessages()

            } catch (e: Exception) {
                println("❌ Connection failed: ${e.message}")
                statusState.value = "❌ Connection failed: ${e.message}"
            }
        }
    }

    // ============================================================================
    // SEND MESSAGE
    // ============================================================================

    private fun sendMessage(message: String) {
        thread {
            try {
                if (outputStream == null) {
                    statusState.value = "❌ Not connected"
                    return@thread
                }

                val data = (message + "\n").toByteArray()
                outputStream?.write(data)
                outputStream?.flush()

                println("📤 Sent: $message")

            } catch (e: Exception) {
                println("❌ Send failed: ${e.message}")
                statusState.value = "❌ Send failed"
            }
        }
    }

    // ============================================================================
    // LISTEN FOR MESSAGES
    // ============================================================================

    private fun listenForMessages() {
        thread {
            try {
                if (inputStream == null) {
                    println("❌ No input stream")
                    return@thread
                }

                val buffer = ByteArray(1024)
                val builder = StringBuilder()

                while (true) {
                    try {
                        val count = inputStream!!.read(buffer)

                        if (count > 0) {
                            val receivedData = String(buffer, 0, count)
                            builder.append(receivedData)

                            val messages = builder.toString().split("\n")

                            for (i in 0 until messages.size - 1) {
                                val msg = messages[i].trim()
                                if (msg.isNotEmpty()) {
                                    println("✉️  Received: $msg")
                                    chatMessagesState.add("📱 Them: $msg")
                                }
                            }

                            builder.clear()
                            if (messages.last().isNotEmpty()) {
                                builder.append(messages.last())
                            }
                        }
                    } catch (e: Exception) {
                        println("❌ Read error: ${e.message}")
                        break
                    }
                }

            } catch (e: Exception) {
                println("❌ Listen error: ${e.message}")
                statusState.value = "❌ Disconnected"
            }
        }
    }

    // ============================================================================
    // UI - COMPOSE
    // ============================================================================

    @Composable
    fun BitChatApp() {
        var messageInput by remember { mutableStateOf("") }
        var showDeviceList by remember { mutableStateOf(false) }

        // Observe state changes
        val status = statusState.value
        val connectedDevice = connectedDeviceState.value
        val chatMessages = chatMessagesState

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            // Header
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "🔵 BitChat",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = if (status.startsWith("✅")) Color.Green else Color.Yellow,
                            shape = MaterialTheme.shapes.small
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }

                if (connectedDevice.isNotEmpty()) {
                    Text(
                        text = "Connected: $connectedDevice",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // Messages
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                items(chatMessages) { msg ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = msg,
                            modifier = Modifier
                                .background(
                                    color = if (msg.startsWith("👤")) Color(0xFFE3F2FD) else Color(0xFFF5F5F5),
                                    shape = MaterialTheme.shapes.medium
                                )
                                .padding(12.dp)
                                .fillMaxWidth(),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Controls
            Column(modifier = Modifier.fillMaxWidth()) {

                Button(
                    onClick = { showDeviceList = !showDeviceList },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !status.startsWith("✅ Connected")
                ) {
                    Text(if (showDeviceList) "Hide Devices" else "Show Paired Devices")
                }

                if (showDeviceList) {
                    PairedDevicesList { device ->
                        connectToDevice(device)
                        showDeviceList = false
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        placeholder = { Text("Type message...") },
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            if (messageInput.isNotBlank()) {
                                sendMessage(messageInput)
                                chatMessagesState.add("👤 Me: ${messageInput}")
                                messageInput = ""
                            }
                        },
                        modifier = Modifier.height(50.dp),
                        enabled = status.startsWith("✅ Connected")
                    ) {
                        Text("Send")
                    }
                }
            }
        }
    }

    @Composable
    fun PairedDevicesList(onDeviceClick: (BluetoothDevice) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        val pairedDevices = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()

        if (pairedDevices.isEmpty()) {
            Text("No paired devices. Pair first in Bluetooth settings.")
            return
        }

        LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
            items(pairedDevices) { device ->
                Button(
                    onClick = { onDeviceClick(device) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(device.name ?: "Unknown Device")
                }
            }
        }
    }

    // ============================================================================
    // PERMISSIONS
    // ============================================================================

    private fun requestPermissionsIfNeeded() {
        val permissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        if (permissions.isNotEmpty()) {
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            serverSocket?.close()
            clientSocket?.close()
            inputStream?.close()
            outputStream?.close()
        } catch (e: Exception) {
            println("Error closing sockets: ${e.message}")
        }
    }
}