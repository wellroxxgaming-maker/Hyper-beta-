package com.example.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket

data class IncomingCompanionCommand(
    val type: String,
    val code: String = "",
    val text: String = "",
    val locale: String = "en-US",
    val apkUrl: String = "",
    val version: String = ""
)

/**
 * TV-side Wi-Fi / Hotspot LAN Companion Bridge Server (Port 7777 + NsdManager mDNS `_ihome-tv._tcp.`).
 * Allows the companion Mobile App ("iHome Remote") to discover this Android TV box automatically
 * and send live Malayalam/Hindi/English voice commands, remote keys, TV sleep/off signals, and
 * Wireless Debugging APK update triggers over Wi-Fi or Mobile Hotspot.
 */
class TvCompanionServer(
    private val context: Context,
    private val onCommandReceived: (IncomingCompanionCommand) -> Unit
) {
    private val _state = MutableStateFlow(CompanionBridgeState(port = DEFAULT_PORT))
    val state: StateFlow<CompanionBridgeState> = _state.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var nsdRegistrationListener: NsdManager.RegistrationListener? = null

    fun start(scope: CoroutineScope, port: Int = DEFAULT_PORT) {
        if (acceptJob?.isActive == true) return
        val ip = getLocalIpAddress()

        acceptJob = scope.launch(Dispatchers.IO) {
            runCatching {
                val socket = ServerSocket(port)
                serverSocket = socket
                registerMdnsService(port)
                _state.value = _state.value.copy(
                    isServerRunning = true,
                    tvIpAddress = ip,
                    port = port,
                    lastCommandSummary = "Listening on $ip:$port for iHome Remote mobile app"
                )

                while (isActive && !socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    launch(Dispatchers.IO) {
                        runCatching {
                            client.use { c ->
                                val remoteIp = c.inetAddress?.hostAddress ?: "Mobile"
                                val reader = BufferedReader(InputStreamReader(c.getInputStream(), Charsets.UTF_8))
                                val line = reader.readLine()?.trim().orEmpty()
                                if (line.isNotBlank()) {
                                    val obj = JSONObject(line)
                                    val cmd = IncomingCompanionCommand(
                                        type = obj.optString("type", "UNKNOWN"),
                                        code = obj.optString("code", ""),
                                        text = obj.optString("text", ""),
                                        locale = obj.optString("locale", "en-US"),
                                        apkUrl = obj.optString("apkUrl", ""),
                                        version = obj.optString("version", "")
                                    )
                                    _state.value = _state.value.copy(
                                        connectedPhoneName = "Phone ($remoteIp)",
                                        lastCommandSummary = "${cmd.type}: ${cmd.text.ifBlank { cmd.code.ifBlank { cmd.version } }}"
                                    )
                                    onCommandReceived(cmd)
                                }
                            }
                        }
                    }
                }
            }.onFailure {
                _state.value = _state.value.copy(
                    isServerRunning = false,
                    tvIpAddress = ip,
                    lastCommandSummary = "Companion bridge idle ($ip)"
                )
            }
        }
    }

    private fun registerMdnsService(port: Int) {
        val nsd = runCatching { context.getSystemService(Context.NSD_SERVICE) as? NsdManager }.getOrNull() ?: return
        val info = NsdServiceInfo().apply {
            serviceName = "iHome Apple TV"
            serviceType = "_ihome-tv._tcp."
            this.port = port
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo?) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo?) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit
        }
        runCatching {
            nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
            nsdRegistrationListener = listener
        }
    }

    fun getLocalIpAddress(): String {
        return runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            var fallback: String? = null
            while (ifaces != null && ifaces.hasMoreElements()) {
                val iface = ifaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress ?: continue
                        if (iface.name.startsWith("wlan") || iface.name.startsWith("eth")) return host
                        if (fallback == null) fallback = host
                    }
                }
            }
            fallback ?: "Connect TV to Wi-Fi"
        }.getOrDefault("Offline")
    }

    fun stop() {
        runCatching {
            val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            nsdRegistrationListener?.let { nsd?.unregisterService(it) }
        }
        nsdRegistrationListener = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null
    }

    companion object {
        const val DEFAULT_PORT = 7777
    }
}
