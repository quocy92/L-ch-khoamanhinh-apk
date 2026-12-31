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
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.Executors

data class DailyForecastItem(
    val dayLabel: String,
    val iconRes: Int,
    val temp: String
)

data class WeatherSnapshot(
    val city: String,
    val temp: String,
    val condition: String,
    val iconRes: Int,
    val maxTemp: String,
    val minTemp: String,
    val dailyForecast: List<DailyForecastItem>
)

class ReceiverWeather : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateAppWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private val executor = Executors.newSingleThreadExecutor()
        private const val PREFS_NAME = "lich_viet_weather_prefs"

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            val isWide = minWidth >= 220

            val cached = loadCachedWeather(context)
            appWidgetManager.updateAppWidget(appWidgetId, buildRemoteViews(context, appWidgetId, cached, isWide))

            executor.execute {
                val fresh = fetchWeatherOpenMeteo(context) ?: return@execute
                saveCachedWeather(context, fresh)
                appWidgetManager.updateAppWidget(appWidgetId, buildRemoteViews(context, appWidgetId, fresh, isWide))
            }
        }

        private fun buildRemoteViews(
            context: Context, appWidgetId: Int, data: WeatherSnapshot, isWide: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            views.setImageViewResource(R.id.iv_weather_main, data.iconRes)
            views.setTextViewText(R.id.tv_weather_city, data.city)
            views.setTextViewText(R.id.tv_weather_temp, data.temp)
            views.setTextViewText(R.id.tv_weather_cond, data.condition)
            views.setTextViewText(R.id.tv_weather_minmax, "C:${data.maxTemp} T:${data.minTemp}")

            val showDays = isWide && data.dailyForecast.size >= 6
            views.setViewVisibility(R.id.weather_days_row, if (showDays) View.VISIBLE else View.GONE)

            if (data.dailyForecast.size >= 6) {
                val slots = listOf(
                    Triple(R.id.tv_d1_name, R.id.iv_d1_icon, R.id.tv_d1_temp),
                    Triple(R.id.tv_d2_name, R.id.iv_d2_icon, R.id.tv_d2_temp),
                    Triple(R.id.tv_d3_name, R.id.iv_d3_icon, R.id.tv_d3_temp),
                    Triple(R.id.tv_d4_name, R.id.iv_d4_icon, R.id.tv_d4_temp),
                    Triple(R.id.tv_d5_name, R.id.iv_d5_icon, R.id.tv_d5_temp),
                    Triple(R.id.tv_d6_name, R.id.iv_d6_icon, R.id.tv_d6_temp)
                )
                slots.forEachIndexed { i, (nId, iId, tId) ->
                    val item = data.dailyForecast[i]
                    views.setTextViewText(nId, item.dayLabel)
                    views.setImageViewResource(iId, item.iconRes)
                    views.setTextViewText(tId, item.temp)
                }
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", "weather")
            }
            val pi = PendingIntent.getActivity(
                context, appWidgetId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.weather_root, pi)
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
                        "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                        "&timezone=Asia%2FBangkok&forecast_days=6"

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
                val dates = daily.getJSONArray("time")
                val codes = daily.getJSONArray("weather_code")
                val maxArr = daily.getJSONArray("temperature_2m_max")
                val minArr = daily.getJSONArray("temperature_2m_min")

                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val cal = java.util.Calendar.getInstance()
                val items = mutableListOf<DailyForecastItem>()
                for (i in 0 until minOf(6, dates.length())) {
                    val d = parser.parse(dates.getString(i))
                    if (d != null) cal.time = d
                    val dayLabel = when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
                        java.util.Calendar.MONDAY -> "T2"
                        java.util.Calendar.TUESDAY -> "T3"
                        java.util.Calendar.WEDNESDAY -> "T4"
                        java.util.Calendar.THURSDAY -> "T5"
                        java.util.Calendar.FRIDAY -> "T6"
                        java.util.Calendar.SATURDAY -> "T7"
                        else -> "CN"
                    }
                    items.add(
                        DailyForecastItem(
                            dayLabel = dayLabel,
                            iconRes = weatherCodeToDrawable(codes.getInt(i)),
                            temp = "${Math.round(maxArr.getDouble(i))}°"
                        )
                    )
                }

                WeatherSnapshot(
                    city = city,
                    temp = "${tempVal}°",
                    condition = weatherCodeToLabel(code),
                    iconRes = weatherCodeToDrawable(code),
                    maxTemp = "${Math.round(maxArr.getDouble(0))}°",
                    minTemp = "${Math.round(minArr.getDouble(0))}°",
                    dailyForecast = items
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
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Có mưa"
            95, 96, 99 -> "Dông"
            else -> "Ổn định"
        }

        private fun weatherCodeToDrawable(code: Int): Int = when (code) {
            0 -> R.drawable.ic_weather_sun
            1, 2 -> R.drawable.ic_weather_cloud_sun
            3, 45, 48 -> R.drawable.ic_weather_cloud
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> R.drawable.ic_weather_rain
            95, 96, 99 -> R.drawable.ic_weather_storm
            else -> R.drawable.ic_weather_cloud_sun
        }

        private fun saveCachedWeather(context: Context, data: WeatherSnapshot) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
                putString("cached_city", data.city)
                putString("cached_temp", data.temp)
                putString("cached_cond", data.condition)
                putInt("cached_icon", data.iconRes)
                putString("cached_max", data.maxTemp)
                putString("cached_min", data.minTemp)
                apply()
            }
        }

        private fun loadCachedWeather(context: Context): WeatherSnapshot {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return WeatherSnapshot(
                city = prefs.getString("cached_city", prefs.getString("city", "Hà Tĩnh") ?: "Hà Tĩnh") ?: "Hà Tĩnh",
                temp = prefs.getString("cached_temp", "25°") ?: "25°",
                condition = prefs.getString("cached_cond", "Ít mây") ?: "Ít mây",
                iconRes = prefs.getInt("cached_icon", R.drawable.ic_weather_cloud_sun),
                maxTemp = prefs.getString("cached_max", "26°") ?: "26°",
                minTemp = prefs.getString("cached_min", "19°") ?: "19°",
                dailyForecast = emptyList()
            )
        }
    }
}
