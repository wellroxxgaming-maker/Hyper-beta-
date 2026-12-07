package com.example.data

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

data class BluetoothSpeakerStatus(
    val isBluetoothOn: Boolean = false,
    val isSpeakerConnected: Boolean = false,
    val connectedDeviceName: String = "No Bluetooth Speaker",
    val isMicAvailable: Boolean = false
)

/**
 * Monitors Bluetooth Speaker & Audio/Mic connectivity on launch and continuously,
 * and opens Android TV Bluetooth / Mobile Remote pairing settings safely.
 */
class BluetoothAudioManager(private val context: Context) {

    fun inspectStatus(): BluetoothSpeakerStatus {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        var btSpeakerName = ""
        var btSpeakerConnected = false
        var btMicConnected = false

        if (audioManager != null) {
            runCatching {
                val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                val btOut = outputs.firstOrNull { device ->
                    device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                }
                if (btOut != null) {
                    btSpeakerConnected = true
                    btSpeakerName = btOut.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Speaker"
                }

                val inputs = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
                btMicConnected = inputs.any { device ->
                    device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        device.type == AudioDeviceInfo.TYPE_BUILTIN_MIC ||
                        device.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                        device.type == AudioDeviceInfo.TYPE_REMOTE_SUBMIX
                }
            }
        }

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = runCatching { btManager?.adapter }.getOrNull()
        val isBtOn = runCatching { adapter?.isEnabled == true }.getOrDefault(false)

        if (!btSpeakerConnected && isBtOn && hasBluetoothConnectPermission()) {
            runCatching {
                val a2dpState = adapter?.getProfileConnectionState(BluetoothProfile.A2DP)
                if (a2dpState == BluetoothProfile.STATE_CONNECTED) {
                    btSpeakerConnected = true
                    if (btSpeakerName.isBlank()) {
                        btSpeakerName = adapter.bondedDevices?.firstOrNull()?.name ?: "Bluetooth Audio"
                    }
                }
            }
        }

        return BluetoothSpeakerStatus(
            isBluetoothOn = isBtOn,
            isSpeakerConnected = btSpeakerConnected,
            connectedDeviceName = if (btSpeakerConnected) btSpeakerName.ifBlank { "Bluetooth Speaker" } else {
                if (isBtOn) "Bluetooth Ready (Tap to Pair)" else "Bluetooth Off"
            },
            isMicAvailable = btMicConnected
        )
    }

    private fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openBluetoothSettings(): Result<Unit> = runCatching {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
