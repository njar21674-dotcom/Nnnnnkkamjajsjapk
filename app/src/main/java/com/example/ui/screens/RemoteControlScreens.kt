package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Input
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedDeviceEntity
import com.example.data.local.UserPreferences
import com.example.data.model.ConnectionProtocol
import com.example.data.model.ConnectionStatus
import com.example.data.model.RemoteCommand
import com.example.data.model.RemoteLayoutMode
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.DPadCluster
import com.example.ui.components.GlassCard
import com.example.ui.components.LedTransmissionIndicator
import com.example.ui.components.TactileRemoteButton
import com.example.ui.components.TouchpadSurface

@Composable
fun MainRemoteScreen(
    activeDevice: SavedDeviceEntity?,
    connectionStatus: ConnectionStatus,
    preferences: UserPreferences,
    isOfflineMode: Boolean,
    irPulseTick: Long,
    lastFeedback: String,
    onCommand: (RemoteCommand) -> Unit,
    onSelectLayout: (RemoteLayoutMode) -> Unit,
    onTouchpadMove: (Float, Float) -> Unit,
    onTouchpadClick: () -> Unit,
    onVoiceText: (String) -> Unit,
    onOpenLayoutPicker: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenDiscovery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glow = preferences.buttonGlowEnabled
    val anim = preferences.animationsEnabled

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onVoiceText(spoken)
            }
        }
    }

    val launchVoice: () -> Unit = {
        onCommand(RemoteCommand.MIC)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak search text for TV")
        }
        runCatching { speechLauncher.launch(intent) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Status Card
        GlassCard(accentGlow = connectionStatus is ConnectionStatus.ConnectedVerified) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).clickable { onOpenDevices() }) {
                    Text(
                        text = activeDevice?.name ?: "No Active TV Selected",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isOfflineMode) "Offline Mode Active" else activeDevice?.ipAddress ?: "Tap to choose or discover TV",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LedTransmissionIndicator(pulseTick = irPulseTick, status = connectionStatus)
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ConnectionStatusBadge(status = connectionStatus, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = if (activeDevice == null) onOpenDiscovery else onOpenDevices,
                    modifier = Modifier.testTag("remote_switch_tv_button")
                ) {
                    Text(if (activeDevice == null) "Pair TV" else "Switch TV")
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = lastFeedback,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Quick Remote Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(RemoteLayoutMode.entries) { mode ->
                    FilterChip(
                        selected = preferences.selectedLayout == mode,
                        onClick = { onSelectLayout(mode) },
                        label = { Text(mode.title.removeSuffix(" Remote")) },
                        modifier = Modifier.testTag("mode_chip_${mode.name}")
                    )
                }
            }
            IconButton(
                onClick = onOpenLayoutPicker,
                modifier = Modifier.testTag("remote_all_layouts_button")
            ) {
                Icon(Icons.Default.GridView, contentDescription = "All remote layouts")
            }
        }

        // Top Control Row: Power, Source, Mute, Voice/Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.POWER) },
                testTag = "remote_power_button",
                icon = Icons.Default.PowerSettingsNew,
                label = "PWR",
                containerColor = Color(0x33FF1744),
                contentColor = Color(0xFFFF4569),
                glowColor = Color(0xFFFF1744),
                glowEnabled = glow,
                animationsEnabled = anim,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.SOURCE) },
                testTag = "remote_source_button",
                icon = Icons.Default.Input,
                label = "INPUT",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.MUTE) },
                testTag = "remote_mute_button",
                icon = Icons.AutoMirrored.Filled.VolumeOff,
                label = "MUTE",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = launchVoice,
                testTag = "remote_mic_button",
                icon = Icons.Default.Mic,
                label = "VOICE",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
        }

        // Layout-Specific Body
        when (preferences.selectedLayout) {
            RemoteLayoutMode.MINIMAL -> {
                VolumeChannelDeck(onCommand, glow, anim)
                DPadSection(onCommand, glow, anim)
                NavRow(onCommand, glow, anim, includeExit = false)
            }

            RemoteLayoutMode.TOUCHPAD -> {
                TouchpadSurface(onMove = onTouchpadMove, onClick = onTouchpadClick)
                NavRow(onCommand, glow, anim, includeExit = true)
                VolumeChannelDeck(onCommand, glow, anim)
            }

            RemoteLayoutMode.LG_MAGIC -> {
                TouchpadSurface(onMove = onTouchpadMove, onClick = onTouchpadClick)
                DPadSection(onCommand, glow, anim)
                NavRow(onCommand, glow, anim, includeExit = true)
                VolumeChannelDeck(onCommand, glow, anim)
                ColorKeysRow(onCommand, glow, anim)
            }

            RemoteLayoutMode.NUMERIC -> {
                NumericKeypad(onCommand, glow, anim)
                VolumeChannelDeck(onCommand, glow, anim)
                NavRow(onCommand, glow, anim, includeExit = true)
            }

            RemoteLayoutMode.MEDIA_PLAYER -> {
                MediaTransportDeck(onCommand, glow, anim)
                DPadSection(onCommand, glow, anim)
                VolumeChannelDeck(onCommand, glow, anim)
            }

            RemoteLayoutMode.ANDROID_TV -> {
                DPadSection(onCommand, glow, anim)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactileRemoteButton(
                        onClick = { onCommand(RemoteCommand.BACK) },
                        testTag = "remote_back_button",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        label = "BACK",
                        glowEnabled = glow,
                        animationsEnabled = anim,
                        modifier = Modifier.weight(1f)
                    )
                    TactileRemoteButton(
                        onClick = { onCommand(RemoteCommand.HOME) },
                        testTag = "remote_home_button",
                        icon = Icons.Default.Home,
                        label = "HOME",
                        glowEnabled = glow,
                        animationsEnabled = anim,
                        modifier = Modifier.weight(1f)
                    )
                    TactileRemoteButton(
                        onClick = { onCommand(RemoteCommand.SETTINGS) },
                        testTag = "remote_settings_button",
                        icon = Icons.Default.Settings,
                        label = "SET",
                        glowEnabled = glow,
                        animationsEnabled = anim,
                        modifier = Modifier.weight(1f)
                    )
                }
                VolumeChannelDeck(onCommand, glow, anim)
                MediaTransportDeck(onCommand, glow, anim)
            }

            RemoteLayoutMode.SAMSUNG, RemoteLayoutMode.SMART_TV, RemoteLayoutMode.CLASSIC -> {
                VolumeChannelDeck(onCommand, glow, anim)
                DPadSection(onCommand, glow, anim)
                NavRow(onCommand, glow, anim, includeExit = true)
                if (preferences.selectedLayout == RemoteLayoutMode.CLASSIC) {
                    NumericKeypad(onCommand, glow, anim)
                }
                MediaTransportDeck(onCommand, glow, anim)
                InfoGuideRow(onCommand, glow, anim)
                ColorKeysRow(onCommand, glow, anim)
            }
        }
    }
}

@Composable
private fun VolumeChannelDeck(
    onCommand: (RemoteCommand) -> Unit,
    glow: Boolean,
    anim: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Volume Rocker
        GlassCard(modifier = Modifier.weight(1f)) {
            Text("VOLUME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TactileRemoteButton(
                    onClick = { onCommand(RemoteCommand.VOL_DOWN) },
                    testTag = "remote_vol_down_button",
                    label = "VOL -",
                    repeatOnLongPress = true,
                    glowEnabled = glow,
                    animationsEnabled = anim,
                    modifier = Modifier.weight(1f)
                )
                TactileRemoteButton(
                    onClick = { onCommand(RemoteCommand.VOL_UP) },
                    testTag = "remote_vol_up_button",
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    label = "+",
                    repeatOnLongPress = true,
                    glowEnabled = glow,
                    animationsEnabled = anim,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Channel Rocker
        GlassCard(modifier = Modifier.weight(1f)) {
            Text("CHANNEL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TactileRemoteButton(
                    onClick = { onCommand(RemoteCommand.CH_DOWN) },
                    testTag = "remote_ch_down_button",
                    icon = Icons.Default.KeyboardArrowDown,
                    label = "CH-",
                    repeatOnLongPress = true,
                    glowEnabled = glow,
                    animationsEnabled = anim,
                    modifier = Modifier.weight(1f)
                )
                TactileRemoteButton(
                    onClick = { onCommand(RemoteCommand.CH_UP) },
                    testTag = "remote_ch_up_button",
                    icon = Icons.Default.KeyboardArrowUp,
                    label = "CH+",
                    repeatOnLongPress = true,
                    glowEnabled = glow,
                    animationsEnabled = anim,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DPadSection(
    onCommand: (RemoteCommand) -> Unit,
    glow: Boolean,
    anim: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        DPadCluster(
            onUp = { onCommand(RemoteCommand.UP) },
            onDown = { onCommand(RemoteCommand.DOWN) },
            onLeft = { onCommand(RemoteCommand.LEFT) },
            onRight = { onCommand(RemoteCommand.RIGHT) },
            onOk = { onCommand(RemoteCommand.OK) },
            glowEnabled = glow,
            animationsEnabled = anim
        )
    }
}

@Composable
private fun NavRow(
    onCommand: (RemoteCommand) -> Unit,
    glow: Boolean,
    anim: Boolean,
    includeExit: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TactileRemoteButton(
            onClick = { onCommand(RemoteCommand.BACK) },
            testTag = "remote_back_button",
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            label = "BACK",
            glowEnabled = glow,
            animationsEnabled = anim,
            modifier = Modifier.weight(1f)
        )
        TactileRemoteButton(
            onClick = { onCommand(RemoteCommand.HOME) },
            testTag = "remote_home_button",
            icon = Icons.Default.Home,
            label = "HOME",
            glowEnabled = glow,
            animationsEnabled = anim,
            modifier = Modifier.weight(1f)
        )
        TactileRemoteButton(
            onClick = { onCommand(RemoteCommand.MENU) },
            testTag = "remote_menu_button",
            icon = Icons.Default.Menu,
            label = "MENU",
            glowEnabled = glow,
            animationsEnabled = anim,
            modifier = Modifier.weight(1f)
        )
        if (includeExit) {
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.EXIT) },
                testTag = "remote_exit_button",
                icon = Icons.Default.ExitToApp,
                label = "EXIT",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NumericKeypad(
    onCommand: (RemoteCommand) -> Unit,
    glow: Boolean,
    anim: Boolean
) {
    val rows = listOf(
        listOf(RemoteCommand.NUM_1, RemoteCommand.NUM_2, RemoteCommand.NUM_3),
        listOf(RemoteCommand.NUM_4, RemoteCommand.NUM_5, RemoteCommand.NUM_6),
        listOf(RemoteCommand.NUM_7, RemoteCommand.NUM_8, RemoteCommand.NUM_9)
    )
    GlassCard {
        rows.forEachIndexed { idx, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { cmd ->
                    TactileRemoteButton(
                        onClick = { onCommand(cmd) },
                        testTag = "remote_num_${cmd.shortLabel}",
                        label = cmd.shortLabel,
                        glowEnabled = glow,
                        animationsEnabled = anim,
                        minHeight = 48.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (idx < rows.lastIndex) Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.GUIDE) },
                testTag = "remote_guide_button",
                label = "GUIDE",
                glowEnabled = glow,
                animationsEnabled = anim,
                minHeight = 48.dp,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.NUM_0) },
                testTag = "remote_num_0",
                label = "0",
                glowEnabled = glow,
                animationsEnabled = anim,
                minHeight = 48.dp,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.INFO) },
                testTag = "remote_info_button",
                label = "INFO",
                glowEnabled = glow,
                animationsEnabled = anim,
                minHeight = 48.dp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MediaTransportDeck(
    onCommand: (RemoteCommand) -> Unit,
    glow: Boolean,
    anim: Boolean
) {
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.PREVIOUS) },
                testTag = "remote_prev_button",
                icon = Icons.Default.SkipPrevious,
                contentDescription = "Previous",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.REWIND) },
                testTag = "remote_rew_button",
                icon = Icons.Default.FastRewind,
                contentDescription = "Rewind",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.PLAY) },
                testTag = "remote_play_button",
                icon = Icons.Default.PlayArrow,
                contentDescription = "Play",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.PAUSE) },
                testTag = "remote_pause_button",
                icon = Icons.Default.Pause,
                contentDescription = "Pause",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.STOP) },
                testTag = "remote_stop_button",
                icon = Icons.Default.Stop,
                contentDescription = "Stop",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.FAST_FORWARD) },
                testTag = "remote_ff_button",
                icon = Icons.Default.FastForward,
                contentDescription = "Fast Forward",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(RemoteCommand.NEXT) },
                testTag = "remote_next_button",
                icon = Icons.Default.SkipNext,
                contentDescription = "Next",
                glowEnabled = glow,
                animationsEnabled = anim,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun InfoGuideRow(
    onCommand: (RemoteCommand) -> Unit,
    glow: Boolean,
    anim: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TactileRemoteButton(
            onClick = { onCommand(RemoteCommand.SETTINGS) },
            testTag = "remote_settings_btn",
            icon = Icons.Default.Settings,
            label = "SET",
            glowEnabled = glow,
            animationsEnabled = anim,
            modifier = Modifier.weight(1f)
        )
        TactileRemoteButton(
            onClick = { onCommand(RemoteCommand.SUBTITLE) },
            testTag = "remote_subtitle_btn",
            icon = Icons.Default.ClosedCaption,
            label = "SUB",
            glowEnabled = glow,
            animationsEnabled = anim,
            modifier = Modifier.weight(1f)
        )
        TactileRemoteButton(
            onClick = { onCommand(RemoteCommand.INFO) },
            testTag = "remote_info_btn",
            icon = Icons.Default.Info,
            label = "INFO",
            glowEnabled = glow,
            animationsEnabled = anim,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ColorKeysRow(
    onCommand: (RemoteCommand) -> Unit,
    glow: Boolean,
    anim: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val colorBtns = listOf(
            Triple(RemoteCommand.RED, Color(0xFFFF1744), "remote_red_btn"),
            Triple(RemoteCommand.GREEN, Color(0xFF00E676), "remote_green_btn"),
            Triple(RemoteCommand.YELLOW, Color(0xFFFFC400), "remote_yellow_btn"),
            Triple(RemoteCommand.BLUE, Color(0xFF2979FF), "remote_blue_btn")
        )
        colorBtns.forEach { (cmd, col, tag) ->
            TactileRemoteButton(
                onClick = { onCommand(cmd) },
                testTag = tag,
                label = cmd.label,
                containerColor = col.copy(alpha = 0.22f),
                contentColor = col,
                glowColor = col,
                glowEnabled = glow,
                animationsEnabled = anim,
                minHeight = 48.dp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun RemoteLayoutSelectionScreen(
    selectedLayout: RemoteLayoutMode,
    onSelectLayout: (RemoteLayoutMode) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(RemoteLayoutMode.entries) { mode ->
            val isSelected = mode == selectedLayout
            GlassCard(
                accentGlow = isSelected,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectLayout(mode) }
                    .testTag("layout_option_${mode.name}")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mode.title, style = MaterialTheme.typography.titleMedium)
                        Text(mode.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isSelected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Selected layout", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun MyDevicesScreen(
    devices: List<SavedDeviceEntity>,
    activeDeviceId: String?,
    testMessage: String?,
    onConnect: (SavedDeviceEntity) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onTestConnection: () -> Unit,
    onAddDevice: () -> Unit,
    modifier: Modifier = Modifier
) {
    var renameTarget by remember { mutableStateOf<SavedDeviceEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var infoTarget by remember { mutableStateOf<SavedDeviceEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Saved TVs & Receivers", style = MaterialTheme.typography.headlineSmall)
                Button(onClick = onAddDevice, modifier = Modifier.testTag("my_devices_add_button")) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add TV")
                }
            }
        }

        testMessage?.let { msg ->
            item {
                GlassCard(accentGlow = true) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (devices.isEmpty()) {
            item {
                GlassCard {
                    Text("No Saved Devices", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tap Add TV to automatically detect Smart TVs on Wi-Fi (including LG LF631V webOS 2.0) or configure an IR remote profile.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(devices, key = { it.id }) { dev ->
                val isActive = dev.id == activeDeviceId
                val proto = runCatching { ConnectionProtocol.valueOf(dev.protocolName) }.getOrNull()
                GlassCard(accentGlow = isActive) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tv, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dev.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${dev.brandName} • ${proto?.shortBadge ?: dev.protocolName} ${dev.ipAddress?.let { "• $it" } ?: ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isActive) {
                            Surface(shape = RoundedCornerShape(50), color = Color(0x2200E676)) {
                                Text(
                                    "ACTIVE",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF00E676)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onConnect(dev) }, modifier = Modifier.weight(1f)) {
                            Text(if (isActive) "Reconnect" else "Connect")
                        }
                        if (isActive) {
                            OutlinedButton(onClick = onTestConnection) {
                                Text("Test")
                            }
                        }
                        IconButton(onClick = { infoTarget = dev }) {
                            Icon(Icons.Default.Info, contentDescription = "Connection info")
                        }
                        IconButton(onClick = {
                            renameTarget = dev
                            renameText = dev.name
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename device")
                        }
                        IconButton(onClick = { onDelete(dev.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete device", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Device") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Device Label") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameText.isNotBlank()) onRename(target.id, renameText)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    infoTarget?.let { dev ->
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            title = { Text(dev.name) },
            text = {
                Text(
                    "Brand: ${dev.brandName}\n" +
                        "Model: ${dev.modelName}\n" +
                        "Protocol: ${dev.protocolName}\n" +
                        "IP: ${dev.ipAddress ?: "N/A (IR)"}\n" +
                        "Port: ${dev.port}\n" +
                        "Paired Client Key: ${if (dev.clientKey.isNullOrBlank()) "None" else "Saved"}\n" +
                        "IR Pack: ${dev.irPackId ?: "None"}"
                )
            },
            confirmButton = {
                TextButton(onClick = { infoTarget = null }) { Text("Close") }
            }
        )
    }
}
