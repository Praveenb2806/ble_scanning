class BleDevice {
  final String id;
  final String name;
  final int rssi;
  final String status;

  BleDevice({
    required this.id,
    required this.name,
    required this.rssi,
    required this.status,
  });

  factory BleDevice.fromMap(Map<String, dynamic> data) {
    return BleDevice(
      id: data["address"] ?? "",
      name: data["name"] ?? "Unknown",
      rssi: data["rssi"] ?? -999,
      status: data["status"] ?? "UNKNOWN",
    );
  }
}