package com.example.network

import com.example.data.catalog.BrandCatalog
import com.example.data.local.OfflinePackRepository
import com.example.data.local.SavedDeviceDao
import com.example.data.local.SavedDeviceEntity
import com.example.data.model.ConnectionProtocol
import com.example.data.model.ConnectionStatus
import com.example.data.model.RemoteCommand
import com.example.data.model.TransmissionResult
import com.example.hardware.HardwareDetector
import com.example.hardware.IrTransmitterManager
import com.example.network.protocols.AndroidTvController
import com.example.network.protocols.Enigma2ReceiverController
import com.example.network.protocols.LgWebOs2Controller
import com.example.network.protocols.RokuEcpController
import com.example.network.protocols.SamsungTizenController
import com.example.network.protocols.SonyBraviaController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TvConnectionManager(
    private val hardwareDetector: HardwareDetector,
    private val irTransmitter: IrTransmitterManager,
    private val offlinePackRepo: OfflinePackRepository,
    private val savedDeviceDao: SavedDeviceDao
) {
    val lgWebOs2 = LgWebOs2Controller(useSecureModernPort3001 = false)
    val lgModernWebOs = LgWebOs2Controller(useSecureModernPort3001 = true)
    val samsungTizen = SamsungTizenController()
    val rokuEcp = RokuEcpController()
    val sonyBravia = SonyBraviaController()
    val androidTv = AndroidTvController()
    val enigma2 = Enigma2ReceiverController()

    private val _activeDevice = MutableStateFlow<SavedDeviceEntity?>(null)
    val activeDevice: StateFlow<SavedDeviceEntity?> = _activeDevice.asStateFlow()

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _lastTransmissionFeedback = MutableStateFlow<String>("Ready")
    val lastTransmissionFeedback: StateFlow<String> = _lastTransmissionFeedback.asStateFlow()

    suspend fun selectAndConnectDevice(
        device: SavedDeviceEntity,
        offlineForced: Boolean
    ): Result<String> {
        _activeDevice.value = device
        savedDeviceDao.clearLastConnected()
        savedDeviceDao.markAsLastConnected(device.id)

        val protocol = runCatching { ConnectionProtocol.valueOf(device.protocolName) }
            .getOrDefault(ConnectionProtocol.IR_BLASTER)

        if (protocol == ConnectionProtocol.IR_BLASTER || offlineForced) {
            return if (irTransmitter.hasIrEmitter()) {
                _connectionStatus.value = ConnectionStatus.ConnectedVerified(
                    "${device.name} (Offline IR Ready)",
                    ConnectionProtocol.IR_BLASTER
                )
                Result.success("IR Blaster ready for ${device.name}")
            } else {
                val msg = if (offlineForced && protocol.requiresNetwork) {
                    "Offline Mode is ON and this phone has no IR blaster. Disable Offline Mode to control ${device.name} over Wi-Fi."
                } else {
                    "This phone has no built-in IR blaster. Select a Wi-Fi protocol for ${device.name}."
                }
                _connectionStatus.value = ConnectionStatus.Error(msg)
                Result.failure(IllegalStateException(msg))
            }
        }

        val caps = hardwareDetector.snapshot()
        if (!caps.isWifiConnected) {
            val msg = "Wi-Fi is not connected. Connect to the same local network as ${device.name}."
            _connectionStatus.value = ConnectionStatus.Error(msg)
            return Result.failure(IllegalStateException(msg))
        }

        val ip = device.ipAddress
        if (ip.isNullOrBlank()) {
            val msg = "No IP address configured for ${device.name}."
            _connectionStatus.value = ConnectionStatus.Error(msg)
            return Result.failure(IllegalStateException(msg))
        }

        return when (protocol) {
            ConnectionProtocol.LG_WEBOS_2_LEGACY -> {
                val res = lgWebOs2.connectAndPair(ip, device.port.takeIf { it > 0 } ?: 3000, device.clientKey) { newKey ->
                    // Persisted by caller coroutine or update immediately
                    _activeDevice.value = _activeDevice.value?.copy(clientKey = newKey)
                }
                res.onSuccess { key ->
                    if (key.isNotBlank()) savedDeviceDao.updateClientKey(device.id, key)
                    _connectionStatus.value = lgWebOs2.status.value
                }.onFailure {
                    _connectionStatus.value = lgWebOs2.status.value
                }
                res
            }
            ConnectionProtocol.LG_WEBOS_MODERN -> {
                val res = lgModernWebOs.connectAndPair(ip, device.port.takeIf { it > 0 } ?: 3001, device.clientKey) { newKey ->
                    _activeDevice.value = _activeDevice.value?.copy(clientKey = newKey)
                }
                res.onSuccess { key ->
                    if (key.isNotBlank()) savedDeviceDao.updateClientKey(device.id, key)
                    _connectionStatus.value = lgModernWebOs.status.value
                }.onFailure {
                    _connectionStatus.value = lgModernWebOs.status.value
                }
                res
            }
            ConnectionProtocol.SAMSUNG_TIZEN -> {
                val res = samsungTizen.connectAndPair(ip, device.port.takeIf { it > 0 } ?: 8001, device.authToken) { token ->
                    _activeDevice.value = _activeDevice.value?.copy(authToken = token)
                }
                res.onSuccess { token ->
                    if (token.isNotBlank()) savedDeviceDao.upsert(device.copy(authToken = token))
                    _connectionStatus.value = samsungTizen.status.value
                }.onFailure {
                    _connectionStatus.value = samsungTizen.status.value
                }
                res
            }
            ConnectionProtocol.ROKU_ECP -> {
                _connectionStatus.value = ConnectionStatus.Connecting("Verifying Roku ECP at $ip...")
                val res = rokuEcp.verifyConnection(ip, device.port.takeIf { it > 0 } ?: 8060)
                res.onSuccess {
                    _connectionStatus.value = ConnectionStatus.ConnectedVerified(it, protocol)
                }.onFailure {
                    _connectionStatus.value = ConnectionStatus.Error(it.message ?: "Roku verification failed")
                }
                res
            }
            ConnectionProtocol.SONY_BRAVIA_IRCC -> {
                _connectionStatus.value = ConnectionStatus.Connecting("Verifying Sony Bravia PSK at $ip...")
                val res = sonyBravia.verifyConnection(ip, device.authToken ?: "0000")
                res.onSuccess {
                    _connectionStatus.value = ConnectionStatus.ConnectedVerified(it, protocol)
                }.onFailure {
                    _connectionStatus.value = ConnectionStatus.Error(it.message ?: "Sony Bravia verification failed")
                }
                res
            }
            ConnectionProtocol.ANDROID_TV_REMOTE -> {
                _connectionStatus.value = ConnectionStatus.Connecting("Checking Android TV Remote v2 at $ip...")
                val res = androidTv.verifyServiceReachable(ip)
                res.onSuccess {
                    _connectionStatus.value = ConnectionStatus.ConnectedVerified(it, protocol)
                }.onFailure {
                    _connectionStatus.value = ConnectionStatus.Error(it.message ?: "Android TV unreachable")
                }
                res
            }
            ConnectionProtocol.ENIGMA2_SATELLITE -> {
                _connectionStatus.value = ConnectionStatus.Connecting("Verifying Satellite Receiver API at $ip...")
                val res = enigma2.verifyReceiver(ip, device.port.takeIf { it > 0 } ?: 80)
                res.onSuccess {
                    _connectionStatus.value = ConnectionStatus.ConnectedVerified(it, protocol)
                }.onFailure {
                    _connectionStatus.value = ConnectionStatus.Error(it.message ?: "Receiver API unreachable")
                }
                res
            }
            else -> {
                val msg = "${protocol.displayName} is not paired for live control."
                _connectionStatus.value = ConnectionStatus.Error(msg)
                Result.failure(IllegalStateException(msg))
            }
        }
    }

    suspend fun sendCommand(command: RemoteCommand, offlineForced: Boolean): TransmissionResult {
        val device = _activeDevice.value
        if (device == null) {
            return TransmissionResult.NotConnected("Select or pair a TV first.").also {
                _lastTransmissionFeedback.value = "No active TV selected"
            }
        }
        val protocol = runCatching { ConnectionProtocol.valueOf(device.protocolName) }
            .getOrDefault(ConnectionProtocol.IR_BLASTER)

        val result = if (protocol == ConnectionProtocol.IR_BLASTER || offlineForced) {
            sendIrCommand(device, command)
        } else {
            when (protocol) {
                ConnectionProtocol.LG_WEBOS_2_LEGACY -> lgWebOs2.sendCommand(command)
                ConnectionProtocol.LG_WEBOS_MODERN -> lgModernWebOs.sendCommand(command)
                ConnectionProtocol.SAMSUNG_TIZEN -> samsungTizen.sendCommand(command)
                ConnectionProtocol.ROKU_ECP -> {
                    val ip = device.ipAddress ?: return TransmissionResult.NotConnected("Missing TV IP")
                    rokuEcp.sendCommand(ip, device.port.takeIf { it > 0 } ?: 8060, command)
                }
                ConnectionProtocol.SONY_BRAVIA_IRCC -> {
                    val ip = device.ipAddress ?: return TransmissionResult.NotConnected("Missing TV IP")
                    sonyBravia.sendCommand(ip, device.authToken ?: "0000", command)
                }
                ConnectionProtocol.ENIGMA2_SATELLITE -> {
                    val ip = device.ipAddress ?: return TransmissionResult.NotConnected("Missing Receiver IP")
                    enigma2.sendRemoteKey(ip, device.port.takeIf { it > 0 } ?: 80, command)
                }
                ConnectionProtocol.ANDROID_TV_REMOTE -> TransmissionResult.UnsupportedCommand(
                    "Android TV Remote v2 requires TLS certificate pairing dialog; IR fallback available on IR phones."
                )
                else -> TransmissionResult.UnsupportedCommand("Protocol ${protocol.displayName} does not support this command")
            }
        }

        _lastTransmissionFeedback.value = when (result) {
            is TransmissionResult.Success -> result.detail
            is TransmissionResult.NoIrHardware -> "No IR blaster on this phone — switch to Wi-Fi TV profile"
            is TransmissionResult.NetworkUnavailable -> "Wi-Fi unavailable"
            is TransmissionResult.NotConnected -> result.detail
            is TransmissionResult.UnsupportedCommand -> result.reason
            is TransmissionResult.Failed -> result.error
        }
        return result
    }

    suspend fun testActiveConnection(): Result<String> {
        val device = _activeDevice.value ?: return Result.failure(IllegalStateException("No active device"))
        val protocol = runCatching { ConnectionProtocol.valueOf(device.protocolName) }
            .getOrDefault(ConnectionProtocol.IR_BLASTER)
        return when (protocol) {
            ConnectionProtocol.LG_WEBOS_2_LEGACY -> lgWebOs2.verifyConnection()
            ConnectionProtocol.LG_WEBOS_MODERN -> lgModernWebOs.verifyConnection()
            ConnectionProtocol.SAMSUNG_TIZEN -> samsungTizen.verifyConnection()
            ConnectionProtocol.ROKU_ECP -> rokuEcp.verifyConnection(device.ipAddress.orEmpty(), device.port.takeIf { it > 0 } ?: 8060)
            ConnectionProtocol.SONY_BRAVIA_IRCC -> sonyBravia.verifyConnection(device.ipAddress.orEmpty(), device.authToken ?: "0000")
            ConnectionProtocol.ENIGMA2_SATELLITE -> enigma2.verifyReceiver(device.ipAddress.orEmpty(), device.port.takeIf { it > 0 } ?: 80)
            ConnectionProtocol.IR_BLASTER -> {
                if (irTransmitter.hasIrEmitter()) Result.success("Hardware IR Blaster ready (${irTransmitter.getCarrierFrequencies().size} carrier bands)")
                else Result.failure(IllegalStateException("No IR hardware on this phone"))
            }
            else -> Result.failure(IllegalStateException("No live verification test for ${protocol.displayName}"))
        }
    }

    suspend fun sendTouchpadMove(dx: Float, dy: Float): TransmissionResult {
        val device = _activeDevice.value ?: return TransmissionResult.NotConnected("No TV connected")
        return when (runCatching { ConnectionProtocol.valueOf(device.protocolName) }.getOrNull()) {
            ConnectionProtocol.LG_WEBOS_2_LEGACY -> lgWebOs2.sendPointerMove(dx, dy)
            ConnectionProtocol.LG_WEBOS_MODERN -> lgModernWebOs.sendPointerMove(dx, dy)
            else -> TransmissionResult.UnsupportedCommand("Touchpad cursor requires LG webOS pointer socket")
        }
    }

    suspend fun sendTouchpadClick(): TransmissionResult {
        val device = _activeDevice.value ?: return TransmissionResult.NotConnected("No TV connected")
        return when (runCatching { ConnectionProtocol.valueOf(device.protocolName) }.getOrNull()) {
            ConnectionProtocol.LG_WEBOS_2_LEGACY -> lgWebOs2.sendPointerClick()
            ConnectionProtocol.LG_WEBOS_MODERN -> lgModernWebOs.sendPointerClick()
            else -> sendCommand(RemoteCommand.OK, offlineForced = false)
        }
    }

    suspend fun sendVoiceText(text: String): TransmissionResult {
        val device = _activeDevice.value ?: return TransmissionResult.NotConnected("No TV connected")
        return when (runCatching { ConnectionProtocol.valueOf(device.protocolName) }.getOrNull()) {
            ConnectionProtocol.LG_WEBOS_2_LEGACY -> lgWebOs2.sendTextInput(text)
            ConnectionProtocol.LG_WEBOS_MODERN -> lgModernWebOs.sendTextInput(text)
            else -> TransmissionResult.UnsupportedCommand("Voice text injection requires an active LG webOS connection")
        }
    }

    private suspend fun sendIrCommand(device: SavedDeviceEntity, command: RemoteCommand): TransmissionResult {
        if (!irTransmitter.hasIrEmitter()) return TransmissionResult.NoIrHardware
        val packId = device.irPackId ?: BrandCatalog.findBrandById(device.brandId)?.irPackId
            ?: return TransmissionResult.UnsupportedCommand("No IR profile assigned to ${device.name}")
        val spec = offlinePackRepo.getIrCommandSpec(packId, command)
            ?: return TransmissionResult.UnsupportedCommand("${command.label} not in $packId")
        return irTransmitter.transmit(spec)
    }

    fun disconnectAll() {
        lgWebOs2.disconnect()
        lgModernWebOs.disconnect()
        samsungTizen.disconnect()
        _connectionStatus.value = ConnectionStatus.Disconnected
    }
}
