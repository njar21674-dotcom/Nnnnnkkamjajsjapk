package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_devices")
data class SavedDeviceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val brandId: String,
    val brandName: String,
    val modelName: String,
    val ipAddress: String?,
    val macAddress: String?,
    val port: Int,
    val protocolName: String,
    val clientKey: String?,
    val authToken: String?,
    val irPackId: String?,
    val isLastConnected: Boolean = false,
    val autoReconnect: Boolean = true,
    val lastConnectedAt: Long = System.currentTimeMillis(),
    val supportsTouchpad: Boolean = false,
    val supportsVoice: Boolean = false,
    val notes: String = ""
)

@Entity(tableName = "downloaded_ir_packs")
data class DownloadedIrPackEntity(
    @PrimaryKey val packId: String,
    val brandId: String,
    val brandName: String,
    val modelRange: String,
    val protocolName: String,
    val compressedBytes: Long,
    val extractedBytes: Long,
    val commandCount: Int,
    val payloadJson: String,
    val downloadedAt: Long,
    val isBundled: Boolean = false
)

@Entity(tableName = "satellite_channels")
data class SatelliteChannelEntity(
    @PrimaryKey val id: String,
    val arabicName: String,
    val englishName: String,
    val customLabel: String? = null,
    val channelNumber: Int,
    val logoCode: String,
    val categoryName: String,
    val satelliteName: String,
    val satelliteOrbital: String,
    val frequencyMhz: Int,
    val polarization: String,
    val symbolRate: Int,
    val fec: String,
    val standard: String,
    val modulation: String,
    val quality: String,
    val isEncrypted: Boolean,
    val serviceId: Int?,
    val lastVerifiedDate: String,
    val sourceUrl: String,
    val frequencyHistoryJson: String,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val customGroup: String = "Default",
    val sortOrder: Int = 0,
    val hasConflict: Boolean = false,
    val conflictDetails: String? = null,
    val savedOnReceiver: Boolean = false
)

@Entity(tableName = "satellite_packs")
data class SatellitePackEntity(
    @PrimaryKey val packId: String,
    val satelliteName: String,
    val orbitalPosition: String,
    val channelCount: Int,
    val compressedBytes: Long,
    val downloadedAt: Long,
    val sourceUrl: String
)

@Entity(tableName = "channel_update_history")
data class ChannelUpdateHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val sourceUrl: String,
    val changedCount: Int,
    val addedCount: Int,
    val removedCount: Int,
    val conflictCount: Int,
    val appliedCount: Int,
    val receiverSynced: Boolean,
    val summaryText: String
)
