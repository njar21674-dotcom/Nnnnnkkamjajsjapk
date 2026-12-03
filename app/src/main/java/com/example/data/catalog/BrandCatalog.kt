package com.example.data.catalog

import com.example.data.model.BrandCategory
import com.example.data.model.ConnectionProtocol
import com.example.data.model.IrCommandSpec
import com.example.data.model.IrProfilePack
import com.example.data.model.IrProtocol
import com.example.data.model.RemoteCommand
import com.example.data.model.TvBrand
import com.example.data.model.TvModelProfile

object BrandCatalog {

    val brands: List<TvBrand> = listOf(
        TvBrand(
            id = "lg",
            name = "LG Smart TV",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.LG_WEBOS_2_LEGACY,
            irPackId = "ir_lg_nec",
            compatibilityNotes = "Includes dedicated LG LF631V (webOS 2.0) SSAP port 3000 + LG Connect Apps support, modern webOS 3.5+ WSS port 3001, NetCast 8080, and NEC 0x04FB IR.",
            models = listOf(
                TvModelProfile(
                    id = "lg_lf631v_webos2",
                    brandId = "lg",
                    modelName = "LG LF631V (webOS 2.0)",
                    seriesYear = "2015",
                    supportedProtocols = listOf(
                        ConnectionProtocol.LG_WEBOS_2_LEGACY,
                        ConnectionProtocol.IR_BLASTER
                    ),
                    irPackId = "ir_lg_nec",
                    isLegacyWebOs2 = true,
                    requiresLgConnectApps = true,
                    supportsTouchpad = true,
                    supportsVoiceInput = true,
                    compatibilityNote = "Dedicated LF631V webOS 2.0 profile: uses unencrypted ws://<TV_IP>:3000 SSAP handshake with LG Connect Apps enabled on TV. Works over Wi-Fi on phones without IR (e.g. Samsung Galaxy A06). Power-on from deep standby requires Wake-on-LAN or IR."
                ),
                TvModelProfile(
                    id = "lg_webos_2014_2016",
                    brandId = "lg",
                    modelName = "LG webOS 1.0 / 2.0 / 3.0 Series (LB/LF/UF/UH)",
                    seriesYear = "2014–2016",
                    supportedProtocols = listOf(
                        ConnectionProtocol.LG_WEBOS_2_LEGACY,
                        ConnectionProtocol.IR_BLASTER
                    ),
                    irPackId = "ir_lg_nec",
                    isLegacyWebOs2 = true,
                    requiresLgConnectApps = true,
                    supportsTouchpad = true,
                    supportsVoiceInput = true,
                    compatibilityNote = "Legacy webOS SSAP ws://:3000 with on-screen pairing prompt."
                ),
                TvModelProfile(
                    id = "lg_webos_modern",
                    brandId = "lg",
                    modelName = "LG OLED / QNED / NanoCell (webOS 3.5–24)",
                    seriesYear = "2017–2025",
                    supportedProtocols = listOf(
                        ConnectionProtocol.LG_WEBOS_MODERN,
                        ConnectionProtocol.LG_WEBOS_2_LEGACY,
                        ConnectionProtocol.IR_BLASTER
                    ),
                    irPackId = "ir_lg_nec",
                    supportsTouchpad = true,
                    supportsVoiceInput = true,
                    compatibilityNote = "Uses secure wss://:3001 SSAP pairing (separate from webOS 2.0)."
                ),
                TvModelProfile(
                    id = "lg_netcast",
                    brandId = "lg",
                    modelName = "LG NetCast Legacy (LM/LN/LA)",
                    seriesYear = "2012–2013",
                    supportedProtocols = listOf(
                        ConnectionProtocol.LG_NETCAST_LEGACY,
                        ConnectionProtocol.IR_BLASTER
                    ),
                    irPackId = "ir_lg_nec",
                    compatibilityNote = "Uses ROAP HTTP port 8080 with 6-digit TV pairing key."
                )
            )
        ),
        TvBrand(
            id = "samsung",
            name = "Samsung Smart TV",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.SAMSUNG_TIZEN,
            irPackId = "ir_samsung_necx2",
            compatibilityNotes = "Supports Tizen WebSocket (ports 8001/8002) and NECx2 0x0707 IR.",
            models = listOf(
                TvModelProfile(
                    id = "samsung_tizen_all",
                    brandId = "samsung",
                    modelName = "Samsung Crystal UHD / QLED / Neo QLED (Tizen)",
                    seriesYear = "2016–2025",
                    supportedProtocols = listOf(ConnectionProtocol.SAMSUNG_TIZEN, ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_samsung_necx2",
                    supportsVoiceInput = true,
                    compatibilityNote = "Uses Samsung remote WebSocket API on port 8001/8002 with TV approval."
                ),
                TvModelProfile(
                    id = "samsung_legacy_ir",
                    brandId = "samsung",
                    modelName = "Samsung Legacy LED / LCD (B/C/D/E/F/H)",
                    seriesYear = "2009–2014",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_samsung_necx2",
                    compatibilityNote = "Older non-Tizen sets require built-in IR blaster."
                )
            )
        ),
        TvBrand(
            id = "sony",
            name = "Sony Bravia",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.SONY_BRAVIA_IRCC,
            irPackId = "ir_sony_sirc",
            compatibilityNotes = "Supports Bravia IP Control (IRCC-IP / PSK) & Android TV Remote v2, plus Sony SIRC 12/15-bit IR.",
            models = listOf(
                TvModelProfile(
                    id = "sony_bravia_ip",
                    brandId = "sony",
                    modelName = "Sony Bravia XR / X-Series (IRCC-IP)",
                    seriesYear = "2015–2025",
                    supportedProtocols = listOf(
                        ConnectionProtocol.SONY_BRAVIA_IRCC,
                        ConnectionProtocol.ANDROID_TV_REMOTE,
                        ConnectionProtocol.IR_BLASTER
                    ),
                    irPackId = "ir_sony_sirc",
                    supportsVoiceInput = true,
                    compatibilityNote = "Enable IP Control + Pre-Shared Key (PSK) in Bravia Network Settings."
                )
            )
        ),
        TvBrand(
            id = "tcl",
            name = "TCL",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = "ir_tcl_nec",
            compatibilityNotes = "Supports Roku ECP (port 8060) on TCL Roku TVs, Android TV Remote on TCL Google/Android TVs, and NEC IR.",
            models = listOf(
                TvModelProfile(
                    id = "tcl_google_android",
                    brandId = "tcl",
                    modelName = "TCL QLED / C-Series / P-Series (Google / Android TV)",
                    seriesYear = "2019–2025",
                    supportedProtocols = listOf(ConnectionProtocol.ANDROID_TV_REMOTE, ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_tcl_nec",
                    supportsVoiceInput = true,
                    compatibilityNote = "Discovered via _androidtvremote2._tcp mDNS."
                ),
                TvModelProfile(
                    id = "tcl_roku",
                    brandId = "tcl",
                    modelName = "TCL Roku TV (4/5/6 Series)",
                    seriesYear = "2016–2024",
                    supportedProtocols = listOf(ConnectionProtocol.ROKU_ECP, ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_roku_nec",
                    compatibilityNote = "Full Wi-Fi control via Roku ECP HTTP port 8060."
                )
            )
        ),
        TvBrand(
            id = "hisense",
            name = "Hisense",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = "ir_hisense_nec",
            compatibilityNotes = "Supports Android/Google TV, Roku TV (ECP), and VIDAA / NEC IR.",
            models = listOf(
                TvModelProfile(
                    id = "hisense_uled_android",
                    brandId = "hisense",
                    modelName = "Hisense ULED / U6 / U7 / U8 (Google TV)",
                    seriesYear = "2020–2025",
                    supportedProtocols = listOf(ConnectionProtocol.ANDROID_TV_REMOTE, ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_hisense_nec",
                    compatibilityNote = "Wi-Fi control via Android TV Remote or IR."
                ),
                TvModelProfile(
                    id = "hisense_vidaa_ir",
                    brandId = "hisense",
                    modelName = "Hisense VIDAA OS Series",
                    seriesYear = "2018–2025",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_hisense_nec",
                    compatibilityNote = "VIDAA TVs use authenticated TLS MQTT; IR blaster is recommended for direct control."
                )
            )
        ),
        TvBrand(
            id = "xiaomi",
            name = "Xiaomi TV",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = "ir_xiaomi_nec",
            compatibilityNotes = "Xiaomi Mi TV / TV A / Q1 run Android TV / Google TV over Wi-Fi and NEC IR.",
            models = listOf(
                TvModelProfile(
                    id = "xiaomi_mi_tv",
                    brandId = "xiaomi",
                    modelName = "Xiaomi TV A / P1 / Q1 / Mi TV 4S",
                    seriesYear = "2019–2025",
                    supportedProtocols = listOf(ConnectionProtocol.ANDROID_TV_REMOTE, ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_xiaomi_nec",
                    supportsVoiceInput = true,
                    compatibilityNote = "Wi-Fi discovery via Android TV Remote v2 + NEC IR."
                )
            )
        ),
        TvBrand(
            id = "philips",
            name = "Philips",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = "ir_philips_rc5",
            compatibilityNotes = "Supports Philips RC5/RC6 IR and Android TV Wi-Fi on Android models.",
            models = listOf(
                TvModelProfile(
                    id = "philips_ambilight",
                    brandId = "philips",
                    modelName = "Philips Ambilight / OLED / PUS Series",
                    seriesYear = "2017–2025",
                    supportedProtocols = listOf(ConnectionProtocol.ANDROID_TV_REMOTE, ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_philips_rc5",
                    compatibilityNote = "Uses RC5/RC6 36kHz IR and Android TV Remote over Wi-Fi."
                )
            )
        ),
        TvBrand(
            id = "panasonic",
            name = "Panasonic",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = "ir_panasonic_kaseikyo",
            compatibilityNotes = "Uses Panasonic Kaseikyo 36.7kHz IR and Android/Fire OS Wi-Fi on newer sets.",
            models = listOf(
                TvModelProfile(
                    id = "panasonic_viera",
                    brandId = "panasonic",
                    modelName = "Panasonic Viera / MZ / LZ Series",
                    seriesYear = "2013–2025",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER, ConnectionProtocol.ANDROID_TV_REMOTE),
                    irPackId = "ir_panasonic_kaseikyo",
                    compatibilityNote = "Classic Viera models require IR blaster; newer Google/Fire models also support Wi-Fi."
                )
            )
        ),
        TvBrand(
            id = "toshiba",
            name = "Toshiba",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ROKU_ECP,
            irPackId = "ir_toshiba_nec",
            compatibilityNotes = "Supports Toshiba NEC 0x40BF IR plus Roku/Fire/VIDAA where applicable.",
            models = listOf(
                TvModelProfile(
                    id = "toshiba_regza",
                    brandId = "toshiba",
                    modelName = "Toshiba Regza / C350 / M550",
                    seriesYear = "2014–2025",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER, ConnectionProtocol.ROKU_ECP),
                    irPackId = "ir_toshiba_nec",
                    compatibilityNote = "Standard Toshiba NEC IR profile."
                )
            )
        ),
        TvBrand(
            id = "sharp",
            name = "Sharp",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ROKU_ECP,
            irPackId = "ir_sharp_nec",
            compatibilityNotes = "Supports Sharp Aquos IR & Roku/Android TV models over Wi-Fi.",
            models = listOf(
                TvModelProfile(
                    id = "sharp_aquos",
                    brandId = "sharp",
                    modelName = "Sharp Aquos / Roku TV",
                    seriesYear = "2014–2025",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER, ConnectionProtocol.ROKU_ECP, ConnectionProtocol.ANDROID_TV_REMOTE),
                    irPackId = "ir_sharp_nec",
                    compatibilityNote = "NEC-compatible Aquos & Roku ECP Wi-Fi."
                )
            )
        ),
        TvBrand(
            id = "haier",
            name = "Haier",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = "ir_haier_nec",
            compatibilityNotes = "Supports Haier NEC IR and Android TV Wi-Fi.",
            models = listOf(
                TvModelProfile(
                    id = "haier_smart",
                    brandId = "haier",
                    modelName = "Haier H-Series / LE Series",
                    seriesYear = "2016–2025",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER, ConnectionProtocol.ANDROID_TV_REMOTE),
                    irPackId = "ir_haier_nec",
                    compatibilityNote = "NEC 38kHz IR & Android TV Remote."
                )
            )
        ),
        TvBrand(
            id = "skyworth",
            name = "Skyworth",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = "ir_skyworth_nec",
            compatibilityNotes = "Supports Skyworth Google/Android TV and NEC IR.",
            models = listOf(
                TvModelProfile(
                    id = "skyworth_sue",
                    brandId = "skyworth",
                    modelName = "Skyworth SUE / G-Series",
                    seriesYear = "2018–2025",
                    supportedProtocols = listOf(ConnectionProtocol.ANDROID_TV_REMOTE, ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_skyworth_nec",
                    compatibilityNote = "Wi-Fi Android TV Remote & IR."
                )
            )
        ),
        TvBrand(
            id = "jvc",
            name = "JVC",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ROKU_ECP,
            irPackId = "ir_jvc_nec",
            compatibilityNotes = "Supports JVC IR & JVC Roku/Android editions.",
            models = listOf(
                TvModelProfile(
                    id = "jvc_lt",
                    brandId = "jvc",
                    modelName = "JVC LT-Series / Roku Edition",
                    seriesYear = "2015–2024",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER, ConnectionProtocol.ROKU_ECP),
                    irPackId = "ir_jvc_nec",
                    compatibilityNote = "IR Blaster or Roku ECP Wi-Fi."
                )
            )
        ),
        TvBrand(
            id = "hitachi",
            name = "Hitachi",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ROKU_ECP,
            irPackId = "ir_hitachi_nec",
            compatibilityNotes = "Supports Hitachi NEC IR & Roku models.",
            models = listOf(
                TvModelProfile(
                    id = "hitachi_alpha",
                    brandId = "hitachi",
                    modelName = "Hitachi Alpha / UltraVision",
                    seriesYear = "2014–2024",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER, ConnectionProtocol.ROKU_ECP),
                    irPackId = "ir_hitachi_nec",
                    compatibilityNote = "NEC IR and Roku ECP."
                )
            )
        ),
        TvBrand(
            id = "grundig",
            name = "Grundig",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = "ir_grundig_rc5",
            compatibilityNotes = "Supports Grundig RC5/NEC IR and Android TV models.",
            models = listOf(
                TvModelProfile(
                    id = "grundig_vision",
                    brandId = "grundig",
                    modelName = "Grundig Vision / FineArts",
                    seriesYear = "2015–2024",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER, ConnectionProtocol.ANDROID_TV_REMOTE),
                    irPackId = "ir_grundig_rc5",
                    compatibilityNote = "RC5 IR and Android TV."
                )
            )
        ),
        TvBrand(
            id = "changhong",
            name = "Changhong",
            category = BrandCategory.SMART_TV,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = "ir_changhong_nec",
            compatibilityNotes = "Supports Changhong / CHiQ NEC IR & Android TV.",
            models = listOf(
                TvModelProfile(
                    id = "changhong_chiq",
                    brandId = "changhong",
                    modelName = "Changhong CHiQ / U-Series",
                    seriesYear = "2017–2025",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER, ConnectionProtocol.ANDROID_TV_REMOTE),
                    irPackId = "ir_changhong_nec",
                    compatibilityNote = "CHiQ Android TV over Wi-Fi & NEC IR."
                )
            )
        ),
        TvBrand(
            id = "roku",
            name = "Roku TV",
            category = BrandCategory.STREAMING_OS,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ROKU_ECP,
            irPackId = "ir_roku_nec",
            compatibilityNotes = "Full real-time Wi-Fi control via Roku External Control Protocol (ECP) on port 8060.",
            models = listOf(
                TvModelProfile(
                    id = "roku_all",
                    brandId = "roku",
                    modelName = "Roku TV / Roku Streaming Stick / Ultra",
                    seriesYear = "2015–2025",
                    supportedProtocols = listOf(ConnectionProtocol.ROKU_ECP, ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_roku_nec",
                    supportsVoiceInput = true,
                    compatibilityNote = "Ensure 'Control by mobile apps' is set to Enabled in Roku Settings > System > Advanced system settings."
                )
            )
        ),
        TvBrand(
            id = "android_tv",
            name = "Android TV",
            category = BrandCategory.STREAMING_OS,
            supportsIr = false,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = null,
            compatibilityNotes = "Discovered automatically via mDNS (_androidtvremote2._tcp).",
            models = listOf(
                TvModelProfile(
                    id = "android_tv_generic",
                    brandId = "android_tv",
                    modelName = "Generic Android TV / Shield / Mi Box",
                    seriesYear = "2018–2025",
                    supportedProtocols = listOf(ConnectionProtocol.ANDROID_TV_REMOTE),
                    irPackId = null,
                    supportsTouchpad = true,
                    supportsVoiceInput = true,
                    compatibilityNote = "Uses Android TV Remote Service v2 over local Wi-Fi."
                )
            )
        ),
        TvBrand(
            id = "google_tv",
            name = "Google TV",
            category = BrandCategory.STREAMING_OS,
            supportsIr = false,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ANDROID_TV_REMOTE,
            irPackId = null,
            compatibilityNotes = "Supports Chromecast with Google TV & Google TV Streamer via Wi-Fi.",
            models = listOf(
                TvModelProfile(
                    id = "google_tv_streamer",
                    brandId = "google_tv",
                    modelName = "Chromecast with Google TV / Google TV OS",
                    seriesYear = "2020–2025",
                    supportedProtocols = listOf(ConnectionProtocol.ANDROID_TV_REMOTE),
                    irPackId = null,
                    supportsTouchpad = true,
                    supportsVoiceInput = true,
                    compatibilityNote = "Discovered on local network via mDNS."
                )
            )
        ),
        TvBrand(
            id = "fire_tv",
            name = "Fire TV",
            category = BrandCategory.STREAMING_OS,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.MANUAL_UNVERIFIED,
            irPackId = "ir_fire_nec",
            compatibilityNotes = "Amazon Fire TV uses authenticated ADB/Whisperplay pairing; IR works for Fire TV Edition TVs.",
            models = listOf(
                TvModelProfile(
                    id = "fire_tv_edition",
                    brandId = "fire_tv",
                    modelName = "Fire TV Stick / Omni / 4-Series",
                    seriesYear = "2018–2025",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_fire_nec",
                    compatibilityNote = "Amazon Fire TV Sticks do not expose an unauthenticated open LAN remote API; Fire TV Omni/4-Series support IR."
                )
            )
        ),
        TvBrand(
            id = "enigma2_sat",
            name = "Satellite Receiver (Network / Enigma2)",
            category = BrandCategory.SATELLITE_RECEIVER,
            supportsIr = true,
            supportsWifi = true,
            defaultWifiProtocol = ConnectionProtocol.ENIGMA2_SATELLITE,
            irPackId = "ir_sat_nec",
            compatibilityNotes = "Supports Vu+, Dreambox, Zgemma, Octagon, Gigablue & OpenWebif receivers for real channel list sync, signal meters, and transponder scanning.",
            models = listOf(
                TvModelProfile(
                    id = "enigma2_openwebif",
                    brandId = "enigma2_sat",
                    modelName = "Enigma2 / OpenWebif Receiver (Vu+, Dreambox, Zgemma)",
                    seriesYear = "2015–2025",
                    supportedProtocols = listOf(ConnectionProtocol.ENIGMA2_SATELLITE, ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_sat_nec",
                    compatibilityNote = "Full HTTP API support: read real SNR/AGC signal levels, fetch bouquets/channels, zap channels, and trigger real tuner scans."
                )
            )
        ),
        TvBrand(
            id = "satellite_stb",
            name = "Satellite STB (IR: Starsat / Tiger / Humax / BeIN)",
            category = BrandCategory.SATELLITE_RECEIVER,
            supportsIr = true,
            supportsWifi = false,
            defaultWifiProtocol = null,
            irPackId = "ir_sat_nec",
            compatibilityNotes = "IR-only receivers support remote menu navigation & manual transponder entry via IR; direct channel DB reading is not supported over IR.",
            models = listOf(
                TvModelProfile(
                    id = "sat_stb_ir",
                    brandId = "satellite_stb",
                    modelName = "Starsat / Tiger / Humax / Strong / BeIN STB (IR)",
                    seriesYear = "2014–2025",
                    supportedProtocols = listOf(ConnectionProtocol.IR_BLASTER),
                    irPackId = "ir_sat_nec",
                    compatibilityNote = "Sends real NEC IR commands for Menu, Installation, TP List, and navigation. Cannot read receiver memory back over one-way IR."
                )
            )
        )
    )

    val irPacks: List<IrProfilePack> by lazy {
        listOf(
            buildNecPack(
                packId = "ir_lg_nec",
                brandId = "lg",
                brandName = "LG Smart TV (All Models + LF631V)",
                modelRange = "LF631V, OLED, NanoCell, LB/LH/UJ/UK/UM/UN/UP",
                address = 0x04, // LG NEC 0x04 / ~0xFB
                compressedSize = 4820,
                isBundled = true,
                overrides = mapOf(
                    RemoteCommand.POWER to 0x08,
                    RemoteCommand.POWER_ON to 0xC4,
                    RemoteCommand.POWER_OFF to 0xC5,
                    RemoteCommand.VOL_UP to 0x02,
                    RemoteCommand.VOL_DOWN to 0x03,
                    RemoteCommand.MUTE to 0x09,
                    RemoteCommand.CH_UP to 0x00,
                    RemoteCommand.CH_DOWN to 0x01,
                    RemoteCommand.NUM_0 to 0x10,
                    RemoteCommand.NUM_1 to 0x11,
                    RemoteCommand.NUM_2 to 0x12,
                    RemoteCommand.NUM_3 to 0x13,
                    RemoteCommand.NUM_4 to 0x14,
                    RemoteCommand.NUM_5 to 0x15,
                    RemoteCommand.NUM_6 to 0x16,
                    RemoteCommand.NUM_7 to 0x17,
                    RemoteCommand.NUM_8 to 0x18,
                    RemoteCommand.NUM_9 to 0x19,
                    RemoteCommand.UP to 0x40,
                    RemoteCommand.DOWN to 0x41,
                    RemoteCommand.LEFT to 0x07,
                    RemoteCommand.RIGHT to 0x06,
                    RemoteCommand.OK to 0x44,
                    RemoteCommand.HOME to 0x7C,
                    RemoteCommand.BACK to 0x28,
                    RemoteCommand.EXIT to 0x5B,
                    RemoteCommand.MENU to 0x43,
                    RemoteCommand.SETTINGS to 0x43,
                    RemoteCommand.SOURCE to 0x0B,
                    RemoteCommand.PLAY to 0xB0,
                    RemoteCommand.PAUSE to 0xBA,
                    RemoteCommand.PLAY_PAUSE to 0xB0,
                    RemoteCommand.STOP to 0xB1,
                    RemoteCommand.REWIND to 0x8F,
                    RemoteCommand.FAST_FORWARD to 0x8E,
                    RemoteCommand.GUIDE to 0xAB,
                    RemoteCommand.INFO to 0xAA,
                    RemoteCommand.SUBTITLE to 0x39,
                    RemoteCommand.RED to 0x72,
                    RemoteCommand.GREEN to 0x71,
                    RemoteCommand.YELLOW to 0x63,
                    RemoteCommand.BLUE to 0x61
                )
            ),
            buildNecx2Pack(
                packId = "ir_samsung_necx2",
                brandId = "samsung",
                brandName = "Samsung Smart TV",
                modelRange = "Crystal UHD, QLED, Neo QLED, Frame, J/K/M/N/Q/R/T/A/B/C/D",
                address = 0x07,
                compressedSize = 5140,
                isBundled = true
            ),
            buildSonySircPack(
                packId = "ir_sony_sirc",
                brandId = "sony",
                brandName = "Sony Bravia",
                modelRange = "Bravia XR, A80/A90, X80/X90, KDL/KD Series",
                compressedSize = 4610,
                isBundled = true
            ),
            buildNecPack("ir_tcl_nec", "tcl", "TCL", "C/P/Q/S Series", 0xF0, 4210, false),
            buildNecPack("ir_hisense_nec", "hisense", "Hisense", "ULED / VIDAA / A/U Series", 0x00, 4390, false),
            buildNecPack("ir_xiaomi_nec", "xiaomi", "Xiaomi TV", "Mi TV / TV A / Q1 / P1", 0x04, 3980, false),
            buildRc5Pack("ir_philips_rc5", "philips", "Philips", "Ambilight / PUS / OLED", 0x00, 4120, false),
            buildPanasonicPack("ir_panasonic_kaseikyo", "panasonic", "Panasonic", "Viera / MZ / LZ / TX", 4480, false),
            buildNecPack("ir_toshiba_nec", "toshiba", "Toshiba", "Regza / C350 / M550", 0x40, 4150, false),
            buildNecPack("ir_sharp_nec", "sharp", "Sharp", "Aquos / LC / 4T-C", 0x5A, 4050, false),
            buildNecPack("ir_haier_nec", "haier", "Haier", "LE / H / K-Series", 0x18, 3890, false),
            buildNecPack("ir_skyworth_nec", "skyworth", "Skyworth", "SUE / G / UB Series", 0x0E, 3920, false),
            buildNecPack("ir_jvc_nec", "jvc", "JVC", "LT / Emerald / Roku", 0x03, 3840, false),
            buildNecPack("ir_hitachi_nec", "hitachi", "Hitachi", "Alpha / UltraVision", 0x50, 3860, false),
            buildRc5Pack("ir_grundig_rc5", "grundig", "Grundig", "Vision / FineArts", 0x00, 3910, false),
            buildNecPack("ir_changhong_nec", "changhong", "Changhong", "CHiQ / U / LED Series", 0x20, 3820, false),
            buildNecPack("ir_roku_nec", "roku", "Roku TV", "TCL/Hisense/Onn/Sharp Roku TV", 0x57, 4100, true),
            buildNecPack("ir_fire_nec", "fire_tv", "Fire TV Edition", "Omni / 4-Series / Insignia", 0x4B, 3950, false),
            buildNecPack("ir_sat_nec", "satellite_stb", "Satellite Receivers", "Starsat, Tiger, Humax, Strong, Enigma2", 0x00, 4680, true)
        )
    }

    fun findBrandById(id: String): TvBrand? = brands.find { it.id == id }

    fun findPackById(packId: String): IrProfilePack? = irPacks.find { it.packId == packId }

    private fun buildNecPack(
        packId: String,
        brandId: String,
        brandName: String,
        modelRange: String,
        address: Int,
        compressedSize: Int,
        isBundled: Boolean,
        overrides: Map<RemoteCommand, Int> = emptyMap()
    ): IrProfilePack {
        val baseCodes = mapOf(
            RemoteCommand.POWER to 0x08,
            RemoteCommand.POWER_ON to 0x08,
            RemoteCommand.POWER_OFF to 0x08,
            RemoteCommand.VOL_UP to 0x1A,
            RemoteCommand.VOL_DOWN to 0x1E,
            RemoteCommand.MUTE to 0x09,
            RemoteCommand.CH_UP to 0x1B,
            RemoteCommand.CH_DOWN to 0x1F,
            RemoteCommand.NUM_0 to 0x00,
            RemoteCommand.NUM_1 to 0x01,
            RemoteCommand.NUM_2 to 0x02,
            RemoteCommand.NUM_3 to 0x03,
            RemoteCommand.NUM_4 to 0x04,
            RemoteCommand.NUM_5 to 0x05,
            RemoteCommand.NUM_6 to 0x06,
            RemoteCommand.NUM_7 to 0x07,
            RemoteCommand.NUM_8 to 0x08,
            RemoteCommand.NUM_9 to 0x09,
            RemoteCommand.UP to 0x40,
            RemoteCommand.DOWN to 0x41,
            RemoteCommand.LEFT to 0x42,
            RemoteCommand.RIGHT to 0x43,
            RemoteCommand.OK to 0x44,
            RemoteCommand.HOME to 0x45,
            RemoteCommand.BACK to 0x46,
            RemoteCommand.EXIT to 0x47,
            RemoteCommand.MENU to 0x48,
            RemoteCommand.SETTINGS to 0x49,
            RemoteCommand.SOURCE to 0x0B,
            RemoteCommand.PLAY to 0x50,
            RemoteCommand.PAUSE to 0x51,
            RemoteCommand.PLAY_PAUSE to 0x50,
            RemoteCommand.STOP to 0x52,
            RemoteCommand.REWIND to 0x53,
            RemoteCommand.FAST_FORWARD to 0x54,
            RemoteCommand.PREVIOUS to 0x55,
            RemoteCommand.NEXT to 0x56,
            RemoteCommand.GUIDE to 0x57,
            RemoteCommand.INFO to 0x58,
            RemoteCommand.SUBTITLE to 0x59,
            RemoteCommand.RED to 0x60,
            RemoteCommand.GREEN to 0x61,
            RemoteCommand.YELLOW to 0x62,
            RemoteCommand.BLUE to 0x63,
            RemoteCommand.SAT_MENU to 0x48,
            RemoteCommand.SAT_TP_LIST to 0x57
        ) + overrides

        val commands = baseCodes.mapValues { (cmd, code) ->
            IrCommandSpec(cmd, IrProtocol.NEC, address, code)
        }
        return IrProfilePack(packId, brandId, brandName, modelRange, IrProtocol.NEC, address, compressedSize, commands, isBundled)
    }

    private fun buildNecx2Pack(
        packId: String,
        brandId: String,
        brandName: String,
        modelRange: String,
        address: Int,
        compressedSize: Int,
        isBundled: Boolean
    ): IrProfilePack {
        val codes = mapOf(
            RemoteCommand.POWER to 0x02,
            RemoteCommand.POWER_ON to 0x99,
            RemoteCommand.POWER_OFF to 0x98,
            RemoteCommand.VOL_UP to 0x07,
            RemoteCommand.VOL_DOWN to 0x0B,
            RemoteCommand.MUTE to 0x0F,
            RemoteCommand.CH_UP to 0x12,
            RemoteCommand.CH_DOWN to 0x10,
            RemoteCommand.NUM_0 to 0x11,
            RemoteCommand.NUM_1 to 0x04,
            RemoteCommand.NUM_2 to 0x05,
            RemoteCommand.NUM_3 to 0x06,
            RemoteCommand.NUM_4 to 0x08,
            RemoteCommand.NUM_5 to 0x09,
            RemoteCommand.NUM_6 to 0x0A,
            RemoteCommand.NUM_7 to 0x0C,
            RemoteCommand.NUM_8 to 0x0D,
            RemoteCommand.NUM_9 to 0x0E,
            RemoteCommand.UP to 0x60,
            RemoteCommand.DOWN to 0x61,
            RemoteCommand.LEFT to 0x65,
            RemoteCommand.RIGHT to 0x62,
            RemoteCommand.OK to 0x68,
            RemoteCommand.HOME to 0x79,
            RemoteCommand.BACK to 0x58,
            RemoteCommand.EXIT to 0x2D,
            RemoteCommand.MENU to 0x1A,
            RemoteCommand.SETTINGS to 0x1A,
            RemoteCommand.SOURCE to 0x01,
            RemoteCommand.PLAY to 0x47,
            RemoteCommand.PAUSE to 0x4A,
            RemoteCommand.PLAY_PAUSE to 0x47,
            RemoteCommand.STOP to 0x46,
            RemoteCommand.REWIND to 0x45,
            RemoteCommand.FAST_FORWARD to 0x48,
            RemoteCommand.GUIDE to 0x4F,
            RemoteCommand.INFO to 0x1F,
            RemoteCommand.SUBTITLE to 0x25,
            RemoteCommand.RED to 0x6C,
            RemoteCommand.GREEN to 0x14,
            RemoteCommand.YELLOW to 0x15,
            RemoteCommand.BLUE to 0x16
        )
        return IrProfilePack(
            packId, brandId, brandName, modelRange, IrProtocol.NECX2, address, compressedSize,
            codes.mapValues { (cmd, code) -> IrCommandSpec(cmd, IrProtocol.NECX2, address, code) },
            isBundled
        )
    }

    private fun buildSonySircPack(
        packId: String,
        brandId: String,
        brandName: String,
        modelRange: String,
        compressedSize: Int,
        isBundled: Boolean
    ): IrProfilePack {
        val codes = mapOf(
            RemoteCommand.POWER to 0x15,
            RemoteCommand.POWER_ON to 0x2E,
            RemoteCommand.POWER_OFF to 0x2F,
            RemoteCommand.VOL_UP to 0x12,
            RemoteCommand.VOL_DOWN to 0x13,
            RemoteCommand.MUTE to 0x14,
            RemoteCommand.CH_UP to 0x10,
            RemoteCommand.CH_DOWN to 0x11,
            RemoteCommand.NUM_0 to 0x09,
            RemoteCommand.NUM_1 to 0x00,
            RemoteCommand.NUM_2 to 0x01,
            RemoteCommand.NUM_3 to 0x02,
            RemoteCommand.NUM_4 to 0x03,
            RemoteCommand.NUM_5 to 0x04,
            RemoteCommand.NUM_6 to 0x05,
            RemoteCommand.NUM_7 to 0x06,
            RemoteCommand.NUM_8 to 0x07,
            RemoteCommand.NUM_9 to 0x08,
            RemoteCommand.UP to 0x74,
            RemoteCommand.DOWN to 0x75,
            RemoteCommand.LEFT to 0x34,
            RemoteCommand.RIGHT to 0x33,
            RemoteCommand.OK to 0x65,
            RemoteCommand.HOME to 0x60,
            RemoteCommand.BACK to 0x62,
            RemoteCommand.EXIT to 0x63,
            RemoteCommand.MENU to 0x60,
            RemoteCommand.SETTINGS to 0x60,
            RemoteCommand.SOURCE to 0x25,
            RemoteCommand.INFO to 0x3A
        )
        return IrProfilePack(
            packId, brandId, brandName, modelRange, IrProtocol.SONY_SIRC12, 0x01, compressedSize,
            codes.mapValues { (cmd, code) -> IrCommandSpec(cmd, IrProtocol.SONY_SIRC12, 0x01, code) },
            isBundled
        )
    }

    private fun buildRc5Pack(
        packId: String,
        brandId: String,
        brandName: String,
        modelRange: String,
        address: Int,
        compressedSize: Int,
        isBundled: Boolean
    ): IrProfilePack {
        val codes = mapOf(
            RemoteCommand.POWER to 0x0C,
            RemoteCommand.VOL_UP to 0x10,
            RemoteCommand.VOL_DOWN to 0x11,
            RemoteCommand.MUTE to 0x0D,
            RemoteCommand.CH_UP to 0x20,
            RemoteCommand.CH_DOWN to 0x21,
            RemoteCommand.NUM_0 to 0x00,
            RemoteCommand.NUM_1 to 0x01,
            RemoteCommand.NUM_2 to 0x02,
            RemoteCommand.NUM_3 to 0x03,
            RemoteCommand.NUM_4 to 0x04,
            RemoteCommand.NUM_5 to 0x05,
            RemoteCommand.NUM_6 to 0x06,
            RemoteCommand.NUM_7 to 0x07,
            RemoteCommand.NUM_8 to 0x08,
            RemoteCommand.NUM_9 to 0x09,
            RemoteCommand.UP to 0x50,
            RemoteCommand.DOWN to 0x51,
            RemoteCommand.LEFT to 0x55,
            RemoteCommand.RIGHT to 0x56,
            RemoteCommand.OK to 0x57,
            RemoteCommand.HOME to 0x54,
            RemoteCommand.BACK to 0x0A,
            RemoteCommand.MENU to 0x52,
            RemoteCommand.SOURCE to 0x38,
            RemoteCommand.INFO to 0x0F
        )
        return IrProfilePack(
            packId, brandId, brandName, modelRange, IrProtocol.RC5, address, compressedSize,
            codes.mapValues { (cmd, code) -> IrCommandSpec(cmd, IrProtocol.RC5, address, code) },
            isBundled
        )
    }

    private fun buildPanasonicPack(
        packId: String,
        brandId: String,
        brandName: String,
        modelRange: String,
        compressedSize: Int,
        isBundled: Boolean
    ): IrProfilePack {
        val codes = mapOf(
            RemoteCommand.POWER to 0x3D,
            RemoteCommand.VOL_UP to 0x20,
            RemoteCommand.VOL_DOWN to 0x21,
            RemoteCommand.MUTE to 0x32,
            RemoteCommand.CH_UP to 0x34,
            RemoteCommand.CH_DOWN to 0x35,
            RemoteCommand.UP to 0x4A,
            RemoteCommand.DOWN to 0x4B,
            RemoteCommand.LEFT to 0x4E,
            RemoteCommand.RIGHT to 0x4F,
            RemoteCommand.OK to 0x49,
            RemoteCommand.MENU to 0x52,
            RemoteCommand.BACK to 0xD4,
            RemoteCommand.SOURCE to 0x05
        )
        return IrProfilePack(
            packId, brandId, brandName, modelRange, IrProtocol.PANASONIC_KASEIKYO, 0x0080, compressedSize,
            codes.mapValues { (cmd, code) -> IrCommandSpec(cmd, IrProtocol.PANASONIC_KASEIKYO, 0x0080, code) },
            isBundled
        )
    }
}
