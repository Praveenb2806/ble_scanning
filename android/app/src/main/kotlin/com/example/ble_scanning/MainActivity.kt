package com.example.ble_scanning

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private val CHANNEL = "ble_channel"
    private val REQUEST_ENABLE_BT = 1001
    private val REQUEST_BLUETOOTH_PERMISSIONS = 1002

    private var pendingResult: MethodChannel.Result? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).also { ch ->
            // ✅ Share MethodChannel with service
            BleForegroundService.channel = ch

            ch.setMethodCallHandler { call, result ->
                when (call.method) {
                    "startBleService" -> {
                        val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
                        if (bluetoothAdapter == null) {
                            result.error("NO_BLUETOOTH", "Device does not support Bluetooth", null)
                        } else if (!bluetoothAdapter.isEnabled) {
                            // ✅ Android 12+ needs BLUETOOTH_CONNECT runtime permission
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                if (ActivityCompat.checkSelfPermission(
                                        this,
                                        Manifest.permission.BLUETOOTH_CONNECT
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    pendingResult = result
                                    ActivityCompat.requestPermissions(
                                        this,
                                        arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                                        REQUEST_BLUETOOTH_PERMISSIONS
                                    )
                                    return@setMethodCallHandler
                                }
                            }
                            // ✅ Ask user to turn on Bluetooth
                            pendingResult = result
                            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                            startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT)
                        } else {
                            startBleService()
                            result.success("SERVICE_STARTED")
                        }
                    }

                    "stopBleService" -> {
                        val intent = Intent(this, BleForegroundService::class.java)
                        stopService(intent)
                        result.success("SERVICE_STOPPED")
                    }

                    else -> result.notImplemented()
                }
            }
        }
    }

    // ✅ Handle Bluetooth enable dialog result
    @Deprecated("Deprecated in AndroidX, but still required for Activity Result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_ENABLE_BT) {
            pendingResult?.let {
                if (resultCode == RESULT_OK) {
                    startBleService()
                    it.success("BLUETOOTH_ENABLED")
                } else {
                    it.error("BLUETOOTH_DENIED", "User denied Bluetooth enable request", null)
                }
                pendingResult = null
            }
        }
    }

    // ✅ Handle runtime permission result (Android 12+)
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_BLUETOOTH_PERMISSIONS) {
            if ((grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                // Permission granted → ask again to enable Bluetooth
                val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT)
            } else {
                pendingResult?.error("PERMISSION_DENIED", "Bluetooth permission denied", null)
                pendingResult = null
            }
        }
    }

    // ✅ Helper to start BLE service safely
    private fun startBleService() {
        val intent = Intent(this, BleForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)  // Required for API 26+
        } else {
            startService(intent)
        }
    }
}
