package com.example.data.model

enum class ConnectionProtocol(
    val displayName: String,
    val shortBadge: String,
    val requiresNetwork: Boolean,
    val requiresIrHardware: Boolean
) {
    IR_BLASTER("Infrared (IR Blaster)", "IR", requiresNetwork = false, requiresIrHardware = true),
    LG_WEBOS_2_LEGACY("LG webOS 2.0 (SSAP Port 3000)", "webOS 2.0", requiresNetwork = true, requiresIrHardware = false),
    LG_NETCAST_LEGACY("LG NetCast Legacy (Port 8080)", "NetCast", requiresNetwork = true, requiresIrHardware = false),
    LG_WEBOS_MODERN("LG webOS 3.5+ (WSS Port 3001)", "webOS+", requiresNetwork = true, requiresIrHardware = false),
    SAMSUNG_TIZEN("Samsung Smart TV (Tizen WS)", "Tizen", requiresNetwork = true, requiresIrHardware = false),
    ROKU_ECP("Roku TV (ECP HTTP 8060)", "Roku ECP", requiresNetwork = true, requiresIrHardware = false),
    SONY_BRAVIA_IRCC("Sony Bravia (IP / IRCC)", "Bravia IP", requiresNetwork = true, requiresIrHardware = false),
    ANDROID_TV_REMOTE("Android TV / Google TV", "ATV v2", requiresNetwork = true, requiresIrHardware = false),
    ENIGMA2_SATELLITE("Satellite Receiver (OpenWebif / Enigma2)", "Sat LAN", requiresNetwork = true, requiresIrHardware = false),
    BLUETOOTH_HID("Bluetooth HID Media", "BT HID", requiresNetwork = false, requiresIrHardware = false),
    MANUAL_UNVERIFIED("Unverified Network Device", "Unverified", requiresNetwork = true, requiresIrHardware = false)
}

sealed class ConnectionStatus {
    data object Disconnected : ConnectionStatus()
    data class Connecting(val detail: String) : ConnectionStatus()
    data class AwaitingTvApproval(val instruction: String) : ConnectionStatus()
    data class ConnectedVerified(val deviceSummary: String, val protocol: ConnectionProtocol) : ConnectionStatus()
    data class Error(val reason: String, val recoverable: Boolean = true) : ConnectionStatus()
}

data class DiscoveredDevice(
    val id: String,
    val friendlyName: String,
    val brand: String,
    val model: String?,
    val ipAddress: String?,
    val macAddress: String?,
    val port: Int,
    val discoverySource: String,
    val supportedProtocols: List<ConnectionProtocol>,
    val isLegacyWebOs2Candidate: Boolean = false,
    val rawServerHeader: String? = null
)

sealed class TransmissionResult {
    data class Success(val protocol: ConnectionProtocol, val detail: String) : TransmissionResult()
    data object NoIrHardware : TransmissionResult()
    data object NetworkUnavailable : TransmissionResult()
    data class NotConnected(val detail: String) : TransmissionResult()
    data class UnsupportedCommand(val reason: String) : TransmissionResult()
    data class Failed(val error: String) : TransmissionResult()
}

data class HardwareCapabilities(
    val hasIrBlaster: Boolean,
    val irCarrierRanges: List<IntRange>,
    val isWifiConnected: Boolean,
    val isInternetAvailable: Boolean,
    val localIpAddress: String?,
    val bluetoothSupported: Boolean,
    val bluetoothEnabled: Boolean,
    val deviceModelLabel: String
)
