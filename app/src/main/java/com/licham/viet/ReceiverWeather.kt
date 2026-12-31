package com.licham.viet

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

data class HourlyForecastItem(
    val hourLabel: String,
    val icon: String,
    val temp: String
)

data class WeatherSnapshot(
    val city: String,
    val temp: String,
    val condition: String,
    val maxTemp: String,
    val minTemp: String,
    val hourly: List<HourlyForecastItem>
)

class ReceiverWeather : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private val executor = Executors.newSingleThreadExecutor()
        private const val PREFS_NAME = "lich_viet_weather_prefs"

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            val isWide = minWidth >= 220

            val cached = loadCachedWeather(context)
            val views = buildRemoteViews(context, appWidgetId, cached, isWide)
            appWidgetManager.updateAppWidget(appWidgetId, views)

            executor.execute {
                val fresh = fetchWeatherOpenMeteo(context) ?: return@execute
                saveCachedWeather(context, fresh)
                val updatedViews = buildRemoteViews(context, appWidgetId, fresh, isWide)
                appWidgetManager.updateAppWidget(appWidgetId, updatedViews)
            }
        }

        private fun buildRemoteViews(
            context: Context,
            appWidgetId: Int,
            data: WeatherSnapshot,
            isWide: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            views.setTextViewText(R.id.tv_weather_city, data.city)
            views.setTextViewText(R.id.tv_weather_temp, data.temp)
            views.setTextViewText(R.id.tv_weather_cond, data.condition)
            views.setTextViewText(R.id.tv_weather_minmax, "C:${data.maxTemp} T:${data.minTemp}")

            val visibility = if (isWide && data.hourly.size >= 6) View.VISIBLE else View.GONE
            views.setViewVisibility(R.id.weather_hourly_row, visibility)

            if (data.hourly.size >= 6) {
                val ids = listOf(
                    Triple(R.id.tv_h1_time, R.id.tv_h1_icon, R.id.tv_h1_temp),
                    Triple(R.id.tv_h2_time, R.id.tv_h2_icon, R.id.tv_h2_temp),
                    Triple(R.id.tv_h3_time, R.id.tv_h3_icon, R.id.tv_h3_temp),
                    Triple(R.id.tv_h4_time, R.id.tv_h4_icon, R.id.tv_h4_temp),
                    Triple(R.id.tv_h5_time, R.id.tv_h5_icon, R.id.tv_h5_temp),
                    Triple(R.id.tv_h6_time, R.id.tv_h6_icon, R.id.tv_h6_temp)
                )
                ids.forEachIndexed { idx, (tId, iId, tempId) ->
                    val item = data.hourly[idx]
                    views.setTextViewText(tId, item.hourLabel)
                    views.setTextViewText(iId, item.icon)
                    views.setTextViewText(tempId, item.temp)
                }
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", "weather")
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.weather_root, pendingIntent)
            return views
        }

        private fun fetchWeatherOpenMeteo(context: Context): WeatherSnapshot? {
            return try {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val lat = prefs.getFloat("lat", 18.3428f)
                val lon = prefs.getFloat("lon", 105.9057f)
                val city = prefs.getString("city", "Hà Tĩnh") ?: "Hà Tĩnh"

                val urlStr =
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                        "&current=temperature_2m,weather_code" +
                        "&hourly=temperature_2m,weather_code" +
                        "&daily=temperature_2m_max,temperature_2m_min" +
                        "&timezone=Asia%2FBangkok&forecast_days=1"

                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val json = JSONObject(body)
                val current = json.getJSONObject("current")
                val tempVal = Math.round(current.getDouble("temperature_2m"))
                val code = current.getInt("weather_code")

                val daily = json.getJSONObject("daily")
                val maxVal = Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0))
                val minVal = Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0))

                val hourlyObj = json.getJSONObject("hourly")
                val times = hourlyObj.getJSONArray("time")
                val temps = hourlyObj.getJSONArray("temperature_2m")
                val codes = hourlyObj.getJSONArray("weather_code")

                val hourlyList = mutableListOf<HourlyForecastItem>()
                val count = minOf(6, times.length())
                for (i in 0 until count) {
                    val rawTime = times.getString(i)
                    val hourStr = rawTime.substringAfter("T").take(2) + "h"
                    val hTemp = Math.round(temps.getDouble(i)).toString() + "°"
                    val hIcon = weatherCodeToIcon(codes.getInt(i))
                    hourlyList.add(HourlyForecastItem(hourStr, hIcon, hTemp))
                }

                WeatherSnapshot(
                    city = city,
                    temp = "${tempVal}°",
                    condition = weatherCodeToLabel(code),
                    maxTemp = "${maxVal}°",
                    minTemp = "${minVal}°",
                    hourly = hourlyList
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun weatherCodeToLabel(code: Int): String = when (code) {
            0 -> "Trời quang"
            1, 2 -> "Ít mây"
            3 -> "Nhiều mây"
            45, 48 -> "Sương mù"
            51, 53, 55, 61, 63, 65 -> "Có mưa"
            80, 81, 82 -> "Mưa rào"
            95, 96, 99 -> "Dông"
            else -> "Ổn định"
        }

        private fun weatherCodeToIcon(code: Int): String = when (code) {
            0 -> "☀"
            1, 2 -> "⛅"
            3 -> "☁"
            45, 48 -> "🌫"
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧"
            95, 96, 99 -> "⛈"
            else -> "☀"
        }

        private fun saveCachedWeather(context: Context, data: WeatherSnapshot) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
                putString("cached_city", data.city)
                putString("cached_temp", data.temp)
                putString("cached_cond", data.condition)
                putString("cached_max", data.maxTemp)
                putString("cached_min", data.minTemp)
                apply()
            }
        }

        private fun loadCachedWeather(context: Context): WeatherSnapshot {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return WeatherSnapshot(
                city = prefs.getString("cached_city", prefs.getString("city", "Hà Tĩnh") ?: "Hà Tĩnh") ?: "Hà Tĩnh",
                temp = prefs.getString("cached_temp", "--°") ?: "--°",
                condition = prefs.getString("cached_cond", "Chờ cập nhật") ?: "Chờ cập nhật",
                maxTemp = prefs.getString("cached_max", "--°") ?: "--°",
                minTemp = prefs.getString("cached_min", "--°") ?: "--°",
                hourly = emptyList()
            )
        }
    }
}
