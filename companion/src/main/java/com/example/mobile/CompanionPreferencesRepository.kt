package com.example.mobile

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.companionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ihome_mobile_companion_prefs"
)

class CompanionPreferencesRepository(private val context: Context) {

    private object Keys {
        val PREFERRED_TRANSPORT = stringPreferencesKey("preferred_transport")
        val WIFI_HOST = stringPreferencesKey("wifi_host")
        val WIFI_PORT = intPreferencesKey("wifi_port")
        val WIRELESS_DEBUG_HOST = stringPreferencesKey("wireless_debug_host")
        val WIRELESS_DEBUG_PORT = intPreferencesKey("wireless_debug_port")
        val BLUETOOTH_NAME = stringPreferencesKey("bluetooth_name")
        val BLUETOOTH_MAC = stringPreferencesKey("bluetooth_mac")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val AUTO_NOTIFY_UPDATES = booleanPreferencesKey("auto_notify_updates")
        val UPDATE_FEED_URL = stringPreferencesKey("update_feed_url")
        val LAST_NOTIFIED_RELEASE = stringPreferencesKey("last_notified_release")
        val REMINDERS_JSON = stringPreferencesKey("reminders_json")
    }

    val snapshotFlow: Flow<CompanionPreferencesSnapshot> = context.companionDataStore.data.map { prefs ->
        val transport = runCatching {
            ConnectionTransport.valueOf(prefs[Keys.PREFERRED_TRANSPORT] ?: ConnectionTransport.WIFI.name)
        }.getOrDefault(ConnectionTransport.WIFI)

        val voiceLang = runCatching {
            TvVoiceLanguage.valueOf(prefs[Keys.VOICE_LANGUAGE] ?: TvVoiceLanguage.MALAYALAM.name)
        }.getOrDefault(TvVoiceLanguage.MALAYALAM)

        CompanionPreferencesSnapshot(
            preferredTransport = transport,
            wifiHost = prefs[Keys.WIFI_HOST].orEmpty(),
            wifiPort = prefs[Keys.WIFI_PORT] ?: 7777,
            wirelessDebugHost = prefs[Keys.WIRELESS_DEBUG_HOST].orEmpty(),
            wirelessDebugPort = prefs[Keys.WIRELESS_DEBUG_PORT] ?: 5555,
            bluetoothName = prefs[Keys.BLUETOOTH_NAME].orEmpty(),
            bluetoothMac = prefs[Keys.BLUETOOTH_MAC].orEmpty(),
            voiceLanguage = voiceLang,
            autoNotifyUpdates = prefs[Keys.AUTO_NOTIFY_UPDATES] ?: true,
            updateFeedUrl = prefs[Keys.UPDATE_FEED_URL]
                ?: "https://api.github.com/repos/wellroxxgaming/ihome-apple/releases/latest",
            lastNotifiedReleaseTag = prefs[Keys.LAST_NOTIFIED_RELEASE].orEmpty(),
            reminders = decodeReminders(prefs[Keys.REMINDERS_JSON])
        )
    }

    suspend fun getSnapshot(): CompanionPreferencesSnapshot = snapshotFlow.first()

    suspend fun savePreferredTransport(transport: ConnectionTransport) {
        context.companionDataStore.edit { it[Keys.PREFERRED_TRANSPORT] = transport.name }
    }

    suspend fun saveWifiEndpoint(host: String, port: Int) {
        context.companionDataStore.edit {
            it[Keys.WIFI_HOST] = host.trim()
            it[Keys.WIFI_PORT] = port
        }
    }

    suspend fun saveWirelessDebugEndpoint(host: String, port: Int) {
        context.companionDataStore.edit {
            it[Keys.WIRELESS_DEBUG_HOST] = host.trim()
            it[Keys.WIRELESS_DEBUG_PORT] = port
        }
    }

    suspend fun saveBluetoothTarget(name: String, mac: String) {
        context.companionDataStore.edit {
            it[Keys.BLUETOOTH_NAME] = name
            it[Keys.BLUETOOTH_MAC] = mac
        }
    }

    suspend fun saveVoiceLanguage(language: TvVoiceLanguage) {
        context.companionDataStore.edit { it[Keys.VOICE_LANGUAGE] = language.name }
    }

    suspend fun saveUpdateSettings(autoNotify: Boolean? = null, feedUrl: String? = null, lastTag: String? = null) {
        context.companionDataStore.edit { prefs ->
            autoNotify?.let { prefs[Keys.AUTO_NOTIFY_UPDATES] = it }
            feedUrl?.let { prefs[Keys.UPDATE_FEED_URL] = it.trim() }
            lastTag?.let { prefs[Keys.LAST_NOTIFIED_RELEASE] = it }
        }
    }

    suspend fun saveReminders(reminders: List<TvOffReminder>) {
        context.companionDataStore.edit { it[Keys.REMINDERS_JSON] = encodeReminders(reminders) }
    }

    companion object {
        fun encodeReminders(reminders: List<TvOffReminder>): String {
            val arr = JSONArray()
            reminders.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("hour", item.hour)
                        put("minute", item.minute)
                        put("repeatDaily", item.repeatDaily)
                        put("enabled", item.enabled)
                        put("autoSendTvOff", item.autoSendTvOff)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeReminders(raw: String?): List<TvOffReminder> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            TvOffReminder(
                                id = obj.optInt("id", 1000 + i),
                                title = obj.optString("title", "TV Auto-Off Reminder"),
                                hour = obj.optInt("hour", 22).coerceIn(0, 23),
                                minute = obj.optInt("minute", 30).coerceIn(0, 59),
                                repeatDaily = obj.optBoolean("repeatDaily", true),
                                enabled = obj.optBoolean("enabled", true),
                                autoSendTvOff = obj.optBoolean("autoSendTvOff", true)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
