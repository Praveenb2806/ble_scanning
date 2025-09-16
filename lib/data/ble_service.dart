import 'package:flutter/services.dart';
import '../model/ble_device_model.dart';


class BleService {
  static const MethodChannel _channel = MethodChannel("ble_channel");

  ///  Callback for range events
  static Function(BleDevice)? onRangeEvent;


  /// Start BLE Foreground Service
  static Future<String?> startForegroundService() async {
    try {
      final result = await _channel.invokeMethod("startBleService");
      return result; // SERVICE_STARTED or BLUETOOTH_ENABLED
    } on PlatformException catch (e) {
      return "Error: ${e.message}";
    }
  }

  /// Stop BLE Foreground Service
  static Future<String?> stopForegroundService() async {
    try {
      final result = await _channel.invokeMethod("stopBleService");
      return result;
    } on PlatformException catch (e) {
      return "Error: ${e.message}";
    }
  }
}
