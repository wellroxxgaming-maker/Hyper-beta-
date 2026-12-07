package com.example.mobile

import java.util.Locale

enum class CompanionTab(val label: String) {
    REMOTE("Remote"),
    CONNECT("Connect"),
    UPDATES("Updates"),
    REMINDERS("Reminders")
}

enum class ConnectionTransport(val label: String, val subtitle: String) {
    WIFI("Wi-Fi / Hotspot", "Low-latency LAN socket & mDNS voice/remote"),
    BLUETOOTH("Bluetooth", "Direct RFCOMM Bluetooth voice & remote bridge"),
    WIRELESS_ADB("Wireless Debug", "Android TV Wireless Debugging control & APK updates")
}

enum class TvVoiceLanguage(
    val bcp47: String,
    val label: String,
    val shortCode: String,
    val hint: String
) {
    MALAYALAM("ml-IN", "മലയാളം", "ML", "ഉദാ: \"യൂട്യൂബ് തുറക്കുക\" അല്ലെങ്കിൽ \"ടിവി ഓഫ് ചെയ്യുക\""),
    HINDI("hi-IN", "हिन्दी", "HI", "उदा: \"यूट्यूब खोलो\" या \"टीवी बंद करो\""),
    ENGLISH("en-US", "English", "EN", "e.g. \"Open YouTube\", \"Party Mode On\", \"Turn Off TV\"")
}

enum class RemoteCommand(val wireCode: String, val adbKeyCode: Int, val label: String) {
    UP("DPAD_UP", 19, "Up"),
    DOWN("DPAD_DOWN", 20, "Down"),
    LEFT("DPAD_LEFT", 21, "Left"),
    RIGHT("DPAD_RIGHT", 22, "Right"),
    OK("DPAD_CENTER", 23, "OK"),
    BACK("BACK", 4, "Back"),
    HOME("HOME", 3, "Home"),
    MENU("MENU", 82, "Menu"),
    VOL_UP("VOLUME_UP", 24, "Vol +"),
    VOL_DOWN("VOLUME_DOWN", 25, "Vol -"),
    MUTE("VOLUME_MUTE", 164, "Mute"),
    PLAY_PAUSE("MEDIA_PLAY_PAUSE", 85, "Play/Pause"),
    POWER_OFF("POWER_SLEEP", 223, "TV Sleep / Off"),
    OPEN_YOUTUBE("APP_YOUTUBE", 0, "YouTube"),
    OPEN_SMARTTUBE("APP_SMARTTUBE", 0, "SmartTube"),
    PARTY_MODE("MODE_PARTY", 0, "Party Light"),
    CLEAN_TV("ACTION_CLEAN_TV", 0, "Clean TV")
}

data class DiscoveredTvDevice(
    val id: String,
    val name: String,
    val hostOrMac: String,
    val port: Int = 5555,
    val transport: ConnectionTransport,
    val detail: String = ""
)

data class CommandLogEntry(
    val timestamp: String,
    val transport: String,
    val message: String,
    val delivered: Boolean
)

data class TvConnectionUiState(
    val activeTransport: ConnectionTransport = ConnectionTransport.WIFI,
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val connectedLabel: String = "Not connected to TV",
    val wifiHost: String = "",
    val wifiPort: Int = 7777,
    val wirelessDebugHost: String = "",
    val wirelessDebugPort: Int = 5555,
    val wirelessPairPort: String = "",
    val wirelessPairCode: String = "",
    val bluetoothDeviceName: String = "",
    val bluetoothMacAddress: String = "",
    val isWifiScanning: Boolean = false,
    val discoveredWifiTvs: List<DiscoveredTvDevice> = emptyList(),
    val pairedBluetoothDevices: List<DiscoveredTvDevice> = emptyList(),
    val bluetoothEnabled: Boolean = false,
    val bluetoothPermissionGranted: Boolean = false,
    val localPhoneIp: String = "Checking Wi-Fi…",
    val statusDetail: String = "Choose Wi-Fi, Bluetooth, or Wireless Debugging to link your TV.",
    val recentLogs: List<CommandLogEntry> = emptyList()
)

data class WirelessUpdateUiState(
    val currentTvVersion: String = "1.0-beta",
    val latestAvailableVersion: String = "1.0-beta",
    val releaseTitle: String = "iHome Apple / Hyper TV Launcher Beta",
    val releaseNotes: String = "Tap Check Updates to inspect the latest WELL ROXX GAMING TV release or pick a downloaded APK to push via Wireless Debugging.",
    val releaseDownloadUrl: String = "https://github.com/wellroxxgaming/ihome-apple/releases",
    val customFeedUrl: String = "https://api.github.com/repos/wellroxxgaming/ihome-apple/releases/latest",
    val isChecking: Boolean = false,
    val updateAvailable: Boolean = false,
    val lastCheckedLabel: String = "Not checked yet",
    val selectedApkUri: String? = null,
    val selectedApkName: String? = null,
    val selectedApkSizeMb: Double = 0.0,
    val lanServerRunning: Boolean = false,
    val lanApkDownloadUrl: String? = null,
    val isPushingUpdate: Boolean = false,
    val pushProgress: Float = 0f,
    val pushStatus: String = "Connect TV Wireless Debugging IP:Port to push updates over Wi-Fi.",
    val autoNotifyUpdates: Boolean = true
)

data class TvOffReminder(
    val id: Int,
    val title: String,
    val hour: Int,
    val minute: Int,
    val repeatDaily: Boolean = true,
    val enabled: Boolean = true,
    val autoSendTvOff: Boolean = true
) {
    fun formattedTime12h(): String {
        val amPm = if (hour >= 12) "PM" else "AM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", displayHour, minute, amPm)
    }
}

data class MobileVoiceUiState(
    val language: TvVoiceLanguage = TvVoiceLanguage.MALAYALAM,
    val isListening: Boolean = false,
    val speechAvailable: Boolean = true,
    val partialTranscript: String = "",
    val lastSentTranscript: String = "",
    val statusMessage: String = "Ready — tap mic to send voice to TV"
)

data class CompanionPreferencesSnapshot(
    val preferredTransport: ConnectionTransport = ConnectionTransport.WIFI,
    val wifiHost: String = "",
    val wifiPort: Int = 7777,
    val wirelessDebugHost: String = "",
    val wirelessDebugPort: Int = 5555,
    val bluetoothName: String = "",
    val bluetoothMac: String = "",
    val voiceLanguage: TvVoiceLanguage = TvVoiceLanguage.MALAYALAM,
    val autoNotifyUpdates: Boolean = true,
    val updateFeedUrl: String = "https://api.github.com/repos/wellroxxgaming/ihome-apple/releases/latest",
    val lastNotifiedReleaseTag: String = "",
    val reminders: List<TvOffReminder> = emptyList()
)
