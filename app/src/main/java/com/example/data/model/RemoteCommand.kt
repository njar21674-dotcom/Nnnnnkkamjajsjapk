package com.example.data.model

enum class RemoteCommand(
    val label: String,
    val shortLabel: String,
    val category: CommandCategory
) {
    POWER("Power", "PWR", CommandCategory.POWER),
    POWER_ON("Power On", "ON", CommandCategory.POWER),
    POWER_OFF("Power Off", "OFF", CommandCategory.POWER),
    VOL_UP("Volume Up", "VOL+", CommandCategory.AUDIO),
    VOL_DOWN("Volume Down", "VOL-", CommandCategory.AUDIO),
    MUTE("Mute", "MUTE", CommandCategory.AUDIO),
    CH_UP("Channel Up", "CH+", CommandCategory.CHANNEL),
    CH_DOWN("Channel Down", "CH-", CommandCategory.CHANNEL),
    NUM_0("0", "0", CommandCategory.NUMERIC),
    NUM_1("1", "1", CommandCategory.NUMERIC),
    NUM_2("2", "2", CommandCategory.NUMERIC),
    NUM_3("3", "3", CommandCategory.NUMERIC),
    NUM_4("4", "4", CommandCategory.NUMERIC),
    NUM_5("5", "5", CommandCategory.NUMERIC),
    NUM_6("6", "6", CommandCategory.NUMERIC),
    NUM_7("7", "7", CommandCategory.NUMERIC),
    NUM_8("8", "8", CommandCategory.NUMERIC),
    NUM_9("9", "9", CommandCategory.NUMERIC),
    HOME("Home", "HOME", CommandCategory.NAVIGATION),
    BACK("Back", "BACK", CommandCategory.NAVIGATION),
    EXIT("Exit", "EXIT", CommandCategory.NAVIGATION),
    MENU("Menu", "MENU", CommandCategory.SYSTEM),
    SETTINGS("Settings", "SET", CommandCategory.SYSTEM),
    SOURCE("Source / Input", "INPUT", CommandCategory.SYSTEM),
    UP("Up", "UP", CommandCategory.NAVIGATION),
    DOWN("Down", "DOWN", CommandCategory.NAVIGATION),
    LEFT("Left", "LEFT", CommandCategory.NAVIGATION),
    RIGHT("Right", "RIGHT", CommandCategory.NAVIGATION),
    OK("OK / Enter", "OK", CommandCategory.NAVIGATION),
    PLAY("Play", "PLAY", CommandCategory.MEDIA),
    PAUSE("Pause", "PAUSE", CommandCategory.MEDIA),
    PLAY_PAUSE("Play / Pause", "P/P", CommandCategory.MEDIA),
    STOP("Stop", "STOP", CommandCategory.MEDIA),
    REWIND("Rewind", "REW", CommandCategory.MEDIA),
    FAST_FORWARD("Fast Forward", "FF", CommandCategory.MEDIA),
    PREVIOUS("Previous", "PREV", CommandCategory.MEDIA),
    NEXT("Next", "NEXT", CommandCategory.MEDIA),
    GUIDE("TV Guide", "GUIDE", CommandCategory.INFO),
    INFO("Info", "INFO", CommandCategory.INFO),
    SUBTITLE("Subtitle", "SUB", CommandCategory.INFO),
    MIC("Voice Search", "MIC", CommandCategory.SMART),
    RED("Red", "R", CommandCategory.COLOR),
    GREEN("Green", "G", CommandCategory.COLOR),
    YELLOW("Yellow", "Y", CommandCategory.COLOR),
    BLUE("Blue", "B", CommandCategory.COLOR),
    SAT_MENU("Satellite Setup", "SAT", CommandCategory.SATELLITE),
    SAT_TP_LIST("Transponder List", "TP", CommandCategory.SATELLITE)
}

enum class CommandCategory {
    POWER, AUDIO, CHANNEL, NUMERIC, NAVIGATION, SYSTEM, MEDIA, INFO, SMART, COLOR, SATELLITE
}

enum class RemoteLayoutMode(
    val title: String,
    val subtitle: String
) {
    CLASSIC("Classic Remote", "Full physical TV remote layout with D-pad & numpad"),
    SMART_TV("Smart TV Remote", "Modern streaming & quick-input layout"),
    ANDROID_TV("Android TV Remote", "Clean D-pad, Home, Back & voice search"),
    SAMSUNG("Samsung Remote", "Tizen OneRemote-inspired rocker & hub layout"),
    LG_MAGIC("LG Magic Remote", "webOS cursor touchpad, wheel-style D-pad & quick keys"),
    NUMERIC("Numeric Remote", "Large 0-9 keypad for direct channel entry"),
    MINIMAL("Minimal Remote", "Essential Power, Volume, Channel & D-pad"),
    TOUCHPAD("Touchpad Remote", "Full-area gesture pad for webOS & Smart TVs"),
    MEDIA_PLAYER("Media Player Remote", "Transport controls for playback, rewind & subtitles")
}
