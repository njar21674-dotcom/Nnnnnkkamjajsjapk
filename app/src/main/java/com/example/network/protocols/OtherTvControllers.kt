package com.example.network.protocols

import android.util.Base64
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

class SamsungTizenController {
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private val _status = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected)
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private var socket: WebSocket? = null
    private var currentIp: String? = null

    suspend fun connectAndPair(
        ip: String,
        port: Int = 8001,
        savedToken: String?,
        onNewToken: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        disconnect()
        currentIp = ip
        _status.value = ConnectionStatus.Connecting("Connecting to Samsung Tizen TV at $ip:$port...")

        val appName = Base64.encodeToString("Smart Remote Pro".toByteArray(), Base64.NO_WRAP)
        val tokenParam = if (!savedToken.isNullOrBlank()) "&token=$savedToken" else ""
        val url = "ws://$ip:$port/api/v2/channels/samsung.remote.control?name=$appName$tokenParam"

        val deferred = CompletableDeferred<Result<String>>()
        socket = client.newWebSocket(Request.Builder().url(url).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _status.value = ConnectionStatus.AwaitingTvApproval(
                    "Allow 'Smart Remote Pro' on your Samsung TV screen if prompted."
                )
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val json = runCatching { JSONObject(text) }.getOrNull() ?: return
                val event = json.optString("event")
                if (event == "ms.channel.connect") {
                    val token = json.optJSONObject("data")?.optString("token").orEmpty()
                    if (token.isNotBlank()) onNewToken(token)
                    _status.value = ConnectionStatus.ConnectedVerified("Samsung TV ($ip)", ConnectionProtocol.SAMSUNG_TIZEN)
                    if (!deferred.isCompleted) deferred.complete(Result.success(token))
                } else if (event == "ms.channel.unauthorized") {
                    _status.value = ConnectionStatus.Error("Samsung TV denied connection.")
                    if (!deferred.isCompleted) deferred.complete(Result.failure(IllegalStateException("Unauthorized")))
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val msg = t.message ?: "Samsung connection failed"
                _status.value = ConnectionStatus.Error(msg)
                if (!deferred.isCompleted) deferred.complete(Result.failure(IllegalStateException(msg)))
            }
        })

        withTimeoutOrNull(20_000L) { deferred.await() }
            ?: run {
                _status.value = ConnectionStatus.Error("Timed out waiting for Samsung TV response.")
                Result.failure(IllegalStateException("Timed out"))
            }
    }

    suspend fun verifyConnection(): Result<String> = withContext(Dispatchers.IO) {
        val ip = currentIp ?: return@withContext Result.failure(IllegalStateException("No TV IP"))
        runCatching {
            val req = Request.Builder().url("http://$ip:8001/api/v2/").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string().orEmpty())
                val name = json.optJSONObject("device")?.optString("modelName").orEmpty()
                "Verified Samsung Tizen API ($name)"
            }
        }
    }

    suspend fun sendCommand(command: RemoteCommand): TransmissionResult = withContext(Dispatchers.IO) {
        val ws = socket ?: return@withContext TransmissionResult.NotConnected("Samsung TV not connected")
        val key = mapKey(command)
            ?: return@withContext TransmissionResult.UnsupportedCommand("${command.label} unavailable via Tizen WS")
        val payload = JSONObject().apply {
            put("method", "ms.remote.control")
            put("params", JSONObject().apply {
                put("Cmd", "Click")
                put("DataOfCmd", key)
                put("Option", "false")
                put("TypeOfRemote", "SendRemoteKey")
            })
        }
        if (ws.send(payload.toString())) {
            TransmissionResult.Success(ConnectionProtocol.SAMSUNG_TIZEN, "Samsung $key sent")
        } else {
            TransmissionResult.Failed("Samsung WebSocket disconnected")
        }
    }

    fun disconnect() {
        runCatching { socket?.close(1000, "Closed") }
        socket = null
        _status.value = ConnectionStatus.Disconnected
    }

    private fun mapKey(cmd: RemoteCommand): String? = when (cmd) {
        RemoteCommand.POWER, RemoteCommand.POWER_OFF -> "KEY_POWER"
        RemoteCommand.VOL_UP -> "KEY_VOLUP"
        RemoteCommand.VOL_DOWN -> "KEY_VOLDOWN"
        RemoteCommand.MUTE -> "KEY_MUTE"
        RemoteCommand.CH_UP -> "KEY_CHUP"
        RemoteCommand.CH_DOWN -> "KEY_CHDOWN"
        RemoteCommand.NUM_0 -> "KEY_0"
        RemoteCommand.NUM_1 -> "KEY_1"
        RemoteCommand.NUM_2 -> "KEY_2"
        RemoteCommand.NUM_3 -> "KEY_3"
        RemoteCommand.NUM_4 -> "KEY_4"
        RemoteCommand.NUM_5 -> "KEY_5"
        RemoteCommand.NUM_6 -> "KEY_6"
        RemoteCommand.NUM_7 -> "KEY_7"
        RemoteCommand.NUM_8 -> "KEY_8"
        RemoteCommand.NUM_9 -> "KEY_9"
        RemoteCommand.UP -> "KEY_UP"
        RemoteCommand.DOWN -> "KEY_DOWN"
        RemoteCommand.LEFT -> "KEY_LEFT"
        RemoteCommand.RIGHT -> "KEY_RIGHT"
        RemoteCommand.OK -> "KEY_ENTER"
        RemoteCommand.HOME -> "KEY_HOME"
        RemoteCommand.BACK -> "KEY_RETURN"
        RemoteCommand.EXIT -> "KEY_EXIT"
        RemoteCommand.MENU -> "KEY_MENU"
        RemoteCommand.SETTINGS -> "KEY_MENU"
        RemoteCommand.SOURCE -> "KEY_SOURCE"
        RemoteCommand.PLAY -> "KEY_PLAY"
        RemoteCommand.PAUSE -> "KEY_PAUSE"
        RemoteCommand.PLAY_PAUSE -> "KEY_PLAY"
        RemoteCommand.STOP -> "KEY_STOP"
        RemoteCommand.REWIND -> "KEY_REWIND"
        RemoteCommand.FAST_FORWARD -> "KEY_FF"
        RemoteCommand.GUIDE -> "KEY_GUIDE"
        RemoteCommand.INFO -> "KEY_INFO"
        RemoteCommand.SUBTITLE -> "KEY_CAPTION"
        RemoteCommand.RED -> "KEY_RED"
        RemoteCommand.GREEN -> "KEY_GREEN"
        RemoteCommand.YELLOW -> "KEY_YELLOW"
        RemoteCommand.BLUE -> "KEY_BLUE"
        else -> null
    }
}

class RokuEcpController {
    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()

    suspend fun verifyConnection(ip: String, port: Int = 8060): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("http://$ip:$port/query/device-info").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                if (!body.contains("device-info")) error("Not a Roku ECP endpoint")
                val name = Regex("<friendly-device-name>(.*?)</friendly-device-name>").find(body)?.groupValues?.get(1) ?: "Roku TV"
                "Verified Roku ECP ($name)"
            }
        }
    }

    suspend fun sendCommand(ip: String, port: Int = 8060, command: RemoteCommand): TransmissionResult =
        withContext(Dispatchers.IO) {
            val ecpKey = mapKey(command)
                ?: return@withContext TransmissionResult.UnsupportedCommand("${command.label} is not supported by Roku ECP")
            runCatching {
                val req = Request.Builder()
                    .url("http://$ip:$port/keypress/$ecpKey")
                    .post("".toRequestBody("text/plain".toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        TransmissionResult.Success(ConnectionProtocol.ROKU_ECP, "Roku $ecpKey sent")
                    } else {
                        TransmissionResult.Failed("Roku returned HTTP ${resp.code}")
                    }
                }
            }.getOrElse { TransmissionResult.Failed(it.message ?: "Roku HTTP request failed") }
        }

    private fun mapKey(cmd: RemoteCommand): String? = when (cmd) {
        RemoteCommand.POWER -> "PowerOff"
        RemoteCommand.POWER_ON -> "PowerOn"
        RemoteCommand.POWER_OFF -> "PowerOff"
        RemoteCommand.VOL_UP -> "VolumeUp"
        RemoteCommand.VOL_DOWN -> "VolumeDown"
        RemoteCommand.MUTE -> "VolumeMute"
        RemoteCommand.CH_UP -> "ChannelUp"
        RemoteCommand.CH_DOWN -> "ChannelDown"
        RemoteCommand.UP -> "Up"
        RemoteCommand.DOWN -> "Down"
        RemoteCommand.LEFT -> "Left"
        RemoteCommand.RIGHT -> "Right"
        RemoteCommand.OK -> "Select"
        RemoteCommand.HOME -> "Home"
        RemoteCommand.BACK -> "Back"
        RemoteCommand.PLAY, RemoteCommand.PAUSE, RemoteCommand.PLAY_PAUSE -> "Play"
        RemoteCommand.REWIND -> "Rev"
        RemoteCommand.FAST_FORWARD -> "Fwd"
        RemoteCommand.INFO, RemoteCommand.GUIDE, RemoteCommand.MENU -> "Info"
        RemoteCommand.SOURCE -> "InputHDMI1"
        RemoteCommand.MIC -> "Search"
        else -> null
    }
}

class SonyBraviaController {
    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()

    suspend fun verifyConnection(ip: String, psk: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bodyJson = """{"method":"getSystemInformation","id":1,"params":[],"version":"1.0"}"""
            val req = Request.Builder()
                .url("http://$ip/sony/system")
                .addHeader("X-Auth-PSK", psk)
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code} (check Pre-Shared Key)")
                "Verified Sony Bravia IP Control"
            }
        }
    }

    suspend fun sendCommand(ip: String, psk: String, command: RemoteCommand): TransmissionResult =
        withContext(Dispatchers.IO) {
            val irccCode = mapIrccCode(command)
                ?: return@withContext TransmissionResult.UnsupportedCommand("${command.label} unavailable on Sony IRCC")
            val soap = """<?xml version="1.0"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                  <s:Body><u:X_SendIRCC xmlns:u="urn:schemas-sony-com:service:IRCC:1"><IRCCCode>$irccCode</IRCCCode></u:X_SendIRCC></s:Body>
                </s:Envelope>""".trimIndent()
            runCatching {
                val req = Request.Builder()
                    .url("http://$ip/sony/IRCC")
                    .addHeader("X-Auth-PSK", psk)
                    .addHeader("SOAPACTION", "\"urn:schemas-sony-com:service:IRCC:1#X_SendIRCC\"")
                    .post(soap.toRequestBody("text/xml; charset=utf-8".toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        TransmissionResult.Success(ConnectionProtocol.SONY_BRAVIA_IRCC, "Bravia ${command.label} sent")
                    } else {
                        TransmissionResult.Failed("Bravia HTTP ${resp.code}")
                    }
                }
            }.getOrElse { TransmissionResult.Failed(it.message ?: "Sony IRCC failed") }
        }

    private fun mapIrccCode(cmd: RemoteCommand): String? = when (cmd) {
        RemoteCommand.POWER -> "AAAAAQAAAAEAAAAVAw=="
        RemoteCommand.VOL_UP -> "AAAAAQAAAAEAAAASAw=="
        RemoteCommand.VOL_DOWN -> "AAAAAQAAAAEAAAATAw=="
        RemoteCommand.MUTE -> "AAAAAQAAAAEAAAAUAw=="
        RemoteCommand.CH_UP -> "AAAAAQAAAAEAAAAQAw=="
        RemoteCommand.CH_DOWN -> "AAAAAQAAAAEAAAARAw=="
        RemoteCommand.UP -> "AAAAAQAAAAEAAAB0Aw=="
        RemoteCommand.DOWN -> "AAAAAQAAAAEAAAB1Aw=="
        RemoteCommand.LEFT -> "AAAAAQAAAAEAAAA0Aw=="
        RemoteCommand.RIGHT -> "AAAAAQAAAAEAAAAzAw=="
        RemoteCommand.OK -> "AAAAAQAAAAEAAABlAw=="
        RemoteCommand.HOME -> "AAAAAQAAAAEAAABgAw=="
        RemoteCommand.BACK -> "AAAAAgAAAJcAAAAjAw=="
        RemoteCommand.SOURCE -> "AAAAAQAAAAEAAAAlAw=="
        else -> null
    }
}

class AndroidTvController {
    suspend fun verifyServiceReachable(ip: String): Result<String> = withContext(Dispatchers.IO) {
        val portOpen = runCatching {
            Socket().use {
                it.connect(InetSocketAddress(ip, 6466), 1500)
                true
            }
        }.getOrDefault(false)
        if (portOpen) {
            Result.success("Android TV Remote v2 service reachable on $ip:6466 (TLS pairing ready)")
        } else {
            Result.failure(IllegalStateException("Android TV Remote service port 6466 not open at $ip"))
        }
    }
}
