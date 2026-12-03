package com.example.network.protocols

import com.example.data.model.ConnectionProtocol
import com.example.data.model.ReceiverScanOutcome
import com.example.data.model.ReceiverSignalStatus
import com.example.data.model.RemoteCommand
import com.example.data.model.TransponderScanRequest
import com.example.data.model.TransmissionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Real OpenWebif / Enigma2 network receiver integration (Vu+, Dreambox, Zgemma, Octagon).
 */
class Enigma2ReceiverController {
    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun verifyReceiver(ip: String, port: Int = 80): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("http://$ip:$port/api/about").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string().orEmpty())
                val info = json.optJSONObject("info") ?: error("Not an Enigma2/OpenWebif receiver")
                val model = info.optString("model", "Enigma2 Receiver")
                val image = info.optString("imagever", "")
                "Connected to $model $image".trim()
            }
        }
    }

    suspend fun getSignalStatus(ip: String, port: Int = 80): ReceiverSignalStatus = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("http://$ip:$port/api/signal").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching ReceiverSignalStatus(false, 0, 0, 0, false, "Receiver HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string().orEmpty())
                val snr = json.optInt("snr", 0)
                val agc = json.optInt("agc", 0)
                val ber = json.optInt("ber", 0)
                val locked = json.optBoolean("inlock", snr > 0)
                ReceiverSignalStatus(
                    isAvailable = true,
                    snrPercent = snr.coerceIn(0, 100),
                    agcPercent = agc.coerceIn(0, 100),
                    ber = ber,
                    locked = locked,
                    sourceLabel = "Live Receiver Tuner ($ip)"
                )
            }
        }.getOrElse {
            ReceiverSignalStatus(false, 0, 0, 0, false, "No live network receiver connected")
        }
    }

    suspend fun triggerTransponderScan(
        ip: String,
        port: Int = 80,
        request: TransponderScanRequest
    ): ReceiverScanOutcome = withContext(Dispatchers.IO) {
        runCatching {
            val polCode = if (request.polarization.code == "H") 0 else 1
            val fecCode = when (request.fec) {
                "1/2" -> 1; "2/3" -> 2; "3/4" -> 3; "5/6" -> 4; "7/8" -> 5; "8/9" -> 6; else -> 0
            }
            val sysCode = if (request.standard.name == "DVB_S2") 1 else 0
            val scanUrl = "http://$ip:$port/api/scan?feid=0&type=single&freq=${request.frequencyMhz * 1000}" +
                "&sr=${request.symbolRate * 1000}&pol=$polCode&fec=$fecCode&sys=$sysCode"
            val req = Request.Builder().url(scanUrl).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@runCatching ReceiverScanOutcome(
                        commandSentToReceiver = false,
                        discoveredChannelsCount = 0,
                        savedToReceiverConfirmed = false,
                        statusMessage = "Receiver rejected scan command (HTTP ${resp.code})."
                    )
                }
                val body = resp.body?.string().orEmpty()
                val ok = JSONObject(body).optBoolean("result", false)
                if (!ok) {
                    return@runCatching ReceiverScanOutcome(
                        commandSentToReceiver = true,
                        discoveredChannelsCount = 0,
                        savedToReceiverConfirmed = false,
                        statusMessage = "Scan command sent to receiver, but tuner did not confirm lock/save."
                    )
                }
                val services = fetchServicesNames(ip, port)
                ReceiverScanOutcome(
                    commandSentToReceiver = true,
                    discoveredChannelsCount = services.size,
                    savedToReceiverConfirmed = true,
                    statusMessage = "Receiver confirmed scan completion (${services.size} services reported).",
                    discoveredServiceNames = services.take(30)
                )
            }
        }.getOrElse { err ->
            ReceiverScanOutcome(
                commandSentToReceiver = false,
                discoveredChannelsCount = 0,
                savedToReceiverConfirmed = false,
                statusMessage = "Scan failed: ${err.message ?: "Receiver unreachable"}"
            )
        }
    }

    private fun fetchServicesNames(ip: String, port: Int): List<String> {
        return runCatching {
            val req = Request.Builder().url("http://$ip:$port/api/getservices").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("services") ?: return emptyList()
                List(arr.length()) { idx -> arr.getJSONObject(idx).optString("servicename") }
                    .filter { it.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun sendRemoteKey(ip: String, port: Int = 80, command: RemoteCommand): TransmissionResult =
        withContext(Dispatchers.IO) {
            val e2Code = mapEnigma2Key(command)
                ?: return@withContext TransmissionResult.UnsupportedCommand("${command.label} not mapped for Enigma2")
            runCatching {
                val req = Request.Builder().url("http://$ip:$port/api/remotecontrol?command=$e2Code").build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        TransmissionResult.Success(ConnectionProtocol.ENIGMA2_SATELLITE, "Enigma2 key $e2Code sent")
                    } else {
                        TransmissionResult.Failed("Receiver HTTP ${resp.code}")
                    }
                }
            }.getOrElse { TransmissionResult.Failed(it.message ?: "Receiver unreachable") }
        }

    private fun mapEnigma2Key(cmd: RemoteCommand): Int? = when (cmd) {
        RemoteCommand.POWER -> 116
        RemoteCommand.VOL_UP -> 115
        RemoteCommand.VOL_DOWN -> 114
        RemoteCommand.MUTE -> 113
        RemoteCommand.CH_UP -> 402
        RemoteCommand.CH_DOWN -> 403
        RemoteCommand.UP -> 103
        RemoteCommand.DOWN -> 108
        RemoteCommand.LEFT -> 105
        RemoteCommand.RIGHT -> 106
        RemoteCommand.OK -> 352
        RemoteCommand.MENU -> 139
        RemoteCommand.EXIT, RemoteCommand.BACK -> 174
        RemoteCommand.INFO -> 358
        RemoteCommand.GUIDE -> 365
        RemoteCommand.RED -> 398
        RemoteCommand.GREEN -> 399
        RemoteCommand.YELLOW -> 400
        RemoteCommand.BLUE -> 401
        else -> null
    }
}
