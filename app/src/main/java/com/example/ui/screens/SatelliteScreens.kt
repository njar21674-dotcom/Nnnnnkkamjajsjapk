package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.BaselineSatelliteCatalog
import com.example.data.local.ChannelUpdateHistoryEntity
import com.example.data.local.SatelliteChannelEntity
import com.example.data.local.SavedDeviceEntity
import com.example.data.model.ChannelCategory
import com.example.data.model.ConnectionProtocol
import com.example.data.model.DiffType
import com.example.data.model.FrequencyChangeItem
import com.example.data.model.Polarization
import com.example.data.model.ReceiverScanOutcome
import com.example.data.model.ReceiverSignalStatus
import com.example.data.model.RemoteCommand
import com.example.data.model.ScanMode
import com.example.data.model.TransmissionStandard
import com.example.data.model.TransponderScanRequest
import com.example.data.model.UpdateReport
import com.example.ui.ChannelSortMode
import com.example.ui.components.GlassCard
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SatelliteDashboardScreen(
    totalChannels: Int,
    favoriteCount: Int,
    activeDevice: SavedDeviceEntity?,
    isUpdatingChannels: Boolean,
    onUpdateAllChannels: () -> Unit,
    onOpenChannelList: (Boolean) -> Unit,
    onOpenScannerAndAdd: () -> Unit,
    onOpenUpdateReport: () -> Unit,
    onOpenDownloadDatabase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val receiverModeLabel = when {
        activeDevice == null -> "No satellite receiver paired — phone frequency database works offline"
        activeDevice.protocolName == ConnectionProtocol.ENIGMA2_SATELLITE.name ->
            "Network Receiver Ready: ${activeDevice.name} (${activeDevice.ipAddress})"
        else -> "IR Receiver Mode (${activeDevice.name}) — IR scan menu helper ready; DB stays local"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_satellite_banner),
                    contentDescription = "Satellite transponder manager banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD8050914))))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text("Satellite Channel Manager", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "Nilesat 7°W • Eutelsat 7°W • Arabsat Badr 26°E • Hotbird 13°E",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFBBD0FF)
                    )
                }
            }
        }

        item {
            Button(
                onClick = onUpdateAllChannels,
                enabled = !isUpdatingChannels,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("update_all_channels_button")
            ) {
                if (isUpdatingChannels) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(10.dp))
                    Text("CHECKING FREQUENCIES...")
                } else {
                    Icon(Icons.Default.Sync, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("UPDATE ALL CHANNELS", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            GlassCard(accentGlow = true) {
                Text("Receiver Integration Status", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(receiverModeLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Saved Channels: $totalChannels • Favorites: $favoriteCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardActionTile("Search New Channels", Icons.Default.Search, Modifier.weight(1f), "dash_search_channels") {
                    onOpenChannelList(false)
                }
                DashboardActionTile("Add Channel Manually", Icons.Default.AddCircle, Modifier.weight(1f), "dash_add_channel") {
                    onOpenScannerAndAdd()
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardActionTile("Scan Satellite", Icons.Default.SatelliteAlt, Modifier.weight(1f), "dash_scan_sat") {
                    onOpenScannerAndAdd()
                }
                DashboardActionTile("Update Frequencies", Icons.Default.Refresh, Modifier.weight(1f), "dash_update_freq") {
                    onUpdateAllChannels()
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardActionTile("Organize Channels", Icons.Default.Sort, Modifier.weight(1f), "dash_organize") {
                    onOpenChannelList(false)
                }
                DashboardActionTile("Favorite Channels", Icons.Default.Favorite, Modifier.weight(1f), "dash_favorites") {
                    onOpenChannelList(true)
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardActionTile("Download Channel DB", Icons.Default.CloudDownload, Modifier.weight(1f), "dash_download_db") {
                    onOpenDownloadDatabase()
                }
                DashboardActionTile("Update History", Icons.Default.History, Modifier.weight(1f), "dash_history") {
                    onOpenUpdateReport()
                }
            }
        }
    }
}

@Composable
private fun DashboardActionTile(
    title: String,
    icon: ImageVector,
    modifier: Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun SatelliteChannelsScreen(
    channels: List<SatelliteChannelEntity>,
    duplicateIds: Set<String>,
    initialFavoritesOnly: Boolean,
    onChannelClick: (String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onToggleHidden: (String, Boolean) -> Unit,
    onRenameLabel: (String, String?) -> Unit,
    onAssignGroup: (String, String) -> Unit,
    onSwapOrder: (SatelliteChannelEntity, SatelliteChannelEntity) -> Unit,
    onAddNewChannel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ChannelCategory?>(null) }
    var sortMode by remember { mutableStateOf(ChannelSortMode.NUMBER) }
    var favoritesOnly by remember { mutableStateOf(initialFavoritesOnly) }
    var showHidden by remember { mutableStateOf(false) }
    var showDuplicatesOnly by remember { mutableStateOf(false) }

    var renameTarget by remember { mutableStateOf<SatelliteChannelEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var groupTarget by remember { mutableStateOf<SatelliteChannelEntity?>(null) }
    var groupText by remember { mutableStateOf("") }

    val filtered = remember(channels, search, selectedCategory, sortMode, favoritesOnly, showHidden, showDuplicatesOnly, duplicateIds) {
        val base = channels.filter { ch ->
            val matchFav = !favoritesOnly || ch.isFavorite
            val matchHidden = showHidden || !ch.isHidden
            val matchDup = !showDuplicatesOnly || ch.id in duplicateIds
            val matchCat = selectedCategory == null || ch.categoryName == selectedCategory!!.name
            val matchQuery = search.isBlank() ||
                ch.englishName.contains(search, ignoreCase = true) ||
                ch.arabicName.contains(search, ignoreCase = true) ||
                (ch.customLabel?.contains(search, ignoreCase = true) == true) ||
                ch.frequencyMhz.toString().contains(search)
            matchFav && matchHidden && matchDup && matchCat && matchQuery
        }
        when (sortMode) {
            ChannelSortMode.NUMBER -> base.sortedWith(compareBy({ it.sortOrder }, { it.channelNumber }))
            ChannelSortMode.NAME -> base.sortedBy { it.customLabel ?: it.englishName }
            ChannelSortMode.CATEGORY -> base.sortedBy { it.categoryName }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Channel Organizer (${filtered.size})", style = MaterialTheme.typography.headlineSmall)
                Button(onClick = onAddNewChannel, modifier = Modifier.testTag("channels_add_button")) {
                    Text("ADD NEW CHANNEL")
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Search Arabic / English name or frequency") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("channels_search_input")
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = { Text("Favorites") }
                    )
                }
                item {
                    FilterChip(
                        selected = showHidden,
                        onClick = { showHidden = !showHidden },
                        label = { Text("Show Hidden") }
                    )
                }
                item {
                    FilterChip(
                        selected = showDuplicatesOnly,
                        onClick = { showDuplicatesOnly = !showDuplicatesOnly },
                        label = { Text("Duplicates (${duplicateIds.size})") }
                    )
                }
                items(ChannelSortMode.entries) { mode ->
                    FilterChip(
                        selected = sortMode == mode,
                        onClick = { sortMode = mode },
                        label = { Text("Sort: ${mode.label}") }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All Categories") }
                    )
                }
                items(ChannelCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.displayName) }
                    )
                }
            }
        }

        itemsIndexed(filtered, key = { _, item -> item.id }) { index, ch ->
            val isDup = ch.id in duplicateIds
            GlassCard(
                accentGlow = ch.isFavorite,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onChannelClick(ch.id) }
                    .testTag("channel_row_${ch.id}")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(ch.logoCode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${ch.channelNumber}. ${ch.customLabel ?: ch.englishName}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = ch.arabicName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${ch.satelliteName} • ${ch.frequencyMhz} ${ch.polarization} ${ch.symbolRate} • ${ch.quality} • ${if (ch.isEncrypted) "Encrypted" else "Free"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isDup) {
                            Text("Duplicate transponder/SID detected", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF9100))
                        }
                        if (ch.hasConflict) {
                            Text("Source conflict flagged", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    IconButton(onClick = { onToggleFavorite(ch.id, ch.isFavorite) }) {
                        Icon(
                            imageVector = if (ch.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (ch.isFavorite) Color(0xFFFF4081) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ch.customGroup != "Default") {
                        AssistChip(onClick = { groupTarget = ch; groupText = ch.customGroup }, label = { Text(ch.customGroup) })
                        Spacer(Modifier.weight(1f))
                    } else {
                        TextButton(onClick = { groupTarget = ch; groupText = ch.customGroup }) {
                            Text("Group")
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    IconButton(
                        enabled = index > 0,
                        onClick = { if (index > 0) onSwapOrder(ch, filtered[index - 1]) }
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move channel up")
                    }
                    IconButton(
                        enabled = index < filtered.lastIndex,
                        onClick = { if (index < filtered.lastIndex) onSwapOrder(ch, filtered[index + 1]) }
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move channel down")
                    }
                    IconButton(onClick = {
                        renameTarget = ch
                        renameText = ch.customLabel ?: ch.englishName
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = "Rename channel label")
                    }
                    IconButton(onClick = { onToggleHidden(ch.id, ch.isHidden) }) {
                        Icon(
                            if (ch.isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Hide/Show channel"
                        )
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Local Channel Label") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Display Label") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameLabel(target.id, renameText)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    groupTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { groupTarget = null },
            title = { Text("Assign Custom Group") },
            text = {
                OutlinedTextField(
                    value = groupText,
                    onValueChange = { groupText = it },
                    label = { Text("Group Name (e.g. Family, News)") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onAssignGroup(target.id, groupText)
                    groupTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { groupTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SatelliteChannelDetailScreen(
    channel: SatelliteChannelEntity?,
    signalStatus: ReceiverSignalStatus,
    onRefreshSignal: () -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(channel?.id) {
        onRefreshSignal()
    }

    if (channel == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Channel not found")
        }
        return
    }

    val historyEntries = remember(channel.frequencyHistoryJson) {
        runCatching {
            val arr = JSONArray(channel.frequencyHistoryJson)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                Triple(obj.optString("date"), obj.optString("freq"), obj.optString("note"))
            }
        }.getOrDefault(emptyList())
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(accentGlow = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(channel.logoCode, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${channel.channelNumber}. ${channel.customLabel ?: channel.englishName}", style = MaterialTheme.typography.headlineSmall)
                        Text(channel.arabicName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onToggleFavorite(channel.id, channel.isFavorite) }) {
                        Icon(
                            if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Toggle Favorite",
                            tint = if (channel.isFavorite) Color(0xFFFF4081) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (channel.hasConflict) {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(channel.conflictDetails ?: "Conflicting frequency reports flagged.", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("Transponder Parameters", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                DetailRow("Satellite", "${channel.satelliteName} (${channel.satelliteOrbital})")
                DetailRow("Frequency", "${channel.frequencyMhz} MHz")
                DetailRow("Polarization", channel.polarization)
                DetailRow("Symbol Rate", "${channel.symbolRate} KS/s")
                DetailRow("FEC", channel.fec)
                DetailRow("Standard / Mod", "${channel.standard} • ${channel.modulation}")
                DetailRow("Quality / Access", "${channel.quality} • ${if (channel.isEncrypted) "Encrypted" else "Free-to-Air"}")
                DetailRow("Service ID (SID)", channel.serviceId?.toString() ?: "N/A")
                DetailRow("Last Verified", channel.lastVerifiedDate)
                DetailRow("Source", channel.sourceUrl)
                DetailRow("Receiver Status", if (channel.savedOnReceiver) "Confirmed on receiver" else "Stored in phone database")
            }
        }

        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Receiver Signal Info", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onRefreshSignal) { Text("Refresh") }
                }
                if (signalStatus.isAvailable) {
                    Text("SNR: ${signalStatus.snrPercent}% • AGC: ${signalStatus.agcPercent}% • BER: ${signalStatus.ber}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { signalStatus.snrPercent / 100f }, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(signalStatus.sourceLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            GlassCard {
                Text("Frequency Change History", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                historyEntries.forEach { (date, freq, note) ->
                    Text("• $date: $freq ($note)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SatelliteScannerScreen(
    signalStatus: ReceiverSignalStatus,
    scanOutcome: ReceiverScanOutcome?,
    isScanning: Boolean,
    activeDevice: SavedDeviceEntity?,
    onRefreshSignal: () -> Unit,
    onRunScan: (TransponderScanRequest) -> Unit,
    onAddManualChannel: (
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
    ) -> Unit,
    onSendIrCommand: (RemoteCommand) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSat by remember { mutableStateOf(BaselineSatelliteCatalog.satellites.first()) }
    var englishName by remember { mutableStateOf("") }
    var arabicName by remember { mutableStateOf("") }
    var frequencyText by remember { mutableStateOf("11470") }
    var polarization by remember { mutableStateOf(Polarization.VERTICAL) }
    var symbolRateText by remember { mutableStateOf("27500") }
    var fec by remember { mutableStateOf("5/6") }
    var standard by remember { mutableStateOf(TransmissionStandard.DVB_S) }
    var category by remember { mutableStateOf(ChannelCategory.ENTERTAINMENT) }
    var scanMode by remember { mutableStateOf(ScanMode.MANUAL_FREQUENCY) }
    var isHd by remember { mutableStateOf(true) }
    var isEncrypted by remember { mutableStateOf(false) }
    var savedFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeDevice?.id) { onRefreshSignal() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(accentGlow = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Tuner Signal Meter", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onRefreshSignal) { Text("Query Receiver") }
                }
                if (signalStatus.isAvailable) {
                    Text("Signal Strength (SNR): ${signalStatus.snrPercent}%", style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(progress = { signalStatus.snrPercent / 100f }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text("Signal Quality (AGC): ${signalStatus.agcPercent}% • Lock: ${signalStatus.locked}", style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(progress = { signalStatus.agcPercent / 100f }, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(
                        signalStatus.sourceLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            GlassCard {
                Text("Add Channel & Scan Transponder", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BaselineSatelliteCatalog.satellites) { sat ->
                        FilterChip(
                            selected = selectedSat.id == sat.id,
                            onClick = { selectedSat = sat },
                            label = { Text("${sat.name.substringBefore(" ")} ${sat.orbitalPosition}") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = englishName,
                    onValueChange = { englishName = it },
                    label = { Text("Channel Name (English)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_channel_name_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = arabicName,
                    onValueChange = { arabicName = it },
                    label = { Text("Arabic Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = frequencyText,
                        onValueChange = { frequencyText = it.filter { c -> c.isDigit() } },
                        label = { Text("Freq (MHz)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("add_channel_freq_input")
                    )
                    OutlinedTextField(
                        value = symbolRateText,
                        onValueChange = { symbolRateText = it.filter { c -> c.isDigit() } },
                        label = { Text("Symbol Rate") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("add_channel_sr_input")
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Polarization.entries.forEach { pol ->
                        FilterChip(selected = polarization == pol, onClick = { polarization = pol }, label = { Text(pol.label) })
                    }
                    TransmissionStandard.entries.forEach { std ->
                        FilterChip(selected = standard == std, onClick = { standard = std }, label = { Text(std.label) })
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Auto", "2/3", "3/4", "5/6", "7/8")) { f ->
                        FilterChip(selected = fec == f, onClick = { fec = f }, label = { Text("FEC $f") })
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ChannelCategory.entries) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.displayName) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = isHd, onClick = { isHd = !isHd }, label = { Text(if (isHd) "HD" else "SD") })
                    FilterChip(selected = !isEncrypted, onClick = { isEncrypted = !isEncrypted }, label = { Text(if (isEncrypted) "Encrypted" else "Free (FTA)") })
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val freq = frequencyText.toIntOrNull() ?: 11470
                        val sr = symbolRateText.toIntOrNull() ?: 27500
                        onAddManualChannel(
                            englishName.ifBlank { "TP $freq ${polarization.code}" },
                            arabicName,
                            category,
                            selectedSat.name,
                            selectedSat.orbitalPosition,
                            freq,
                            polarization.code,
                            sr,
                            fec,
                            standard.label,
                            isHd,
                            isEncrypted,
                            null
                        )
                        savedFeedback = "Saved to phone channel database (not yet pushed to receiver)."
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_manual_channel_button")
                ) {
                    Text("Save Channel to Phone Database")
                }
                savedFeedback?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            GlassCard {
                Text("Receiver Transponder Scan", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ScanMode.entries) { mode ->
                        FilterChip(selected = scanMode == mode, onClick = { scanMode = mode }, label = { Text(mode.title) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onRunScan(
                            TransponderScanRequest(
                                satelliteName = selectedSat.name,
                                orbitalPosition = selectedSat.orbitalPosition,
                                frequencyMhz = frequencyText.toIntOrNull() ?: 11470,
                                polarization = polarization,
                                symbolRate = symbolRateText.toIntOrNull() ?: 27500,
                                fec = fec,
                                standard = standard,
                                scanMode = scanMode
                            )
                        )
                    },
                    enabled = !isScanning,
                    modifier = Modifier.fillMaxWidth().testTag("start_transponder_scan_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isScanning) "Sending Scan Command..." else "Scan Selected Transponder on Receiver")
                }

                scanOutcome?.let { outcome ->
                    Spacer(Modifier.height(10.dp))
                    Text("1. Scan command sent to receiver: ${if (outcome.commandSentToReceiver) "Yes" else "No"}", style = MaterialTheme.typography.bodyMedium)
                    Text("2. Discovered on receiver: ${outcome.discoveredChannelsCount}", style = MaterialTheme.typography.bodyMedium)
                    Text("3. Confirmed saved to receiver: ${if (outcome.savedToReceiverConfirmed) "Yes" else "No"}", style = MaterialTheme.typography.bodyMedium)
                    Text(outcome.statusMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }

                Spacer(Modifier.height(10.dp))
                Text("IR-Only Receiver Menu Navigation Helper:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSendIrCommand(RemoteCommand.SAT_MENU) }) { Text("IR Menu") }
                    OutlinedButton(onClick = { onSendIrCommand(RemoteCommand.SAT_TP_LIST) }) { Text("IR TP List") }
                    OutlinedButton(onClick = { onSendIrCommand(RemoteCommand.OK) }) { Text("IR OK") }
                }
            }
        }
    }
}

@Composable
fun SatelliteUpdateReportScreen(
    report: UpdateReport?,
    updateHistory: List<ChannelUpdateHistoryEntity>,
    applyResultMessage: String?,
    onRefreshReport: () -> Unit,
    onToggleSelectItem: (String) -> Unit,
    onApplySelected: (List<FrequencyChangeItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(accentGlow = true) {
                Text("Frequency Update Report", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                if (report == null) {
                    Text(
                        "Tap Check Frequency Updates to compare your saved channels against trusted satellite frequency lists.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onRefreshReport, modifier = Modifier.fillMaxWidth().testTag("report_check_now_button")) {
                        Text("Check Frequency Updates Now")
                    }
                } else {
                    Text(
                        "Checked: ${report.checkedAt} • Live Network: ${if (report.networkReachable) "Reachable" else "Offline Snapshot"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Sources: ${report.sourcesQueried.joinToString()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(report.receiverSyncStatus, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        applyResultMessage?.let { msg ->
            item {
                GlassCard(accentGlow = true) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF00E676))
                }
            }
        }

        if (report != null) {
            if (report.items.isEmpty()) {
                item {
                    GlassCard {
                        Text("All saved frequencies are up to date with verified sources.", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else {
                items(report.items, key = { it.id }) { item ->
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = item.selectedForApply,
                                enabled = item.diffType != DiffType.CONFLICT,
                                onCheckedChange = { onToggleSelectItem(item.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.diffType.label}: ${item.channelEnglishName}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${item.oldFrequency ?: "New"} -> ${item.newFrequency}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("Source: ${item.sourceUrl} (${item.verifiedDate})", style = MaterialTheme.typography.labelSmall)
                                item.conflictNote?.let {
                                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                item {
                    Button(
                        onClick = { onApplySelected(report.items) },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("apply_selected_updates_button")
                    ) {
                        Text("Apply Selected Updates to Phone DB")
                    }
                }
            }
        }

        item {
            Text("Update History (${updateHistory.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(updateHistory, key = { it.id }) { entry ->
            val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(entry.timestamp))
            GlassCard {
                Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(entry.summaryText, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Applied: ${entry.appliedCount} (Changed ${entry.changedCount}, Added ${entry.addedCount}, Conflicts ${entry.conflictCount})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
