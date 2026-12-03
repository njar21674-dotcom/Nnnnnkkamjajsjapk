package com.example.di

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.OfflinePackRepository
import com.example.data.local.PreferencesManager
import com.example.data.satellite.SatelliteFrequencyEngine
import com.example.hardware.HardwareDetector
import com.example.hardware.IrTransmitterManager
import com.example.hardware.SoundAndHapticsEngine
import com.example.network.DeviceDiscoveryEngine
import com.example.network.TvConnectionManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database = AppDatabase.getInstance(appContext)
    val preferencesManager = PreferencesManager(appContext)
    val irTransmitter = IrTransmitterManager(appContext)
    val hardwareDetector = HardwareDetector(appContext, irTransmitter)
    val soundAndHaptics = SoundAndHapticsEngine(appContext)
    val offlinePackRepository = OfflinePackRepository(
        context = appContext,
        irPackDao = database.downloadedIrPackDao(),
        satellitePackDao = database.satellitePackDao(),
        satelliteChannelDao = database.satelliteChannelDao()
    )
    val discoveryEngine = DeviceDiscoveryEngine(appContext)
    val tvConnectionManager = TvConnectionManager(
        hardwareDetector = hardwareDetector,
        irTransmitter = irTransmitter,
        offlinePackRepo = offlinePackRepository,
        savedDeviceDao = database.savedDeviceDao()
    )
    val satelliteEngine = SatelliteFrequencyEngine(
        channelDao = database.satelliteChannelDao(),
        historyDao = database.updateHistoryDao(),
        enigma2Controller = tvConnectionManager.enigma2
    )
}
