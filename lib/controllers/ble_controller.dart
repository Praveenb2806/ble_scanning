import 'package:flutter/services.dart';
import 'package:get/get.dart';

import '../model/ble_device_model.dart';



class BleController extends GetxController {
  static const _channel = MethodChannel("ble_channel");

  var devices = <String, BleDevice>{}.obs;

  var inRangeDevices = <String, BleDevice>{}.obs;

  var nearestDevice = Rxn<BleDevice>();

  var isServiceRunning = false.obs;

  @override
  void onInit() {
    super.onInit();

    // Listen for native events
    _channel.setMethodCallHandler((call) async {
      final data = Map<String, dynamic>.from(call.arguments);

      switch (call.method) {
        case "onDeviceFound":
          _handleDeviceFound(data);
          break;
        case "onRangeEvent":
          _handleRangeEvent(data);
          break;
      }
    });
  }

  void _handleDeviceFound(Map<String, dynamic> data) {
    final device = BleDevice(
      id: data["id"] ?? "",
      name: data["name"] ?? "Unknown",
      rssi: data["rssi"] ?? -999,
      status: data["status"]??""
    );

    devices[device.id] = device;

    _updateNearest(device);
  }

  void _handleRangeEvent(Map<String, dynamic> data) {
    final device = BleDevice(
      id: data["address"] ?? "",
      name: data["name"] ?? "Unknown",
      rssi: data["rssi"] ?? -999,
      status: data["status"],
    );

    if (device.status == "IN") {
      inRangeDevices[device.id] = device;
    } else {
      inRangeDevices.remove(device.id);
    }

    _updateNearest(device);

    print(
      " ${device.name} (${device.id}) → ${device.status} (RSSI ${device.rssi})",
    );
  }

  void _updateNearest(BleDevice device) {
    if (nearestDevice.value == null ||
        device.rssi > (nearestDevice.value?.rssi ?? -999)) {
      nearestDevice.value = device;
    }
  }

  /// Start BLE Foreground Service
  Future<void> startNativeService() async {
    try {
      final result = await _channel.invokeMethod("startBleService");
      print("Service start result: $result");
      isServiceRunning.value = true;
    } on PlatformException catch (e) {
      print("Failed to start service: ${e.message}");
      isServiceRunning.value = false;
      rethrow;
    }
  }

  /// Stop BLE Foreground Service
  Future<void> stopNativeService() async {
    try {
      final result = await _channel.invokeMethod("stopBleService");
      print("Service stop result: $result");
      isServiceRunning.value = false;
    } on PlatformException catch (e) {
      print("Failed to stop service: ${e.message}");
      rethrow;
    }
  }
}
