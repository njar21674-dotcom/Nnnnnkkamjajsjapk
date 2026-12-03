package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.BaselineSatelliteCatalog
import com.example.data.catalog.BrandCatalog
import com.example.data.local.AccentPreset
import com.example.data.local.DownloadedIrPackEntity
import com.example.data.local.SatellitePackEntity
import com.example.data.local.StorageStats
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.model.HardwareCapabilities
import com.example.data.model.IrProfilePack
import com.example.hardware.SoundEffectType
import com.example.ui.components.GlassCard
import kotlin.math.roundToInt

@Composable
fun SettingsHubScreen(
    preferences: UserPreferences,
    isEffectiveOffline: Boolean,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings & Tools", style = MaterialTheme.typography.headlineSmall)
        }
        val items = listOf(
            Triple("Remote Customization", "Themes, AMOLED black, 7 accent colors & glow", Icons.Default.Palette to "customization"),
            Triple("Sound & Animations", "Tactile click audio, volume slider & haptics", Icons.Default.VolumeUp to "sound_settings"),
            Triple("Download Remote Database", "Compressed IR & satellite transponder packages", Icons.Default.CloudDownload to "download_database"),
            Triple("Offline Mode & Storage", if (isEffectiveOffline) "Offline Mode Active" else "Manage offline packs & local storage", Icons.Default.WifiOff to "offline_downloads"),
            Triple("Data Saver & Battery", "Wi-Fi-only downloads & low-data mode", Icons.Default.DataSaverOn to "data_saver"),
            Triple("Help & Compatibility", "IR vs Wi-Fi matrix, LG webOS 2.0 & Galaxy A06 guide", Icons.Default.HelpOutline to "help"),
            Triple("About Smart Remote Pro", "Protocols, architecture & APK build notes", Icons.Default.Info to "about")
        )
        items(items) { (title, sub, iconRoute) ->
            val (icon, route) = iconRoute
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(route) }
                    .testTag("settings_item_$route")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadDatabaseScreen(
    downloadedIrPacks: List<DownloadedIrPackEntity>,
    downloadedSatPacks: List<SatellitePackEntity>,
    storageStats: StorageStats,
    onDownloadIrPack: (IrProfilePack) -> Unit,
    onDownloadSatPack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val installedIrIds = downloadedIrPacks.map { it.packId }.toSet()
    val installedSatIds = downloadedSatPacks.map { it.packId }.toSet()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StorageBannerCard(storageStats)
        }
        item {
            Text("IR Remote Brand Packages (GZIP Compressed)", style = MaterialTheme.typography.titleLarge)
        }
        items(BrandCatalog.irPacks, key = { it.packId }) { pack ->
            val installed = pack.packId in installedIrIds
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pack.brandName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${pack.modelRange} • ${pack.protocol.displayName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Package size: ${formatBytes(pack.compressedSizeBytes.toLong())} (${pack.commands.size} commands)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (installed) {
                        Icon(Icons.Default.DownloadDone, contentDescription = "Downloaded", tint = Color(0xFF00E676))
                    } else {
                        Button(
                            onClick = { onDownloadIrPack(pack) },
                            modifier = Modifier.testTag("download_ir_${pack.packId}")
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Satellite Frequency Packs", style = MaterialTheme.typography.titleLarge)
        }
        items(BaselineSatelliteCatalog.satellites, key = { it.id }) { sat ->
            val installed = sat.id in installedSatIds
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${sat.name} (${sat.orbitalPosition})", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${sat.region} • Size: ${formatBytes(sat.packSizeBytes.toLong())}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (installed) {
                        Icon(Icons.Default.DownloadDone, contentDescription = "Downloaded", tint = Color(0xFF00E676))
                    } else {
                        Button(
                            onClick = { onDownloadSatPack(sat.id) },
                            modifier = Modifier.testTag("download_sat_${sat.id}")
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineDownloadsScreen(
    preferences: UserPreferences,
    isEffectiveOffline: Boolean,
    hardwareCaps: HardwareCapabilities,
    downloadedIrPacks: List<DownloadedIrPackEntity>,
    downloadedSatPacks: List<SatellitePackEntity>,
    storageStats: StorageStats,
    onToggleForcedOffline: (Boolean) -> Unit,
    onDeleteIrPack: (String) -> Unit,
    onDeleteSatPack: (String) -> Unit,
    onOpenDownloadDatabase: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(accentGlow = isEffectiveOffline) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dedicated Offline Mode", style = MaterialTheme.typography.titleLarge)
                        Text(
                            when {
                                !hardwareCaps.isInternetAvailable -> "Auto-switched to Offline Mode (no internet detected). IR control & cached frequencies remain ready."
                                preferences.offlineModeForced -> "Forced Offline Mode: blocks all background/online requests."
                                else -> "Online features ready; IR works offline anytime."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.offlineModeForced,
                        onCheckedChange = onToggleForcedOffline,
                        modifier = Modifier.testTag("offline_mode_switch")
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenDownloadDatabase,
                    modifier = Modifier.fillMaxWidth().testTag("offline_add_packs_button")
                ) {
                    Text("Download Additional Brand & Satellite Packs")
                }
            }
        }

        item { StorageBannerCard(storageStats) }

        item {
            Text("Installed Offline IR Profiles (${downloadedIrPacks.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(downloadedIrPacks, key = { it.packId }) { pack ->
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pack.brandName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${pack.protocolName} • ${pack.commandCount} keys • ${formatBytes(pack.compressedBytes)} compressed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDeleteIrPack(pack.packId) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete pack", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            Text("Installed Satellite Databases (${downloadedSatPacks.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(downloadedSatPacks, key = { it.packId }) { sat ->
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${sat.satelliteName} (${sat.orbitalPosition})", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${sat.channelCount} channels • ${formatBytes(sat.compressedBytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDeleteSatPack(sat.packId) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete satellite pack", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageBannerCard(storageStats: StorageStats) {
    val freeGb = storageStats.availableBytes / (1024.0 * 1024.0 * 1024.0)
    val usedFraction = if (storageStats.totalBytes > 0) {
        ((storageStats.totalBytes - storageStats.availableBytes).toFloat() / storageStats.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Local Storage", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Available: ${"%.2f".format(freeGb)} GB • Packs used: ${formatBytes(storageStats.usedByPacksBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(progress = { usedFraction }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun RemoteCustomizationScreen(
    preferences: UserPreferences,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetButtonGlow: (Boolean) -> Unit,
    onSetAnimations: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard {
                Text("Display Theme", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ThemeMode.entries) { mode ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_chip_${mode.name}")
                        )
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("Accent Color", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(AccentPreset.entries) { preset ->
                        val selected = preferences.accentPreset == preset
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.hex))
                                    .then(
                                        if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { onSetAccentPreset(preset) }
                                    .testTag("accent_${preset.name}")
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(preset.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item {
            GlassCard {
                ToggleRow("Glowing Button Feedback", "Dynamic neon edge glow on press", preferences.buttonGlowEnabled, onSetButtonGlow)
                Spacer(Modifier.height(10.dp))
                ToggleRow("Smooth Press Animations", "Spring button physics & LED pulse", preferences.animationsEnabled, onSetAnimations)
            }
        }
    }
}

@Composable
fun SoundAndAnimationSettingsScreen(
    preferences: UserPreferences,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetSoundVolume: (Float) -> Unit,
    onSetVibration: (Boolean) -> Unit,
    onSetAnimations: (Boolean) -> Unit,
    onPreviewSound: (SoundEffectType) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard {
                ToggleRow("Button Sound Effects", "Tactile audio feedback on remote press", preferences.soundEnabled, onSetSoundEnabled)
                Spacer(Modifier.height(12.dp))
                Text("Sound Effect Volume: ${(preferences.soundVolume * 100).roundToInt()}%", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = preferences.soundVolume,
                    onValueChange = onSetSoundVolume,
                    valueRange = 0f..1f
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow("Vibration / Haptic Feedback", "Subtle tactile click pulse", preferences.vibrationEnabled, onSetVibration)
                Spacer(Modifier.height(8.dp))
                ToggleRow("Visual Animations", "Spring buttons & LED emitter pulse", preferences.animationsEnabled, onSetAnimations)
            }
        }

        item {
            GlassCard {
                Text("Audition Sound Effects", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                SoundEffectType.entries.forEach { effect ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(effect.label, style = MaterialTheme.typography.bodyLarge)
                        OutlinedButton(onClick = { onPreviewSound(effect) }) {
                            Text("Play")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DataSaverSettingsScreen(
    preferences: UserPreferences,
    onSetDataSaver: (Boolean) -> Unit,
    onSetWifiOnly: (Boolean) -> Unit,
    onSetAutoReconnect: (Boolean) -> Unit,
    onSetBatteryOpt: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                ToggleRow("Low-Data Mode", "Avoid unnecessary network checks & use cached DBs", preferences.dataSaverEnabled, onSetDataSaver)
                Spacer(Modifier.height(12.dp))
                ToggleRow("Wi-Fi Only Database Downloads", "Block remote/satellite pack downloads on mobile data", preferences.wifiOnlyDownloads, onSetWifiOnly)
                Spacer(Modifier.height(12.dp))
                ToggleRow("Auto-Reconnect Last TV", "Reconnect automatically when opening Remote", preferences.autoReconnect, onSetAutoReconnect)
                Spacer(Modifier.height(12.dp))
                ToggleRow("Battery Optimization Mode", "Reduce background discovery intervals", preferences.batteryOptimizationMode, onSetBatteryOpt)
            }
        }
    }
}

@Composable
fun HelpAndTroubleshootingScreen(
    hardwareCaps: HardwareCapabilities,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(accentGlow = true) {
                Text("Hardware & Protocol Compatibility", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Phone Detected: ${hardwareCaps.deviceModelLabel}\n" +
                        "IR Blaster: ${if (hardwareCaps.hasIrBlaster) "Present" else "Not present"}\n" +
                        "Wi-Fi LAN: ${if (hardwareCaps.isWifiConnected) "Connected (${hardwareCaps.localIpAddress})" else "Disconnected"}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        item {
            GlassCard {
                Text("LG LF631V & Legacy webOS 2.0 Guide", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "• Older LG webOS 2.0 TVs (like the LF631V) use SSAP WebSocket on port 3000 (ws://), which is separate from modern webOS 3.5+ (wss:// port 3001).\n" +
                        "• On your LG TV, open Settings > Network > LG Connect Apps and set it to ON.\n" +
                        "• Works on Wi-Fi-only phones such as Samsung Galaxy A06 without needing an IR blaster.\n" +
                        "• Note: When turned off, webOS 2.0 disables Wi-Fi unless Mobile TV On / Wake-on-LAN is supported.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            GlassCard {
                Text("Infrared (IR) vs Wi-Fi Control", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "• Offline IR Control works without internet or Wi-Fi, but strictly requires a built-in Android IR blaster (ConsumerIrManager).\n" +
                        "• Wi-Fi Control works on phones without IR (e.g. Galaxy A06) over the same local router with LG webOS, Samsung Tizen, Roku ECP, Sony Bravia IP, and Enigma2 receivers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            GlassCard {
                Text("Satellite Receiver Compatibility", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "• Network Receivers (Enigma2 / OpenWebif / Vu+ / Dreambox): support live SNR/AGC signal reading, real channel list reading, and transponder scanning.\n" +
                        "• IR-Only Satellite Receivers (Starsat, Tiger, Humax, Strong): support IR menu navigation and phone frequency lookup, but cannot send channel lists or tuner lock values back over one-way IR.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(accentGlow = true) {
                Text("Smart Remote Pro", style = MaterialTheme.typography.headlineSmall)
                Text("Version 1.0 • Universal TV & Satellite Controller", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Built with Kotlin, Jetpack Compose Material 3, Room offline persistence, DataStore preferences, ConsumerIrManager, SSDP/mDNS discovery, LG webOS 2.0 SSAP, Samsung Tizen WS, Roku ECP, Sony IRCC, and Enigma2 OpenWebif.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        item {
            GlassCard {
                Text("Offline-First & Honest Hardware Reporting", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "No account required. IR profiles and satellite frequency databases are GZIP-compressed and stored locally. Connection status and scan confirmations are reported only when verified by actual device responses.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
    }
}
