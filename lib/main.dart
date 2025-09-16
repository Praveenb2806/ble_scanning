import 'package:flutter/material.dart';
import 'package:get/get.dart';
import 'controllers/ble_controller.dart';
import 'presentation/screens/home_screen.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();

  Get.put(BleController());

  runApp(GetMaterialApp(debugShowCheckedModeBanner: false, home: HomeScreen()));
}
