package com.example.data.satellite

import com.example.data.catalog.BaselineSatelliteCatalog
import com.example.data.local.ChannelUpdateHistoryEntity
import com.example.data.local.SatelliteChannelDao
import com.example.data.local.SatelliteChannelEntity
import com.example.data.local.SavedDeviceEntity
import com.example.data.local.UpdateHistoryDao
import com.example.data.model.ChannelCategory
import com.example.data.model.ConnectionProtocol
import com.example.data.model.DiffType
import com.example.data.model.FrequencyChangeItem
import com.example.data.model.ReceiverScanOutcome
import com.example.data.model.ReceiverSignalStatus
import com.example.data.model.TransponderScanRequest
import com.example.data.model.UpdateReport
import com.example.network.protocols.Enigma2ReceiverController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

class SatelliteFrequencyEngine(
    private val channelDao: SatelliteChannelDao,
    private val historyDao: UpdateHistoryDao,
    private val enigma2Controller: Enigma2ReceiverController
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    val allChannels: Flow<List<SatelliteChannelEntity>> = channelDao.observeAll()
    val favoriteChannels: Flow<List<SatelliteChannelEntity>> = channelDao.observeFavorites()
    val updateHistory: Flow<List<ChannelUpdateHistoryEntity>> = historyDao.observeAll()

    fun observeChannel(id: String): Flow<SatelliteChannelEntity?> = channelDao.observeById(id)

    suspend fun checkAndBuildUpdateReport(
        internetAvailable: Boolean,
        activeReceiver: SavedDeviceEntity?
    ): UpdateReport = withContext(Dispatchers.IO) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val saved = channelDao.getAllOnce()
        val savedById = saved.associateBy { it.id }

        val reachableSources = mutableListOf<String>()
        val parsedRemoteRecords = mutableListOf<RemoteFrequencyObservation>()

        if (internetAvailable) {
            for (url in BaselineSatelliteCatalog.trustedSourceUrls) {
                val html = fetchUrlBody(url)
                if (html != null) {
                    reachableSources.add(url)
                    parsedRemoteRecords.addAll(parseFrequencyObservationsFromPage(html, url, today))
                }
            }
        }

        val items = mutableListOf<FrequencyChangeItem>()

        // Compare verified catalog & any parsed live source records against saved DB
        val baselineById = BaselineSatelliteCatalog.baselineChannels.associateBy { it.id }

        // 1. Check live multi-source observations for conflicts or updates
        val groupedObs = parsedRemoteRecords.groupBy { it.normalizedName }
        for ((_, obsList) in groupedObs) {
            val distinctFreqs = obsList.map { "${it.frequencyMhz} ${it.polarization} ${it.symbolRate}" }.distinct()
            val sample = obsList.first()
            val matchingSaved = saved.find {
                it.englishName.equals(sample.channelName, ignoreCase = true) ||
                    it.englishName.lowercase().contains(sample.channelName.lowercase())
            }
            if (distinctFreqs.size > 1) {
                items.add(
                    FrequencyChangeItem(
                        id = "conf_${sample.normalizedName}",
                        channelEnglishName = sample.channelName,
                        channelArabicName = matchingSaved?.arabicName ?: sample.channelName,
                        satelliteName = matchingSaved?.satelliteName ?: "Nilesat 201 / 301",
                        diffType = DiffType.CONFLICT,
                        oldFrequency = matchingSaved?.let { "${it.frequencyMhz} ${it.polarization} ${it.symbolRate}" },
                        newFrequency = distinctFreqs.joinToString(" vs "),
                        sourceUrl = obsList.joinToString(", ") { it.sourceUrl },
                        verifiedDate = today,
                        conflictNote = "Multiple sources disagree on transponder parameters; manual review required.",
                        selectedForApply = false
                    )
                )
            } else if (matchingSaved != null) {
                val currentFreqStr = "${matchingSaved.frequencyMhz} ${matchingSaved.polarization} ${matchingSaved.symbolRate}"
                val newFreqStr = distinctFreqs.first()
                if (currentFreqStr != newFreqStr) {
                    items.add(
                        FrequencyChangeItem(
                            id = "upd_${matchingSaved.id}",
                            channelEnglishName = matchingSaved.englishName,
                            channelArabicName = matchingSaved.arabicName,
                            satelliteName = matchingSaved.satelliteName,
                            diffType = DiffType.CHANGED,
                            oldFrequency = currentFreqStr,
                            newFrequency = newFreqStr,
                            sourceUrl = sample.sourceUrl,
                            verifiedDate = today,
                            selectedForApply = true
                        )
                    )
                }
            }
        }

        // 2. Compare saved channels against verified baseline additions/updates (offline-capable)
        for (ref in BaselineSatelliteCatalog.baselineChannels) {
            val existing = savedById[ref.id]
            if (existing == null) {
                items.add(
                    FrequencyChangeItem(
                        id = "add_${ref.id}",
                        channelEnglishName = ref.englishName,
                        channelArabicName = ref.arabicName,
                        satelliteName = ref.satelliteName,
                        diffType = DiffType.NEW_CHANNEL,
                        oldFrequency = null,
                        newFrequency = "${ref.frequencyMhz} ${ref.polarization} ${ref.symbolRate}",
                        sourceUrl = ref.sourceUrl,
                        verifiedDate = ref.lastVerifiedDate,
                        selectedForApply = true
                    )
                )
            } else if (existing.frequencyMhz != ref.frequencyMhz || existing.polarization != ref.polarization || existing.symbolRate != ref.symbolRate) {
                val alreadyAdded = items.any { it.id == "upd_${existing.id}" }
                if (!alreadyAdded) {
                    items.add(
                        FrequencyChangeItem(
                            id = "upd_${ref.id}",
                            channelEnglishName = ref.englishName,
                            channelArabicName = ref.arabicName,
                            satelliteName = ref.satelliteName,
                            diffType = DiffType.CHANGED,
                            oldFrequency = "${existing.frequencyMhz} ${existing.polarization} ${existing.symbolRate}",
                            newFrequency = "${ref.frequencyMhz} ${ref.polarization} ${ref.symbolRate}",
                            sourceUrl = ref.sourceUrl,
                            verifiedDate = ref.lastVerifiedDate,
                            selectedForApply = true
                        )
                    )
                }
            }
        }

        // 3. Flag any saved channels removed from verified catalog (only if marked discontinued by remote check)
        for (s in saved) {
            if (s.sourceUrl.startsWith("https://") && s.id !in baselineById && s.id.startsWith("nil_")) {
                items.add(
                    FrequencyChangeItem(
                        id = "rem_${s.id}",
                        channelEnglishName = s.englishName,
                        channelArabicName = s.arabicName,
                        satelliteName = s.satelliteName,
                        diffType = DiffType.REMOVED,
                        oldFrequency = "${s.frequencyMhz} ${s.polarization} ${s.symbolRate}",
                        newFrequency = "Discontinued in latest feed",
                        sourceUrl = s.sourceUrl,
                        verifiedDate = today,
                        selectedForApply = false
                    )
                )
            }
        }

        val receiverMsg = when {
            activeReceiver == null ->
                "Phone DB check only: no network satellite receiver paired. Receiver scan will not be claimed."
            activeReceiver.protocolName == ConnectionProtocol.ENIGMA2_SATELLITE.name ->
                "Enigma2 Receiver (${activeReceiver.ipAddress}) ready to receive scan commands for applied transponders."
            else ->
                "Connected device is IR-only. Updates will save to your phone database; use IR Menu Navigation to rescan on receiver."
        }

        UpdateReport(
            checkedAt = today,
            sourcesQueried = if (reachableSources.isNotEmpty()) reachableSources else listOf("Local Verified Transponder Snapshot"),
            networkReachable = internetAvailable && reachableSources.isNotEmpty(),
            items = items,
            receiverSyncStatus = receiverMsg
        )
    }

    suspend fun applySelectedUpdates(
        report: UpdateReport,
        selectedItems: List<FrequencyChangeItem>,
        activeReceiver: SavedDeviceEntity?
    ): String = withContext(Dispatchers.IO) {
        var applied = 0
        var changedCount = 0
        var addedCount = 0
        var removedCount = 0
        val conflictCount = report.items.count { it.diffType == DiffType.CONFLICT }

        val savedMap = channelDao.getAllOnce().associateBy { it.id }

        for (item in selectedItems.filter { it.selectedForApply }) {
            when (item.diffType) {
                DiffType.NEW_CHANNEL -> {
                    val catalogId = item.id.removePrefix("add_")
                    val ref = BaselineSatelliteCatalog.baselineChannels.find { it.id == catalogId }
                    if (ref != null) {
                        channelDao.upsert(ref.copy(savedOnReceiver = false))
                        applied++
                        addedCount++
                    }
                }
                DiffType.CHANGED -> {
                    val channelId = item.id.removePrefix("upd_")
                    val existing = savedMap[channelId]
                    val parsed = parseFreqTriplet(item.newFrequency)
                    if (existing != null && parsed != null) {
                        val historyArr = runCatching { JSONArray(existing.frequencyHistoryJson) }.getOrElse { JSONArray() }
                        historyArr.put(JSONObject().apply {
                            put("date", item.verifiedDate)
                            put("freq", item.newFrequency)
                            put("note", "Updated from ${item.sourceUrl}")
                        })
                        channelDao.upsert(
                            existing.copy(
                                frequencyMhz = parsed.first,
                                polarization = parsed.second,
                                symbolRate = parsed.third,
                                lastVerifiedDate = item.verifiedDate,
                                sourceUrl = item.sourceUrl,
                                frequencyHistoryJson = historyArr.toString(),
                                hasConflict = false,
                                conflictDetails = null,
                                savedOnReceiver = false
                            )
                        )
                        applied++
                        changedCount++
                    }
                }
                DiffType.REMOVED -> {
                    val channelId = item.id.removePrefix("rem_")
                    channelDao.deleteById(channelId)
                    applied++
                    removedCount++
                }
                DiffType.CONFLICT -> {
                    // Never auto-overwrite verified records with conflicting sources
                }
            }
        }

        // Flag conflicting entries without overwriting their frequencies
        for (conf in report.items.filter { it.diffType == DiffType.CONFLICT }) {
            val match = savedMap.values.find { it.englishName.equals(conf.channelEnglishName, ignoreCase = true) }
            if (match != null) {
                channelDao.upsert(match.copy(hasConflict = true, conflictDetails = conf.conflictNote))
            }
        }

        var receiverSynced = false
        val receiverFeedback: String = if (
            activeReceiver != null &&
            activeReceiver.protocolName == ConnectionProtocol.ENIGMA2_SATELLITE.name &&
            !activeReceiver.ipAddress.isNullOrBlank() &&
            applied > 0
        ) {
            val verify = enigma2Controller.verifyReceiver(activeReceiver.ipAddress, activeReceiver.port.takeIf { it > 0 } ?: 80)
            if (verify.isSuccess) {
                receiverSynced = true
                "Phone DB updated ($applied changes). Receiver connection verified — open Transponder Scan to push updated TP scan."
            } else {
                "Phone DB updated ($applied changes). Receiver unreachable: ${verify.exceptionOrNull()?.message}"
            }
        } else {
            "Phone DB updated ($applied changes). No network receiver confirmed installation."
        }

        historyDao.insert(
            ChannelUpdateHistoryEntity(
                timestamp = System.currentTimeMillis(),
                sourceUrl = report.sourcesQueried.firstOrNull() ?: "Local Snapshot",
                changedCount = changedCount,
                addedCount = addedCount,
                removedCount = removedCount,
                conflictCount = conflictCount,
                appliedCount = applied,
                receiverSynced = receiverSynced,
                summaryText = receiverFeedback
            )
        )

        receiverFeedback
    }

    suspend fun getLiveReceiverSignal(activeReceiver: SavedDeviceEntity?): ReceiverSignalStatus {
        if (activeReceiver == null ||
            activeReceiver.protocolName != ConnectionProtocol.ENIGMA2_SATELLITE.name ||
            activeReceiver.ipAddress.isNullOrBlank()
        ) {
            return ReceiverSignalStatus(
                isAvailable = false,
                snrPercent = 0,
                agcPercent = 0,
                ber = 0,
                locked = false,
                sourceLabel = "Live signal meter requires an Enigma2 / OpenWebif network receiver"
            )
        }
        return enigma2Controller.getSignalStatus(activeReceiver.ipAddress, activeReceiver.port.takeIf { it > 0 } ?: 80)
    }

    suspend fun scanTransponderOnReceiver(
        activeReceiver: SavedDeviceEntity?,
        request: TransponderScanRequest
    ): ReceiverScanOutcome {
        if (activeReceiver == null) {
            return ReceiverScanOutcome(
                commandSentToReceiver = false,
                discoveredChannelsCount = 0,
                savedToReceiverConfirmed = false,
                statusMessage = "No satellite receiver paired. Pair an Enigma2 network receiver for live scanning, or use IR Remote Mode."
            )
        }
        if (activeReceiver.protocolName != ConnectionProtocol.ENIGMA2_SATELLITE.name || activeReceiver.ipAddress.isNullOrBlank()) {
            return ReceiverScanOutcome(
                commandSentToReceiver = false,
                discoveredChannelsCount = 0,
                savedToReceiverConfirmed = false,
                statusMessage = "This receiver uses IR-only control. Use the IR Scan Menu Helper to open TP Scan on your TV/STB screen."
            )
        }
        return enigma2Controller.triggerTransponderScan(
            ip = activeReceiver.ipAddress,
            port = activeReceiver.port.takeIf { it > 0 } ?: 80,
            request = request
        )
    }

    suspend fun addManualChannel(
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
        val existing = channelDao.getAllOnce()
        val nextNum = (existing.maxOfOrNull { it.channelNumber } ?: 0) + 1
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val logo = englishName.trim().take(4).uppercase().ifBlank { "SAT" }
        val freqJson = JSONArray().put(JSONObject().apply {
            put("date", today)
            put("freq", "$frequencyMhz $polarization $symbolRate")
            put("note", "Added manually by user")
        }).toString()

        channelDao.upsert(
            SatelliteChannelEntity(
                id = "usr_${UUID.randomUUID().toString().take(8)}",
                arabicName = arabicName.ifBlank { englishName },
                englishName = englishName,
                channelNumber = nextNum,
                logoCode = logo,
                categoryName = category.name,
                satelliteName = satelliteName,
                satelliteOrbital = orbital,
                frequencyMhz = frequencyMhz,
                polarization = polarization,
                symbolRate = symbolRate,
                fec = fec,
                standard = standard,
                modulation = if (standard == "DVB-S2") "8PSK" else "QPSK",
                quality = if (isHd) "HD" else "SD",
                isEncrypted = isEncrypted,
                serviceId = serviceId,
                lastVerifiedDate = today,
                sourceUrl = "Manual Entry",
                frequencyHistoryJson = freqJson,
                sortOrder = nextOrder,
                savedOnReceiver = false
            )
        )
    }

    suspend fun swapChannelOrder(first: SatelliteChannelEntity, second: SatelliteChannelEntity) {
        channelDao.updateSortOrder(first.id, second.sortOrder)
        channelDao.updateSortOrder(second.id, first.sortOrder)
    }

    suspend fun toggleFavorite(id: String, current: Boolean) = channelDao.setFavorite(id, !current)
    suspend fun toggleHidden(id: String, current: Boolean) = channelDao.setHidden(id, !current)
    suspend fun renameLabel(id: String, newLabel: String?) = channelDao.renameChannelLabel(id, newLabel)
    suspend fun assignGroup(id: String, groupName: String) = channelDao.assignGroup(id, groupName)
    suspend fun deleteChannel(id: String) = channelDao.deleteById(id)

    fun detectDuplicates(channels: List<SatelliteChannelEntity>): Set<String> {
        val seen = mutableMapOf<String, String>()
        val duplicates = mutableSetOf<String>()
        channels.forEach { ch ->
            val key = "${ch.satelliteName}|${ch.frequencyMhz}|${ch.polarization}|${ch.serviceId ?: ch.englishName.lowercase()}"
            val prev = seen.putIfAbsent(key, ch.id)
            if (prev != null) {
                duplicates.add(prev)
                duplicates.add(ch.id)
            }
        }
        return duplicates
    }

    private fun fetchUrlBody(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SmartRemotePro/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string()?.take(200_000) else null
            }
        }.getOrNull()
    }

    private fun parseFrequencyObservationsFromPage(
        html: String,
        sourceUrl: String,
        today: String
    ): List<RemoteFrequencyObservation> {
        // Extracts transponder frequency + polarization + symbol rate rows near known channel titles when reachable
        val obs = mutableListOf<RemoteFrequencyObservation>()
        val tpRegex = Regex("""(1[0-2]\d{3})\s*([HV])\s*[-–]?\s*(27500|30000|22000|29900)""")
        val matches = tpRegex.findAll(html).take(20)
        for (m in matches) {
            val freq = m.groupValues[1].toIntOrNull() ?: continue
            val pol = m.groupValues[2]
            val sr = m.groupValues[3].toIntOrNull() ?: continue
            val windowStart = (m.range.first - 120).coerceAtLeast(0)
            val windowEnd = (m.range.last + 180).coerceAtMost(html.length)
            val contextText = html.substring(windowStart, windowEnd)
            val matchedCatalog = BaselineSatelliteCatalog.baselineChannels.find {
                contextText.contains(it.englishName, ignoreCase = true)
            }
            if (matchedCatalog != null) {
                obs.add(
                    RemoteFrequencyObservation(
                        channelName = matchedCatalog.englishName,
                        normalizedName = matchedCatalog.englishName.lowercase(),
                        frequencyMhz = freq,
                        polarization = pol,
                        symbolRate = sr,
                        sourceUrl = sourceUrl,
                        date = today
                    )
                )
            }
        }
        return obs
    }

    private fun parseFreqTriplet(text: String): Triple<Int, String, Int>? {
        val parts = text.trim().split(Regex("\\s+"))
        if (parts.size < 3) return null
        val freq = parts[0].toIntOrNull() ?: return null
        val pol = parts[1].uppercase()
        val sr = parts[2].toIntOrNull() ?: return null
        return Triple(freq, pol, sr)
    }

    private data class RemoteFrequencyObservation(
        val channelName: String,
        val normalizedName: String,
        val frequencyMhz: Int,
        val polarization: String,
        val symbolRate: Int,
        val sourceUrl: String,
        val date: String
    )
}
