package com.licham.viet

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class LockForecast(val temp: Int, val code: Int, val max: Int, val min: Int) {
    val desc get() = when (code) {
        0 -> "Trời quang"
        1, 2 -> "Ít mây"
        3 -> "Có mây"
        45, 48 -> "Sương mù"
        in 51..67, in 80..82 -> "Có mưa"
        in 95..99 -> "Dông"
        else -> "Có mây"
    }
}

/** Thời tiết cho màn hình khoá (Open-Meteo), dùng chung vị trí với widget thời tiết. */
object LockWeather {
    private fun prefs(context: Context) = context.getSharedPreferences("lock_weather", Context.MODE_PRIVATE)

    fun cached(context: Context): LockForecast? = prefs(context).let {
        if (!it.contains("temp")) null
        else LockForecast(it.getInt("temp", 0), it.getInt("code", 3), it.getInt("max", 0), it.getInt("min", 0))
    }

    /** Gọi ngoài luồng chính. Mất mạng thì giữ số liệu cũ. */
    fun fetch(context: Context) {
        runCatching {
            val place = context.getSharedPreferences("lich_viet_weather_prefs", Context.MODE_PRIVATE)
            val lat = place.getFloat("lat", 18.3428f)
            val lon = place.getFloat("lon", 105.9057f)
            val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min" +
                "&timezone=auto&forecast_days=1")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
            }
            try {
                val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val now = json.getJSONObject("current")
                val day = json.getJSONObject("daily")
                prefs(context).edit()
                    .putInt("temp", Math.round(now.getDouble("temperature_2m")).toInt())
                    .putInt("code", now.getInt("weather_code"))
                    .putInt("max", Math.round(day.getJSONArray("temperature_2m_max").getDouble(0)).toInt())
                    .putInt("min", Math.round(day.getJSONArray("temperature_2m_min").getDouble(0)).toInt())
                    .apply()
            } finally {
                connection.disconnect()
            }
        }
    }
}