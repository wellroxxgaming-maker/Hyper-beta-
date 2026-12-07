package com.example.mobile

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.UUID

class TvConnectionManager(private val context: Context) {

    private val nsdManager: NsdManager? =
        runCatching { context.getSystemService(Context.NSD_SERVICE) as? NsdManager }.getOrNull()

    private val bluetoothAdapter: BluetoothAdapter? =
        runCatching {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            manager?.adapter
        }.getOrNull()

    private val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()
    private var activeBluetoothSocket: BluetoothSocket? = null
    private var activeBluetoothMac: String? = null

    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBluetoothEnabled(): Boolean = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun getPairedBluetoothDevices(): List<DiscoveredTvDevice> {
        if (!hasBluetoothPermission()) return emptyList()
        val adapter = bluetoothAdapter ?: return emptyList()
        return runCatching {
            adapter.bondedDevices
                .orEmpty()
                .map { dev ->
                    DiscoveredTvDevice(
                        id = "bt_${dev.address}",
                        name = dev.name?.ifBlank { "Bluetooth Device" } ?: "Bluetooth Device",
                        hostOrMac = dev.address.orEmpty(),
                        port = 0,
                        transport = ConnectionTransport.BLUETOOTH,
                        detail = "Paired Bluetooth • ${dev.address}"
                    )
                }
                .sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun openSystemBluetoothSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openSystemWifiSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun getLocalPhoneIpAddress(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            var fallback: String? = null
            while (interfaces != null && interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (iface.name.startsWith("wlan") || iface.name.startsWith("ap")) {
                            return ip
                        }
                        if (fallback == null) fallback = ip
                    }
                }
            }
            fallback ?: "Offline (Connect Wi-Fi or Hotspot)"
        }.getOrDefault("Offline")
    }

    fun startWifiDiscovery(onDeviceFound: (DiscoveredTvDevice) -> Unit) {
        stopWifiDiscovery()
        val nsd = nsdManager ?: return
        val serviceTypes = listOf(
            "_adb-tls-connect._tcp.",
            "_androidtvremote2._tcp.",
            "_ihome-tv._tcp."
        )

        serviceTypes.forEach { serviceType ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String?) = Unit
                override fun onServiceFound(serviceInfo: NsdServiceInfo?) {
                    val info = serviceInfo ?: return
                    resolveNsdService(nsd, info, serviceType, onDeviceFound)
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo?) = Unit
                override fun onDiscoveryStopped(serviceType: String?) = Unit
                override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                    runCatching { nsd.stopServiceDiscovery(this) }
                }

                override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {
                    runCatching { nsd.stopServiceDiscovery(this) }
                }
            }
            runCatching {
                nsd.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                activeListeners.add(listener)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveNsdService(
        nsd: NsdManager,
        info: NsdServiceInfo,
        serviceType: String,
        onDeviceFound: (DiscoveredTvDevice) -> Unit
    ) {
        runCatching {
            nsd.resolveService(
                info,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit
                    override fun onServiceResolved(resolved: NsdServiceInfo?) {
                        val host = resolved?.host?.hostAddress ?: return
                        val port = resolved.port.takeIf { it > 0 } ?: 7777
                        val transport = if (serviceType.contains("adb")) {
                            ConnectionTransport.WIRELESS_ADB
                        } else {
                            ConnectionTransport.WIFI
                        }
                        onDeviceFound(
                            DiscoveredTvDevice(
                                id = "${transport.name}_${host}_$port",
                                name = resolved.serviceName?.ifBlank { "Android TV ($host)" } ?: "Android TV ($host)",
                                hostOrMac = host,
                                port = port,
                                transport = transport,
                                detail = if (transport == ConnectionTransport.WIRELESS_ADB) {
                                    "Wireless Debugging • $host:$port"
                                } else {
                                    "Wi-Fi TV • $host:$port"
                                }
                            )
                        )
                    }
                }
            )
        }
    }

    fun stopWifiDiscovery() {
        val nsd = nsdManager ?: return
        activeListeners.forEach { listener ->
            runCatching { nsd.stopServiceDiscovery(listener) }
        }
        activeListeners.clear()
    }

    suspend fun probeTcpEndpoint(host: String, port: Int, timeoutMs: Int = 2400): Result<String> =
        withContext(Dispatchers.IO) {
            if (host.isBlank() || port !in 1..65535) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid TV IP and port"))
            }
            runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host.trim(), port), timeoutMs)
                }
                "Connected to $host:$port"
            }
        }

    suspend fun sendWifiCommand(
        host: String,
        port: Int,
        commandType: String,
        payload: Map<String, String> = emptyMap()
    ): Result<String> = withContext(Dispatchers.IO) {
        if (host.isBlank() || port !in 1..65535) {
            return@withContext Result.failure(IllegalStateException("Set TV Wi-Fi IP first in Connect tab"))
        }
        val json = buildCommandPacket(commandType, payload)
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host.trim(), port), 2400)
                OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8).use { writer ->
                    writer.write(json)
                    writer.write("\n")
                    writer.flush()
                }
            }
            "Sent over Wi-Fi ($host:$port)"
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connectBluetoothDevice(macAddress: String): Result<String> = withContext(Dispatchers.IO) {
        if (!hasBluetoothPermission()) {
            return@withContext Result.failure(SecurityException("Bluetooth permission is required"))
        }
        val adapter = bluetoothAdapter
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth hardware unavailable"))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Turn on Bluetooth first"))
        }
        runCatching {
            closeBluetoothSocket()
            val device = adapter.getRemoteDevice(macAddress)
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            runCatching { adapter.cancelDiscovery() }
            socket.connect()
            activeBluetoothSocket = socket
            activeBluetoothMac = macAddress
            "Bluetooth linked to ${device.name ?: macAddress}"
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun sendBluetoothCommand(
        macAddress: String,
        commandType: String,
        payload: Map<String, String> = emptyMap()
    ): Result<String> = withContext(Dispatchers.IO) {
        if (macAddress.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Select a paired TV in Connect > Bluetooth"))
        }
        val json = buildCommandPacket(commandType, payload)
        runCatching {
            if (activeBluetoothSocket?.isConnected != true || activeBluetoothMac != macAddress) {
                connectBluetoothDevice(macAddress).getOrThrow()
            }
            val out = activeBluetoothSocket?.outputStream
                ?: throw IllegalStateException("Bluetooth stream closed")
            out.write((json + "\n").toByteArray(Charsets.UTF_8))
            out.flush()
            "Sent over Bluetooth"
        }
    }

    fun closeBluetoothSocket() {
        runCatching { activeBluetoothSocket?.close() }
        activeBluetoothSocket = null
        activeBluetoothMac = null
    }

    fun release() {
        stopWifiDiscovery()
        closeBluetoothSocket()
    }

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        fun buildCommandPacket(commandType: String, payload: Map<String, String>): String {
            return JSONObject().apply {
                put("protocol", "ihome_companion_v1")
                put("type", commandType)
                put("ts", System.currentTimeMillis())
                payload.forEach { (k, v) -> put(k, v) }
            }.toString()
        }
    }
}
