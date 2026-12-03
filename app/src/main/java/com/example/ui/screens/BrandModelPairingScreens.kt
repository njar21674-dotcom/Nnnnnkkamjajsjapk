package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.BrandCatalog
import com.example.data.model.BrandCategory
import com.example.data.model.ConnectionProtocol
import com.example.data.model.ConnectionStatus
import com.example.data.model.HardwareCapabilities
import com.example.data.model.RemoteCommand
import com.example.data.model.TransmissionResult
import com.example.data.model.TvBrand
import com.example.data.model.TvModelProfile
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.GlassCard

@Composable
fun BrandSelectionScreen(
    onBrandSelected: (TvBrand) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<BrandCategory?>(null) }

    val filtered = remember(query, selectedCategory) {
        BrandCatalog.brands.filter { brand ->
            val matchCat = selectedCategory == null || brand.category == selectedCategory
            val matchQuery = query.isBlank() ||
                brand.name.contains(query, ignoreCase = true) ||
                brand.compatibilityNotes.contains(query, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Search TV or Satellite Receiver Brand") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("brand_search_input")
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${BrandCatalog.brands.size})") }
                    )
                }
                BrandCategory.entries.forEach { cat ->
                    item {
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    when (cat) {
                                        BrandCategory.SMART_TV -> "Smart TVs"
                                        BrandCategory.STREAMING_OS -> "Streaming OS"
                                        BrandCategory.SATELLITE_RECEIVER -> "Satellite Receivers"
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { brand ->
            GlassCard(
                accentGlow = brand.id == "lg" || brand.id == "samsung",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onBrandSelected(brand) }
                    .testTag("brand_card_${brand.id}")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tv, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(brand.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            brand.compatibilityNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (brand.supportsWifi) {
                        AssistChip(onClick = { onBrandSelected(brand) }, label = { Text("Wi-Fi") }, leadingIcon = {
                            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                        })
                    }
                    if (brand.supportsIr) {
                        AssistChip(onClick = { onBrandSelected(brand) }, label = { Text("IR Blaster") }, leadingIcon = {
                            Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(16.dp))
                        })
                    }
                }
            }
        }
    }
}

@Composable
fun ModelSelectionScreen(
    brand: TvBrand,
    hardwareCaps: HardwareCapabilities,
    onSetupWifi: (TvBrand, TvModelProfile, ConnectionProtocol) -> Unit,
    onSetupIr: (TvBrand, TvModelProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val models = remember(brand, query) {
        brand.models.filter {
            query.isBlank() || it.modelName.contains(query, ignoreCase = true) || it.seriesYear.contains(query, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(accentGlow = true) {
                Text(brand.name, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Text(brand.compatibilityNotes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Filter ${brand.name} models") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("model_search_input")
            )
        }

        items(models, key = { it.id }) { model ->
            val wifiProtocols = model.supportedProtocols.filter { it.requiresNetwork }
            val hasIr = ConnectionProtocol.IR_BLASTER in model.supportedProtocols

            GlassCard(
                accentGlow = model.isLegacyWebOs2,
                modifier = Modifier.fillMaxWidth().testTag("model_card_${model.id}")
            ) {
                Text("${model.modelName} (${model.seriesYear})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(model.compatibilityNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (model.isLegacyWebOs2) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Dedicated LG webOS 2.0 Profile: uses ws://:3000 + LG Connect Apps (separate from modern webOS 3.5+).",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    wifiProtocols.forEach { proto ->
                        Button(
                            onClick = { onSetupWifi(brand, model, proto) },
                            modifier = Modifier.testTag("setup_wifi_${model.id}_${proto.name}")
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pair ${proto.shortBadge}")
                        }
                    }
                    if (hasIr) {
                        OutlinedButton(
                            onClick = { onSetupIr(brand, model) },
                            modifier = Modifier.testTag("setup_ir_${model.id}")
                        ) {
                            Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (hardwareCaps.hasIrBlaster) "IR Setup" else "IR Info")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WiFiPairingScreen(
    brand: TvBrand,
    model: TvModelProfile,
    initialProtocol: ConnectionProtocol,
    initialIp: String,
    connectionStatus: ConnectionStatus,
    testMessage: String?,
    onConnectAndPair: (ConnectionProtocol, String, String?, String?) -> Unit,
    onTestConnection: () -> Unit,
    onSendWakeOnLan: (String) -> Unit,
    onOpenRemote: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedProtocol by remember { mutableStateOf(initialProtocol) }
    var ipAddress by remember { mutableStateOf(initialIp) }
    var macAddress by remember { mutableStateOf("") }
    var pskOrToken by remember { mutableStateOf("") }

    val availableWifiProtocols = remember(model) {
        model.supportedProtocols.filter { it.requiresNetwork }.ifEmpty { listOf(initialProtocol) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(accentGlow = true) {
                Text("Wi-Fi Pairing: ${model.modelName}", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                ConnectionStatusBadge(status = connectionStatus)
                if (selectedProtocol == ConnectionProtocol.LG_WEBOS_2_LEGACY) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "LG LF631V / webOS 2.0 Setup:\n1. On TV: Settings > Network > LG Connect Apps -> ON.\n2. Ensure phone & TV share the same Wi-Fi router.\n3. Tap Connect & Pair, then select YES / OK on the TV prompt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            GlassCard {
                Text("Protocol", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableWifiProtocols) { proto ->
                        FilterChip(
                            selected = selectedProtocol == proto,
                            onClick = { selectedProtocol = proto },
                            label = { Text(proto.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = ipAddress,
                    onValueChange = { ipAddress = it },
                    label = { Text("TV / Receiver IP Address") },
                    placeholder = { Text("192.168.1.50") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pairing_ip_input")
                )

                if (selectedProtocol == ConnectionProtocol.SONY_BRAVIA_IRCC) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pskOrToken,
                        onValueChange = { pskOrToken = it },
                        label = { Text("Sony Pre-Shared Key (PSK)") },
                        placeholder = { Text("0000") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pairing_psk_input")
                    )
                }

                if (selectedProtocol == ConnectionProtocol.LG_WEBOS_2_LEGACY || selectedProtocol == ConnectionProtocol.LG_WEBOS_MODERN) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = macAddress,
                        onValueChange = { macAddress = it },
                        label = { Text("Optional TV MAC Address (for Wake-on-LAN)") },
                        placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pairing_mac_input")
                    )
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        onConnectAndPair(
                            selectedProtocol,
                            ipAddress.trim(),
                            macAddress.trim().takeIf { it.isNotBlank() },
                            pskOrToken.trim().takeIf { it.isNotBlank() }
                        )
                    },
                    enabled = ipAddress.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pairing_connect_button")
                ) {
                    Text("Connect & Pair")
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onTestConnection,
                        modifier = Modifier.weight(1f).testTag("pairing_test_button")
                    ) {
                        Text("Test Connection")
                    }
                    if (macAddress.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onSendWakeOnLan(macAddress) },
                            modifier = Modifier.weight(1f).testTag("pairing_wol_button")
                        ) {
                            Text("Wake-on-LAN")
                        }
                    }
                }

                testMessage?.let { msg ->
                    Spacer(Modifier.height(10.dp))
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }

                if (connectionStatus is ConnectionStatus.ConnectedVerified) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenRemote,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pairing_open_remote_button")
                    ) {
                        Text("Open Remote Control")
                    }
                }
            }
        }
    }
}

@Composable
fun IrSetupScreen(
    brand: TvBrand,
    model: TvModelProfile,
    hardwareCaps: HardwareCapabilities,
    onTestIrCommand: (String, RemoteCommand, (TransmissionResult) -> Unit) -> Unit,
    onSaveIrProfile: () -> Unit,
    onSwitchToWifi: () -> Unit,
    modifier: Modifier = Modifier
) {
    var testStatus by remember { mutableStateOf<String?>(null) }
    val packId = model.irPackId ?: brand.irPackId ?: "ir_lg_nec"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(accentGlow = hardwareCaps.hasIrBlaster) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (hardwareCaps.hasIrBlaster) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = if (hardwareCaps.hasIrBlaster) Color(0xFF00E676) else Color(0xFFFF9100),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Infrared (IR) Setup: ${brand.name}", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (hardwareCaps.hasIrBlaster) {
                                "Built-in IR Blaster detected on ${hardwareCaps.deviceModelLabel}"
                            } else {
                                "Infrared Blaster Not Available on ${hardwareCaps.deviceModelLabel}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!hardwareCaps.hasIrBlaster) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Your phone does not include an infrared emitter LED (e.g., Samsung Galaxy A06). You can still control compatible Smart TVs (including LG webOS 2.0 LF631V, Samsung Tizen, Roku, Sony, and Enigma2) over Wi-Fi.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    if (brand.supportsWifi) {
                        Button(
                            onClick = onSwitchToWifi,
                            modifier = Modifier.fillMaxWidth().testTag("ir_switch_to_wifi_button")
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Use Wi-Fi Pairing Instead")
                        }
                    }
                }
            }
        }

        if (hardwareCaps.hasIrBlaster) {
            item {
                GlassCard {
                    Text("Test IR Commands (${model.modelName})", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Point the top of your phone at the TV and press Test Power or Volume+.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onTestIrCommand(packId, RemoteCommand.POWER) { res ->
                                    testStatus = when (res) {
                                        is TransmissionResult.Success -> res.detail
                                        is TransmissionResult.NoIrHardware -> "No IR hardware"
                                        is TransmissionResult.Failed -> res.error
                                        else -> "Command unavailable"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("ir_test_power_button")
                        ) {
                            Icon(Icons.Default.PowerSettingsNew, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Test Power")
                        }
                        OutlinedButton(
                            onClick = {
                                onTestIrCommand(packId, RemoteCommand.VOL_UP) { res ->
                                    testStatus = when (res) {
                                        is TransmissionResult.Success -> res.detail
                                        else -> "Check IR profile"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("ir_test_vol_button")
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Test Vol+")
                        }
                    }
                    testStatus?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onSaveIrProfile,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ir_save_profile_button")
                    ) {
                        Text("Save & Open Offline IR Remote")
                    }
                }
            }
        }
    }
}
