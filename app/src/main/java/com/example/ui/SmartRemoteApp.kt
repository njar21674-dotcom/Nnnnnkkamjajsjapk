package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.catalog.BrandCatalog
import com.example.data.model.ConnectionProtocol
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AutomaticDetectionScreen
import com.example.ui.screens.BrandSelectionScreen
import com.example.ui.screens.DataSaverSettingsScreen
import com.example.ui.screens.DeviceDiscoveryScreen
import com.example.ui.screens.DownloadDatabaseScreen
import com.example.ui.screens.HelpAndTroubleshootingScreen
import com.example.ui.screens.IrSetupScreen
import com.example.ui.screens.MainRemoteScreen
import com.example.ui.screens.ModelSelectionScreen
import com.example.ui.screens.MyDevicesScreen
import com.example.ui.screens.OfflineDownloadsScreen
import com.example.ui.screens.RemoteCustomizationScreen
import com.example.ui.screens.RemoteLayoutSelectionScreen
import com.example.ui.screens.SatelliteChannelDetailScreen
import com.example.ui.screens.SatelliteChannelsScreen
import com.example.ui.screens.SatelliteDashboardScreen
import com.example.ui.screens.SatelliteScannerScreen
import com.example.ui.screens.SatelliteUpdateReportScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.screens.SoundAndAnimationSettingsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.screens.WiFiPairingScreen

object Routes {
    const val WELCOME = "welcome"
    const val DISCOVERY = "discovery"
    const val AUTO_DETECT = "auto_detect"
    const val BRAND_SELECTION = "brand_selection"
    const val MODEL_SELECTION = "model_selection/{brandId}"
    const val WIFI_PAIRING = "wifi_pairing/{brandId}/{modelId}/{protocolName}/{ip}"
    const val IR_SETUP = "ir_setup/{brandId}/{modelId}"
    const val REMOTE_MAIN = "remote_main"
    const val LAYOUT_SELECTION = "layout_selection"
    const val DOWNLOAD_DATABASE = "download_database"
    const val OFFLINE_DOWNLOADS = "offline_downloads"
    const val MY_DEVICES = "my_devices"
    const val CUSTOMIZATION = "customization"
    const val SOUND_SETTINGS = "sound_settings"
    const val DATA_SAVER = "data_saver"
    const val HELP = "help"
    const val ABOUT = "about"
    const val SETTINGS_HUB = "settings_hub"
    const val SATELLITE_DASHBOARD = "satellite_dashboard"
    const val SATELLITE_CHANNELS = "satellite_channels/{favOnly}"
    const val SATELLITE_DETAIL = "satellite_detail/{channelId}"
    const val SATELLITE_SCANNER = "satellite_scanner"
    const val SATELLITE_REPORT = "satellite_report"

    fun modelSelection(brandId: String) = "model_selection/$brandId"
    fun wifiPairing(brandId: String, modelId: String, protocol: ConnectionProtocol, ip: String = "none"): String {
        val safeIp = ip.ifBlank { "none" }
        return "wifi_pairing/$brandId/$modelId/${protocol.name}/$safeIp"
    }
    fun irSetup(brandId: String, modelId: String) = "ir_setup/$brandId/$modelId"
    fun satelliteChannels(favOnly: Boolean) = "satellite_channels/$favOnly"
    fun satelliteDetail(channelId: String) = "satellite_detail/$channelId"
}

private data class TopNavItem(val route: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartRemoteApp(viewModel: SmartRemoteViewModel) {
    val navController = rememberNavController()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val hardwareCaps by viewModel.hardwareCaps.collectAsStateWithLifecycle()
    val savedDevices by viewModel.savedDevices.collectAsStateWithLifecycle()
    val downloadedIrPacks by viewModel.downloadedIrPacks.collectAsStateWithLifecycle()
    val downloadedSatPacks by viewModel.downloadedSatPacks.collectAsStateWithLifecycle()
    val activeDevice by viewModel.activeDevice.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val lastFeedback by viewModel.lastTransmissionFeedback.collectAsStateWithLifecycle()
    val discoveryState by viewModel.discoveryState.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val irPulseTick by viewModel.irPulseTick.collectAsStateWithLifecycle()
    val testMessage by viewModel.testResultMessage.collectAsStateWithLifecycle()
    val isOffline by viewModel.isEffectiveOfflineMode.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val favoriteChannels by viewModel.favoriteChannels.collectAsStateWithLifecycle()
    val updateReport by viewModel.updateReport.collectAsStateWithLifecycle()
    val isUpdatingChannels by viewModel.isUpdatingChannels.collectAsStateWithLifecycle()
    val updateApplyResult by viewModel.updateApplyResult.collectAsStateWithLifecycle()
    val updateHistory by viewModel.updateHistory.collectAsStateWithLifecycle()
    val receiverSignal by viewModel.receiverSignal.collectAsStateWithLifecycle()
    val scanOutcome by viewModel.scanOutcome.collectAsStateWithLifecycle()
    val isScanningTransponder by viewModel.isScanningTransponder.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.WELCOME

    val topTabs = listOf(
        TopNavItem(Routes.REMOTE_MAIN, "Remote", Icons.Default.SettingsRemote),
        TopNavItem(Routes.MY_DEVICES, "Devices", Icons.Default.Tv),
        TopNavItem(Routes.SATELLITE_DASHBOARD, "Satellite", Icons.Default.SatelliteAlt),
        TopNavItem(Routes.OFFLINE_DOWNLOADS, "Offline", Icons.Default.DownloadForOffline),
        TopNavItem(Routes.SETTINGS_HUB, "Settings", Icons.Default.Settings)
    )
    val topTabRoutes = topTabs.map { it.route }.toSet()
    val showBack = currentRoute !in topTabRoutes && currentRoute != Routes.WELCOME

    val navigateTopTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
    ) {
        val isWide = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWide) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                ) {
                    topTabs.forEach { tab ->
                        NavigationRailItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateTopTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("rail_${tab.route}")
                        )
                    }
                }
            }

            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        ),
                        navigationIcon = {
                            if (showBack) {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.testTag("topbar_back_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            }
                        },
                        title = {
                            Text(screenTitleForRoute(currentRoute), style = MaterialTheme.typography.titleLarge)
                        },
                        actions = {
                            if (isOffline) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0x33FF9100),
                                    modifier = Modifier.padding(end = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.WifiOff, contentDescription = "Offline Mode", tint = Color(0xFFFF9100), modifier = Modifier.padding(end = 4.dp))
                                        Text("Offline", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF9100))
                                    }
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isWide) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                        ) {
                            topTabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.WELCOME
                    ) {
                        composable(Routes.WELCOME) {
                            WelcomeScreen(
                                hardwareCaps = hardwareCaps,
                                savedDeviceCount = savedDevices.size,
                                onAutoDetect = {
                                    viewModel.markOnboardingSeen()
                                    navController.navigate(Routes.AUTO_DETECT)
                                },
                                onBrowseBrands = {
                                    viewModel.markOnboardingSeen()
                                    navController.navigate(Routes.BRAND_SELECTION)
                                },
                                onOpenRemote = {
                                    viewModel.markOnboardingSeen()
                                    navigateTopTab(Routes.REMOTE_MAIN)
                                },
                                onOpenSatellite = {
                                    viewModel.markOnboardingSeen()
                                    navigateTopTab(Routes.SATELLITE_DASHBOARD)
                                },
                                onOpenOffline = {
                                    viewModel.markOnboardingSeen()
                                    navigateTopTab(Routes.OFFLINE_DOWNLOADS)
                                }
                            )
                        }

                        composable(Routes.DISCOVERY) {
                            DeviceDiscoveryScreen(
                                hardwareCaps = hardwareCaps,
                                discoveryState = discoveryState,
                                onStartScan = { viewModel.startDiscovery() },
                                onManualIpProbe = { ip, cb -> viewModel.probeManualIp(ip, cb) },
                                onSelectDiscovered = { dev, proto ->
                                    val brandMatch = BrandCatalog.brands.find {
                                        it.name.contains(dev.brand, ignoreCase = true) || it.id.equals(dev.brand, ignoreCase = true)
                                    } ?: BrandCatalog.brands.first()
                                    val modelMatch = brandMatch.models.firstOrNull() ?: BrandCatalog.brands.first().models.first()
                                    navController.navigate(
                                        Routes.wifiPairing(
                                            brandId = brandMatch.id,
                                            modelId = modelMatch.id,
                                            protocol = proto,
                                            ip = dev.ipAddress ?: "none"
                                        )
                                    )
                                },
                                onManualBrandSelect = { navController.navigate(Routes.BRAND_SELECTION) }
                            )
                        }

                        composable(Routes.AUTO_DETECT) {
                            AutomaticDetectionScreen(
                                hardwareCaps = hardwareCaps,
                                discoveryState = discoveryState,
                                onStartScan = { viewModel.startDiscovery() },
                                onSelectDiscovered = { dev, proto ->
                                    val brandMatch = BrandCatalog.brands.find {
                                        it.name.contains(dev.brand, ignoreCase = true) || it.id.equals(dev.brand, ignoreCase = true)
                                    } ?: BrandCatalog.brands.first()
                                    val modelMatch = brandMatch.models.first()
                                    navController.navigate(
                                        Routes.wifiPairing(brandMatch.id, modelMatch.id, proto, dev.ipAddress ?: "none")
                                    )
                                },
                                onFallbackBrandSelection = { navController.navigate(Routes.BRAND_SELECTION) }
                            )
                        }

                        composable(Routes.BRAND_SELECTION) {
                            BrandSelectionScreen(
                                onBrandSelected = { brand ->
                                    navController.navigate(Routes.modelSelection(brand.id))
                                }
                            )
                        }

                        composable(
                            route = Routes.MODEL_SELECTION,
                            arguments = listOf(navArgument("brandId") { type = NavType.StringType })
                        ) { entry ->
                            val brandId = entry.arguments?.getString("brandId").orEmpty()
                            val brand = BrandCatalog.findBrandById(brandId) ?: BrandCatalog.brands.first()
                            ModelSelectionScreen(
                                brand = brand,
                                hardwareCaps = hardwareCaps,
                                onSetupWifi = { b, m, proto ->
                                    navController.navigate(Routes.wifiPairing(b.id, m.id, proto))
                                },
                                onSetupIr = { b, m ->
                                    navController.navigate(Routes.irSetup(b.id, m.id))
                                }
                            )
                        }

                        composable(
                            route = Routes.WIFI_PAIRING,
                            arguments = listOf(
                                navArgument("brandId") { type = NavType.StringType },
                                navArgument("modelId") { type = NavType.StringType },
                                navArgument("protocolName") { type = NavType.StringType },
                                navArgument("ip") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val brand = BrandCatalog.findBrandById(entry.arguments?.getString("brandId").orEmpty())
                                ?: BrandCatalog.brands.first()
                            val model = brand.models.find { it.id == entry.arguments?.getString("modelId") }
                                ?: brand.models.first()
                            val proto = runCatching {
                                ConnectionProtocol.valueOf(entry.arguments?.getString("protocolName").orEmpty())
                            }.getOrDefault(ConnectionProtocol.LG_WEBOS_2_LEGACY)
                            val initialIp = entry.arguments?.getString("ip")?.takeIf { it != "none" }.orEmpty()

                            WiFiPairingScreen(
                                brand = brand,
                                model = model,
                                initialProtocol = proto,
                                initialIp = initialIp,
                                connectionStatus = connectionStatus,
                                testMessage = testMessage,
                                onConnectAndPair = { selectedProto, ip, mac, psk ->
                                    viewModel.clearTestMessage()
                                    viewModel.saveManualProfile(brand, model, selectedProto, ip, mac, psk) { _, _ -> }
                                },
                                onTestConnection = { viewModel.runConnectionTest() },
                                onSendWakeOnLan = { mac -> viewModel.sendWakeOnLan(mac) },
                                onOpenRemote = { navigateTopTab(Routes.REMOTE_MAIN) }
                            )
                        }

                        composable(
                            route = Routes.IR_SETUP,
                            arguments = listOf(
                                navArgument("brandId") { type = NavType.StringType },
                                navArgument("modelId") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val brand = BrandCatalog.findBrandById(entry.arguments?.getString("brandId").orEmpty())
                                ?: BrandCatalog.brands.first()
                            val model = brand.models.find { it.id == entry.arguments?.getString("modelId") }
                                ?: brand.models.first()

                            IrSetupScreen(
                                brand = brand,
                                model = model,
                                hardwareCaps = hardwareCaps,
                                onTestIrCommand = { packId, cmd, cb -> viewModel.testIrCommand(packId, cmd, cb) },
                                onSaveIrProfile = {
                                    viewModel.saveManualProfile(brand, model, ConnectionProtocol.IR_BLASTER, null, null, null) { _, _ ->
                                        navigateTopTab(Routes.REMOTE_MAIN)
                                    }
                                },
                                onSwitchToWifi = {
                                    val wifiProto = brand.defaultWifiProtocol ?: ConnectionProtocol.LG_WEBOS_2_LEGACY
                                    navController.navigate(Routes.wifiPairing(brand.id, model.id, wifiProto))
                                }
                            )
                        }

                        composable(Routes.REMOTE_MAIN) {
                            MainRemoteScreen(
                                activeDevice = activeDevice,
                                connectionStatus = connectionStatus,
                                preferences = prefs,
                                isOfflineMode = isOffline,
                                irPulseTick = irPulseTick,
                                lastFeedback = lastFeedback,
                                onCommand = { viewModel.sendRemoteCommand(it) },
                                onSelectLayout = { viewModel.setSelectedLayout(it) },
                                onTouchpadMove = { dx, dy -> viewModel.sendTouchpadMove(dx, dy) },
                                onTouchpadClick = { viewModel.sendTouchpadClick() },
                                onVoiceText = { viewModel.sendVoiceText(it) },
                                onOpenLayoutPicker = { navController.navigate(Routes.LAYOUT_SELECTION) },
                                onOpenDevices = { navigateTopTab(Routes.MY_DEVICES) },
                                onOpenDiscovery = { navController.navigate(Routes.DISCOVERY) }
                            )
                        }

                        composable(Routes.LAYOUT_SELECTION) {
                            RemoteLayoutSelectionScreen(
                                selectedLayout = prefs.selectedLayout,
                                onSelectLayout = {
                                    viewModel.setSelectedLayout(it)
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(Routes.DOWNLOAD_DATABASE) {
                            DownloadDatabaseScreen(
                                downloadedIrPacks = downloadedIrPacks,
                                downloadedSatPacks = downloadedSatPacks,
                                storageStats = storageStats,
                                onDownloadIrPack = { viewModel.downloadIrPack(it) },
                                onDownloadSatPack = { viewModel.downloadSatellitePack(it) }
                            )
                        }

                        composable(Routes.OFFLINE_DOWNLOADS) {
                            OfflineDownloadsScreen(
                                preferences = prefs,
                                isEffectiveOffline = isOffline,
                                hardwareCaps = hardwareCaps,
                                downloadedIrPacks = downloadedIrPacks,
                                downloadedSatPacks = downloadedSatPacks,
                                storageStats = storageStats,
                                onToggleForcedOffline = { viewModel.setOfflineModeForced(it) },
                                onDeleteIrPack = { viewModel.deleteIrPack(it) },
                                onDeleteSatPack = { viewModel.deleteSatellitePack(it) },
                                onOpenDownloadDatabase = { navController.navigate(Routes.DOWNLOAD_DATABASE) }
                            )
                        }

                        composable(Routes.MY_DEVICES) {
                            MyDevicesScreen(
                                devices = savedDevices,
                                activeDeviceId = activeDevice?.id,
                                testMessage = testMessage,
                                onConnect = { viewModel.connectSavedDevice(it) },
                                onRename = { id, newName -> viewModel.renameSavedDevice(id, newName) },
                                onDelete = { viewModel.deleteSavedDevice(it) },
                                onTestConnection = { viewModel.runConnectionTest() },
                                onAddDevice = { navController.navigate(Routes.DISCOVERY) }
                            )
                        }

                        composable(Routes.SETTINGS_HUB) {
                            SettingsHubScreen(
                                preferences = prefs,
                                isEffectiveOffline = isOffline,
                                onNavigate = { route -> navController.navigate(route) }
                            )
                        }

                        composable(Routes.CUSTOMIZATION) {
                            RemoteCustomizationScreen(
                                preferences = prefs,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetAccentPreset = { viewModel.setAccentPreset(it) },
                                onSetButtonGlow = { viewModel.setButtonGlowEnabled(it) },
                                onSetAnimations = { viewModel.setAnimationsEnabled(it) }
                            )
                        }

                        composable(Routes.SOUND_SETTINGS) {
                            SoundAndAnimationSettingsScreen(
                                preferences = prefs,
                                onSetSoundEnabled = { viewModel.setSoundEnabled(it) },
                                onSetSoundVolume = { viewModel.setSoundVolume(it) },
                                onSetVibration = { viewModel.setVibrationEnabled(it) },
                                onSetAnimations = { viewModel.setAnimationsEnabled(it) },
                                onPreviewSound = { viewModel.playUiSound(it) }
                            )
                        }

                        composable(Routes.DATA_SAVER) {
                            DataSaverSettingsScreen(
                                preferences = prefs,
                                onSetDataSaver = { viewModel.setDataSaverEnabled(it) },
                                onSetWifiOnly = { viewModel.setWifiOnlyDownloads(it) },
                                onSetAutoReconnect = { viewModel.setAutoReconnect(it) },
                                onSetBatteryOpt = { viewModel.setBatteryOptimization(it) }
                            )
                        }

                        composable(Routes.HELP) {
                            HelpAndTroubleshootingScreen(hardwareCaps = hardwareCaps)
                        }

                        composable(Routes.ABOUT) {
                            AboutScreen()
                        }

                        composable(Routes.SATELLITE_DASHBOARD) {
                            SatelliteDashboardScreen(
                                totalChannels = allChannels.size,
                                favoriteCount = favoriteChannels.size,
                                activeDevice = activeDevice,
                                isUpdatingChannels = isUpdatingChannels,
                                onUpdateAllChannels = {
                                    viewModel.runUpdateAllChannels {
                                        navController.navigate(Routes.SATELLITE_REPORT)
                                    }
                                },
                                onOpenChannelList = { favOnly ->
                                    navController.navigate(Routes.satelliteChannels(favOnly))
                                },
                                onOpenScannerAndAdd = { navController.navigate(Routes.SATELLITE_SCANNER) },
                                onOpenUpdateReport = { navController.navigate(Routes.SATELLITE_REPORT) },
                                onOpenDownloadDatabase = { navController.navigate(Routes.DOWNLOAD_DATABASE) }
                            )
                        }

                        composable(
                            route = Routes.SATELLITE_CHANNELS,
                            arguments = listOf(navArgument("favOnly") { type = NavType.BoolType })
                        ) { entry ->
                            val favOnly = entry.arguments?.getBoolean("favOnly") ?: false
                            val dupIds = viewModel.detectDuplicateChannelIds(allChannels)
                            SatelliteChannelsScreen(
                                channels = allChannels,
                                duplicateIds = dupIds,
                                initialFavoritesOnly = favOnly,
                                onChannelClick = { id -> navController.navigate(Routes.satelliteDetail(id)) },
                                onToggleFavorite = { id, cur -> viewModel.toggleChannelFavorite(id, cur) },
                                onToggleHidden = { id, cur -> viewModel.toggleChannelHidden(id, cur) },
                                onRenameLabel = { id, label -> viewModel.renameChannelLabel(id, label) },
                                onAssignGroup = { id, group -> viewModel.assignChannelGroup(id, group) },
                                onSwapOrder = { a, b -> viewModel.moveChannel(a, b) },
                                onAddNewChannel = { navController.navigate(Routes.SATELLITE_SCANNER) }
                            )
                        }

                        composable(
                            route = Routes.SATELLITE_DETAIL,
                            arguments = listOf(navArgument("channelId") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("channelId").orEmpty()
                            val channel = allChannels.find { it.id == id }
                            SatelliteChannelDetailScreen(
                                channel = channel,
                                signalStatus = receiverSignal,
                                onRefreshSignal = { viewModel.refreshReceiverSignal() },
                                onToggleFavorite = { chId, cur -> viewModel.toggleChannelFavorite(chId, cur) }
                            )
                        }

                        composable(Routes.SATELLITE_SCANNER) {
                            SatelliteScannerScreen(
                                signalStatus = receiverSignal,
                                scanOutcome = scanOutcome,
                                isScanning = isScanningTransponder,
                                activeDevice = activeDevice,
                                onRefreshSignal = { viewModel.refreshReceiverSignal() },
                                onRunScan = { req -> viewModel.runTransponderScan(req) },
                                onAddManualChannel = { en, ar, cat, sat, orb, freq, pol, sr, fec, std, hd, enc, sid ->
                                    viewModel.addManualChannel(en, ar, cat, sat, orb, freq, pol, sr, fec, std, hd, enc, sid)
                                },
                                onSendIrCommand = { cmd -> viewModel.sendRemoteCommand(cmd) }
                            )
                        }

                        composable(Routes.SATELLITE_REPORT) {
                            SatelliteUpdateReportScreen(
                                report = updateReport,
                                updateHistory = updateHistory,
                                applyResultMessage = updateApplyResult,
                                onRefreshReport = { viewModel.runUpdateAllChannels {} },
                                onToggleSelectItem = { itemId -> viewModel.toggleUpdateItemSelection(itemId) },
                                onApplySelected = { items -> viewModel.applySelectedChannelUpdates(items) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun screenTitleForRoute(route: String): String = when {
    route == Routes.WELCOME -> "Smart Remote Pro"
    route == Routes.DISCOVERY -> "Device Discovery"
    route == Routes.AUTO_DETECT -> "Auto TV Detection"
    route == Routes.BRAND_SELECTION -> "Select Brand"
    route.startsWith("model_selection") -> "Select Model"
    route.startsWith("wifi_pairing") -> "Wi-Fi Pairing"
    route.startsWith("ir_setup") -> "IR Setup"
    route == Routes.REMOTE_MAIN -> "Universal Remote"
    route == Routes.LAYOUT_SELECTION -> "Remote Layouts"
    route == Routes.DOWNLOAD_DATABASE -> "Download Database"
    route == Routes.OFFLINE_DOWNLOADS -> "Offline Mode"
    route == Routes.MY_DEVICES -> "My Devices"
    route == Routes.CUSTOMIZATION -> "Customization"
    route == Routes.SOUND_SETTINGS -> "Sound & Animations"
    route == Routes.DATA_SAVER -> "Data Saver"
    route == Routes.HELP -> "Help & Compatibility"
    route == Routes.ABOUT -> "About"
    route == Routes.SETTINGS_HUB -> "Settings"
    route == Routes.SATELLITE_DASHBOARD -> "Satellite Manager"
    route.startsWith("satellite_channels") -> "Channel Organizer"
    route.startsWith("satellite_detail") -> "Channel Info"
    route == Routes.SATELLITE_SCANNER -> "Add & Scan Channel"
    route == Routes.SATELLITE_REPORT -> "Frequency Updates"
    else -> "Smart Remote Pro"
}
