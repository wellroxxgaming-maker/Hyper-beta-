package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/**
 * Zero-permission Climate & Weather fetcher for Android TV boxes (which rarely have GPS).
 * Uses IP-based approximate city lookup + Open-Meteo real-time weather API.
 */
class ClimateWeatherRepository {

    suspend fun fetchLiveClimate(): ClimateWeatherState = withContext(Dispatchers.IO) {
        try {
            val geoJson = fetchJson("https://ipwho.is/")
            val lat = geoJson?.optDouble("latitude", 10.8505)?.takeIf { !it.isNaN() } ?: 10.8505
            val lon = geoJson?.optDouble("longitude", 76.2711)?.takeIf { !it.isNaN() } ?: 76.2711
            val city = geoJson?.optString("city")?.takeIf { it.isNotBlank() } ?: "Local TV"

            val weatherUrl =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,weather_code&timezone=auto"
            val weatherJson = fetchJson(weatherUrl)
            val current = weatherJson?.optJSONObject("current")
            if (current != null) {
                val temp = current.optDouble("temperature_2m", Double.NaN)
                val humidity = current.optInt("relative_humidity_2m", -1)
                val code = current.optInt("weather_code", 0)
                if (!temp.isNaN()) {
                    return@withContext ClimateWeatherState(
                        isLoaded = true,
                        temperatureC = temp.roundToInt(),
                        conditionLabel = weatherCodeToLabel(code),
                        cityLabel = city,
                        humidityPercent = humidity.takeIf { it >= 0 }
                    )
                }
            }
            ClimateWeatherState(isLoaded = false, conditionLabel = "Offline", cityLabel = city)
        } catch (_: Exception) {
            ClimateWeatherState(isLoaded = false, conditionLabel = "Climate Ready", cityLabel = "TV Box")
        }
    }

    private fun fetchJson(urlStr: String): JSONObject? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 7_000
                setRequestProperty("User-Agent", "iHomeAppleTV/1.0")
            }
            if (conn.responseCode in 200..299) {
                val text = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                JSONObject(text)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun weatherCodeToLabel(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly Cloudy"
        3 -> "Cloudy"
        45, 48 -> "Foggy"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67, 80, 81, 82 -> "Rain"
        71, 73, 75, 77, 85, 86 -> "Snow"
        95, 96, 99 -> "Storm"
        else -> "Fair"
    }
}
