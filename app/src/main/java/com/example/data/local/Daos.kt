package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedDeviceDao {
    @Query("SELECT * FROM saved_devices ORDER BY isLastConnected DESC, lastConnectedAt DESC")
    fun observeAll(): Flow<List<SavedDeviceEntity>>

    @Query("SELECT * FROM saved_devices")
    suspend fun getAllOnce(): List<SavedDeviceEntity>

    @Query("SELECT * FROM saved_devices WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedDeviceEntity?

    @Query("SELECT * FROM saved_devices WHERE isLastConnected = 1 LIMIT 1")
    suspend fun getLastConnected(): SavedDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: SavedDeviceEntity)

    @Query("UPDATE saved_devices SET isLastConnected = 0")
    suspend fun clearLastConnected()

    @Query("UPDATE saved_devices SET isLastConnected = 1, lastConnectedAt = :timestamp WHERE id = :id")
    suspend fun markAsLastConnected(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE saved_devices SET name = :newName WHERE id = :id")
    suspend fun renameDevice(id: String, newName: String)

    @Query("UPDATE saved_devices SET clientKey = :clientKey WHERE id = :id")
    suspend fun updateClientKey(id: String, clientKey: String)

    @Query("DELETE FROM saved_devices WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface DownloadedIrPackDao {
    @Query("SELECT * FROM downloaded_ir_packs ORDER BY downloadedAt DESC")
    fun observeAll(): Flow<List<DownloadedIrPackEntity>>

    @Query("SELECT * FROM downloaded_ir_packs WHERE packId = :packId LIMIT 1")
    suspend fun getById(packId: String): DownloadedIrPackEntity?

    @Query("SELECT * FROM downloaded_ir_packs")
    suspend fun getAllOnce(): List<DownloadedIrPackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pack: DownloadedIrPackEntity)

    @Query("DELETE FROM downloaded_ir_packs WHERE packId = :packId")
    suspend fun deleteById(packId: String)
}

@Dao
interface SatelliteChannelDao {
    @Query("SELECT * FROM satellite_channels ORDER BY sortOrder ASC, channelNumber ASC")
    fun observeAll(): Flow<List<SatelliteChannelEntity>>

    @Query("SELECT * FROM satellite_channels WHERE isFavorite = 1 ORDER BY sortOrder ASC, channelNumber ASC")
    fun observeFavorites(): Flow<List<SatelliteChannelEntity>>

    @Query("SELECT * FROM satellite_channels WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SatelliteChannelEntity?>

    @Query("SELECT * FROM satellite_channels")
    suspend fun getAllOnce(): List<SatelliteChannelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(channels: List<SatelliteChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(channel: SatelliteChannelEntity)

    @Update
    suspend fun update(channel: SatelliteChannelEntity)

    @Query("UPDATE satellite_channels SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE satellite_channels SET isHidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: String, hidden: Boolean)

    @Query("UPDATE satellite_channels SET customLabel = :label WHERE id = :id")
    suspend fun renameChannelLabel(id: String, label: String?)

    @Query("UPDATE satellite_channels SET customGroup = :groupName WHERE id = :id")
    suspend fun assignGroup(id: String, groupName: String)

    @Query("UPDATE satellite_channels SET sortOrder = :order WHERE id = :id")
    suspend fun updateSortOrder(id: String, order: Int)

    @Query("DELETE FROM satellite_channels WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM satellite_channels WHERE satelliteName = :satelliteName")
    suspend fun deleteBySatellite(satelliteName: String)
}

@Dao
interface SatellitePackDao {
    @Query("SELECT * FROM satellite_packs ORDER BY downloadedAt DESC")
    fun observeAll(): Flow<List<SatellitePackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pack: SatellitePackEntity)

    @Query("DELETE FROM satellite_packs WHERE packId = :packId")
    suspend fun deleteById(packId: String)
}

@Dao
interface UpdateHistoryDao {
    @Query("SELECT * FROM channel_update_history ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<ChannelUpdateHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ChannelUpdateHistoryEntity)
}
