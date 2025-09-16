import 'package:flutter/material.dart';
import 'package:get/get.dart';
import '../../controllers/ble_controller.dart';
import '../../data/ble_service.dart';
import '../../data/permission_service.dart';

class HomeScreen extends StatelessWidget {
  final c = Get.find<BleController>();

  HomeScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.grey[100],
      appBar: AppBar(
        title: const Text("🔵 BLE Scanner"),
        centerTitle: true,
        elevation: 4,
        backgroundColor: Colors.blueAccent,
      ),
      body: Padding(
        padding: const EdgeInsets.all(16.0),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceEvenly,
              children: [
                Expanded(
                  child: ElevatedButton.icon(
                    onPressed: () async {
                      final granted = await PermissionService().requestPermissions(context);
                      if (granted) {
                        final result = await BleService.startForegroundService();
                        ScaffoldMessenger.of(context).showSnackBar(
                          SnackBar(content: Text("Service Result: $result")),
                        );
                      }
                    },
                    icon: const Icon(Icons.play_arrow),
                    label: const Text("Start"),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: Colors.green,
                      padding: const EdgeInsets.symmetric(vertical: 14),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(12),
                      ),
                      textStyle: const TextStyle(fontSize: 16),
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: ElevatedButton.icon(
                    onPressed: () async {
                      final result = await BleService.stopForegroundService();

                      c.inRangeDevices.clear();
                      c.nearestDevice.value = null;

                      ScaffoldMessenger.of(context).showSnackBar(
                        SnackBar(content: Text("Service Result: $result")),
                      );
                    },

                    icon: const Icon(Icons.stop),
                    label: const Text("Stop"),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: Colors.redAccent,
                      padding: const EdgeInsets.symmetric(vertical: 14),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(12),
                      ),
                      textStyle: const TextStyle(fontSize: 16),
                    ),
                  ),
                ),
              ],
            ),

            const SizedBox(height: 24),
            const Text(
              "📡 Nearby Devices",
              style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold),
            ),
            const SizedBox(height: 12),

            // Devices List
            Expanded(
              child: Obx(() {
                final list = c.inRangeDevices.values.toList();
                list.sort((a, b) => b.rssi.compareTo(a.rssi));

                if (list.isNotEmpty) {
                  return ListView.separated(
                    itemCount: list.length,
                    separatorBuilder: (_, __) => const SizedBox(height: 8),
                    itemBuilder: (_, i) {
                      final d = list[i];
                      return Card(
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(12),
                        ),
                        elevation: 2,
                        child: ListTile(
                          leading: CircleAvatar(
                            backgroundColor: Colors.blue[100],
                            child: const Icon(Icons.bluetooth, color: Colors.blue),
                          ),
                          title: Text(
                            d.name.isNotEmpty ? d.name : "Unknown Device",
                            style: const TextStyle(fontWeight: FontWeight.w600),
                          ),
                          subtitle: Text(
                            "ID: ${d.id}\nRSSI: ${d.rssi} dBm\nStatus: ${d.status}",
                          ),
                          isThreeLine: true,
                          tileColor: d.status == "IN"
                              ? Colors.green[50]
                              : Colors.red[50],
                          trailing: Icon(
                            d.status == "IN" ? Icons.check_circle : Icons.cancel,
                            color: d.status == "IN" ? Colors.green : Colors.red,
                          ),
                        ),
                      );
                    },
                  );
                } else {
                  final nearest = c.nearestDevice.value;
                  return Center(
                    child: Card(
                      elevation: 2,
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Padding(
                        padding: const EdgeInsets.all(20),
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            const Icon(Icons.bluetooth_searching,
                                size: 40, color: Colors.blue),
                            const SizedBox(height: 10),
                            Text(
                              nearest?.name ?? "No devices nearby",
                              style: const TextStyle(
                                  fontSize: 16, fontWeight: FontWeight.w500),
                            ),
                            if (nearest != null)
                              Text("RSSI: ${nearest.rssi} dBm"),
                          ],
                        ),
                      ),
                    ),
                  );
                }
              }),
            ),
          ],
        ),
      ),
    );
  }
}
