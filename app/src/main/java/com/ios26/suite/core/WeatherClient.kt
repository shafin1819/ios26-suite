package com.ios26.suite.core

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

object WeatherClient {
    suspend fun refresh(ctx: Context) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            if (Bus.weather.value == null) Bus.weather.value = readCache(app)
            val loc = lastLocation(app) ?: return@withContext
            try {
                val url = URL(
                    String.format(
                        Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code&timezone=auto",
                        loc.latitude, loc.longitude
                    )
                )
                val c = url.openConnection() as HttpURLConnection
                c.connectTimeout = 8000
                c.readTimeout = 8000
                val body = try {
                    c.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    c.disconnect()
                }
                val cur = JSONObject(body).getJSONObject("current")
                val info = WeatherInfo(cur.getDouble("temperature_2m").roundToInt(), cur.getInt("weather_code"))
                Bus.weather.value = info
                app.getSharedPreferences("weather", Context.MODE_PRIVATE).edit()
                    .putInt("t", info.tempC).putInt("c", info.code).apply()
            } catch (_: Exception) {
            }
        }
    }

    private fun readCache(ctx: Context): WeatherInfo? {
        val p = ctx.getSharedPreferences("weather", Context.MODE_PRIVATE)
        return if (p.contains("t")) WeatherInfo(p.getInt("t", 0), p.getInt("c", 0)) else null
    }

    @SuppressLint("MissingPermission")
    private fun lastLocation(ctx: Context): Location? {
        if (!Permissions.location(ctx)) return null
        val lm = ctx.getSystemService(LocationManager::class.java) ?: return null
        return listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { p -> try { lm.getLastKnownLocation(p) } catch (_: Exception) { null } }
            .maxByOrNull { it.time }
    }

    fun symbol(code: Int): Pair<String, String> = when (code) {
        0 -> "☀️" to "Clear"
        1, 2 -> "🌤️" to "Mostly clear"
        3 -> "☁️" to "Cloudy"
        45, 48 -> "🌫️" to "Fog"
        in 51..57 -> "🌦️" to "Drizzle"
        in 61..67 -> "🌧️" to "Rain"
        in 71..77 -> "🌨️" to "Snow"
        in 80..82 -> "🌧️" to "Showers"
        85, 86 -> "🌨️" to "Snow showers"
        in 95..99 -> "⛈️" to "Thunderstorm"
        else -> "🌡️" to "Weather"
    }
}
