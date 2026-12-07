package com.example.mobile

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CompanionViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = CompanionPreferencesRepository(appContext)
    private val connectionManager = TvConnectionManager(appContext)
    private val updateManager = WirelessUpdateManager(appContext)

    val voiceManager = MobileVoiceManager(appContext) { spokenText, lang ->
        sendVoiceTranscriptToTv(spokenText, lang)
    }

    private val _selectedTab = MutableStateFlow(CompanionTab.REMOTE)
    val selectedTab: StateFlow<CompanionTab> = _selectedTab.asStateFlow()

    private val _connectionState = MutableStateFlow(TvConnectionUiState())
    val connectionState: StateFlow<TvConnectionUiState> = _connectionState.asStateFlow()

    private val _updateState = MutableStateFlow(WirelessUpdateUiState())
    val updateState: StateFlow<WirelessUpdateUiState> = _updateState.asStateFlow()

    private val _reminders = MutableStateFlow<List<TvOffReminder>>(emptyList())
    val reminders: StateFlow<List<TvOffReminder>> = _reminders.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val voiceState: StateFlow<MobileVoiceUiState> = voiceManager.state

    init {
        CompanionNotificationHelper.ensureChannels(appContext)
        refreshHardwareAndNetwork()
        observeSavedPreferences()
    }

    private fun observeSavedPreferences() {
        viewModelScope.launch {
            prefsRepo.snapshotFlow.collect { snap ->
                _reminders.value = snap.reminders
                voiceManager.setLanguage(snap.voiceLanguage)
                _connectionState.update { state ->
                    state.copy(
                        activeTransport = snap.preferredTransport,
                        wifiHost = state.wifiHost.ifBlank { snap.wifiHost },
                        wifiPort = if (snap.wifiPort > 0) snap.wifiPort else state.wifiPort,
                        wirelessDebugHost = state.wirelessDebugHost.ifBlank { snap.wirelessDebugHost },
                        wirelessDebugPort = if (snap.wirelessDebugPort > 0) snap.wirelessDebugPort else state.wirelessDebugPort,
                        bluetoothDeviceName = snap.bluetoothName,
                        bluetoothMacAddress = snap.bluetoothMac
                    )
                }
                _updateState.update { state ->
                    state.copy(
                        autoNotifyUpdates = snap.autoNotifyUpdates,
                        customFeedUrl = snap.updateFeedUrl
                    )
                }
            }
        }
    }

    fun selectTab(tab: CompanionTab) {
        _selectedTab.value = tab
    }

    fun handleLaunchTabExtra(tabName: String?) {
        if (tabName.isNullOrBlank()) return
        runCatching { CompanionTab.valueOf(tabName) }.onSuccess { _selectedTab.value = it }
    }

    fun showToast(message: String) {
        viewModelScope.launch {
            _toastMessage.value = message
            delay(2800L)
            if (_toastMessage.value == message) {
                _toastMessage.value = null
            }
        }
    }

    fun refreshHardwareAndNetwork() {
        val localIp = connectionManager.getLocalPhoneIpAddress()
        val btGranted = connectionManager.hasBluetoothPermission()
        val btEnabled = connectionManager.isBluetoothEnabled()
        val paired = if (btGranted) connectionManager.getPairedBluetoothDevices() else emptyList()

        _connectionState.update {
            it.copy(
                localPhoneIp = localIp,
                bluetoothPermissionGranted = btGranted,
                bluetoothEnabled = btEnabled,
                pairedBluetoothDevices = paired
            )
        }
    }

    fun selectTransport(transport: ConnectionTransport) {
        _connectionState.update { it.copy(activeTransport = transport) }
        viewModelScope.launch { prefsRepo.savePreferredTransport(transport) }
    }

    fun updateWifiFields(host: String, portText: String) {
        val port = portText.toIntOrNull()?.coerceIn(1, 65535) ?: 7777
        _connectionState.update { it.copy(wifiHost = host, wifiPort = port) }
    }

    fun updateWirelessDebugFields(host: String, portText: String, pairPort: String, pairCode: String) {
        val port = portText.toIntOrNull()?.coerceIn(1, 65535) ?: 5555
        _connectionState.update {
            it.copy(
                wirelessDebugHost = host,
                wirelessDebugPort = port,
                wirelessPairPort = pairPort,
                wirelessPairCode = pairCode
            )
        }
    }

    fun scanWifiTvs() {
        refreshHardwareAndNetwork()
        _connectionState.update {
            it.copy(
                isWifiScanning = true,
                discoveredWifiTvs = emptyList(),
                statusDetail = "Scanning local Wi-Fi & Hotspot for Android TVs…"
            )
        }
        connectionManager.startWifiDiscovery { found ->
            _connectionState.update { state ->
                val merged = (state.discoveredWifiTvs.filterNot { it.id == found.id } + found)
                    .sortedBy { it.name.lowercase() }
                state.copy(
                    discoveredWifiTvs = merged,
                    statusDetail = "Found ${merged.size} TV endpoint(s) on local network"
                )
            }
        }
        viewModelScope.launch {
            delay(6500L)
            connectionManager.stopWifiDiscovery()
            _connectionState.update { state ->
                state.copy(
                    isWifiScanning = false,
                    statusDetail = if (state.discoveredWifiTvs.isEmpty()) {
                        "No auto-discovered TV found — enter your TV IP manually below."
                    } else {
                        "Scan complete: ${state.discoveredWifiTvs.size} TV service(s) ready."
                    }
                )
            }
        }
    }

    fun selectDiscoveredTv(device: DiscoveredTvDevice) {
        when (device.transport) {
            ConnectionTransport.WIFI -> {
                _connectionState.update {
                    it.copy(
                        activeTransport = ConnectionTransport.WIFI,
                        wifiHost = device.hostOrMac,
                        wifiPort = device.port
                    )
                }
                connectWifiTv()
            }
            ConnectionTransport.WIRELESS_ADB -> {
                _connectionState.update {
                    it.copy(
                        activeTransport = ConnectionTransport.WIRELESS_ADB,
                        wirelessDebugHost = device.hostOrMac,
                        wirelessDebugPort = device.port
                    )
                }
                connectWirelessDebugTv()
            }
            ConnectionTransport.BLUETOOTH -> {
                connectBluetoothTv(device)
            }
        }
    }

    fun connectWifiTv() {
        val state = _connectionState.value
        val host = state.wifiHost.trim()
        val port = state.wifiPort
        if (host.isBlank()) {
            showToast("Enter your TV Wi-Fi IP address first")
            return
        }
        viewModelScope.launch {
            prefsRepo.saveWifiEndpoint(host, port)
            prefsRepo.savePreferredTransport(ConnectionTransport.WIFI)
            _connectionState.update { it.copy(isConnecting = true, statusDetail = "Connecting to $host:$port…") }
            val result = connectionManager.probeTcpEndpoint(host, port)
            result.fold(
                onSuccess = { msg ->
                    _connectionState.update {
                        it.copy(
                            activeTransport = ConnectionTransport.WIFI,
                            isConnecting = false,
                            isConnected = true,
                            connectedLabel = "Wi-Fi • $host:$port",
                            statusDetail = msg
                        )
                    }
                    appendLog("Wi-Fi", "Linked to $host:$port", true)
                    showToast("TV connected over Wi-Fi")
                },
                onFailure = { err ->
                    _connectionState.update {
                        it.copy(
                            activeTransport = ConnectionTransport.WIFI,
                            isConnecting = false,
                            isConnected = false,
                            connectedLabel = "Saved Wi-Fi • $host:$port",
                            statusDetail = "Endpoint saved ($host:$port). TV socket not open yet: ${err.message ?: "timed out"}"
                        )
                    }
                    appendLog("Wi-Fi", "Saved $host:$port (waiting for TV)", false)
                    showToast("Saved TV IP $host:$port")
                }
            )
        }
    }

    fun connectWirelessDebugTv() {
        val state = _connectionState.value
        val host = state.wirelessDebugHost.trim()
        val port = state.wirelessDebugPort
        if (host.isBlank()) {
            showToast("Enter TV Wireless Debugging IP & Port first")
            return
        }
        viewModelScope.launch {
            prefsRepo.saveWirelessDebugEndpoint(host, port)
            prefsRepo.savePreferredTransport(ConnectionTransport.WIRELESS_ADB)
            _connectionState.update {
                it.copy(isConnecting = true, statusDetail = "Verifying Wireless Debugging $host:$port…")
            }
            val probe = connectionManager.probeTcpEndpoint(host, port)
            probe.fold(
                onSuccess = {
                    val pairInfo = if (state.wirelessPairCode.isNotBlank()) " (Pair code ${state.wirelessPairCode} ready)" else ""
                    _connectionState.update {
                        it.copy(
                            activeTransport = ConnectionTransport.WIRELESS_ADB,
                            isConnecting = false,
                            isConnected = true,
                            connectedLabel = "Wireless Debug • $host:$port",
                            statusDetail = "Wireless Debugging reachable at $host:$port$pairInfo"
                        )
                    }
                    _updateState.update {
                        it.copy(pushStatus = "Wireless Debugging linked at $host:$port — ready to push TV updates.")
                    }
                    appendLog("Wireless ADB", "Connected $host:$port", true)
                    showToast("Wireless Debugging connected!")
                },
                onFailure = { err ->
                    _connectionState.update {
                        it.copy(
                            activeTransport = ConnectionTransport.WIRELESS_ADB,
                            isConnecting = false,
                            isConnected = false,
                            connectedLabel = "Saved Debug • $host:$port",
                            statusDetail = "Saved $host:$port. Enable Wireless Debugging on TV: ${err.message ?: "unreachable"}"
                        )
                    }
                    appendLog("Wireless ADB", "Saved $host:$port (TV debug offline)", false)
                    showToast("Saved Wireless Debugging IP:Port")
                }
            )
        }
    }

    fun connectBluetoothTv(device: DiscoveredTvDevice) {
        viewModelScope.launch {
            prefsRepo.saveBluetoothTarget(device.name, device.hostOrMac)
            prefsRepo.savePreferredTransport(ConnectionTransport.BLUETOOTH)
            _connectionState.update {
                it.copy(
                    isConnecting = true,
                    bluetoothDeviceName = device.name,
                    bluetoothMacAddress = device.hostOrMac,
                    statusDetail = "Linking Bluetooth voice channel to ${device.name}…"
                )
            }
            val result = connectionManager.connectBluetoothDevice(device.hostOrMac)
            result.fold(
                onSuccess = { msg ->
                    _connectionState.update {
                        it.copy(
                            activeTransport = ConnectionTransport.BLUETOOTH,
                            isConnecting = false,
                            isConnected = true,
                            connectedLabel = "Bluetooth • ${device.name}",
                            statusDetail = msg
                        )
                    }
                    appendLog("Bluetooth", "Voice & Remote linked: ${device.name}", true)
                    showToast("Bluetooth connected to ${device.name}")
                },
                onFailure = { err ->
                    _connectionState.update {
                        it.copy(
                            activeTransport = ConnectionTransport.BLUETOOTH,
                            isConnecting = false,
                            isConnected = false,
                            connectedLabel = "Paired BT • ${device.name}",
                            statusDetail = "Saved ${device.name}. Open iHome Apple on TV for Bluetooth bridge (${err.message ?: "socket closed"})."
                        )
                    }
                    appendLog("Bluetooth", "Target saved: ${device.name}", false)
                    showToast("Bluetooth TV target saved: ${device.name}")
                }
            )
        }
    }

    fun openAndroidBluetoothSettings() = connectionManager.openSystemBluetoothSettings()

    fun openAndroidWifiSettings() = connectionManager.openSystemWifiSettings()

    fun setVoiceLanguage(language: TvVoiceLanguage) {
        voiceManager.setLanguage(language)
        viewModelScope.launch { prefsRepo.saveVoiceLanguage(language) }
    }

    fun sendVoiceTranscriptToTv(transcript: String, language: TvVoiceLanguage = voiceState.value.language) {
        val clean = transcript.trim()
        if (clean.isBlank()) return
        val state = _connectionState.value
        val payload = mapOf(
            "text" to clean,
            "locale" to language.bcp47,
            "langCode" to language.shortCode
        )

        viewModelScope.launch {
            val result = dispatchPayloadToActiveTransport("VOICE_COMMAND", payload)
            result.fold(
                onSuccess = { msg ->
                    appendLog(state.activeTransport.label, "Voice: \"$clean\"", true)
                    showToast("Voice sent: \"$clean\" ($msg)")
                },
                onFailure = { err ->
                    appendLog(state.activeTransport.label, "Voice queued: \"$clean\"", false)
                    showToast(err.message ?: "Connect TV over Wi-Fi or Bluetooth first")
                }
            )
        }
    }

    fun sendRemoteCommand(command: RemoteCommand) {
        val state = _connectionState.value
        val payload = mapOf(
            "code" to command.wireCode,
            "adbKey" to command.adbKeyCode.toString(),
            "label" to command.label
        )
        viewModelScope.launch {
            val result = dispatchPayloadToActiveTransport("REMOTE_KEY", payload)
            result.fold(
                onSuccess = {
                    appendLog(state.activeTransport.label, command.label, true)
                    if (command == RemoteCommand.POWER_OFF) {
                        showToast("TV Power-Off signal sent!")
                    }
                },
                onFailure = { err ->
                    appendLog(state.activeTransport.label, "${command.label} (offline)", false)
                    showToast(err.message ?: "Link your TV in Connect tab first")
                }
            )
        }
    }

    private suspend fun dispatchPayloadToActiveTransport(
        type: String,
        payload: Map<String, String>
    ): Result<String> {
        val state = _connectionState.value
        return when (state.activeTransport) {
            ConnectionTransport.BLUETOOTH -> {
                connectionManager.sendBluetoothCommand(state.bluetoothMacAddress, type, payload)
            }
            ConnectionTransport.WIRELESS_ADB -> {
                connectionManager.sendWifiCommand(state.wirelessDebugHost, state.wirelessDebugPort, type, payload)
            }
            ConnectionTransport.WIFI -> {
                connectionManager.sendWifiCommand(state.wifiHost, state.wifiPort, type, payload)
            }
        }
    }

    fun updateFeedUrl(url: String) {
        _updateState.update { it.copy(customFeedUrl = url) }
        viewModelScope.launch { prefsRepo.saveUpdateSettings(feedUrl = url) }
    }

    fun toggleAutoNotifyUpdates(enabled: Boolean) {
        _updateState.update { it.copy(autoNotifyUpdates = enabled) }
        viewModelScope.launch { prefsRepo.saveUpdateSettings(autoNotify = enabled) }
        showToast(if (enabled) "Update notifications enabled" else "Update notifications paused")
    }

    fun checkForTvUpdates(forceNotify: Boolean = false) {
        val state = _updateState.value
        viewModelScope.launch {
            _updateState.update { it.copy(isChecking = true, pushStatus = "Checking WELL ROXX GAMING TV updates…") }
            val result = updateManager.checkLatestRelease(state.customFeedUrl, state.currentTvVersion)
            val stamp = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

            result.fold(
                onSuccess = { info ->
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            latestAvailableVersion = info.versionTag,
                            releaseTitle = info.title,
                            releaseNotes = info.notes,
                            releaseDownloadUrl = info.downloadUrl,
                            updateAvailable = info.hasNewerUpdate,
                            lastCheckedLabel = "Checked at $stamp",
                            pushStatus = if (info.hasNewerUpdate) {
                                "Update ${info.versionTag} available! Push via Wireless Debugging below."
                            } else {
                                "TV Launcher is up to date (${info.versionTag})."
                            }
                        )
                    }
                    if ((info.hasNewerUpdate || forceNotify) && _updateState.value.autoNotifyUpdates) {
                        CompanionNotificationHelper.showWirelessUpdateNotification(
                            context = appContext,
                            versionTag = info.versionTag,
                            title = info.title,
                            notes = info.notes
                        )
                        prefsRepo.saveUpdateSettings(lastTag = info.versionTag)
                    }
                    showToast(if (info.hasNewerUpdate) "New update ${info.versionTag} found!" else "Checked at $stamp")
                },
                onFailure = { err ->
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            lastCheckedLabel = "Checked at $stamp",
                            pushStatus = err.message ?: "Unable to reach release feed — pick a local APK below."
                        )
                    }
                    showToast("Feed check finished — local APK Wireless push ready")
                }
            )
        }
    }

    fun sendTestUpdateNotification() {
        val st = _updateState.value
        CompanionNotificationHelper.showWirelessUpdateNotification(
            context = appContext,
            versionTag = st.latestAvailableVersion,
            title = "iHome Apple Wireless Update Ready",
            notes = "Connect TV Wireless Debugging (${_connectionState.value.wirelessDebugHost.ifBlank { "TV IP" }}) to install."
        )
        showToast("Update notification posted!")
    }

    fun onPickLocalApk(uri: Uri) {
        val meta = updateManager.inspectPickedApk(uri)
        _updateState.update {
            it.copy(
                selectedApkUri = meta.uriString,
                selectedApkName = meta.displayName,
                selectedApkSizeMb = meta.sizeMb,
                pushStatus = "APK Ready: ${meta.displayName} (${String.format(Locale.US, "%.1f", meta.sizeMb)} MB)"
            )
        }
        showToast("Selected ${meta.displayName}")
    }

    fun pushUpdateOverWirelessDebugging() {
        val connState = _connectionState.value
        val updState = _updateState.value
        val targetHost = connState.wirelessDebugHost.ifBlank { connState.wifiHost }.trim()
        val targetPort = if (connState.wirelessDebugHost.isNotBlank()) connState.wirelessDebugPort else connState.wifiPort

        viewModelScope.launch {
            refreshHardwareAndNetwork()
            val phoneIp = _connectionState.value.localPhoneIp

            _updateState.update {
                it.copy(
                    isPushingUpdate = true,
                    pushProgress = 0.25f,
                    pushStatus = "Preparing Wireless Debugging update transfer…"
                )
            }

            var deliveryUrl = updState.releaseDownloadUrl
            if (!updState.selectedApkUri.isNullOrBlank()) {
                val lanRes = updateManager.startLanApkServer(
                    scope = viewModelScope,
                    apkUri = Uri.parse(updState.selectedApkUri),
                    localPhoneIp = phoneIp,
                    onServingProgress = { servedMsg ->
                        _updateState.update { it.copy(pushProgress = 1f, pushStatus = servedMsg) }
                    }
                )
                lanRes.fold(
                    onSuccess = { url ->
                        deliveryUrl = url
                        _updateState.update {
                            it.copy(
                                lanServerRunning = true,
                                lanApkDownloadUrl = url,
                                pushProgress = 0.55f,
                                pushStatus = "Local Wi-Fi APK server live: $url"
                            )
                        }
                    },
                    onFailure = { err ->
                        _updateState.update {
                            it.copy(
                                isPushingUpdate = false,
                                pushProgress = 0f,
                                pushStatus = err.message ?: "Failed to start local APK server"
                            )
                        }
                        showToast(err.message ?: "Connect phone to Wi-Fi/Hotspot first")
                        return@launch
                    }
                )
            }

            if (targetHost.isBlank()) {
                _updateState.update {
                    it.copy(
                        isPushingUpdate = false,
                        pushProgress = 0.7f,
                        pushStatus = if (updState.selectedApkUri != null) {
                            "LAN Server Active at $deliveryUrl — open it on TV or set Wireless Debug IP in Connect tab."
                        } else {
                            "Enter TV Wireless Debugging IP:Port in Connect tab first."
                        }
                    )
                }
                showToast("Enter TV Wireless Debugging IP in Connect tab")
                return@launch
            }

            val dispatch = connectionManager.sendWifiCommand(
                host = targetHost,
                port = targetPort,
                commandType = "WIRELESS_APK_UPDATE",
                payload = mapOf(
                    "version" to updState.latestAvailableVersion,
                    "apkUrl" to deliveryUrl,
                    "apkName" to (updState.selectedApkName ?: "iHome-Apple-Update.apk")
                )
            )

            dispatch.fold(
                onSuccess = {
                    _updateState.update {
                        it.copy(
                            isPushingUpdate = false,
                            pushProgress = 1f,
                            pushStatus = "Update signal sent to $targetHost:$targetPort • URL: $deliveryUrl"
                        )
                    }
                    if (updState.autoNotifyUpdates) {
                        CompanionNotificationHelper.showWirelessUpdateNotification(
                            context = appContext,
                            versionTag = updState.latestAvailableVersion,
                            title = "Wireless Update Sent to TV",
                            notes = "Target $targetHost:$targetPort • $deliveryUrl"
                        )
                    }
                    appendLog("Wireless ADB", "Sent APK update to $targetHost:$targetPort", true)
                    showToast("Wireless update dispatched to TV!")
                },
                onFailure = { err ->
                    _updateState.update {
                        it.copy(
                            isPushingUpdate = false,
                            pushProgress = 0.75f,
                            pushStatus = "LAN APK hosted at $deliveryUrl. TV debug socket offline (${err.message ?: "timeout"}) — check TV Wireless Debugging."
                        )
                    }
                    appendLog("Wireless ADB", "Update server live ($deliveryUrl)", false)
                    showToast("APK ready on Wi-Fi — verify TV Wireless Debugging")
                }
            )
        }
    }

    fun stopLanServer() {
        updateManager.stopLanApkServer()
        _updateState.update {
            it.copy(
                lanServerRunning = false,
                lanApkDownloadUrl = null,
                pushProgress = 0f,
                pushStatus = "Local Wi-Fi APK server stopped."
            )
        }
    }

    fun addReminder(
        title: String,
        hour: Int,
        minute: Int,
        repeatDaily: Boolean,
        autoSendTvOff: Boolean
    ) {
        val cleanTitle = title.trim().ifBlank { "TV Auto-Off Reminder" }
        val newId = (System.currentTimeMillis() % 100_000L).toInt() + 1000
        val reminder = TvOffReminder(
            id = newId,
            title = cleanTitle,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            repeatDaily = repeatDaily,
            enabled = true,
            autoSendTvOff = autoSendTvOff
        )
        val updated = (_reminders.value + reminder).sortedWith(compareBy({ it.hour }, { it.minute }))
        _reminders.value = updated
        ReminderScheduler.scheduleReminder(appContext, reminder)
        viewModelScope.launch { prefsRepo.saveReminders(updated) }
        showToast("Reminder set for ${reminder.formattedTime12h()}")
    }

    fun addQuickTimerReminder(minutesFromNow: Int) {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MINUTE, minutesFromNow)
        }
        addReminder(
            title = "TV Off in $minutesFromNow min",
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            repeatDaily = false,
            autoSendTvOff = true
        )
    }

    fun toggleReminder(reminderId: Int, enabled: Boolean) {
        val updated = _reminders.value.map { item ->
            if (item.id == reminderId) item.copy(enabled = enabled) else item
        }
        _reminders.value = updated
        updated.firstOrNull { it.id == reminderId }?.let { target ->
            if (enabled) ReminderScheduler.scheduleReminder(appContext, target)
            else ReminderScheduler.cancelReminder(appContext, target.id)
        }
        viewModelScope.launch { prefsRepo.saveReminders(updated) }
    }

    fun deleteReminder(reminderId: Int) {
        ReminderScheduler.cancelReminder(appContext, reminderId)
        val updated = _reminders.value.filterNot { it.id == reminderId }
        _reminders.value = updated
        viewModelScope.launch { prefsRepo.saveReminders(updated) }
        showToast("Reminder deleted")
    }

    fun testReminderNotification(reminder: TvOffReminder) {
        CompanionNotificationHelper.showTvOffReminderNotification(
            context = appContext,
            reminderId = reminder.id,
            title = reminder.title,
            timeLabel = reminder.formattedTime12h(),
            deliveryNote = if (reminder.autoSendTvOff) {
                "Auto TV-Off enabled — tap Turn Off TV Now or Snooze 10m."
            } else {
                "Reminder alert — time to switch off your TV."
            }
        )
        showToast("Test TV-Off notification sent!")
    }

    private fun appendLog(transport: String, message: String, delivered: Boolean) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val entry = CommandLogEntry(time, transport, message, delivered)
        _connectionState.update { state ->
            state.copy(recentLogs = (listOf(entry) + state.recentLogs).take(12))
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
        connectionManager.release()
        updateManager.stopLanApkServer()
    }
}
