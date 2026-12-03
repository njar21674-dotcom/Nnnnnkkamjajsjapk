package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.BrandCatalog
import com.example.data.local.AccentPreset
import com.example.data.local.ChannelUpdateHistoryEntity
import com.example.data.local.DownloadedIrPackEntity
import com.example.data.local.SatelliteChannelEntity
import com.example.data.local.SatellitePackEntity
import com.example.data.local.SavedDeviceEntity
import com.example.data.local.StorageStats
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.model.ChannelCategory
import com.example.data.model.ConnectionProtocol
import com.example.data.model.ConnectionStatus
import com.example.data.model.DiscoveredDevice
import com.example.data.model.FrequencyChangeItem
import com.example.data.model.HardwareCapabilities
import com.example.data.model.IrProfilePack
import com.example.data.model.ReceiverScanOutcome
import com.example.data.model.ReceiverSignalStatus
import com.example.data.model.RemoteCommand
import com.example.data.model.RemoteLayoutMode
import com.example.data.model.TransmissionResult
import com.example.data.model.TransponderScanRequest
import com.example.data.model.TvBrand
import com.example.data.model.TvModelProfile
import com.example.data.model.UpdateReport
import com.example.di.AppContainer
import com.example.hardware.SoundEffectType
import com.example.network.DiscoveryProgress
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class ChannelSortMode(val label: String) {
    NUMBER("Number"),
    NAME("Name"),
    CATEGORY("Category")
}

class SmartRemoteViewModel(private val container: AppContainer) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = container.preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val hardwareCaps: StateFlow<HardwareCapabilities> = container.hardwareDetector.observeCapabilities()
        .stateIn(viewModelScope, SharingStarted.Eagerly, container.hardwareDetector.snapshot())

    val savedDevices: StateFlow<List<SavedDeviceEntity>> = container.database.savedDeviceDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloadedIrPacks: StateFlow<List<DownloadedIrPackEntity>> = container.offlinePackRepository.downloadedIrPacks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloadedSatPacks: StateFlow<List<SatellitePackEntity>> = container.offlinePackRepository.downloadedSatPacks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeDevice: StateFlow<SavedDeviceEntity?> = container.tvConnectionManager.activeDevice
    val connectionStatus: StateFlow<ConnectionStatus> = container.tvConnectionManager.connectionStatus
    val lastTransmissionFeedback: StateFlow<String> = container.tvConnectionManager.lastTransmissionFeedback

    val allChannels: StateFlow<List<SatelliteChannelEntity>> = container.satelliteEngine.allChannels
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoriteChannels: StateFlow<List<SatelliteChannelEntity>> = container.satelliteEngine.favoriteChannels
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val updateHistory: StateFlow<List<ChannelUpdateHistoryEntity>> = container.satelliteEngine.updateHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _discoveryState = MutableStateFlow(DiscoveryProgress("Ready to scan local Wi-Fi", 0f, emptyList(), false))
    val discoveryState: StateFlow<DiscoveryProgress> = _discoveryState.asStateFlow()

    private val _storageStats = MutableStateFlow(container.offlinePackRepository.getStorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _irPulseTick = MutableStateFlow(0L)
    val irPulseTick: StateFlow<Long> = _irPulseTick.asStateFlow()

    private val _testResultMessage = MutableStateFlow<String?>(null)
    val testResultMessage: StateFlow<String?> = _testResultMessage.asStateFlow()

    // Satellite UI state
    private val _updateReport = MutableStateFlow<UpdateReport?>(null)
    val updateReport: StateFlow<UpdateReport?> = _updateReport.asStateFlow()

    private val _isUpdatingChannels = MutableStateFlow(false)
    val isUpdatingChannels: StateFlow<Boolean> = _isUpdatingChannels.asStateFlow()

    private val _updateApplyResult = MutableStateFlow<String?>(null)
    val updateApplyResult: StateFlow<String?> = _updateApplyResult.asStateFlow()

    private val _receiverSignal = MutableStateFlow(
        ReceiverSignalStatus(false, 0, 0, 0, false, "Tap Refresh to query connected receiver")
    )
    val receiverSignal: StateFlow<ReceiverSignalStatus> = _receiverSignal.asStateFlow()

    private val _scanOutcome = MutableStateFlow<ReceiverScanOutcome?>(null)
    val scanOutcome: StateFlow<ReceiverScanOutcome?> = _scanOutcome.asStateFlow()

    private val _isScanningTransponder = MutableStateFlow(false)
    val isScanningTransponder: StateFlow<Boolean> = _isScanningTransponder.asStateFlow()

    val isEffectiveOfflineMode: StateFlow<Boolean> = combine(preferences, hardwareCaps) { prefs, caps ->
        prefs.offlineModeForced || !caps.isInternetAvailable
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private var discoveryJob: Job? = null

    init {
        viewModelScope.launch {
            container.offlinePackRepository.ensureBundledStarterInstalled()
            refreshStorageStats()
            val last = container.database.savedDeviceDao().getLastConnected()
            if (last != null && preferences.value.autoReconnect) {
                container.tvConnectionManager.selectAndConnectDevice(last, isEffectiveOfflineMode.value)
            }
        }
    }

    fun playUiSound(type: SoundEffectType) {
        val prefs = preferences.value
        container.soundAndHaptics.playEffect(type, prefs.soundEnabled, prefs.soundVolume, prefs.vibrationEnabled)
    }

    fun startDiscovery() {
        discoveryJob?.cancel()
        val caps = hardwareCaps.value
        if (!caps.isWifiConnected) {
            _discoveryState.value = DiscoveryProgress(
                "Wi-Fi is disconnected. Connect to your router or switch to Offline IR Mode.",
                0f,
                emptyList(),
                false
            )
            playUiSound(SoundEffectType.ERROR)
            return
        }
        playUiSound(SoundEffectType.NAV_CLICK)
        discoveryJob = viewModelScope.launch {
            container.discoveryEngine.discoverLocalDevices(caps.localIpAddress).collect { progress ->
                _discoveryState.value = progress
                if (!progress.isScanning && progress.devices.isNotEmpty()) {
                    playUiSound(SoundEffectType.CONFIRM)
                }
            }
        }
    }

    fun probeManualIp(ip: String, onResult: (DiscoveredDevice?) -> Unit) {
        viewModelScope.launch {
            val found = container.discoveryEngine.inspectSingleIp(ip.trim())
            if (found != null) {
                val merged = (_discoveryState.value.devices.filterNot { it.ipAddress == found.ipAddress } + found)
                _discoveryState.value = _discoveryState.value.copy(devices = merged)
                playUiSound(SoundEffectType.CONFIRM)
            } else {
                playUiSound(SoundEffectType.ERROR)
            }
            onResult(found)
        }
    }

    fun saveAndPairDiscoveredDevice(
        device: DiscoveredDevice,
        protocol: ConnectionProtocol,
        customName: String = device.friendlyName,
        pskOrToken: String? = null,
        macAddress: String? = device.macAddress,
        onDone: (SavedDeviceEntity, Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            val brandMatch = BrandCatalog.brands.find {
                it.name.contains(device.brand, ignoreCase = true) || it.id.equals(device.brand, ignoreCase = true)
            }
            val entity = SavedDeviceEntity(
                id = "dev_${device.ipAddress ?: UUID.randomUUID().toString().take(8)}_${protocol.name}",
                name = customName,
                brandId = brandMatch?.id ?: device.brand.lowercase(),
                brandName = brandMatch?.name ?: device.brand,
                modelName = device.model ?: if (protocol == ConnectionProtocol.LG_WEBOS_2_LEGACY) "LG webOS 2.0 (LF631V Compatible)" else "Network Smart Device",
                ipAddress = device.ipAddress,
                macAddress = macAddress,
                port = when (protocol) {
                    ConnectionProtocol.LG_WEBOS_2_LEGACY -> 3000
                    ConnectionProtocol.LG_WEBOS_MODERN -> 3001
                    ConnectionProtocol.LG_NETCAST_LEGACY -> 8080
                    ConnectionProtocol.SAMSUNG_TIZEN -> 8001
                    ConnectionProtocol.ROKU_ECP -> 8060
                    ConnectionProtocol.ENIGMA2_SATELLITE -> 80
                    else -> device.port
                },
                protocolName = protocol.name,
                clientKey = null,
                authToken = pskOrToken,
                irPackId = brandMatch?.irPackId,
                supportsTouchpad = protocol == ConnectionProtocol.LG_WEBOS_2_LEGACY || protocol == ConnectionProtocol.LG_WEBOS_MODERN,
                supportsVoice = protocol == ConnectionProtocol.LG_WEBOS_2_LEGACY || protocol == ConnectionProtocol.ROKU_ECP
            )
            container.database.savedDeviceDao().upsert(entity)
            val result = container.tvConnectionManager.selectAndConnectDevice(entity, isEffectiveOfflineMode.value)
            if (result.isSuccess) playUiSound(SoundEffectType.CONNECT) else playUiSound(SoundEffectType.ERROR)
            onDone(entity, result)
        }
    }

    fun saveManualProfile(
        brand: TvBrand,
        model: TvModelProfile,
        protocol: ConnectionProtocol,
        ipAddress: String?,
        macAddress: String?,
        pskOrToken: String?,
        onDone: (SavedDeviceEntity, Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            if (!model.irPackId.isNullOrBlank()) {
                BrandCatalog.findPackById(model.irPackId)?.let {
                    container.offlinePackRepository.installIrPackCompressed(it, isBundled = it.isBundled)
                    refreshStorageStats()
                }
            }
            val entity = SavedDeviceEntity(
                id = "dev_${brand.id}_${model.id}_${ipAddress ?: "ir"}",
                name = model.modelName,
                brandId = brand.id,
                brandName = brand.name,
                modelName = model.modelName,
                ipAddress = ipAddress?.takeIf { it.isNotBlank() },
                macAddress = macAddress?.takeIf { it.isNotBlank() },
                port = when (protocol) {
                    ConnectionProtocol.LG_WEBOS_2_LEGACY -> 3000
                    ConnectionProtocol.LG_WEBOS_MODERN -> 3001
                    ConnectionProtocol.SAMSUNG_TIZEN -> 8001
                    ConnectionProtocol.ROKU_ECP -> 8060
                    ConnectionProtocol.ENIGMA2_SATELLITE -> 80
                    else -> 0
                },
                protocolName = protocol.name,
                clientKey = null,
                authToken = pskOrToken?.takeIf { it.isNotBlank() },
                irPackId = model.irPackId,
                supportsTouchpad = model.supportsTouchpad,
                supportsVoice = model.supportsVoiceInput,
                notes = model.compatibilityNote
            )
            container.database.savedDeviceDao().upsert(entity)
            val result = container.tvConnectionManager.selectAndConnectDevice(entity, isEffectiveOfflineMode.value)
            if (result.isSuccess) playUiSound(SoundEffectType.CONNECT) else playUiSound(SoundEffectType.ERROR)
            onDone(entity, result)
        }
    }

    fun connectSavedDevice(device: SavedDeviceEntity) {
        viewModelScope.launch {
            val res = container.tvConnectionManager.selectAndConnectDevice(device, isEffectiveOfflineMode.value)
            if (res.isSuccess) playUiSound(SoundEffectType.CONNECT) else playUiSound(SoundEffectType.ERROR)
        }
    }

    fun disconnectCurrent() {
        container.tvConnectionManager.disconnectAll()
        playUiSound(SoundEffectType.DISCONNECT)
    }

    fun sendRemoteCommand(command: RemoteCommand) {
        val effect = when (command) {
            RemoteCommand.POWER, RemoteCommand.POWER_ON, RemoteCommand.POWER_OFF -> SoundEffectType.POWER
            RemoteCommand.UP, RemoteCommand.DOWN, RemoteCommand.LEFT, RemoteCommand.RIGHT -> SoundEffectType.NAV_CLICK
            RemoteCommand.OK -> SoundEffectType.CONFIRM
            else -> SoundEffectType.MECHANICAL_CLICK
        }
        viewModelScope.launch {
            val res = container.tvConnectionManager.sendCommand(command, isEffectiveOfflineMode.value)
            _irPulseTick.value = System.currentTimeMillis()
            if (res is TransmissionResult.Success) {
                playUiSound(effect)
            } else {
                playUiSound(SoundEffectType.ERROR)
            }
        }
    }

    fun testIrCommand(packId: String, command: RemoteCommand, onResult: (TransmissionResult) -> Unit) {
        viewModelScope.launch {
            val spec = container.offlinePackRepository.getIrCommandSpec(packId, command)
            val result = if (spec != null) {
                container.irTransmitter.transmit(spec)
            } else {
                TransmissionResult.UnsupportedCommand("Command not in profile")
            }
            _irPulseTick.value = System.currentTimeMillis()
            playUiSound(if (result is TransmissionResult.Success) SoundEffectType.CONFIRM else SoundEffectType.ERROR)
            onResult(result)
        }
    }

    fun sendTouchpadMove(dx: Float, dy: Float) {
        viewModelScope.launch {
            container.tvConnectionManager.sendTouchpadMove(dx, dy)
        }
    }

    fun sendTouchpadClick() {
        viewModelScope.launch {
            val res = container.tvConnectionManager.sendTouchpadClick()
            playUiSound(if (res is TransmissionResult.Success) SoundEffectType.CONFIRM else SoundEffectType.ERROR)
        }
    }

    fun sendVoiceText(text: String) {
        viewModelScope.launch {
            val res = container.tvConnectionManager.sendVoiceText(text)
            playUiSound(if (res is TransmissionResult.Success) SoundEffectType.CONFIRM else SoundEffectType.ERROR)
        }
    }

    fun sendWakeOnLan(mac: String) {
        viewModelScope.launch {
            val res = container.tvConnectionManager.lgWebOs2.sendWakeOnLan(mac)
            _testResultMessage.value = when (res) {
                is TransmissionResult.Success -> res.detail
                is TransmissionResult.Failed -> res.error
                else -> "Wake-on-LAN status unknown"
            }
            playUiSound(if (res is TransmissionResult.Success) SoundEffectType.CONFIRM else SoundEffectType.ERROR)
        }
    }

    fun runConnectionTest() {
        viewModelScope.launch {
            val res = container.tvConnectionManager.testActiveConnection()
            _testResultMessage.value = res.getOrElse { it.message ?: "Connection test failed" }
            playUiSound(if (res.isSuccess) SoundEffectType.CONFIRM else SoundEffectType.ERROR)
        }
    }

    fun clearTestMessage() {
        _testResultMessage.value = null
    }

    fun renameSavedDevice(id: String, newName: String) {
        viewModelScope.launch {
            container.database.savedDeviceDao().renameDevice(id, newName.trim())
            playUiSound(SoundEffectType.CONFIRM)
        }
    }

    fun deleteSavedDevice(id: String) {
        viewModelScope.launch {
            if (activeDevice.value?.id == id) disconnectCurrent()
            container.database.savedDeviceDao().deleteById(id)
            playUiSound(SoundEffectType.DISCONNECT)
        }
    }

    fun downloadIrPack(pack: IrProfilePack) {
        viewModelScope.launch {
            val prefs = preferences.value
            val caps = hardwareCaps.value
            if (prefs.wifiOnlyDownloads && !caps.isWifiConnected && !pack.isBundled) {
                _testResultMessage.value = "Wi-Fi Only Downloads is enabled in Data Saver settings."
                playUiSound(SoundEffectType.ERROR)
                return@launch
            }
            container.offlinePackRepository.installIrPackCompressed(pack, isBundled = false)
            refreshStorageStats()
            playUiSound(SoundEffectType.CONFIRM)
        }
    }

    fun deleteIrPack(packId: String) {
        viewModelScope.launch {
            container.offlinePackRepository.deleteIrPack(packId)
            refreshStorageStats()
            playUiSound(SoundEffectType.SOFT_CLICK)
        }
    }

    fun downloadSatellitePack(satelliteId: String) {
        viewModelScope.launch {
            container.offlinePackRepository.installSatellitePack(satelliteId)
            refreshStorageStats()
            playUiSound(SoundEffectType.CONFIRM)
        }
    }

    fun deleteSatellitePack(packId: String) {
        viewModelScope.launch {
            container.offlinePackRepository.deleteSatellitePack(packId)
            refreshStorageStats()
            playUiSound(SoundEffectType.SOFT_CLICK)
        }
    }

    fun refreshStorageStats() {
        _storageStats.value = container.offlinePackRepository.getStorageStats()
    }

    // Satellite Channel Manager Actions
    fun runUpdateAllChannels(onReady: () -> Unit) {
        viewModelScope.launch {
            _isUpdatingChannels.value = true
            _updateApplyResult.value = null
            playUiSound(SoundEffectType.NAV_CLICK)
            val report = container.satelliteEngine.checkAndBuildUpdateReport(
                internetAvailable = hardwareCaps.value.isInternetAvailable && !preferences.value.offlineModeForced,
                activeReceiver = activeDevice.value
            )
            _updateReport.value = report
            _isUpdatingChannels.value = false
            playUiSound(SoundEffectType.CONFIRM)
            onReady()
        }
    }

    fun toggleUpdateItemSelection(itemId: String) {
        val current = _updateReport.value ?: return
        val updated = current.items.map { item ->
            if (item.id == itemId) item.copy(selectedForApply = !item.selectedForApply) else item
        }
        _updateReport.value = current.copy(items = updated)
        playUiSound(SoundEffectType.SOFT_CLICK)
    }

    fun applySelectedChannelUpdates(items: List<FrequencyChangeItem>) {
        val report = _updateReport.value ?: return
        viewModelScope.launch {
            val summary = container.satelliteEngine.applySelectedUpdates(report, items, activeDevice.value)
            _updateApplyResult.value = summary
            playUiSound(SoundEffectType.CONFIRM)
        }
    }

    fun refreshReceiverSignal() {
        viewModelScope.launch {
            _receiverSignal.value = container.satelliteEngine.getLiveReceiverSignal(activeDevice.value)
        }
    }

    fun runTransponderScan(request: TransponderScanRequest) {
        viewModelScope.launch {
            _isScanningTransponder.value = true
            playUiSound(SoundEffectType.NAV_CLICK)
            val outcome = container.satelliteEngine.scanTransponderOnReceiver(activeDevice.value, request)
            _scanOutcome.value = outcome
            _isScanningTransponder.value = false
            playUiSound(if (outcome.savedToReceiverConfirmed) SoundEffectType.CONFIRM else SoundEffectType.ERROR)
        }
    }

    fun addManualChannel(
        englishName: String,
        arabicName: String,
        category: ChannelCategory,
        satelliteName: String,
        orbital: String,
        frequencyMhz: Int,
        polarization: String,
        symbolRate: Int,
        fec: String,
        standard: String,
        isHd: Boolean,
        isEncrypted: Boolean,
        serviceId: Int?
    ) {
        viewModelScope.launch {
            container.satelliteEngine.addManualChannel(
                englishName, arabicName, category, satelliteName, orbital,
                frequencyMhz, polarization, symbolRate, fec, standard, isHd, isEncrypted, serviceId
            )
            playUiSound(SoundEffectType.CONFIRM)
        }
    }

    fun toggleChannelFavorite(id: String, current: Boolean) {
        viewModelScope.launch {
            container.satelliteEngine.toggleFavorite(id, current)
            playUiSound(SoundEffectType.SOFT_CLICK)
        }
    }

    fun toggleChannelHidden(id: String, current: Boolean) {
        viewModelScope.launch {
            container.satelliteEngine.toggleHidden(id, current)
            playUiSound(SoundEffectType.SOFT_CLICK)
        }
    }

    fun renameChannelLabel(id: String, label: String?) {
        viewModelScope.launch {
            container.satelliteEngine.renameLabel(id, label?.takeIf { it.isNotBlank() })
            playUiSound(SoundEffectType.CONFIRM)
        }
    }

    fun assignChannelGroup(id: String, groupName: String) {
        viewModelScope.launch {
            container.satelliteEngine.assignGroup(id, groupName.ifBlank { "Default" })
            playUiSound(SoundEffectType.CONFIRM)
        }
    }

    fun moveChannel(first: SatelliteChannelEntity, second: SatelliteChannelEntity) {
        viewModelScope.launch {
            container.satelliteEngine.swapChannelOrder(first, second)
            playUiSound(SoundEffectType.SOFT_CLICK)
        }
    }

    fun deleteChannel(id: String) {
        viewModelScope.launch {
            container.satelliteEngine.deleteChannel(id)
            playUiSound(SoundEffectType.SOFT_CLICK)
        }
    }

    fun detectDuplicateChannelIds(channels: List<SatelliteChannelEntity>): Set<String> =
        container.satelliteEngine.detectDuplicates(channels)

    // Preferences setters
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { container.preferencesManager.setThemeMode(mode) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { container.preferencesManager.setAccentPreset(preset) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesManager.setSoundEnabled(enabled) }
    fun setSoundVolume(vol: Float) = viewModelScope.launch { container.preferencesManager.setSoundVolume(vol) }
    fun setVibrationEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesManager.setVibrationEnabled(enabled) }
    fun setAnimationsEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesManager.setAnimationsEnabled(enabled) }
    fun setButtonGlowEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesManager.setButtonGlowEnabled(enabled) }
    fun setOfflineModeForced(forced: Boolean) = viewModelScope.launch { container.preferencesManager.setOfflineModeForced(forced) }
    fun setDataSaverEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesManager.setDataSaverEnabled(enabled) }
    fun setWifiOnlyDownloads(wifiOnly: Boolean) = viewModelScope.launch { container.preferencesManager.setWifiOnlyDownloads(wifiOnly) }
    fun setAutoReconnect(enabled: Boolean) = viewModelScope.launch { container.preferencesManager.setAutoReconnect(enabled) }
    fun setBatteryOptimization(enabled: Boolean) = viewModelScope.launch { container.preferencesManager.setBatteryOptimizationMode(enabled) }
    fun setSelectedLayout(layout: RemoteLayoutMode) = viewModelScope.launch {
        container.preferencesManager.setSelectedLayout(layout)
        playUiSound(SoundEffectType.SOFT_CLICK)
    }
    fun markOnboardingSeen() = viewModelScope.launch { container.preferencesManager.setOnboardingSeen(true) }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SmartRemoteViewModel(container) as T
        }
    }
}
