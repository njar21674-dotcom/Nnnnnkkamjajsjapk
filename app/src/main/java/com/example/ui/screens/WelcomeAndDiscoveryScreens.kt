package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConnectionProtocol
import com.example.data.model.DiscoveredDevice
import com.example.data.model.HardwareCapabilities
import com.example.network.DiscoveryProgress
import com.example.ui.components.GlassCard

@Composable
fun WelcomeScreen(
    hardwareCaps: HardwareCapabilities,
    savedDeviceCount: Int,
    onAutoDetect: () -> Unit,
    onBrowseBrands: () -> Unit,
    onOpenRemote: () -> Unit,
    onOpenSatellite: () -> Unit,
    onOpenOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(26.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_welcome_hero),
                contentDescription = "Smart Remote Pro universal TV control hero illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC060913))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp)
            ) {
                Text(
                    text = "Smart Remote Pro",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Text(
                    text = "Universal TV, LG webOS 2.0, Offline IR & Satellite Control",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD0DCFA)
                )
            }
        }

        GlassCard(accentGlow = true) {
            Text(
                text = "Hardware Readiness (${hardwareCaps.deviceModelLabel})",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(10.dp))
            HardwareRow(
                title = "Built-in Infrared (IR) Blaster",
                detail = if (hardwareCaps.hasIrBlaster) {
                    "Detected (${hardwareCaps.irCarrierRanges.size} carrier bands ready for offline IR)"
                } else {
                    "Not present on this phone — Wi-Fi TV control active"
                },
                ok = hardwareCaps.hasIrBlaster
            )
            Spacer(Modifier.height(8.dp))
            HardwareRow(
                title = "Local Wi-Fi Network",
                detail = if (hardwareCaps.isWifiConnected) {
                    "Connected (${hardwareCaps.localIpAddress ?: "LAN ready"})"
                } else {
                    "Disconnected — connect to TV Wi-Fi or use IR"
                },
                ok = hardwareCaps.isWifiConnected
            )
            if (!hardwareCaps.hasIrBlaster) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "No IR hardware detected (e.g. Samsung Galaxy A06). Wi-Fi pairing works seamlessly with LG webOS 2.0 (LF631V), Samsung Tizen, Roku, Sony & Enigma2.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Button(
            onClick = onAutoDetect,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("welcome_auto_detect_button")
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Automatic TV Detection")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onBrowseBrands,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("welcome_brands_button")
            ) {
                Icon(Icons.Default.Tv, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Select Brand")
            }
            FilledTonalButton(
                onClick = onOpenRemote,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("welcome_remote_button")
            ) {
                Icon(Icons.Default.SettingsRemote, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (savedDeviceCount > 0) "Open Remote" else "Remote UI")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenSatellite,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("welcome_satellite_button")
            ) {
                Icon(Icons.Default.SatelliteAlt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Satellite Hub")
            }
            OutlinedButton(
                onClick = onOpenOffline,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("welcome_offline_button")
            ) {
                Icon(Icons.Default.DownloadForOffline, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Offline Packs")
            }
        }
    }
}

@Composable
private fun HardwareRow(title: String, detail: String, ok: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Info,
            contentDescription = null,
            tint = if (ok) Color(0xFF00E676) else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun DeviceDiscoveryScreen(
    hardwareCaps: HardwareCapabilities,
    discoveryState: DiscoveryProgress,
    onStartScan: () -> Unit,
    onManualIpProbe: (String, (DiscoveredDevice?) -> Unit) -> Unit,
    onSelectDiscovered: (DiscoveredDevice, ConnectionProtocol) -> Unit,
    onManualBrandSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    var manualIp by remember { mutableStateOf("") }
    var probeMessage by remember { mutableStateOf<String?>(null) }

    val nearbyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onStartScan()
    }

    val startScanWithPermissions: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            nearbyPermissionLauncher.launch(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            onStartScan()
        }
    }

    val spin = rememberInfiniteTransition(label = "radar_spin")
    val angle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "radar_angle"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(accentGlow = discoveryState.isScanning) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = "Radar scan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(30.dp)
                                .then(if (discoveryState.isScanning) Modifier.rotate(angle) else Modifier)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Wi-Fi Smart TV Discovery", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = discoveryState.stageMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (discoveryState.isScanning) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { discoveryState.progressFraction },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = startScanWithPermissions,
                        enabled = !discoveryState.isScanning,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("discovery_scan_button")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (discoveryState.isScanning) "Scanning..." else "Scan Local Network")
                    }
                    OutlinedButton(
                        onClick = onManualBrandSelect,
                        modifier = Modifier.testTag("discovery_manual_brand_button")
                    ) {
                        Text("Brands")
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("Direct TV IP Probe (LG LF631V / Samsung / Roku / Enigma2)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualIp,
                        onValueChange = { manualIp = it },
                        label = { Text("TV IP Address (e.g. 192.168.1.50)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("discovery_ip_input")
                    )
                    Button(
                        onClick = {
                            if (manualIp.isNotBlank()) {
                                onManualIpProbe(manualIp) { dev ->
                                    probeMessage = if (dev != null) {
                                        "Found ${dev.friendlyName} (${dev.supportedProtocols.joinToString { it.shortBadge }})"
                                    } else {
                                        "No supported TV service responded at $manualIp"
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("discovery_probe_ip_button")
                    ) {
                        Text("Probe")
                    }
                }
                probeMessage?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (discoveryState.devices.isEmpty() && !discoveryState.isScanning) {
            item {
                GlassCard {
                    Text("No Smart TVs Detected Yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (!hardwareCaps.isWifiConnected) {
                            "Connect your phone to the same Wi-Fi network as your TV, or select your TV brand manually for Offline IR."
                        } else {
                            "Tap 'Scan Local Network' to run SSDP, mDNS, and port checks (including LG webOS 2.0 port 3000), or enter your TV's IP above."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(discoveryState.devices, key = { it.id }) { dev ->
                DiscoveredDeviceCard(device = dev, onPair = onSelectDiscovered)
            }
        }
    }
}

@Composable
private fun DiscoveredDeviceCard(
    device: DiscoveredDevice,
    onPair: (DiscoveredDevice, ConnectionProtocol) -> Unit
) {
    val primaryProtocol = device.supportedProtocols.firstOrNull() ?: ConnectionProtocol.MANUAL_UNVERIFIED
    GlassCard(
        accentGlow = device.isLegacyWebOs2Candidate,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPair(device, primaryProtocol) }
            .testTag("discovered_device_${device.ipAddress ?: device.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Tv,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(device.friendlyName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = listOfNotNull(
                        device.brand,
                        device.model ?: "Model not reported by TV",
                        device.ipAddress
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Source: ${device.discoverySource}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            device.supportedProtocols.forEach { proto ->
                AssistChip(
                    onClick = { onPair(device, proto) },
                    label = { Text("Pair ${proto.shortBadge}") }
                )
            }
        }
    }
}

@Composable
fun AutomaticDetectionScreen(
    hardwareCaps: HardwareCapabilities,
    discoveryState: DiscoveryProgress,
    onStartScan: () -> Unit,
    onSelectDiscovered: (DiscoveredDevice, ConnectionProtocol) -> Unit,
    onFallbackBrandSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(hardwareCaps.isWifiConnected) {
        if (hardwareCaps.isWifiConnected && !discoveryState.isScanning && discoveryState.devices.isEmpty()) {
            onStartScan()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(accentGlow = true) {
                Text("Automatic TV Detection Pipeline", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                PipelineStepRow("1. Hardware IR Check", if (hardwareCaps.hasIrBlaster) "IR Blaster Available" else "No IR Blaster — Wi-Fi mode prioritized", true)
                PipelineStepRow("2. Wi-Fi Network Check", if (hardwareCaps.isWifiConnected) "Connected (${hardwareCaps.localIpAddress ?: "LAN"})" else "Wi-Fi Disconnected", hardwareCaps.isWifiConnected)
                PipelineStepRow("3. SSDP / mDNS / Port Scan", discoveryState.stageMessage, discoveryState.devices.isNotEmpty())
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onStartScan,
                        enabled = !discoveryState.isScanning && hardwareCaps.isWifiConnected,
                        modifier = Modifier.weight(1f).testTag("auto_detect_rescan_button")
                    ) {
                        if (discoveryState.isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (discoveryState.isScanning) "Detecting..." else "Re-Run Detection")
                    }
                    OutlinedButton(
                        onClick = onFallbackBrandSelection,
                        modifier = Modifier.weight(1f).testTag("auto_detect_manual_button")
                    ) {
                        Text("Manual Setup")
                    }
                }
            }
        }

        if (discoveryState.devices.isNotEmpty()) {
            items(discoveryState.devices, key = { it.id }) { dev ->
                DiscoveredDeviceCard(device = dev, onPair = onSelectDiscovered)
            }
        }
    }
}

@Composable
private fun PipelineStepRow(title: String, detail: String, activeOrOk: Boolean) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (activeOrOk) Icons.Default.CheckCircle else Icons.Default.Info,
            contentDescription = null,
            tint = if (activeOrOk) Color(0xFF00E676) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
