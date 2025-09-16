import 'package:permission_handler/permission_handler.dart';
import 'package:flutter/material.dart';

class PermissionService {
  Future<bool> requestPermissions(BuildContext context) async {
    // Bluetooth Scan
    if (!await Permission.bluetoothScan.request().isGranted) {
      _showSnackBar(context, "Bluetooth Scan permission is required!");
      return false;
    }

    // Bluetooth Connect
    if (!await Permission.bluetoothConnect.request().isGranted) {
      _showSnackBar(context, "Bluetooth Connect permission is required!");
      return false;
    }

    // Location
    if (!await Permission.locationWhenInUse.request().isGranted) {
      _showSnackBar(context, "Location permission is required!");
      return false;
    }

    // Notification (for foreground service)
    if (!await Permission.notification.request().isGranted) {
      _showSnackBar(context, "Notification permission is required!");
      return false;
    }

    return true;
  }

  void _showSnackBar(BuildContext context, String message) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(message)),
    );
  }
}
