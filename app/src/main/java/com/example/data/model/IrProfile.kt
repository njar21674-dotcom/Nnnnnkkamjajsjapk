package com.example.data.model

enum class IrProtocol(val carrierHz: Int, val displayName: String) {
    NEC(38000, "NEC 38kHz"),
    NECX2(38000, "Samsung NECx2 38kHz"),
    SONY_SIRC12(40000, "Sony SIRC 12-bit 40kHz"),
    SONY_SIRC15(40000, "Sony SIRC 15-bit 40kHz"),
    RC5(36000, "Philips RC5 36kHz"),
    RC6(36000, "Philips RC6 36kHz"),
    PANASONIC_KASEIKYO(36700, "Panasonic Kaseikyo 36.7kHz"),
    RAW(38000, "Raw Timing Pattern")
}

data class IrCommandSpec(
    val command: RemoteCommand,
    val protocol: IrProtocol,
    val address: Int,
    val code: Int,
    val rawPattern: IntArray? = null
)

data class IrProfilePack(
    val packId: String,
    val brandId: String,
    val brandName: String,
    val modelRange: String,
    val protocol: IrProtocol,
    val defaultAddress: Int,
    val compressedSizeBytes: Int,
    val commands: Map<RemoteCommand, IrCommandSpec>,
    val isBundled: Boolean = false
)
