package com.example.data.model

enum class ChannelCategory(val displayName: String, val arabicName: String) {
    QURAN_ISLAMIC("Quran & Islamic", "القرآن والإسلامية"),
    MOVIES("Movies", "أفلام"),
    SERIES("Series", "مسلسلات"),
    SPORTS("Sports", "رياضة"),
    NEWS("News", "أخبار"),
    KIDS("Kids", "أطفال"),
    ENTERTAINMENT("Entertainment", "ترفيه"),
    MUSIC("Music", "موسيقى"),
    DOCUMENTARY("Documentary", "وثائقيات"),
    RADIO("Radio", "إذاعة")
}

enum class Polarization(val code: String, val label: String) {
    HORIZONTAL("H", "Horizontal (H)"),
    VERTICAL("V", "Vertical (V)")
}

enum class TransmissionStandard(val label: String) {
    DVB_S("DVB-S"),
    DVB_S2("DVB-S2")
}

enum class VideoQuality(val label: String) {
    HD("HD"),
    SD("SD"),
    UHD_4K("4K")
}

enum class ReceiverProtocolType(val displayName: String, val canReadChannels: Boolean, val canTriggerScan: Boolean) {
    ENIGMA2_OPENWEBIF("Enigma2 / OpenWebif (Network API)", canReadChannels = true, canTriggerScan = true),
    SAT_IP_HTTP("Sat>IP / HTTP Receiver API", canReadChannels = true, canTriggerScan = true),
    IR_ONLY_RECEIVER("Infrared-Only Satellite Receiver", canReadChannels = false, canTriggerScan = false)
}

enum class ScanMode(val title: String, val subtitle: String) {
    AUTO_TRANSPONDER("Auto Transponder Scan", "Scans known transponders for the selected satellite"),
    BLIND_SCAN("Blind Scan", "Full frequency sweep when supported by receiver tuner"),
    NETWORK_SCAN("Network Scan (NIT)", "Uses Network Information Table across linked transponders"),
    MANUAL_FREQUENCY("Manual Frequency Scan", "Scan a single user-entered transponder")
}

data class SatelliteInfo(
    val id: String,
    val name: String,
    val orbitalPosition: String,
    val region: String,
    val packSizeBytes: Int
)

data class TransponderScanRequest(
    val satelliteName: String,
    val orbitalPosition: String,
    val frequencyMhz: Int,
    val polarization: Polarization,
    val symbolRate: Int,
    val fec: String,
    val standard: TransmissionStandard,
    val scanMode: ScanMode
)

data class ReceiverSignalStatus(
    val isAvailable: Boolean,
    val snrPercent: Int,
    val agcPercent: Int,
    val ber: Int,
    val locked: Boolean,
    val sourceLabel: String
)

data class FrequencyChangeItem(
    val id: String,
    val channelEnglishName: String,
    val channelArabicName: String,
    val satelliteName: String,
    val diffType: DiffType,
    val oldFrequency: String?,
    val newFrequency: String,
    val sourceUrl: String,
    val verifiedDate: String,
    val conflictNote: String? = null,
    val selectedForApply: Boolean = diffType != DiffType.CONFLICT
)

enum class DiffType(val label: String) {
    CHANGED("Frequency Changed"),
    NEW_CHANNEL("New Channel"),
    REMOVED("Discontinued"),
    CONFLICT("Conflicting Sources")
}

data class UpdateReport(
    val checkedAt: String,
    val sourcesQueried: List<String>,
    val networkReachable: Boolean,
    val items: List<FrequencyChangeItem>,
    val receiverSyncStatus: String
)

data class ReceiverScanOutcome(
    val commandSentToReceiver: Boolean,
    val discoveredChannelsCount: Int,
    val savedToReceiverConfirmed: Boolean,
    val statusMessage: String,
    val discoveredServiceNames: List<String> = emptyList()
)
