package com.example.ble_scanning

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import io.flutter.plugin.common.MethodChannel

class BleForegroundService : Service() {

    companion object {
        var channel: MethodChannel? = null
        private const val TAG = "BleForegroundService"
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "ble_channel"
    }

    private var bluetoothAdapter: BluetoothAdapter? = null
    private var scanner: BluetoothLeScanner? = null

    // 🔹 RSSI threshold logic
    private val rssiThreshold = -70
    private val deviceStates = mutableMapOf<String, Boolean>() // address -> inRange?

    override fun onCreate() {
        super.onCreate()
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
        scanner = bluetoothAdapter?.bluetoothLeScanner
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // ✅ Create Notification Channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "BLE Foreground Service",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        // ✅ Persistent notification for foreground service
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("BLE Scanning Service")
            .setContentText("Scanning for nearby BLE devices…")
            .setSmallIcon(R.drawable.ic_stat_bluetooth)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)

        // Start scanning
        startBleScan()

        return START_STICKY
    }

    private fun startBleScan() {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
            ) {
                scanner?.startScan(scanCallback)
                Log.d(TAG, "BLE scan started")
            } else {
                Log.e(TAG, "BLUETOOTH_SCAN permission not granted")
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException starting scan: ${e.message}")
        }
    }

    private fun stopBleScan() {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
            ) {
                scanner?.stopScan(scanCallback)
                Log.d(TAG, "BLE scan stopped")
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException stopping scan: ${e.message}")
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result?.let {
                val device = it.device
                var name = "Unknown"
                var address = "N/A"

                try {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                        checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                    ) {
                        name = device.name ?: "Unknown"
                        address = device.address
                    }
                } catch (e: SecurityException) {
                    Log.e(TAG, "No permission to access device info: ${e.message}")
                }

                val rssi = it.rssi

                val wasInRange = deviceStates[address] ?: false
                val isInRange = rssi > rssiThreshold

                if (isInRange && !wasInRange) {
                    deviceStates[address] = true
                    sendRangeEvent(address, name, "IN", rssi)
                } else if (!isInRange && wasInRange) {
                    deviceStates[address] = false
                    sendRangeEvent(address, name, "OUT", rssi)
                }
            }
        }
    }

    private fun sendRangeEvent(address: String, name: String, status: String, rssi: Int) {
        Log.d(TAG, "Device $name ($address) is $status of range (RSSI $rssi)")

        // 🔹 Send full details to Flutter
        channel?.invokeMethod(
            "onRangeEvent",
            mapOf(
                "address" to address,
                "name" to name,
                "status" to status,
                "rssi" to rssi
            )
        )

        // 🔹 Local notification
        showNotification("Device $status of range", "$name ($address) [RSSI $rssi]")
    }



    private fun handleRangeChange(address: String, rssi: Int, name: String) {
        val wasInRange = deviceStates[address] ?: false
        val isInRange = rssi > rssiThreshold

        if (isInRange && !wasInRange) {
            deviceStates[address] = true
            sendRangeEvent(address, name, "IN", rssi)
        } else if (!isInRange && wasInRange) {
            deviceStates[address] = false
            sendRangeEvent(address, name, "OUT", rssi)
        }
    }




    private fun showNotification(title: String, message: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_stat_bluetooth)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify((System.currentTimeMillis() % 10000).toInt(), notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopBleScan()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
