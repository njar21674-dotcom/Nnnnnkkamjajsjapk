package com.example.network.protocols

import com.example.data.model.ConnectionProtocol
import com.example.data.model.ConnectionStatus
import com.example.data.model.RemoteCommand
import com.example.data.model.TransmissionResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Dedicated LG webOS 2.0 (LF631V & 2014-2016 LG Connect Apps) SSAP Controller.
 * Explicitly separates legacy ws://<ip>:3000 SSAP from modern webOS 3.5+ wss://<ip>:3001.
 */
class LgWebOs2Controller(
    private val useSecureModernPort3001: Boolean = false
) {
    private val protocol: ConnectionProtocol = if (useSecureModernPort3001) {
        ConnectionProtocol.LG_WEBOS_MODERN
    } else {
        ConnectionProtocol.LG_WEBOS_2_LEGACY
    }

    private val client: OkHttpClient = if (useSecureModernPort3001) {
        buildLocalTvTlsClient()
    } else {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .build()
    }

    private val _status = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected)
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _systemSummary = MutableStateFlow<String?>(null)
    val systemSummary: StateFlow<String?> = _systemSummary.asStateFlow()

    private var mainSocket: WebSocket? = null
    private var pointerSocket: WebSocket? = null
    private var currentIp: String? = null
    private var currentPort: Int = if (useSecureModernPort3001) 3001 else 3000
    private val requestCounter = AtomicInteger(1)
    private val pendingResponses = ConcurrentHashMap<String, CompletableDeferred<JSONObject>>()
    private var registrationDeferred: CompletableDeferred<Result<String>>? = null
    private var onClientKeyReceived: ((String) -> Unit)? = null

    suspend fun connectAndPair(
        ip: String,
        port: Int = if (useSecureModernPort3001) 3001 else 3000,
        savedClientKey: String?,
        onNewClientKey: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        disconnect()
        currentIp = ip
        currentPort = port
        onClientKeyReceived = onNewClientKey

        val scheme = if (useSecureModernPort3001) "wss" else "ws"
        val url = "$scheme://$ip:$port"
        _status.value = ConnectionStatus.Connecting("Connecting to LG TV at $url...")

        val regDeferred = CompletableDeferred<Result<String>>()
        registrationDeferred = regDeferred

        val request = Request.Builder().url(url).build()
        mainSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _status.value = ConnectionStatus.AwaitingTvApproval(
                    "Check your LG TV screen and accept the Smart Remote Pro pairing request (LG Connect Apps)."
                )
                val handshake = buildWebOs2RegisterPayload(savedClientKey)
                webSocket.send(handshake)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingMessage(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val msg = t.message ?: "Unable to reach LG TV at $ip:$port"
                _status.value = ConnectionStatus.Error(
                    if (useSecureModernPort3001) {
                        "Modern webOS WSS connection failed: $msg"
                    } else {
                        "LG webOS 2.0 connection failed ($ip:$port): $msg. Ensure TV is ON and LG Connect Apps is enabled."
                    }
                )
                if (!regDeferred.isCompleted) {
                    regDeferred.complete(Result.failure(IllegalStateException(msg)))
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (_status.value is ConnectionStatus.ConnectedVerified) {
                    _status.value = ConnectionStatus.Disconnected
                }
            }
        })

        val result = withTimeoutOrNull(25_000L) { regDeferred.await() }
        if (result == null) {
            _status.value = ConnectionStatus.Error("Pairing timed out waiting for approval on TV screen.")
            disconnect()
            return@withContext Result.failure(IllegalStateException("Pairing timed out"))
        }
        result
    }

    private fun handleIncomingMessage(text: String) {
        val json = runCatching { JSONObject(text) }.getOrNull() ?: return
        val type = json.optString("type")
        val id = json.optString("id")

        if (id == "register_0") {
            when (type) {
                "response" -> {
                    val pairingType = json.optJSONObject("payload")?.optString("pairingType")
                    if (pairingType == "PROMPT") {
                        _status.value = ConnectionStatus.AwaitingTvApproval(
                            "Pairing prompt displayed on LG TV screen — press OK / Accept on TV."
                        )
                    }
                }
                "registered" -> {
                    val clientKey = json.optJSONObject("payload")?.optString("client-key").orEmpty()
                    if (clientKey.isNotBlank()) {
                        onClientKeyReceived?.invoke(clientKey)
                    }
                    _status.value = ConnectionStatus.ConnectedVerified(
                        deviceSummary = "LG TV (${currentIp ?: ""}:${currentPort})",
                        protocol = protocol
                    )
                    registrationDeferred?.complete(Result.success(clientKey))
                    requestPointerInputSocket()
                    querySystemInfoAsync()
                }
                "error" -> {
                    val err = json.optString("error", "Pairing rejected by TV")
                    _status.value = ConnectionStatus.Error("TV rejected pairing: $err")
                    registrationDeferred?.complete(Result.failure(IllegalStateException(err)))
                }
            }
            return
        }

        if (id.isNotBlank()) {
            pendingResponses.remove(id)?.complete(json)
        }
    }

    private fun requestPointerInputSocket() {
        val id = "ptr_${requestCounter.incrementAndGet()}"
        val payload = JSONObject().apply {
            put("id", id)
            put("type", "request")
            put("uri", "ssap://com.webos.service.networkinput/getPointerInputSocket")
        }
        val deferred = CompletableDeferred<JSONObject>()
        pendingResponses[id] = deferred
        mainSocket?.send(payload.toString())

        // Handle pointer socket asynchronously on OkHttp dispatcher thread when response arrives
        deferred.invokeOnCompletion { throwable ->
            if (throwable == null) {
                val resp = runCatching { deferred.getCompleted() }.getOrNull()
                val socketPath = resp?.optJSONObject("payload")?.optString("socketPath").orEmpty()
                if (socketPath.isNotBlank()) {
                    openPointerSocket(socketPath)
                }
            }
        }
    }

    private fun openPointerSocket(socketUrl: String) {
        pointerSocket?.cancel()
        val request = Request.Builder().url(socketUrl).build()
        pointerSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                pointerSocket = null
            }
        })
    }

    private fun querySystemInfoAsync() {
        val id = "sys_${requestCounter.incrementAndGet()}"
        val payload = JSONObject().apply {
            put("id", id)
            put("type", "request")
            put("uri", "ssap://system/getSystemInfo")
        }
        val deferred = CompletableDeferred<JSONObject>()
        pendingResponses[id] = deferred
        mainSocket?.send(payload.toString())
        deferred.invokeOnCompletion {
            val resp = runCatching { deferred.getCompleted() }.getOrNull()
            val p = resp?.optJSONObject("payload")
            if (p != null) {
                val model = p.optString("modelName").takeIf { it.isNotBlank() }
                val features = p.optString("receiverType").takeIf { it.isNotBlank() }
                _systemSummary.value = listOfNotNull(model, features).joinToString(" • ").ifBlank { null }
            }
        }
    }

    suspend fun verifyConnection(): Result<String> = withContext(Dispatchers.IO) {
        if (mainSocket == null || _status.value !is ConnectionStatus.ConnectedVerified) {
            return@withContext Result.failure(IllegalStateException("Not connected to LG webOS TV"))
        }
        val resp = sendSsapRequest("ssap://com.webos.service.update/getCurrentSWInformation")
            ?: sendSsapRequest("ssap://system/getSystemInfo")
            ?: return@withContext Result.failure(IllegalStateException("TV did not respond to verification request"))

        val ok = resp.optString("type") == "response" && resp.optJSONObject("payload")?.optBoolean("returnValue", true) != false
        if (ok) {
            val payload = resp.optJSONObject("payload")
            val product = payload?.optString("product_name").orEmpty()
            val version = listOfNotNull(
                payload?.optString("major_ver")?.takeIf { it.isNotBlank() },
                payload?.optString("minor_ver")?.takeIf { it.isNotBlank() }
            ).joinToString(".")
            val info = buildString {
                append("Verified LG TV response")
                if (product.isNotBlank()) append(" ($product")
                if (version.isNotBlank()) append(" webOS $version")
                if (product.isNotBlank()) append(")")
            }
            Result.success(info)
        } else {
            Result.failure(IllegalStateException(resp.optString("error", "Verification failed")))
        }
    }

    suspend fun sendCommand(command: RemoteCommand): TransmissionResult = withContext(Dispatchers.IO) {
        if (mainSocket == null || _status.value !is ConnectionStatus.ConnectedVerified) {
            return@withContext TransmissionResult.NotConnected("Connect and approve pairing on your LG TV first.")
        }

        // Direct SSAP service commands (verified against webOS 2.0)
        val ssapUri: Pair<String, JSONObject?>? = when (command) {
            RemoteCommand.POWER, RemoteCommand.POWER_OFF -> "ssap://system/turnOff" to null
            RemoteCommand.VOL_UP -> "ssap://audio/volumeUp" to null
            RemoteCommand.VOL_DOWN -> "ssap://audio/volumeDown" to null
            RemoteCommand.MUTE -> "ssap://audio/setMute" to JSONObject().put("mute", true)
            RemoteCommand.CH_UP -> "ssap://tv/channelUp" to null
            RemoteCommand.CH_DOWN -> "ssap://tv/channelDown" to null
            RemoteCommand.PLAY -> "ssap://media.controls/play" to null
            RemoteCommand.PAUSE -> "ssap://media.controls/pause" to null
            RemoteCommand.PLAY_PAUSE -> "ssap://media.controls/play" to null
            RemoteCommand.STOP -> "ssap://media.controls/stop" to null
            RemoteCommand.REWIND -> "ssap://media.controls/rewind" to null
            RemoteCommand.FAST_FORWARD -> "ssap://media.controls/fastForward" to null
            else -> null
        }

        if (ssapUri != null) {
            val resp = sendSsapRequest(ssapUri.first, ssapUri.second)
            return@withContext if (resp != null && resp.optString("type") != "error") {
                TransmissionResult.Success(protocol, "LG ${command.label} executed")
            } else {
                TransmissionResult.Failed(resp?.optString("error") ?: "No response from LG TV")
            }
        }

        // Power-On cannot happen over SSAP when TV is in standby
        if (command == RemoteCommand.POWER_ON) {
            return@withContext TransmissionResult.UnsupportedCommand(
                "LG webOS 2.0 turns off Wi-Fi in standby unless Mobile TV On / Wake-on-LAN is enabled. Use Wake-on-LAN or IR."
            )
        }

        // Navigation & Pointer Button commands via getPointerInputSocket
        val buttonName = mapToWebOsButton(command)
            ?: return@withContext TransmissionResult.UnsupportedCommand("${command.label} is not exposed by LG webOS 2.0 SSAP")

        val ptr = pointerSocket
        if (ptr == null) {
            requestPointerInputSocket()
            return@withContext TransmissionResult.Failed("Pointer input socket initializing — please retry.")
        }

        val sent = ptr.send("type:button\nname:$buttonName\n\n")
        return@withContext if (sent) {
            TransmissionResult.Success(protocol, "LG key $buttonName sent")
        } else {
            TransmissionResult.Failed("Pointer input socket closed")
        }
    }

    suspend fun sendPointerMove(dx: Float, dy: Float): TransmissionResult = withContext(Dispatchers.IO) {
        val ptr = pointerSocket ?: return@withContext TransmissionResult.NotConnected("Pointer socket not connected")
        val sent = ptr.send("type:move\ndx:${dx.toInt()}\ndy:${dy.toInt()}\ndown:0\n\n")
        if (sent) TransmissionResult.Success(protocol, "Cursor moved") else TransmissionResult.Failed("Socket closed")
    }

    suspend fun sendPointerClick(): TransmissionResult = withContext(Dispatchers.IO) {
        val ptr = pointerSocket ?: return@withContext TransmissionResult.NotConnected("Pointer socket not connected")
        val sent = ptr.send("type:click\n\n")
        if (sent) TransmissionResult.Success(protocol, "Cursor click") else TransmissionResult.Failed("Socket closed")
    }

    suspend fun sendTextInput(text: String): TransmissionResult = withContext(Dispatchers.IO) {
        val resp = sendSsapRequest(
            "ssap://com.webos.service.ime/insertText",
            JSONObject().put("text", text).put("replace", 0)
        )
        if (resp != null && resp.optString("type") != "error") {
            TransmissionResult.Success(protocol, "Voice/text sent to TV")
        } else {
            TransmissionResult.Failed("TV keyboard input is not active on screen")
        }
    }

    suspend fun sendWakeOnLan(macAddress: String): TransmissionResult = withContext(Dispatchers.IO) {
        val cleanMac = macAddress.replace(":", "").replace("-", "").trim()
        if (cleanMac.length != 12) {
            return@withContext TransmissionResult.Failed("Invalid MAC address format (use AA:BB:CC:DD:EE:FF)")
        }
        return@withContext runCatching {
            val macBytes = ByteArray(6) { i -> cleanMac.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
            val packetBytes = ByteArray(6 + 16 * 6)
            for (i in 0 until 6) packetBytes[i] = 0xFF.toByte()
            for (i in 6 until packetBytes.size step 6) {
                System.arraycopy(macBytes, 0, packetBytes, i, 6)
            }
            DatagramSocket().use { socket ->
                socket.broadcast = true
                val broadcast = InetAddress.getByName("255.255.255.255")
                socket.send(DatagramPacket(packetBytes, packetBytes.size, broadcast, 9))
            }
            TransmissionResult.Success(protocol, "Wake-on-LAN magic packet sent to $macAddress")
        }.getOrElse {
            TransmissionResult.Failed(it.message ?: "Wake-on-LAN failed")
        }
    }

    private suspend fun sendSsapRequest(uri: String, payloadObj: JSONObject? = null): JSONObject? {
        val ws = mainSocket ?: return null
        val id = "req_${requestCounter.incrementAndGet()}"
        val msg = JSONObject().apply {
            put("id", id)
            put("type", "request")
            put("uri", uri)
            if (payloadObj != null) put("payload", payloadObj)
        }
        val deferred = CompletableDeferred<JSONObject>()
        pendingResponses[id] = deferred
        if (!ws.send(msg.toString())) {
            pendingResponses.remove(id)
            return null
        }
        return withTimeoutOrNull(3500L) { deferred.await() }
    }

    fun disconnect() {
        runCatching { pointerSocket?.close(1000, "Disconnected") }
        runCatching { mainSocket?.close(1000, "Disconnected") }
        pointerSocket = null
        mainSocket = null
        pendingResponses.clear()
        _status.value = ConnectionStatus.Disconnected
    }

    private fun mapToWebOsButton(cmd: RemoteCommand): String? = when (cmd) {
        RemoteCommand.UP -> "UP"
        RemoteCommand.DOWN -> "DOWN"
        RemoteCommand.LEFT -> "LEFT"
        RemoteCommand.RIGHT -> "RIGHT"
        RemoteCommand.OK -> "ENTER"
        RemoteCommand.HOME -> "HOME"
        RemoteCommand.BACK -> "BACK"
        RemoteCommand.EXIT -> "EXIT"
        RemoteCommand.MENU -> "MENU"
        RemoteCommand.SETTINGS -> "SETTING"
        RemoteCommand.SOURCE -> "EXTERNAL_INPUT"
        RemoteCommand.INFO -> "INFO"
        RemoteCommand.GUIDE -> "GUIDE"
        RemoteCommand.NUM_0 -> "0"
        RemoteCommand.NUM_1 -> "1"
        RemoteCommand.NUM_2 -> "2"
        RemoteCommand.NUM_3 -> "3"
        RemoteCommand.NUM_4 -> "4"
        RemoteCommand.NUM_5 -> "5"
        RemoteCommand.NUM_6 -> "6"
        RemoteCommand.NUM_7 -> "7"
        RemoteCommand.NUM_8 -> "8"
        RemoteCommand.NUM_9 -> "9"
        RemoteCommand.RED -> "RED"
        RemoteCommand.GREEN -> "GREEN"
        RemoteCommand.YELLOW -> "YELLOW"
        RemoteCommand.BLUE -> "BLUE"
        else -> null
    }

    companion object {
        fun buildWebOs2RegisterPayload(clientKey: String?): String {
            val permissions = JSONArray(
                listOf(
                    "LAUNCH", "LAUNCH_WEBAPP", "APP_TO_APP", "CLOSE", "TEST_OPEN",
                    "TEST_PROTECTED", "CONTROL_AUDIO", "CONTROL_DISPLAY",
                    "CONTROL_INPUT_JOYSTICK", "CONTROL_INPUT_MEDIA_RECORDING",
                    "CONTROL_INPUT_MEDIA_PLAYBACK", "CONTROL_INPUT_TV",
                    "CONTROL_POWER", "READ_APP_STATUS", "READ_CURRENT_CHANNEL",
                    "READ_INPUT_DEVICE_LIST", "READ_NETWORK_STATE", "READ_RUNNING_APPS",
                    "READ_TV_CHANNEL_LIST", "WRITE_NOTIFICATION_TOAST",
                    "READ_POWER_STATE", "READ_COUNTRY_INFO", "CONTROL_INPUT_TEXT",
                    "CONTROL_MOUSE_AND_KEYBOARD", "READ_INSTALLED_APPS"
                )
            )
            val manifest = JSONObject().apply {
                put("manifestVersion", 1)
                put("appVersion", "1.0")
                put("permissions", permissions)
            }
            val payload = JSONObject().apply {
                put("forcePairing", false)
                put("pairingType", "PROMPT")
                if (!clientKey.isNullOrBlank()) {
                    put("client-key", clientKey)
                }
                put("manifest", manifest)
            }
            return JSONObject().apply {
                put("type", "register")
                put("id", "register_0")
                put("payload", payload)
            }.toString()
        }

        private fun buildLocalTvTlsClient(): OkHttpClient {
            val trustLocalTv = arrayOf<TrustManager>(object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            })
            val sslContext = SSLContext.getInstance("TLS").apply {
                init(null, trustLocalTv, SecureRandom())
            }
            return OkHttpClient.Builder()
                .sslSocketFactory(sslContext.socketFactory, trustLocalTv[0] as X509TrustManager)
                .hostnameVerifier { _, _ -> true }
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .build()
        }
    }
}
