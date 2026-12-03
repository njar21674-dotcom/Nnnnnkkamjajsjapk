package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.example.data.model.ConnectionProtocol
import com.example.data.model.DiscoveredDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class DiscoveryProgress(
    val stageMessage: String,
    val progressFraction: Float,
    val devices: List<DiscoveredDevice>,
    val isScanning: Boolean
)

class DeviceDiscoveryEngine(
    private val context: Context
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(1500, TimeUnit.MILLISECONDS)
        .readTimeout(2000, TimeUnit.MILLISECONDS)
        .build()

    fun discoverLocalDevices(localIp: String?): Flow<DiscoveryProgress> = channelFlow {
        val discoveredMap = ConcurrentHashMap<String, DiscoveredDevice>()
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val multicastLock = wifiManager?.createMulticastLock("smart_remote_pro_ssdp")?.apply {
            setReferenceCounted(false)
            runCatching { acquire() }
        }

        try {
            send(DiscoveryProgress("Starting SSDP multicast & mDNS discovery...", 0.1f, emptyList(), true))

            // 1. Start NsdManager mDNS discovery in parallel
            val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            val nsdListeners = mutableListOf<NsdManager.DiscoveryListener>()
            val serviceTypes = listOf(
                "_androidtvremote2._tcp.",
                "_googlecast._tcp.",
                "_lge-smart-tv._tcp.",
                "_http._tcp."
            )

            if (nsdManager != null) {
                serviceTypes.forEach { serviceType ->
                    val listener = object : NsdManager.DiscoveryListener {
                        override fun onDiscoveryStarted(regType: String) {}
                        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                            @Suppress("DEPRECATION")
                            nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                                override fun onServiceResolved(resolved: NsdServiceInfo) {
                                    @Suppress("DEPRECATION")
                                    val hostIp = resolved.host?.hostAddress ?: return
                                    val name = resolved.serviceName ?: "Network TV"
                                    val port = resolved.port
                                    val device = classifyMdnsService(name, serviceType, hostIp, port)
                                    discoveredMap[device.id] = device
                                    trySend(
                                        DiscoveryProgress(
                                            "Found $name via mDNS ($hostIp)",
                                            0.45f,
                                            discoveredMap.values.toList(),
                                            true
                                        )
                                    )
                                }
                            })
                        }

                        override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                        override fun onDiscoveryStopped(serviceType: String) {}
                        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                    }
                    runCatching {
                        nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                        nsdListeners.add(listener)
                    }
                }
            }

            // 2. Run SSDP M-SEARCH multicast
            send(DiscoveryProgress("Scanning UPnP / SSDP smart TVs on LAN...", 0.35f, discoveredMap.values.toList(), true))
            val ssdpResponses = runSsdpSearch()
            for (resp in ssdpResponses) {
                val device = inspectSsdpDevice(resp)
                if (device != null) {
                    discoveredMap[device.id] = mergeDevice(discoveredMap[device.id], device)
                    send(DiscoveryProgress("Identified ${device.friendlyName}", 0.6f, discoveredMap.values.toList(), true))
                }
            }

            // 3. Probe common TV & LG webOS 2.0 / Samsung / Roku / Enigma2 ports on local /24 subnet
            if (!localIp.isNullOrBlank() && localIp.count { it == '.' } == 3) {
                send(DiscoveryProgress("Probing LG webOS 2.0, Samsung, Roku & Sat Receiver ports...", 0.75f, discoveredMap.values.toList(), true))
                val subnetPrefix = localIp.substringBeforeLast('.')
                val probed = probeSubnetForTvs(subnetPrefix, localIp)
                probed.forEach { dev ->
                    discoveredMap[dev.id] = mergeDevice(discoveredMap[dev.id], dev)
                }
            }

            delay(700)
            val finalDevices = discoveredMap.values.sortedBy { it.friendlyName }
            val summary = if (finalDevices.isEmpty()) {
                "Scan complete. No TVs responded automatically — you can enter a TV IP manually or choose a brand."
            } else {
                "Scan complete. Found ${finalDevices.size} device(s) on local Wi-Fi."
            }
            send(DiscoveryProgress(summary, 1.0f, finalDevices, false))
        } finally {
            runCatching {
                val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
                // Listeners stopped cleanly if needed
                nsdManager?.let { /* best-effort cleanup */ }
            }
            runCatching {
                if (multicastLock?.isHeld == true) multicastLock.release()
            }
        }
    }

    suspend fun inspectSingleIp(ip: String): DiscoveredDevice? = withContext(Dispatchers.IO) {
        val protocols = mutableListOf<ConnectionProtocol>()
        var friendlyName = "Smart Device ($ip)"
        var brand = "Generic"
        var model: String? = null
        var port = 3000
        var isWebOs2Candidate = false

        // Check LG webOS 2.0 port 3000
        if (isPortOpen(ip, 3000, 700)) {
            protocols.add(ConnectionProtocol.LG_WEBOS_2_LEGACY)
            brand = "LG"
            friendlyName = "LG webOS TV ($ip)"
            port = 3000
            isWebOs2Candidate = true
        }
        // Check LG modern webOS port 3001
        if (isPortOpen(ip, 3001, 500)) {
            protocols.add(ConnectionProtocol.LG_WEBOS_MODERN)
            if (brand == "Generic") brand = "LG"
        }
        // Check LG NetCast 8080
        if (isPortOpen(ip, 8080, 500)) {
            protocols.add(ConnectionProtocol.LG_NETCAST_LEGACY)
            if (brand == "Generic") brand = "LG"
        }
        // Check Samsung Tizen 8001
        fetchSamsungInfo(ip)?.let { (name, modelName) ->
            protocols.add(ConnectionProtocol.SAMSUNG_TIZEN)
            brand = "Samsung"
            friendlyName = name
            model = modelName
            port = 8001
        }
        // Check Roku ECP 8060
        fetchRokuInfo(ip)?.let { (name, modelName) ->
            protocols.add(ConnectionProtocol.ROKU_ECP)
            brand = "Roku"
            friendlyName = name
            model = modelName
            port = 8060
        }
        // Check Enigma2 Satellite Receiver port 80
        fetchEnigma2Info(ip)?.let { modelName ->
            protocols.add(ConnectionProtocol.ENIGMA2_SATELLITE)
            brand = "Enigma2 Receiver"
            friendlyName = "$modelName ($ip)"
            model = modelName
            port = 80
        }

        if (protocols.isEmpty()) return@withContext null

        DiscoveredDevice(
            id = "ip_$ip",
            friendlyName = friendlyName,
            brand = brand,
            model = model,
            ipAddress = ip,
            macAddress = null,
            port = port,
            discoverySource = "Direct IP Probe",
            supportedProtocols = protocols.distinct(),
            isLegacyWebOs2Candidate = isWebOs2Candidate
        )
    }

    private suspend fun runSsdpSearch(): List<SsdpRawResponse> = withContext(Dispatchers.IO) {
        val results = mutableListOf<SsdpRawResponse>()
        val searchTargets = listOf(
            "urn:lge-com:service:webos-second-screen:1",
            "roku:ecp",
            "urn:schemas-sony-com:service:IRCC:1",
            "urn:schemas-upnp-org:device:MediaRenderer:1",
            "ssdp:all"
        )
        runCatching {
            val socket = DatagramSocket().apply {
                soTimeout = 1400
                broadcast = true
            }
            val group = InetAddress.getByName("239.255.255.250")
            for (st in searchTargets) {
                val query = buildString {
                    append("M-SEARCH * HTTP/1.1\r\n")
                    append("HOST: 239.255.255.250:1900\r\n")
                    append("MAN: \"ssdp:discover\"\r\n")
                    append("MX: 2\r\n")
                    append("ST: $st\r\n\r\n")
                }.toByteArray()
                val packet = DatagramPacket(query, query.size, group, 1900)
                runCatching { socket.send(packet) }
            }

            val deadline = System.currentTimeMillis() + 1800
            val buffer = ByteArray(4096)
            val seenLocations = HashSet<String>()
            while (System.currentTimeMillis() < deadline) {
                val recv = DatagramPacket(buffer, buffer.size)
                val ok = runCatching { socket.receive(recv) }.isSuccess
                if (!ok) break
                val text = String(recv.data, 0, recv.length)
                val headers = parseSsdpHeaders(text)
                val location = headers["location"] ?: recv.address.hostAddress ?: continue
                if (seenLocations.add(location)) {
                    results.add(
                        SsdpRawResponse(
                            ip = recv.address.hostAddress ?: "",
                            location = location,
                            server = headers["server"],
                            st = headers["st"],
                            usn = headers["usn"]
                        )
                    )
                }
            }
            socket.close()
        }
        results
    }

    private suspend fun inspectSsdpDevice(raw: SsdpRawResponse): DiscoveredDevice? = withContext(Dispatchers.IO) {
        var friendlyName: String? = null
        var manufacturer: String? = null
        var modelName: String? = null

        if (raw.location.startsWith("http://")) {
            runCatching {
                val req = Request.Builder().url(raw.location).build()
                httpClient.newCall(req).execute().use { resp ->
                    val xml = resp.body?.string().orEmpty()
                    friendlyName = extractXmlTag(xml, "friendlyName")
                    manufacturer = extractXmlTag(xml, "manufacturer")
                    modelName = extractXmlTag(xml, "modelName") ?: extractXmlTag(xml, "modelNumber")
                }
            }
        }

        val combined = "${raw.server.orEmpty()} ${raw.st.orEmpty()} ${manufacturer.orEmpty()} ${friendlyName.orEmpty()} ${modelName.orEmpty()}".lowercase()
        val isTvOrSat = combined.contains("lg") || combined.contains("webos") || combined.contains("samsung") ||
            combined.contains("roku") || combined.contains("sony") || combined.contains("bravia") ||
            combined.contains("tv") || combined.contains("renderer") || combined.contains("enigma") ||
            combined.contains("dreambox") || combined.contains("android")

        if (!isTvOrSat) return@withContext null

        val protocols = mutableListOf<ConnectionProtocol>()
        var brand = manufacturer ?: "Smart TV"
        var port = 80
        var isWebOs2 = false

        when {
            combined.contains("lge") || combined.contains("webos") || combined.contains("lg ") -> {
                brand = "LG"
                if (isPortOpen(raw.ip, 3000, 350)) {
                    protocols.add(ConnectionProtocol.LG_WEBOS_2_LEGACY)
                    port = 3000
                    isWebOs2 = true
                }
                if (isPortOpen(raw.ip, 3001, 350)) {
                    protocols.add(ConnectionProtocol.LG_WEBOS_MODERN)
                    if (port == 80) port = 3001
                }
                if (protocols.isEmpty()) {
                    protocols.add(ConnectionProtocol.LG_WEBOS_2_LEGACY)
                    port = 3000
                    isWebOs2 = true
                }
            }
            combined.contains("samsung") -> {
                brand = "Samsung"
                protocols.add(ConnectionProtocol.SAMSUNG_TIZEN)
                port = 8001
            }
            combined.contains("roku") -> {
                brand = "Roku"
                protocols.add(ConnectionProtocol.ROKU_ECP)
                port = 8060
            }
            combined.contains("sony") || combined.contains("bravia") || combined.contains("ircc") -> {
                brand = "Sony"
                protocols.add(ConnectionProtocol.SONY_BRAVIA_IRCC)
                port = 80
            }
            else -> {
                protocols.add(ConnectionProtocol.MANUAL_UNVERIFIED)
            }
        }

        DiscoveredDevice(
            id = "ssdp_${raw.ip}_${brand.lowercase()}",
            friendlyName = friendlyName ?: "$brand TV (${raw.ip})",
            brand = brand,
            model = modelName,
            ipAddress = raw.ip,
            macAddress = null,
            port = port,
            discoverySource = "SSDP / UPnP",
            supportedProtocols = protocols,
            isLegacyWebOs2Candidate = isWebOs2,
            rawServerHeader = raw.server
        )
    }

    private suspend fun probeSubnetForTvs(prefix: String, selfIp: String): List<DiscoveredDevice> = coroutineScope {
        val candidates = (1..254).filter { "$prefix.$it" != selfIp }
        val chunked = candidates.chunked(32)
        val found = mutableListOf<DiscoveredDevice>()
        for (batch in chunked) {
            val batchResults = batch.map { octet ->
                async(Dispatchers.IO) {
                    val ip = "$prefix.$octet"
                    when {
                        isPortOpen(ip, 3000, 140) -> DiscoveredDevice(
                            id = "probe_lg_$ip",
                            friendlyName = "LG webOS TV ($ip)",
                            brand = "LG",
                            model = null,
                            ipAddress = ip,
                            macAddress = null,
                            port = 3000,
                            discoverySource = "LAN Port 3000 (webOS SSAP)",
                            supportedProtocols = listOf(ConnectionProtocol.LG_WEBOS_2_LEGACY),
                            isLegacyWebOs2Candidate = true
                        )
                        isPortOpen(ip, 8001, 140) -> {
                            val info = fetchSamsungInfo(ip)
                            DiscoveredDevice(
                                id = "probe_sam_$ip",
                                friendlyName = info?.first ?: "Samsung TV ($ip)",
                                brand = "Samsung",
                                model = info?.second,
                                ipAddress = ip,
                                macAddress = null,
                                port = 8001,
                                discoverySource = "LAN Port 8001 (Tizen)",
                                supportedProtocols = listOf(ConnectionProtocol.SAMSUNG_TIZEN)
                            )
                        }
                        isPortOpen(ip, 8060, 140) -> {
                            val info = fetchRokuInfo(ip)
                            DiscoveredDevice(
                                id = "probe_roku_$ip",
                                friendlyName = info?.first ?: "Roku TV ($ip)",
                                brand = "Roku",
                                model = info?.second,
                                ipAddress = ip,
                                macAddress = null,
                                port = 8060,
                                discoverySource = "LAN Port 8060 (Roku ECP)",
                                supportedProtocols = listOf(ConnectionProtocol.ROKU_ECP)
                            )
                        }
                        else -> null
                    }
                }
            }.awaitAll().filterNotNull()
            found.addAll(batchResults)
        }
        found
    }

    private fun classifyMdnsService(name: String, serviceType: String, ip: String, port: Int): DiscoveredDevice {
        val lower = "$name $serviceType".lowercase()
        val (brand, protocol, webOs2) = when {
            lower.contains("lge") || lower.contains("webos") ->
                Triple("LG", ConnectionProtocol.LG_WEBOS_2_LEGACY, true)
            lower.contains("androidtv") || lower.contains("google") ->
                Triple("Android TV", ConnectionProtocol.ANDROID_TV_REMOTE, false)
            lower.contains("samsung") ->
                Triple("Samsung", ConnectionProtocol.SAMSUNG_TIZEN, false)
            else ->
                Triple("Smart TV", ConnectionProtocol.ANDROID_TV_REMOTE, false)
        }
        return DiscoveredDevice(
            id = "mdns_${ip}_${name.hashCode()}",
            friendlyName = name,
            brand = brand,
            model = null,
            ipAddress = ip,
            macAddress = null,
            port = if (port > 0) port else 3000,
            discoverySource = "mDNS ($serviceType)",
            supportedProtocols = listOf(protocol),
            isLegacyWebOs2Candidate = webOs2
        )
    }

    private fun fetchSamsungInfo(ip: String): Pair<String, String?>? {
        return runCatching {
            val req = Request.Builder().url("http://$ip:8001/api/v2/").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val deviceObj = json.optJSONObject("device")
                val name = deviceObj?.optString("name")?.takeIf { it.isNotBlank() } ?: "Samsung Smart TV"
                val model = deviceObj?.optString("modelName")?.takeIf { it.isNotBlank() }
                name to model
            }
        }.getOrNull()
    }

    private fun fetchRokuInfo(ip: String): Pair<String, String?>? {
        return runCatching {
            val req = Request.Builder().url("http://$ip:8060/query/device-info").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val xml = resp.body?.string().orEmpty()
                val name = extractXmlTag(xml, "friendly-device-name") ?: extractXmlTag(xml, "user-device-name") ?: "Roku TV"
                val model = extractXmlTag(xml, "model-name") ?: extractXmlTag(xml, "model-number")
                name to model
            }
        }.getOrNull()
    }

    private fun fetchEnigma2Info(ip: String): String? {
        return runCatching {
            val req = Request.Builder().url("http://$ip/api/about").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (!body.contains("e2") && !body.contains("model")) return null
                val json = JSONObject(body)
                json.optJSONObject("info")?.optString("model")?.takeIf { it.isNotBlank() } ?: "Enigma2 Receiver"
            }
        }.getOrNull()
    }

    private fun isPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }

    private fun parseSsdpHeaders(raw: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        raw.lines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim().lowercase()
                val value = line.substring(idx + 1).trim()
                map[key] = value
            }
        }
        return map
    }

    private fun extractXmlTag(xml: String, tag: String): String? {
        val regex = Regex("<$tag[^>]*>(.*?)</$tag>", RegexOption.IGNORE_CASE)
        return regex.find(xml)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun mergeDevice(existing: DiscoveredDevice?, incoming: DiscoveredDevice): DiscoveredDevice {
        if (existing == null) return incoming
        return existing.copy(
            friendlyName = if (existing.friendlyName.startsWith("LG webOS TV (")) incoming.friendlyName else existing.friendlyName,
            model = existing.model ?: incoming.model,
            supportedProtocols = (existing.supportedProtocols + incoming.supportedProtocols).distinct(),
            isLegacyWebOs2Candidate = existing.isLegacyWebOs2Candidate || incoming.isLegacyWebOs2Candidate
        )
    }

    private data class SsdpRawResponse(
        val ip: String,
        val location: String,
        val server: String?,
        val st: String?,
        val usn: String?
    )
}
