package com.licham.viet

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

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

data class LocationOption(
    val name: String,
    val admin: String,
    val lat: Double,
    val lon: Double
)

class ReceiverWeather : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val pending = goAsync()
        appWidgetIds.forEachIndexed { i, id ->
            updateAppWidget(context, appWidgetManager, id, if (i == appWidgetIds.lastIndex) pending else null)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private val executor = Executors.newSingleThreadExecutor()
        private val mainHandler = Handler(Looper.getMainLooper())
        private const val PREFS_NAME = "lich_viet_weather_prefs"
        private const val PREFS_TARGET_APP = "lich_viet_weather_target_app"
        private const val DEFAULT_PLACE = "Thành Sen"

        fun setTargetAppPackage(context: Context, appWidgetId: Int, packageName: String?) {
            context.getSharedPreferences(PREFS_TARGET_APP, Context.MODE_PRIVATE).edit().apply {
                if (packageName.isNullOrBlank()) remove("pkg_$appWidgetId")
                else putString("pkg_$appWidgetId", packageName)
                apply()
            }
        }

        fun getTargetAppPackage(context: Context, appWidgetId: Int): String? =
            context.getSharedPreferences(PREFS_TARGET_APP, Context.MODE_PRIVATE)
                .getString("pkg_$appWidgetId", null)

        fun isManualLocation(context: Context): Boolean =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean("use_manual_location", false)

        fun getSavedCity(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString("city", DEFAULT_PLACE) ?: DEFAULT_PLACE
            return cleanPlaceName(raw, DEFAULT_PLACE)
        }

        fun setManualLocation(context: Context, city: String, lat: Double, lon: Double) {
            val clean = cleanPlaceName(city, DEFAULT_PLACE)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean("use_manual_location", true)
                .putString("city", clean)
                .putFloat("lat", lat.toFloat())
                .putFloat("lon", lon.toFloat())
                .putString("cached_city", clean)
                .apply()
            updateAllWidgets(context)
        }

        fun setAutoLocation(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean("use_manual_location", false)
                .apply()
            updateAllWidgets(context)
        }

        fun searchLocationOpenMeteo(query: String, onResult: (List<LocationOption>) -> Unit) {
            val trimmed = query.trim()
            if (trimmed.length < 2) {
                onResult(emptyList())
                return
            }
            executor.execute {
                val list = try {
                    val encoded = URLEncoder.encode(trimmed, "UTF-8")
                    val urlStr =
                        "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=vi&format=json"
                    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6000
                        readTimeout = 6000
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    conn.disconnect()

                    val results = JSONObject(body).optJSONArray("results")
                    if (results == null) {
                        emptyList()
                    } else {
                        buildList {
                            for (i in 0 until results.length()) {
                                val item = results.getJSONObject(i)
                                val admin = listOf(
                                    item.optString("admin1"),
                                    item.optString("country")
                                ).filter { it.isNotBlank() }.joinToString(", ")
                                add(
                                    LocationOption(
                                        name = cleanPlaceName(item.optString("name"), DEFAULT_PLACE),
                                        admin = admin,
                                        lat = item.getDouble("latitude"),
                                        lon = item.getDouble("longitude")
                                    )
                                )
                            }
                        }
                    }
                } catch (_: Exception) {
                    emptyList()
                }
                mainHandler.post { onResult(list) }
            }
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ReceiverWeather::class.java))
            ids.forEach { updateAppWidget(context, manager, it) }
        }

        fun buildWeatherClickPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
            val targetPkg = getTargetAppPackage(context, appWidgetId)
            val launchIntent = targetPkg
                ?.let { context.packageManager.getLaunchIntentForPackage(it) }
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                ?: Intent(context, MainActivity::class.java).apply {
                    putExtra("open_tab", 0)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }

            return PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            pending: BroadcastReceiver.PendingResult? = null
        ) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            val isWide = minWidth >= 220

            val cached = loadCachedWeather(context)
            appWidgetManager.updateAppWidget(appWidgetId, buildRemoteViews(context, appWidgetId, cached, isWide))

            executor.execute {
                try {
                    saveLocation(context)
                    val fresh = fetchWeatherOpenMeteo(context) ?: return@execute
                    saveCachedWeather(context, fresh)
                    appWidgetManager.updateAppWidget(
                        appWidgetId,
                        buildRemoteViews(context, appWidgetId, fresh, isWide)
                    )
                } finally {
                    pending?.finish()
                }
            }
        }

        private fun cleanPlaceName(raw: String?, fallback: String = DEFAULT_PLACE): String {
            val s = raw?.trim().orEmpty()
            if (s.isBlank()) return fallback
            val stripped = s
                .replaceFirst(
                    Regex("(?i)^(phường|p\\.?|xã|x\\.?|thị trấn|tt\\.?|thành phố|tp\\.?|tỉnh|tx\\.?|thị xã|đường|đ\\.?)\\s+"),
                    ""
                )
                .substringBefore(",")
                .trim()
            return stripped.ifBlank { fallback }
        }

        private fun requestFreshLocation(
            manager: LocationManager,
            fineGranted: Boolean
        ): Location? {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val provider = when {
                    fineGranted && manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                        LocationManager.GPS_PROVIDER
                    manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                        LocationManager.NETWORK_PROVIDER
                    else -> null
                } ?: return null

                val latch = CountDownLatch(1)
                var result: Location? = null
                val cancellation = CancellationSignal()

                mainHandler.post {
                    runCatching {
                        manager.getCurrentLocation(
                            provider,
                            cancellation,
                            executor
                        ) { loc ->
                            result = loc
                            latch.countDown()
                        }
                    }.onFailure { latch.countDown() }
                }
                latch.await(7, TimeUnit.SECONDS)
                runCatching { cancellation.cancel() }
                return result
            }
            return null
        }

        private fun reverseGeocodeOpenMeteo(lat: Double, lon: Double): String? {
            return try {
                val urlStr =
                    "https://geocoding-api.open-meteo.com/v1/reverse?latitude=$lat&longitude=$lon&count=1&language=vi&format=json"
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val first = JSONObject(body).optJSONArray("results")?.optJSONObject(0) ?: return null
                first.optString("name").takeIf { it.isNotBlank() }
            } catch (_: Exception) {
                null
            }
        }

        @Suppress("DEPRECATION")
        private fun saveLocation(context: Context) {
            if (isManualLocation(context)) return

            val fineGranted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            val coarseGranted = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            if (!fineGranted && !coarseGranted) return

            runCatching {
                val manager = context.getSystemService(LocationManager::class.java) ?: return
                var loc: Location? = manager.getProviders(true)
                    .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
                    .maxByOrNull { it.time }

                val isStale = loc == null || (System.currentTimeMillis() - loc.time) > 15 * 60 * 1000L
                if (isStale) {
                    val fresh = requestFreshLocation(manager, fineGranted)
                    if (fresh != null) loc = fresh
                }

                val finalLoc = loc ?: return
                val address = runCatching {
                    Geocoder(context, Locale("vi", "VN"))
                        .getFromLocation(finalLoc.latitude, finalLoc.longitude, 1)
                        ?.firstOrNull()
                }.getOrNull()

                val rawPlace = address?.thoroughfare
                    ?: address?.subLocality
                    ?: address?.locality
                    ?: address?.subAdminArea
                    ?: address?.adminArea
                    ?: reverseGeocodeOpenMeteo(finalLoc.latitude, finalLoc.longitude)

                val resolvedCity = cleanPlaceName(rawPlace, DEFAULT_PLACE)

                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .putFloat("lat", finalLoc.latitude.toFloat())
                    .putFloat("lon", finalLoc.longitude.toFloat())
                    .putString("city", resolvedCity)
                    .putString("cached_city", resolvedCity)
                    .apply()
            }
        }

        private fun conditionColor(condition: String): Int = when (condition) {
            "Trời quang" -> Color.parseColor("#D97706")
            "Ít mây" -> Color.parseColor("#2563EB")
            "Nhiều mây", "Sương mù" -> Color.parseColor("#4B5563")
            "Có mưa", "Dông" -> Color.parseColor("#1D4ED8")
            else -> Color.parseColor("#374151")
        }

        private fun buildRemoteViews(
            context: Context, appWidgetId: Int, data: WeatherSnapshot, isWide: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            val displayCity = cleanPlaceName(data.city, DEFAULT_PLACE)
            views.setImageViewResource(R.id.iv_weather_current, data.iconRes)
            views.setTextViewText(R.id.tv_weather_city, displayCity)
            views.setTextViewText(R.id.tv_weather_temp, data.temp)
            views.setTextViewText(R.id.tv_weather_desc, data.condition)
            views.setTextColor(R.id.tv_weather_desc, conditionColor(data.condition))
            views.setTextViewText(R.id.tv_weather_minmax, "C:${data.maxTemp} T:${data.minTemp}")

            val count = minOf(data.dailyForecast.size, if (isWide) 6 else 3)
            views.setViewVisibility(R.id.weather_forecast_row, if (count > 0) View.VISIBLE else View.GONE)
            val slots = listOf(
                listOf(R.id.col_d0, R.id.tv_d0_label, R.id.iv_d0_icon, R.id.tv_d0_temp),
                listOf(R.id.col_d1, R.id.tv_d1_label, R.id.iv_d1_icon, R.id.tv_d1_temp),
                listOf(R.id.col_d2, R.id.tv_d2_label, R.id.iv_d2_icon, R.id.tv_d2_temp),
                listOf(R.id.col_d3, R.id.tv_d3_label, R.id.iv_d3_icon, R.id.tv_d3_temp),
                listOf(R.id.col_d4, R.id.tv_d4_label, R.id.iv_d4_icon, R.id.tv_d4_temp),
                listOf(R.id.col_d5, R.id.tv_d5_label, R.id.iv_d5_icon, R.id.tv_d5_temp)
            )
            slots.forEachIndexed { i, (column, label, icon, temp) ->
                views.setViewVisibility(column, if (i < count) View.VISIBLE else View.GONE)
                if (i < count) {
                    val item = data.dailyForecast[i]
                    val labelText = if (i == 0) "Hnay" else item.dayLabel
                    views.setTextViewText(label, labelText)
                    views.setImageViewResource(icon, item.iconRes)
                    views.setTextViewText(temp, item.temp)
                    if (i == 0) {
                        views.setTextColor(label, Color.parseColor("#B91C1C"))
                        views.setTextColor(temp, Color.parseColor("#111827"))
                        views.setInt(column, "setBackgroundResource", 0)
                    } else {
                        views.setTextColor(label, Color.parseColor("#6B7280"))
                        views.setTextColor(temp, Color.parseColor("#111827"))
                        views.setInt(column, "setBackgroundResource", 0)
                    }
                }
            }

            // Nền và màu chữ theo kiểu widget đang chọn
            val glass = WidgetSkin.isGlass(context)
            val ink = Color.parseColor(if (glass) "#FFFFFF" else "#111827")
            val sub = Color.parseColor(if (glass) "#EEF2F7" else "#6B7280")
            views.setInt(R.id.weather_widget_root, "setBackgroundResource", WidgetSkin.background(context))
            views.setTextColor(R.id.tv_weather_city, sub)
            views.setTextColor(R.id.tv_weather_temp, ink)
            views.setTextColor(R.id.tv_weather_minmax, sub)
            if (glass) views.setTextColor(R.id.tv_weather_desc, ink)
            slots.forEachIndexed { i, (_, label, _, temp) ->
                views.setTextColor(label, if (i == 0) { if (glass) ink else Color.parseColor("#B91C1C") } else sub)
                views.setTextColor(temp, ink)
            }

            views.setOnClickPendingIntent(R.id.weather_widget_root, buildWeatherClickPendingIntent(context, appWidgetId))
            return views
        }

        private fun fetchWeatherOpenMeteo(context: Context): WeatherSnapshot? {
            return try {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val lat = prefs.getFloat("lat", 18.3428f)
                val lon = prefs.getFloat("lon", 105.9057f)
                val city = getSavedCity(context)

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

                val tz = TimeZone.getTimeZone("Asia/Bangkok")
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
                val cal = Calendar.getInstance(tz)
                val items = mutableListOf<DailyForecastItem>()
                for (i in 0 until minOf(6, dates.length())) {
                    val d = parser.parse(dates.getString(i))
                    if (d != null) cal.time = d
                    val dayLabel = if (i == 0) "Hôm nay" else when (cal.get(Calendar.DAY_OF_WEEK)) {
                        Calendar.MONDAY -> "T2"
                        Calendar.TUESDAY -> "T3"
                        Calendar.WEDNESDAY -> "T4"
                        Calendar.THURSDAY -> "T5"
                        Calendar.FRIDAY -> "T6"
                        Calendar.SATURDAY -> "T7"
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
            val cleanCity = cleanPlaceName(data.city, DEFAULT_PLACE)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
                putString("cached_city", cleanCity)
                putString("cached_temp", data.temp)
                putString("cached_cond", data.condition)
                putInt("cached_icon", data.iconRes)
                putString("cached_max", data.maxTemp)
                putString("cached_min", data.minTemp)
                putString("cached_days", data.dailyForecast.joinToString(";") {
                    "${it.dayLabel},${it.iconRes},${it.temp}"
                })
                apply()
            }
        }

        private fun loadCachedWeather(context: Context): WeatherSnapshot {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val rawDays = prefs.getString("cached_days", "").orEmpty()
            val fallbackCity = getSavedCity(context)
            val cachedCity = cleanPlaceName(prefs.getString("cached_city", fallbackCity), fallbackCity)
            return WeatherSnapshot(
                city = cachedCity,
                temp = prefs.getString("cached_temp", "--") ?: "--",
                condition = prefs.getString("cached_cond", "Đang tải…") ?: "Đang tải…",
                iconRes = prefs.getInt("cached_icon", R.drawable.ic_weather_cloud_sun),
                maxTemp = prefs.getString("cached_max", "--") ?: "--",
                minTemp = prefs.getString("cached_min", "--") ?: "--",
                dailyForecast = if (rawDays.isBlank()) emptyList() else rawDays.split(";").mapNotNull {
                    val p = it.split(",")
                    if (p.size == 3) DailyForecastItem(p[0], p[1].toIntOrNull() ?: R.drawable.ic_weather_cloud, p[2])
                    else null
                }
            )
        }
    }
}
