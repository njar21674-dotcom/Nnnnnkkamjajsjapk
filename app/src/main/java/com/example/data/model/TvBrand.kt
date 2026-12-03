package com.example.data.model

data class TvBrand(
    val id: String,
    val name: String,
    val category: BrandCategory,
    val supportsIr: Boolean,
    val supportsWifi: Boolean,
    val defaultWifiProtocol: ConnectionProtocol?,
    val irPackId: String?,
    val compatibilityNotes: String,
    val models: List<TvModelProfile>
)

enum class BrandCategory {
    SMART_TV, STREAMING_OS, SATELLITE_RECEIVER
}

data class TvModelProfile(
    val id: String,
    val brandId: String,
    val modelName: String,
    val seriesYear: String,
    val supportedProtocols: List<ConnectionProtocol>,
    val irPackId: String?,
    val isLegacyWebOs2: Boolean = false,
    val requiresLgConnectApps: Boolean = false,
    val supportsTouchpad: Boolean = false,
    val supportsVoiceInput: Boolean = false,
    val compatibilityNote: String
)
