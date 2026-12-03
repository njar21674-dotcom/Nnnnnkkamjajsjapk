package com.example.data.local

import android.content.Context
import android.os.StatFs
import com.example.data.catalog.BaselineSatelliteCatalog
import com.example.data.catalog.BrandCatalog
import com.example.data.model.IrCommandSpec
import com.example.data.model.IrProfilePack
import com.example.data.model.IrProtocol
import com.example.data.model.RemoteCommand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class StorageStats(
    val availableBytes: Long,
    val totalBytes: Long,
    val usedByPacksBytes: Long
)

class OfflinePackRepository(
    private val context: Context,
    private val irPackDao: DownloadedIrPackDao,
    private val satellitePackDao: SatellitePackDao,
    private val satelliteChannelDao: SatelliteChannelDao
) {
    val downloadedIrPacks: Flow<List<DownloadedIrPackEntity>> = irPackDao.observeAll()
    val downloadedSatPacks: Flow<List<SatellitePackEntity>> = satellitePackDao.observeAll()

    suspend fun ensureBundledStarterInstalled() = withContext(Dispatchers.IO) {
        val existing = irPackDao.getAllOnce().map { it.packId }.toSet()
        BrandCatalog.irPacks.filter { it.isBundled && it.packId !in existing }.forEach { pack ->
            installIrPackCompressed(pack, isBundled = true)
        }
        val existingChannels = satelliteChannelDao.getAllOnce()
        if (existingChannels.isEmpty()) {
            val nilesatChannels = BaselineSatelliteCatalog.channelsForSatellite("Nilesat 201 / 301")
            satelliteChannelDao.upsertAll(nilesatChannels)
            val satInfo = BaselineSatelliteCatalog.satellites.first()
            satellitePackDao.upsert(
                SatellitePackEntity(
                    packId = satInfo.id,
                    satelliteName = satInfo.name,
                    orbitalPosition = satInfo.orbitalPosition,
                    channelCount = nilesatChannels.size,
                    compressedBytes = compressString(nilesatChannels.joinToString("\n") { it.englishName }).size.toLong(),
                    downloadedAt = System.currentTimeMillis(),
                    sourceUrl = "Bundled Verified Snapshot (2025-11)"
                )
            )
        }
    }

    suspend fun installIrPackCompressed(pack: IrProfilePack, isBundled: Boolean = false): DownloadedIrPackEntity =
        withContext(Dispatchers.IO) {
            val json = serializeIrPack(pack)
            val compressed = compressString(json)
            val file = File(packsDir(), "${pack.packId}.json.gz")
            file.writeBytes(compressed)

            val entity = DownloadedIrPackEntity(
                packId = pack.packId,
                brandId = pack.brandId,
                brandName = pack.brandName,
                modelRange = pack.modelRange,
                protocolName = pack.protocol.displayName,
                compressedBytes = compressed.size.toLong(),
                extractedBytes = json.toByteArray(Charsets.UTF_8).size.toLong(),
                commandCount = pack.commands.size,
                payloadJson = json,
                downloadedAt = System.currentTimeMillis(),
                isBundled = isBundled
            )
            irPackDao.upsert(entity)
            entity
        }

    suspend fun deleteIrPack(packId: String) = withContext(Dispatchers.IO) {
        File(packsDir(), "$packId.json.gz").delete()
        irPackDao.deleteById(packId)
    }

    suspend fun getIrCommandSpec(packId: String, command: RemoteCommand): IrCommandSpec? =
        withContext(Dispatchers.IO) {
            val entity = irPackDao.getById(packId)
            if (entity != null) {
                deserializeIrCommand(entity.payloadJson, command)
            } else {
                BrandCatalog.findPackById(packId)?.commands?.get(command)
            }
        }

    suspend fun installSatellitePack(satelliteId: String): Int = withContext(Dispatchers.IO) {
        val sat = BaselineSatelliteCatalog.satellites.find { it.id == satelliteId } ?: return@withContext 0
        val channels = BaselineSatelliteCatalog.channelsForSatellite(sat.name)
        satelliteChannelDao.upsertAll(channels)
        val compressed = compressString(channels.joinToString("\n") { "${it.englishName}|${it.frequencyMhz}|${it.polarization}|${it.symbolRate}" })
        satellitePackDao.upsert(
            SatellitePackEntity(
                packId = sat.id,
                satelliteName = sat.name,
                orbitalPosition = sat.orbitalPosition,
                channelCount = channels.size,
                compressedBytes = compressed.size.toLong(),
                downloadedAt = System.currentTimeMillis(),
                sourceUrl = "Verified Offline Transponder Pack"
            )
        )
        channels.size
    }

    suspend fun deleteSatellitePack(packId: String) = withContext(Dispatchers.IO) {
        val sat = BaselineSatelliteCatalog.satellites.find { it.id == packId }
        if (sat != null) {
            satelliteChannelDao.deleteBySatellite(sat.name)
        }
        satellitePackDao.deleteById(packId)
    }

    fun getStorageStats(): StorageStats {
        val statFs = StatFs(context.filesDir.absolutePath)
        val available = statFs.availableBytes
        val total = statFs.totalBytes
        val used = packsDir().listFiles()?.sumOf { it.length() } ?: 0L
        return StorageStats(availableBytes = available, totalBytes = total, usedByPacksBytes = used)
    }

    private fun packsDir(): File {
        val dir = File(context.filesDir, "ir_packs")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    companion object {
        fun compressString(input: String): ByteArray {
            val bos = ByteArrayOutputStream()
            GZIPOutputStream(bos).use { gzip ->
                gzip.write(input.toByteArray(Charsets.UTF_8))
            }
            return bos.toByteArray()
        }

        fun decompressBytes(bytes: ByteArray): String {
            return GZIPInputStream(ByteArrayInputStream(bytes)).bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
        }

        fun serializeIrPack(pack: IrProfilePack): String {
            val root = JSONObject()
            root.put("packId", pack.packId)
            root.put("brandId", pack.brandId)
            root.put("brandName", pack.brandName)
            root.put("protocol", pack.protocol.name)
            root.put("defaultAddress", pack.defaultAddress)
            val arr = JSONArray()
            pack.commands.forEach { (cmd, spec) ->
                val obj = JSONObject()
                obj.put("command", cmd.name)
                obj.put("protocol", spec.protocol.name)
                obj.put("address", spec.address)
                obj.put("code", spec.code)
                arr.put(obj)
            }
            root.put("commands", arr)
            return root.toString()
        }

        fun deserializeIrCommand(json: String, target: RemoteCommand): IrCommandSpec? {
            return runCatching {
                val root = JSONObject(json)
                val arr = root.getJSONArray("commands")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (obj.getString("command") == target.name) {
                        return@runCatching IrCommandSpec(
                            command = target,
                            protocol = IrProtocol.valueOf(obj.getString("protocol")),
                            address = obj.getInt("address"),
                            code = obj.getInt("code")
                        )
                    }
                }
                null
            }.getOrNull()
        }
    }
}
